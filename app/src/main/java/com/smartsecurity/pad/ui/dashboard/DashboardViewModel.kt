package com.smartsecurity.pad.ui.dashboard

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.smartsecurity.pad.firebase.FirebaseHelper
import com.smartsecurity.pad.model.AlertRecord
import com.smartsecurity.pad.model.DeviceStatus
import com.smartsecurity.pad.repository.AlertRepository
import com.smartsecurity.pad.util.DateUtils
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

/**
 * ViewModel for Dashboard
 */
class DashboardViewModel : ViewModel() {

    sealed class UiState {
        object Loading : UiState()
        data class Data(val status: DeviceStatus, val timestamp: String) : UiState()
        data class Error(val message: String) : UiState()
    }

    private val _uiState = MutableLiveData<UiState>(UiState.Loading)
    val uiState: LiveData<UiState> = _uiState

    private val _alertEvent = MutableLiveData<AlertRecord?>()
    val alertEvent: LiveData<AlertRecord?> = _alertEvent

    // Track last status to avoid duplicate alerts
    private var lastStatus: String = "SAFE"

    init {
        startObserving()
    }

    private fun startObserving() {
        viewModelScope.launch {
            FirebaseHelper.observeDeviceStatus()
                .catch { e ->
                    _uiState.postValue(
                        UiState.Error(e.localizedMessage ?: "Unknown error")
                    )
                }
                .collect { result ->
                    result.fold(
                        onSuccess = { deviceStatus ->

                            // 🔥 IMPORTANT: Use Firebase timestamp (NOT local time)
                            val timestamp = DateUtils.formatTimestamp(deviceStatus.lastUpdated)

                            _uiState.postValue(
                                UiState.Data(deviceStatus, timestamp)
                            )

                            // 🔥 Trigger alert ONLY when SAFE → ALERT transition
                            if (deviceStatus.isAlert && lastStatus != "ALERT") {

                                val record = AlertRecord(
                                    deviceId = FirebaseHelper.DEVICE_ID,
                                    weight = deviceStatus.weight,
                                    status = deviceStatus.status,
                                    timestamp = deviceStatus.lastUpdated // 🔥 use Firebase time
                                )

                                // Save to history
                                AlertRepository.addAlert(record)

                                // Trigger UI alert
                                _alertEvent.postValue(record)
                            }

                            lastStatus = deviceStatus.status
                        },

                        onFailure = { e ->
                            _uiState.postValue(
                                UiState.Error(e.localizedMessage ?: "Firebase error")
                            )
                        }
                    )
                }
        }
    }

    fun clearAlertEvent() {
        _alertEvent.value = null
    }
}