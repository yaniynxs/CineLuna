package com.example.ui.components

import android.Manifest
import android.app.Activity
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.utils.VoiceToTextManager

/**
 * Voice Recording button component that requests RECORD_AUDIO permission
 * and transcribes spoken speech into text for hands-free note-taking.
 */
@Composable
fun VoiceRecorderButton(
    onTextTranscribed: (String) -> Unit,
    modifier: Modifier = Modifier,
    buttonText: String? = null
) {
    val context = LocalContext.current
    var isListening by remember { mutableStateOf(false) }

    // Launcher for Speech Recognition Intent
    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        isListening = false
        if (result.resultCode == Activity.RESULT_OK) {
            val data = result.data
            val matches = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            if (!matches.isNullOrEmpty()) {
                val text = matches[0]
                onTextTranscribed(text)
                Toast.makeText(context, "Voice transcribed: $text", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // Permission launcher for RECORD_AUDIO
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            isListening = true
            try {
                speechLauncher.launch(VoiceToTextManager.createSpeechIntent("Speak clearly to dictate note..."))
            } catch (e: Exception) {
                isListening = false
                Toast.makeText(context, "Speech recognition error: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
            }
        } else {
            Toast.makeText(context, "Microphone permission is required for voice-to-text", Toast.LENGTH_LONG).show()
        }
    }

    // Animation scale effect when recording
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = if (isListening) 1.25f else 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    if (buttonText != null) {
        OutlinedButton(
            onClick = {
                permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            },
            modifier = modifier.testTag("voice_record_button"),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = if (isListening) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
            )
        ) {
            Icon(
                imageVector = if (isListening) Icons.Default.MicOff else Icons.Default.Mic,
                contentDescription = "Voice Record",
                tint = if (isListening) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .size(20.dp)
                    .scale(pulseScale)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(text = buttonText)
        }
    } else {
        IconButton(
            onClick = {
                permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            },
            modifier = modifier.testTag("voice_record_icon_button")
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .scale(pulseScale)
                    .background(
                        color = if (isListening) MaterialTheme.colorScheme.error.copy(alpha = 0.2f) else Color.Transparent,
                        shape = CircleShape
                    )
                    .padding(4.dp)
            ) {
                Icon(
                    imageVector = if (isListening) Icons.Default.MicOff else Icons.Default.Mic,
                    contentDescription = "Voice to Text",
                    tint = if (isListening) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}
