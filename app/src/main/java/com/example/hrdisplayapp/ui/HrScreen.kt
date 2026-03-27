package com.example.hrdisplayapp.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.hrdisplayapp.ble.ConnectionState
import com.example.hrdisplayapp.ble.HrDevice
import com.example.hrdisplayapp.viewmodel.HrViewModel

private val DarkBackground = Color(0xFF121212)
private val SurfaceColor = Color(0xFF1E1E1E)
private val TextPrimary = Color.White
private val TextSecondary = Color(0xFFB0B0B0)

private val Zone1Color = Color(0xFF4CAF50)  // Green - <130
private val Zone2Color = Color(0xFFFFEB3B)  // Yellow - 130-155
private val Zone3Color = Color(0xFFFF9800)  // Orange - 155-170
private val Zone4Color = Color(0xFFF44336)  // Red - >170

@Composable
fun HrScreen(viewModel: HrViewModel) {
    val connectionState by viewModel.connectionState.collectAsState()
    val heartRateData by viewModel.heartRateData.collectAsState()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground)
            .padding(16.dp)
    ) {
        when (val state = connectionState) {
            is ConnectionState.Disconnected -> {
                DisconnectedView(onConnect = { viewModel.startScan() })
            }
            is ConnectionState.Scanning -> {
                ScanningView(onCancel = { viewModel.stopScan() })
            }
            is ConnectionState.DevicesFound -> {
                DeviceListView(
                    devices = state.devices,
                    onDeviceSelected = { viewModel.connect(it) },
                    onCancel = { viewModel.stopScan() }
                )
            }
            is ConnectionState.Connecting -> {
                ConnectingView(deviceName = state.deviceName)
            }
            is ConnectionState.Connected -> {
                ConnectedView(heartRate = heartRateData?.heartRate)
            }
            is ConnectionState.Error -> {
                ErrorView(
                    message = state.message,
                    onRetry = { viewModel.startScan() }
                )
            }
        }
    }
}

@Composable
private fun DisconnectedView(onConnect: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Heart Rate Monitor",
            color = TextPrimary,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(32.dp))
        Button(
            onClick = onConnect,
            colors = ButtonDefaults.buttonColors(containerColor = Zone1Color),
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = "Connect",
                fontSize = 18.sp,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
            )
        }
    }
}

@Composable
private fun ScanningView(onCancel: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        CircularProgressIndicator(color = Zone1Color)
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Scanning for HR devices...",
            color = TextSecondary,
            fontSize = 16.sp
        )
        Spacer(modifier = Modifier.height(24.dp))
        TextButton(onClick = onCancel) {
            Text("Cancel", color = TextSecondary)
        }
    }
}

@Composable
private fun DeviceListView(
    devices: List<HrDevice>,
    onDeviceSelected: (HrDevice) -> Unit,
    onCancel: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            text = "Select Device",
            color = TextPrimary,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(devices) { device ->
                DeviceItem(device = device, onClick = { onDeviceSelected(device) })
            }
        }

        TextButton(
            onClick = onCancel,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        ) {
            Text("Cancel", color = TextSecondary)
        }
    }
}

@Composable
private fun DeviceItem(device: HrDevice, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = SurfaceColor),
        shape = RoundedCornerShape(8.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = device.name,
                color = TextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = device.address,
                color = TextSecondary,
                fontSize = 12.sp
            )
        }
    }
}

@Composable
private fun ConnectingView(deviceName: String) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        CircularProgressIndicator(color = Zone2Color)
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Connecting to",
            color = TextSecondary,
            fontSize = 16.sp
        )
        Text(
            text = deviceName,
            color = TextPrimary,
            fontSize = 18.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun ConnectedView(heartRate: Int?) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            val hrColor = getHrColor(heartRate)
            Text(
                text = heartRate?.toString() ?: "--",
                color = hrColor,
                fontSize = 120.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "bpm",
                color = TextSecondary,
                fontSize = 24.sp
            )
        }
    }
}

@Composable
private fun ErrorView(message: String, onRetry: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Error",
            color = Zone4Color,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = message,
            color = TextSecondary,
            fontSize = 14.sp
        )
        Spacer(modifier = Modifier.height(24.dp))
        Button(
            onClick = onRetry,
            colors = ButtonDefaults.buttonColors(containerColor = Zone1Color)
        ) {
            Text("Retry")
        }
    }
}

private fun getHrColor(heartRate: Int?): Color {
    return when {
        heartRate == null -> Color.White
        heartRate < 130 -> Zone1Color
        heartRate < 155 -> Zone2Color
        heartRate < 170 -> Zone3Color
        else -> Zone4Color
    }
}
