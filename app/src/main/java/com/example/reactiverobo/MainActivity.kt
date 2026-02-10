package com.example.reactiverobo

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val audioManager = AudioInputManager()
    private lateinit var cameraManager: CameraInputManager
    private val behaviorEngine = BehaviorEngine()
    
    private var hasPermissions by mutableStateOf(false)

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val audioGranted = permissions[Manifest.permission.RECORD_AUDIO] ?: false
        val cameraGranted = permissions[Manifest.permission.CAMERA] ?: false
        hasPermissions = audioGranted && cameraGranted
        
        if (hasPermissions) {
            startSystems()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        cameraManager = CameraInputManager(this)
        
        checkPermissions()

        setContent {
            MaterialTheme {
                val state by behaviorEngine.combinedMetrics.collectAsState()
                
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Color.Black
                ) {
                    if (hasPermissions) {
                        Box {
                            RoboFace(state)
                            DebugOverlay(state)
                        }
                    } else {
                        PermissionScreen {
                            requestPermissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.RECORD_AUDIO,
                                    Manifest.permission.CAMERA
                                )
                            )
                        }
                    }
                }
            }
        }

        // Sync inputs to behavior engine
        lifecycleScope.launch {
            audioManager.audioMetrics.collect { audio ->
                behaviorEngine.update(audio, cameraManager.isUserPresent.value)
            }
        }
        lifecycleScope.launch {
            cameraManager.isUserPresent.collect { isPresent ->
                behaviorEngine.update(audioManager.audioMetrics.value, isPresent)
            }
        }
    }

    private fun startSystems() {
        audioManager.startListening(lifecycleScope)
        cameraManager.startAnalysis(this)
    }

    private fun checkPermissions() {
        val audio = ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
        val camera = ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
        hasPermissions = audio == PackageManager.PERMISSION_GRANTED && camera == PackageManager.PERMISSION_GRANTED
    }

    override fun onResume() {
        super.onResume()
        if (hasPermissions) {
            startSystems()
        }
    }

    override fun onPause() {
        super.onPause()
        audioManager.stopListening()
    }
}

@Composable
fun PermissionScreen(onRequestPermission: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            "Microphone & Camera permission required for the robo to see and hear you.",
            color = Color.White,
            modifier = Modifier.padding(16.dp),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        Button(onClick = onRequestPermission) {
            Text("Grant Permissions")
        }
    }
}

@Composable
fun DebugOverlay(metrics: AudioMetrics) {
    Column(
        modifier = Modifier
            .padding(16.dp)
            .fillMaxWidth(),
        horizontalAlignment = Alignment.End
    ) {
        Text("Amp: ${"%.2f".format(metrics.amplitude)}", color = Color.Gray)
        Text("Type: ${metrics.soundType.name}", color = Color.Gray)
        Text("Emotion: ${metrics.emotion.name}", color = Color.Gray)
        Text("User: ${if (metrics.isUserPresent) "Present" else "Away"}", color = Color.Gray)
    }
}
