package com.smartsecurity.pad.firebase

import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import com.smartsecurity.pad.model.DeviceStatus
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

/**
 * Centralised Firebase helper.
 * Provides a lifecycle-safe Flow<DeviceStatus> that streams real-time updates
 * from devices/PAD_001 in Firebase Realtime Database.
 */
object FirebaseHelper {

    /** The device node we're monitoring */
    const val DEVICE_ID = "PAD_001"
    private const val DEVICES_PATH = "devices"

    /** Lazily obtained reference to the PAD_001 node */
    private val deviceRef by lazy {
        FirebaseDatabase.getInstance().getReference("$DEVICES_PATH/$DEVICE_ID")
    }

    /**
     * Returns a cold Flow that emits [DeviceStatus] updates in real time.
     * The listener is automatically removed when the flow collection scope is cancelled
     * (e.g. when the Activity/ViewModel is destroyed), making it lifecycle-safe.
     *
     * Emits Result.success with the latest status, or Result.failure on database errors.
     */
    fun observeDeviceStatus(): Flow<Result<DeviceStatus>> = callbackFlow {
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (!snapshot.exists()) {
                    // Snapshot exists but has no data
                    trySend(Result.success(DeviceStatus()))
                    return
                }
                // Safely parse fields – defaults to 0 / "SAFE" if keys are absent
                val weight = snapshot.child("weight").getValue(Int::class.java) ?: 0
                val status = snapshot.child("status").getValue(String::class.java) ?: "SAFE"
                val lastUpdated = snapshot.child("lastUpdated").getValue(Long::class.java) ?: 0L
                trySend(Result.success(DeviceStatus(weight = weight, status = status, lastUpdated = lastUpdated)))
            }

            override fun onCancelled(error: DatabaseError) {
                trySend(Result.failure(Exception(error.message)))
            }
        }

        deviceRef.addValueEventListener(listener)

        // Remove listener when the collector cancels (lifecycle-aware cleanup)
        awaitClose { deviceRef.removeEventListener(listener) }
    }
}