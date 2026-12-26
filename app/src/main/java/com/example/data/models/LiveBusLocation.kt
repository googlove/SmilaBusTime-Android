package com.example.data.models

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class LiveBusLocation(
    @DocumentId val id: String = "",
    val userId: String = "",
    val busNumber: Long = 0L,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val visibility: String = "public",
    val active: Boolean = true,
    val displayName: String? = null,
    val crowdStatus: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

object CrowdStatus {
    const val SEATS_AVAILABLE = "seats_available"
    const val CROWDED = "crowded"
    const val DELAYED = "delayed"

    val ALLOWED = setOf(SEATS_AVAILABLE, CROWDED, DELAYED)

    fun labelUk(code: String?): String? = when (code) {
        SEATS_AVAILABLE -> "Є вільні місця"
        CROWDED -> "Заповнений"
        DELAYED -> "Затримується"
        else -> null
    }
}
