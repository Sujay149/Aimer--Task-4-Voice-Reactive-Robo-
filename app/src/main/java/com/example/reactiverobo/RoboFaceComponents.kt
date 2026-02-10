package com.example.reactiverobo

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

@Composable
fun RoboFace(metrics: AudioMetrics) {
    val infiniteTransition = rememberInfiniteTransition(label = "facePulse")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.7f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000),
            repeatMode = RepeatMode.Reverse
        ), label = "pulse"
    )

    val shakeOffset by animateFloatAsState(
        targetValue = if (metrics.emotion == RoboEmotion.SURPRISED) 8f else 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(50),
            repeatMode = RepeatMode.Reverse
        ), label = "shake"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A0A0A))
            .offset(y = shakeOffset.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Row(
                modifier = Modifier.padding(bottom = 80.dp),
                horizontalArrangement = Arrangement.spacedBy(60.dp)
            ) {
                RoboEye(metrics, pulse)
                RoboEye(metrics, pulse)
            }
            
            RoboMouth(metrics, pulse)
        }
    }
}

@Composable
fun RoboEye(metrics: AudioMetrics, pulse: Float) {
    val glowIntensity by animateFloatAsState(
        targetValue = when (metrics.emotion) {
            RoboEmotion.SURPRISED -> 1.0f
            RoboEmotion.LISTENING -> 0.8f * pulse
            RoboEmotion.SLEEP -> 0.1f
            RoboEmotion.SAD -> 0.4f
            else -> (0.3f + metrics.amplitude * 0.7f).coerceIn(0.3f, 1.0f)
        },
        animationSpec = tween(durationMillis = 300), label = "eyeGlow"
    )

    val eyeColor = when (metrics.emotion) {
        RoboEmotion.LISTENING -> Color(0xFF76FF03) // Green
        RoboEmotion.SURPRISED -> Color(0xFFFF3D00) // Red
        RoboEmotion.SLEEP -> Color(0xFF37474F) // Dim Gray
        RoboEmotion.SAD -> Color(0xFF5C6BC0) // Indigo
        else -> Color(0xFF00E5FF) // Cyan
    }

    Canvas(modifier = Modifier.size(100.dp)) {
        if (metrics.emotion == RoboEmotion.SLEEP) {
            // Draw closed eyes (horizontal line)
            drawLine(
                color = eyeColor.copy(alpha = 0.5f),
                start = Offset(size.width * 0.2f, size.height * 0.5f),
                end = Offset(size.width * 0.8f, size.height * 0.5f),
                strokeWidth = 4.dp.toPx()
            )
        } else {
            // Outer glow
            drawCircle(
                color = eyeColor.copy(alpha = 0.2f * glowIntensity),
                radius = size.minDimension / 1.5f
            )
            
            // Inner circle
            drawCircle(
                color = eyeColor,
                radius = size.minDimension / if (metrics.emotion == RoboEmotion.SAD) 5f else 4f,
                style = Stroke(width = 4.dp.toPx())
            )
            
            // Core glow
            drawCircle(
                color = eyeColor.copy(alpha = 0.8f * glowIntensity),
                radius = size.minDimension / 6f
            )
        }
    }
}

@Composable
fun RoboMouth(metrics: AudioMetrics, pulse: Float) {
    val barCount = 7
    val baseHeight = 10.dp
    val maxHeight = 100.dp
    
    val surprisedHeightRatio = if (metrics.emotion == RoboEmotion.SURPRISED) 1.5f else 1.0f
    val listeningWave = if (metrics.emotion == RoboEmotion.LISTENING) 0.1f * pulse else 0f

    Row(
        modifier = Modifier
            .width(200.dp)
            .height(maxHeight),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(barCount) { index ->
            // Add a slight phase offset for each bar
            val phaseOffset = index.toFloat() / barCount
            val barAmplitude = (metrics.amplitude + phaseOffset * 0.2f + listeningWave).coerceIn(0f, 1f)
            
            val targetHeight = (baseHeight + (maxHeight - baseHeight) * barAmplitude * surprisedHeightRatio).coerceIn(baseHeight, maxHeight)
            
            val animatedHeight by animateFloatAsState(
                targetValue = targetHeight.value,
                animationSpec = tween(durationMillis = 50), label = "barHeight"
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(animatedHeight.dp)
                    .background(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                when (metrics.emotion) {
                                    RoboEmotion.LISTENING -> Color(0xFF76FF03)
                                    RoboEmotion.SURPRISED -> Color(0xFFFF3D00)
                                    else -> Color(0xFF00E5FF)
                                },
                                when (metrics.emotion) {
                                    RoboEmotion.LISTENING -> Color(0xFF33691E)
                                    RoboEmotion.SURPRISED -> Color(0xFFBF360C)
                                    else -> Color(0xFF00B8D4)
                                }
                            )
                        ),
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(4.dp)
                    )
            )
        }
    }
}
