package com.example.hackerz24.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.content.ContextCompat

class MainActivity : ComponentActivity() {
    private val vm: HackerZ24ViewModel by viewModels()
    private val vpnConsent = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { vm.startVpn() }
    private val cameraConsent = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted -> vm.onCameraPermission(granted) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState); enableEdgeToEdge()
        val cameraGranted = ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        vm.onCameraPermission(cameraGranted); if (!cameraGranted) cameraConsent.launch(Manifest.permission.CAMERA)

        setContent { HackerZ24Root(vm, onRequestVpn = { intent: Intent? -> if (intent != null) vpnConsent.launch(intent) else vm.startVpn() }, onRequestCamera = { cameraConsent.launch(Manifest.permission.CAMERA) }) }
    }
}
