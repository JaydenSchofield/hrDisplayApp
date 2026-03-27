package com.example.hrdisplayapp.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.hrdisplayapp.ble.ConnectionState
import com.example.hrdisplayapp.ble.HrBleManager
import com.example.hrdisplayapp.ble.HrData
import com.example.hrdisplayapp.ble.HrDevice
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class HrViewModel(application: Application) : AndroidViewModel(application) {

    private val bleManager = HrBleManager(application)

    val connectionState: StateFlow<ConnectionState> = bleManager.connectionState
    val heartRateData: StateFlow<HrData?> = bleManager.heartRateData

    fun startScan() {
        bleManager.startScan()
    }

    fun stopScan() {
        bleManager.stopScan()
    }

    fun connect(device: HrDevice) {
        bleManager.connect(device)
    }

    fun disconnect() {
        bleManager.disconnect()
    }

    fun onAppForeground() {
        bleManager.setAutoReconnect(true)
    }

    fun onAppBackground() {
        bleManager.setAutoReconnect(false)
        bleManager.cleanup()
    }

    override fun onCleared() {
        super.onCleared()
        bleManager.cleanup()
    }
}
