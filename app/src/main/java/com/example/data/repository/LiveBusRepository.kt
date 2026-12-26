package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.models.CrowdStatus
import com.example.data.models.LiveBusLocation
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class LiveBusRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("Необхідно увійти через Google для доступу до живої карти.")
        }
        return uid
    }

    /**
     * Real-time stream of active public bus beacons.
     * Query filters strictly match `allow list` in firestore.rules:
     * whereEqualTo("visibility", "public") && whereEqualTo("active", true)
     */
    fun observeLiveBuses(): Flow<List<LiveBusLocation>> = flow {
        val uid = requireUserId()
        val path = COLLECTION_PATH
        emitAll(
            db.collection(COLLECTION_PATH)
                .whereEqualTo("visibility", "public")
                .whereEqualTo("active", true)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        LiveBusLocation::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    /**
     * Publishes or updates the signed-in passenger's live bus geolocation and optional crowd/delay status.
     * Preserves immutable `createdAt`, `userId`, and `visibility` on updates.
     */
    suspend fun publishLocation(
        busNumber: Long,
        latitude: Double,
        longitude: Double,
        displayName: String?,
        crowdStatus: String? = null
    ): Result<Unit> {
        var docPath = "$COLLECTION_PATH/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            require(busNumber in 1L..9999L) { "Номер автобуса має бути числом від 1 до 9999" }
            require(latitude in -90.0..90.0 && longitude in -180.0..180.0) { "Некоректні координати GPS" }

            val cleanName = displayName?.trim()?.take(40)?.takeIf { it.isNotEmpty() }
            val validStatus = crowdStatus?.takeIf { it in CrowdStatus.ALLOWED }
            val docRef = db.collection(COLLECTION_PATH).document(uid)
            docPath = docRef.path

            val existingSnap = docRef.get().await()
            if (existingSnap.exists()) {
                val updatePayload = mutableMapOf<String, Any>(
                    "busNumber" to busNumber,
                    "latitude" to latitude,
                    "longitude" to longitude,
                    "active" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanName != null) {
                    updatePayload["displayName"] = cleanName
                }
                if (validStatus != null) {
                    updatePayload["crowdStatus"] = validStatus
                } else if (existingSnap.contains("crowdStatus")) {
                    updatePayload["crowdStatus"] = FieldValue.delete()
                }
                docRef.update(updatePayload).await()
            } else {
                val createPayload = mapOf<String, Any?>(
                    "userId" to uid,
                    "busNumber" to busNumber,
                    "latitude" to latitude,
                    "longitude" to longitude,
                    "visibility" to "public",
                    "active" to true,
                    "displayName" to cleanName,
                    "crowdStatus" to validStatus,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(createPayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    /**
     * Removes the signed-in user's live bus beacon when sharing stops.
     */
    suspend fun stopSharing(): Result<Unit> {
        var docPath = "$COLLECTION_PATH/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection(COLLECTION_PATH).document(uid)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    companion object {
        const val COLLECTION_PATH = "live_bus_locations"
    }
}
