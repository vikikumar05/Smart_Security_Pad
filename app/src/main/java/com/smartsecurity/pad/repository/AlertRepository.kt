package com.smartsecurity.pad.repository

import com.smartsecurity.pad.model.AlertRecord

/**
 * Simple in-memory repository for storing alert history during the session.
 * Can be extended to persist data with Room or SharedPreferences.
 */
object AlertRepository {

    private val _alerts = mutableListOf<AlertRecord>()

    /** Returns an immutable snapshot of all stored alerts, newest first. */
    val alerts: List<AlertRecord>
        get() = _alerts.sortedByDescending { it.timestamp }

    /** Adds a new alert record to the history. */
    fun addAlert(record: AlertRecord) {
        _alerts.add(record)
    }

    /** Clears all stored alerts. */
    fun clear() {
        _alerts.clear()
    }
}