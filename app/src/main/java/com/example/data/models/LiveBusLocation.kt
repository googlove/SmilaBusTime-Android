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
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
