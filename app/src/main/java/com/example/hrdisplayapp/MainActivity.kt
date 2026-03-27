package com.example.hrdisplayapp

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.example.hrdisplayapp.ui.HrScreen
import com.example.hrdisplayapp.viewmodel.HrViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: HrViewModel by viewModels()

    private val requiredPermissions = arrayOf(
        Manifest.permission.BLUETOOTH_SCAN,
        Manifest.permission.BLUETOOTH_CONNECT
    )

    private var permissionsGranted by mutableStateOf(false)
    private var showRationale by mutableStateOf(false)

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        permissionsGranted = permissions.values.all { it }
        if (!permissionsGranted) {
            showRationale = requiredPermissions.any {
                shouldShowRequestPermissionRationale(it)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        checkPermissions()

        lifecycle.addObserver(LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> viewModel.onAppForeground()
                Lifecycle.Event.ON_PAUSE -> viewModel.onAppBackground()
                else -> {}
            }
        })

        setContent {
            if (permissionsGranted) {
                HrScreen(viewModel = viewModel)
            } else {
                PermissionScreen(
                    showRationale = showRationale,
                    onRequestPermissions = { requestPermissions() }
                )
            }
        }
    }

    private fun checkPermissions() {
        permissionsGranted = requiredPermissions.all {
            ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED
        }
        if (!permissionsGranted) {
            showRationale = requiredPermissions.any {
                shouldShowRequestPermissionRationale(it)
            }
        }
    }

    private fun requestPermissions() {
        permissionLauncher.launch(requiredPermissions)
    }
}

@Composable
private fun PermissionScreen(
    showRationale: Boolean,
    onRequestPermissions: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF121212))
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "Bluetooth Permission Required",
                color = Color.White,
                fontSize = 20.sp,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = if (showRationale) {
                    "This app needs Bluetooth permission to connect to your heart rate monitor. Please grant the permission to continue."
                } else {
                    "To scan and connect to your heart rate monitor, this app needs Bluetooth permissions."
                },
                color = Color(0xFFB0B0B0),
                fontSize = 14.sp,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(32.dp))
            Button(
                onClick = onRequestPermissions,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50))
            ) {
                Text(
                    text = "Grant Permission",
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }
        }
    }
}
