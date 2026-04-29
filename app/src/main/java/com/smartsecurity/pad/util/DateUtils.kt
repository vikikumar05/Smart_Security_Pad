package com.smartsecurity.pad.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object DateUtils {

    private val dateFormat = SimpleDateFormat("yyyy-MM-dd  HH:mm:ss", Locale.getDefault())
    private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
    private val fullFormat  = SimpleDateFormat("dd MMM yyyy, HH:mm:ss", Locale.getDefault())

    fun now(): String = dateFormat.format(Date())

    //fun formatTimestamp(millis: Long): String = fullFormat.format(Date(millis))

    fun formatTimestamp(timestamp: Long): String {
        return try {
            val sdf = java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.getDefault())
            sdf.format(java.util.Date(timestamp))
        } catch (e: Exception) {
            "-"
        }
    }

    fun currentTimeShort(): String = timeFormat.format(Date())
}