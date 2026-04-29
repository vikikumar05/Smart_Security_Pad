package com.smartsecurity.pad.model

/**
 * Data model representing the device status from Firebase Realtime Database.
 * Maps to: devices/PAD_001/
 */
data class DeviceStatus(
    val weight: Int = 0,
    val status: String = "SAFE",
    val lastUpdated: Long = 0L
) {
    /** Returns true when the device is in ALERT state */
    val isAlert: Boolean get() = status.uppercase() == "ALERT"
}

/**
 * Represents a single alert event stored in local history.
 */
data class AlertRecord(
    val deviceId: String,
    val weight: Int,
    val status: String,
    val timestamp: Long = System.currentTimeMillis()
)