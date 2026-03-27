package com.example.hrdisplayapp.ble

import android.annotation.SuppressLint
import android.bluetooth.*
import android.bluetooth.le.*
import android.content.Context
import android.os.ParcelUuid
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

data class HrDevice(
    val name: String,
    val address: String,
    val device: BluetoothDevice
)

data class HrData(
    val heartRate: Int,
    val rrIntervals: List<Int> = emptyList()
)

sealed class ConnectionState {
    object Disconnected : ConnectionState()
    object Scanning : ConnectionState()
    data class DevicesFound(val devices: List<HrDevice>) : ConnectionState()
    data class Connecting(val deviceName: String) : ConnectionState()
    data class Connected(val deviceName: String) : ConnectionState()
    data class Error(val message: String) : ConnectionState()
}

@SuppressLint("MissingPermission")
class HrBleManager(private val context: Context) {

    companion object {
        private const val TAG = "HrBleManager"
        val HR_SERVICE_UUID: UUID = UUID.fromString("0000180d-0000-1000-8000-00805f9b34fb")
        val HR_MEASUREMENT_UUID: UUID = UUID.fromString("00002a37-0000-1000-8000-00805f9b34fb")
        val CLIENT_CHARACTERISTIC_CONFIG_UUID: UUID = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")
    }

    private val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
    private val bluetoothAdapter: BluetoothAdapter? = bluetoothManager.adapter
    private var bluetoothLeScanner: BluetoothLeScanner? = null
    private var bluetoothGatt: BluetoothGatt? = null

    private val _connectionState = MutableStateFlow<ConnectionState>(ConnectionState.Disconnected)
    val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

    private val _heartRateData = MutableStateFlow<HrData?>(null)
    val heartRateData: StateFlow<HrData?> = _heartRateData.asStateFlow()

    private val discoveredDevices = mutableMapOf<String, HrDevice>()

    private var shouldReconnect = false
    private var lastConnectedDevice: BluetoothDevice? = null

    private val scanCallback = object : ScanCallback() {
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            val device = result.device
            val name = device.name ?: return

            if (!discoveredDevices.containsKey(device.address)) {
                Log.d(TAG, "Found HR device: $name (${device.address})")
                discoveredDevices[device.address] = HrDevice(name, device.address, device)
                _connectionState.value = ConnectionState.DevicesFound(discoveredDevices.values.toList())
            }
        }

        override fun onScanFailed(errorCode: Int) {
            Log.e(TAG, "Scan failed with error code: $errorCode")
            _connectionState.value = ConnectionState.Error("Scan failed: $errorCode")
        }
    }

    private val gattCallback = object : BluetoothGattCallback() {
        override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
            when (newState) {
                BluetoothProfile.STATE_CONNECTED -> {
                    Log.d(TAG, "Connected to GATT server")
                    val deviceName = gatt.device.name ?: "Unknown"
                    _connectionState.value = ConnectionState.Connected(deviceName)
                    lastConnectedDevice = gatt.device
                    gatt.discoverServices()
                }
                BluetoothProfile.STATE_DISCONNECTED -> {
                    Log.d(TAG, "Disconnected from GATT server")
                    _heartRateData.value = null

                    if (shouldReconnect && lastConnectedDevice != null) {
                        Log.d(TAG, "Attempting to reconnect...")
                        _connectionState.value = ConnectionState.Connecting(lastConnectedDevice?.name ?: "Unknown")

                        // Close the stale connection and create a new one
                        gatt.close()
                        bluetoothGatt = lastConnectedDevice?.connectGatt(
                            context,
                            false,
                            gattCallback,
                            BluetoothDevice.TRANSPORT_LE
                        )
                    } else {
                        _connectionState.value = ConnectionState.Disconnected
                        bluetoothGatt?.close()
                        bluetoothGatt = null
                    }
                }
            }
        }

        override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
            if (status == BluetoothGatt.GATT_SUCCESS) {
                Log.d(TAG, "Services discovered")
                enableHrNotifications(gatt)
            } else {
                Log.e(TAG, "Service discovery failed: $status")
            }
        }

        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            value: ByteArray
        ) {
            if (characteristic.uuid == HR_MEASUREMENT_UUID) {
                parseHeartRateData(value)
            }
        }

        @Deprecated("Deprecated in API 33")
        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic
        ) {
            if (characteristic.uuid == HR_MEASUREMENT_UUID) {
                characteristic.value?.let { parseHeartRateData(it) }
            }
        }
    }

    private fun enableHrNotifications(gatt: BluetoothGatt) {
        val hrService = gatt.getService(HR_SERVICE_UUID)
        if (hrService == null) {
            Log.e(TAG, "HR service not found")
            return
        }

        val hrCharacteristic = hrService.getCharacteristic(HR_MEASUREMENT_UUID)
        if (hrCharacteristic == null) {
            Log.e(TAG, "HR characteristic not found")
            return
        }

        gatt.setCharacteristicNotification(hrCharacteristic, true)

        val descriptor = hrCharacteristic.getDescriptor(CLIENT_CHARACTERISTIC_CONFIG_UUID)
        if (descriptor != null) {
            gatt.writeDescriptor(descriptor, BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE)
            Log.d(TAG, "Enabled HR notifications")
        }
    }

    private fun parseHeartRateData(value: ByteArray) {
        if (value.isEmpty()) return

        val flags = value[0].toInt()
        val isHeartRate16Bit = (flags and 0x01) != 0
        val hasRrIntervals = (flags and 0x10) != 0

        var offset = 1
        val heartRate = if (isHeartRate16Bit) {
            val hr = ((value[offset + 1].toInt() and 0xFF) shl 8) or (value[offset].toInt() and 0xFF)
            offset += 2
            hr
        } else {
            val hr = value[offset].toInt() and 0xFF
            offset += 1
            hr
        }

        val rrIntervals = mutableListOf<Int>()
        if (hasRrIntervals) {
            while (offset + 1 < value.size) {
                val rr = ((value[offset + 1].toInt() and 0xFF) shl 8) or (value[offset].toInt() and 0xFF)
                rrIntervals.add(rr)
                offset += 2
                Log.d(TAG, "RR interval: $rr ms")
            }
        }

        Log.d(TAG, "Heart rate: $heartRate bpm")
        _heartRateData.value = HrData(heartRate, rrIntervals)
    }

    fun startScan() {
        if (bluetoothAdapter == null || !bluetoothAdapter.isEnabled) {
            _connectionState.value = ConnectionState.Error("Bluetooth is not enabled")
            return
        }

        discoveredDevices.clear()
        _connectionState.value = ConnectionState.Scanning

        bluetoothLeScanner = bluetoothAdapter.bluetoothLeScanner

        val scanFilter = ScanFilter.Builder()
            .setServiceUuid(ParcelUuid(HR_SERVICE_UUID))
            .build()

        val scanSettings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
            .build()

        bluetoothLeScanner?.startScan(listOf(scanFilter), scanSettings, scanCallback)
        Log.d(TAG, "Started BLE scan for HR devices")
    }

    fun stopScan() {
        bluetoothLeScanner?.stopScan(scanCallback)
        Log.d(TAG, "Stopped BLE scan")
    }

    fun connect(device: HrDevice) {
        stopScan()
        _connectionState.value = ConnectionState.Connecting(device.name)
        shouldReconnect = true

        bluetoothGatt = device.device.connectGatt(
            context,
            false,
            gattCallback,
            BluetoothDevice.TRANSPORT_LE
        )
    }

    fun disconnect() {
        shouldReconnect = false
        lastConnectedDevice = null
        bluetoothGatt?.disconnect()
    }

    fun setAutoReconnect(enabled: Boolean) {
        shouldReconnect = enabled
    }

    fun cleanup() {
        shouldReconnect = false
        stopScan()
        bluetoothGatt?.disconnect()
        bluetoothGatt?.close()
        bluetoothGatt = null
        _connectionState.value = ConnectionState.Disconnected
        _heartRateData.value = null
    }
}
