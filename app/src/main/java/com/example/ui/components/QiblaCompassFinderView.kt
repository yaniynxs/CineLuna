package com.example.ui.components

import android.content.Context
import android.hardware.SensorManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.utils.QiblaSensorEngine
import java.util.Locale
import kotlin.math.*

enum class QiblaDialTheme(val displayName: String) {
    ASTROLABE_GOLD("Islamic Astrolabe"),
    CYBER_EMERALD("Cyber Emerald"),
    MINIMAL_NAVY("Minimalist Navy")
}

@Composable
fun QiblaCompassFinderCard(
    sensorEngine: QiblaSensorEngine,
    userLatitude: Double,
    userLongitude: Double,
    onOpenFullCompass: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by sensorEngine.compassState.collectAsState()

    DisposableEffect(userLatitude, userLongitude) {
        sensorEngine.setLocation(userLatitude, userLongitude)
        sensorEngine.startListening()
        onDispose {
            sensorEngine.stopListening()
        }
    }

    val isAligned = state.isAligned
    val alignmentColor by animateColorAsState(
        targetValue = if (isAligned) Color(0xFF10B981) else MaterialTheme.colorScheme.primary,
        animationSpec = tween(400),
        label = "qibla_alignment_color"
    )

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("qibla_sensor_card"),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isAligned) {
                Color(0xFF064E3B).copy(alpha = 0.25f)
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
            }
        ),
        border = BorderStroke(
            width = if (isAligned) 2.dp else 1.dp,
            color = alignmentColor.copy(alpha = if (isAligned) 0.8f else 0.4f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(text = "🕋", fontSize = 16.sp)
                        Text(
                            text = "LIVE QIBLA DIRECTION FINDER",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = alignmentColor,
                            letterSpacing = 1.sp
                        )
                    }
                    Text(
                        text = "Real-Time Sensor Compass",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isAligned) Color(0xFF10B981) else MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = if (isAligned) "ALIGNED 🕋" else "${state.cardinalDirection} (${String.format(Locale.US, "%.1f°", state.qiblaBearing)})",
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isAligned) Color.White else MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            // Visual Dial + Live Telemetry
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Interactive Mini Compass Rose
                Box(
                    modifier = Modifier
                        .size(105.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface)
                        .border(
                            width = 2.dp,
                            color = alignmentColor.copy(alpha = 0.6f),
                            shape = CircleShape
                        )
                        .clickable { onOpenFullCompass() },
                    contentAlignment = Alignment.Center
                ) {
                    // Compass dial rotates with inverse device heading
                    MiniCompassCanvas(
                        deviceHeading = state.deviceHeading,
                        qiblaBearing = state.qiblaBearing,
                        isAligned = isAligned,
                        alignmentColor = alignmentColor
                    )
                }

                // Telemetry & Guidance details
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Heading vs Qibla
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Current Heading:", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = String.format(Locale.US, "%.1f°", state.deviceHeading),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Kaaba Bearing:", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = String.format(Locale.US, "%.1f°", state.qiblaBearing),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Distance:", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = String.format(Locale.US, "%,.0f km", state.distanceKm),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    // Turn offset indicator
                    val rawOffset = (state.qiblaBearing - state.deviceHeading + 360f) % 360f
                    val turnOffset = if (rawOffset > 180f) rawOffset - 360f else rawOffset
                    val turnText = when {
                        isAligned -> "✨ Facing Kaaba directly!"
                        turnOffset > 0 -> "Turn right ${turnOffset.toInt()}° ➔"
                        else -> "⬅ Turn left ${abs(turnOffset).toInt()}°"
                    }

                    Text(
                        text = turnText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isAligned) Color(0xFF10B981) else MaterialTheme.colorScheme.tertiary
                    )
                }
            }

            // Launch Full Screen Finder Button
            Button(
                onClick = onOpenFullCompass,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("btn_open_full_qibla_compass"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isAligned) Color(0xFF10B981) else MaterialTheme.colorScheme.primary
                )
            ) {
                Icon(
                    imageVector = Icons.Default.Explore,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Launch Full Qibla Compass Finder",
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun MiniCompassCanvas(
    deviceHeading: Float,
    qiblaBearing: Float,
    isAligned: Boolean,
    alignmentColor: Color
) {
    Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = size.minDimension / 2f

        // Draw outer ring
        drawCircle(
            color = alignmentColor.copy(alpha = 0.3f),
            radius = radius,
            center = center,
            style = Stroke(width = 2.dp.toPx())
        )

        // Rotate entire dial with device heading (counter-clockwise)
        rotate(-deviceHeading, pivot = center) {
            // Draw North marker
            val northPos = Offset(center.x, center.y - radius + 4.dp.toPx())
            drawCircle(
                color = Color.Red,
                radius = 3.dp.toPx(),
                center = northPos
            )

            // Draw Kaaba indicator point at exact Qibla bearing
            val qiblaRad = Math.toRadians((qiblaBearing - 90.0)).toFloat()
            val kaabaX = center.x + (radius - 8.dp.toPx()) * cos(qiblaRad)
            val kaabaY = center.y + (radius - 8.dp.toPx()) * sin(qiblaRad)

            drawCircle(
                color = Color(0xFFF59E0B),
                radius = if (isAligned) 6.dp.toPx() else 4.5.dp.toPx(),
                center = Offset(kaabaX, kaabaY)
            )

            // Line from center to Kaaba point
            drawLine(
                color = if (isAligned) Color(0xFF10B981) else Color(0xFFF59E0B).copy(alpha = 0.7f),
                start = center,
                end = Offset(kaabaX, kaabaY),
                strokeWidth = if (isAligned) 3.dp.toPx() else 2.dp.toPx()
            )
        }

        // Center needle pointing top (straight ahead)
        val topNeedle = Offset(center.x, center.y - (radius * 0.7f))
        drawLine(
            color = if (isAligned) Color(0xFF10B981) else Color.White,
            start = center,
            end = topNeedle,
            strokeWidth = 3.5.dp.toPx(),
            cap = StrokeCap.Round
        )

        // Center hub
        drawCircle(
            color = if (isAligned) Color(0xFF10B981) else Color.White,
            radius = 4.dp.toPx(),
            center = center
        )
    }
}

/**
 * Full interactive Qibla Compass Finder dialog with rich 360-degree dial,
 * spirit level bubble, calibration status, and Kaaba telemetry.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QiblaFinderDialog(
    sensorEngine: QiblaSensorEngine,
    userLatitude: Double,
    userLongitude: Double,
    locationName: String,
    onDismissRequest: () -> Unit
) {
    val state by sensorEngine.compassState.collectAsState()
    var selectedTheme by remember { mutableStateOf(QiblaDialTheme.ASTROLABE_GOLD) }
    var showCalibrationHelp by remember { mutableStateOf(false) }

    DisposableEffect(userLatitude, userLongitude) {
        sensorEngine.setLocation(userLatitude, userLongitude)
        sensorEngine.startListening()
        onDispose {
            sensorEngine.stopListening()
        }
    }

    val isAligned = state.isAligned
    val rawOffset = (state.qiblaBearing - state.deviceHeading + 360f) % 360f
    val turnOffset = if (rawOffset > 180f) rawOffset - 360f else rawOffset

    val infiniteTransition = rememberInfiniteTransition(label = "pulse_qibla")
    val pulseGlow by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .testTag("dialog_qibla_finder_full"),
            color = Color(0xFF0F172A) // Deep celestial dark canvas
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .systemBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Top App Bar Controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onDismissRequest,
                        modifier = Modifier.testTag("btn_close_qibla_dialog")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = Color.White
                        )
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "QIBLA COMPASS",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFFFBBF24),
                            letterSpacing = 2.sp,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = "Direction to Kaaba, Makkah",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.7f),
                            fontSize = 11.sp
                        )
                    }

                    IconButton(
                        onClick = { showCalibrationHelp = !showCalibrationHelp },
                        modifier = Modifier.testTag("btn_qibla_calibration_info")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = "Calibration Info",
                            tint = Color(0xFFFBBF24)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Alignment Status Banner
                AnimatedVisibility(
                    visible = true,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp),
                        shape = RoundedCornerShape(16.dp),
                        color = if (isAligned) {
                            Color(0xFF10B981).copy(alpha = 0.25f)
                        } else {
                            Color(0xFF1E293B)
                        },
                        border = BorderStroke(
                            1.5.dp,
                            if (isAligned) Color(0xFF10B981) else Color(0xFF334155)
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp, horizontal = 16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = if (isAligned) "🕋" else "🧭",
                                    fontSize = 22.sp
                                )
                                Column {
                                    Text(
                                        text = if (isAligned) "ALIGNED WITH KAABA!" else "ROTATE DEVICE",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (isAligned) Color(0xFF10B981) else Color(0xFFFBBF24),
                                        letterSpacing = 1.sp
                                    )
                                    Text(
                                        text = when {
                                            isAligned -> "You are facing the Holy Kaaba in Makkah"
                                            turnOffset > 0 -> "Turn right by ${turnOffset.roundToInt()}°"
                                            else -> "Turn left by ${abs(turnOffset).roundToInt()}°"
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }

                            // Turn visual arrow
                            if (!isAligned) {
                                Surface(
                                    shape = CircleShape,
                                    color = Color(0xFF334155)
                                ) {
                                    Icon(
                                        imageVector = if (turnOffset > 0) Icons.AutoMirrored.Filled.ArrowForward else Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = null,
                                        tint = Color(0xFFFBBF24),
                                        modifier = Modifier
                                            .padding(8.dp)
                                            .size(20.dp)
                                    )
                                }
                            } else {
                                Surface(
                                    shape = CircleShape,
                                    color = Color(0xFF10B981)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier
                                            .padding(8.dp)
                                            .size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Calibration Help Popup Banner
                if (showCalibrationHelp) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 10.dp),
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFF312E81).copy(alpha = 0.9f),
                        border = BorderStroke(1.dp, Color(0xFF818CF8))
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "📱 Compass Sensor Calibration",
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    fontSize = 14.sp
                                )
                                Text(
                                    text = when (state.accuracy) {
                                        SensorManager.SENSOR_STATUS_ACCURACY_HIGH -> "Accuracy: High 🟢"
                                        SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM -> "Accuracy: Medium 🟡"
                                        SensorManager.SENSOR_STATUS_ACCURACY_LOW -> "Accuracy: Low 🔴"
                                        else -> "Accuracy: Calibrating ⚪"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFFDE68A)
                                )
                            }
                            Text(
                                text = "1. Hold your phone flat horizontally away from metal, laptops, or magnetic covers.\n2. Wave the device in a figure-8 (♾️) motion 3 times in the air to calibrate magnetic sensors.\n3. The center bubble spirit level turns green when the phone is perfectly level.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.9f),
                                fontSize = 12.sp,
                                lineHeight = 16.sp
                            )
                        }
                    }
                }

                // Scrollable Central Area with Big Compass & Details
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item {
                        // Main Interactive Compass Dial
                        Box(
                            modifier = Modifier
                                .size(280.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        colors = listOf(
                                            if (isAligned) Color(0xFF065F46) else Color(0xFF1E293B),
                                            Color(0xFF0F172A)
                                        )
                                    )
                                )
                                .border(
                                    width = if (isAligned) 4.dp else 2.dp,
                                    color = if (isAligned) Color(0xFF10B981).copy(alpha = pulseGlow) else Color(0xFF475569),
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            // Dial Canvas with full 360 ticks, cardinals, and rotating ring
                            FullQiblaCompassCanvas(
                                state = state,
                                isAligned = isAligned,
                                theme = selectedTheme,
                                pulseGlow = pulseGlow
                            )

                            // Integrated Spirit Level Bubble
                            SpiritLevelBubble(
                                pitch = state.pitch,
                                roll = state.roll,
                                isFlat = state.isDeviceFlat
                            )
                        }
                    }

                    // Live Heading & Bearing Telemetry Strip
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Device Heading Card
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(16.dp),
                                color = Color(0xFF1E293B),
                                border = BorderStroke(1.dp, Color(0xFF334155))
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "HEADING",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.6f),
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = String.format(Locale.US, "%.1f°", state.deviceHeading),
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFamily = FontFamily.Monospace,
                                        color = Color.White
                                    )
                                    Text(
                                        text = QiblaSensorEngine.getCardinalName(state.deviceHeading.toDouble()),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color(0xFFFBBF24),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            // Kaaba Qibla Bearing Card
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(16.dp),
                                color = if (isAligned) Color(0xFF065F46).copy(alpha = 0.7f) else Color(0xFF1E293B),
                                border = BorderStroke(1.dp, if (isAligned) Color(0xFF10B981) else Color(0xFF334155))
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "QIBLA BEARING",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isAligned) Color(0xFFA7F3D0) else Color.White.copy(alpha = 0.6f),
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = String.format(Locale.US, "%.1f°", state.qiblaBearing),
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFamily = FontFamily.Monospace,
                                        color = if (isAligned) Color(0xFF34D399) else Color(0xFFFBBF24)
                                    )
                                    Text(
                                        text = "${state.cardinalDirection} (Kaaba)",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (isAligned) Color.White else Color(0xFF38BDF8),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            // Kaaba Distance Card
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(16.dp),
                                color = Color(0xFF1E293B),
                                border = BorderStroke(1.dp, Color(0xFF334155))
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "DISTANCE",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.6f),
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = String.format(Locale.US, "%,.0f", state.distanceKm),
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFamily = FontFamily.Monospace,
                                        color = Color.White
                                    )
                                    Text(
                                        text = "km (${String.format(Locale.US, "%,.0f mi", state.distanceMiles)})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.6f),
                                        fontSize = 10.sp
                                    )
                                }
                            }
                        }
                    }

                    // Geographic Coordinate & Kaaba Details Card
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            color = Color(0xFF1E293B).copy(alpha = 0.85f),
                            border = BorderStroke(1.dp, Color(0xFF334155))
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "📍 LOCATION & GEODESIC METRICS",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFFFBBF24),
                                        letterSpacing = 1.sp
                                    )
                                    Text(
                                        text = if (state.isDeviceFlat) "Level: Optimal 🟢" else "Hold Flat ⚠️",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (state.isDeviceFlat) Color(0xFF34D399) else Color(0xFFF59E0B)
                                    )
                                }

                                HorizontalDivider(color = Color(0xFF334155))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Your Coordinates:", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.7f))
                                    Text(
                                        text = String.format(Locale.US, "%.4f°%s, %.4f°%s",
                                            abs(userLatitude), if (userLatitude >= 0) "N" else "S",
                                            abs(userLongitude), if (userLongitude >= 0) "E" else "W"
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace,
                                        color = Color.White
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Kaaba Coordinates:", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.7f))
                                    Text(
                                        text = "21.4225°N, 39.8262°E (Makkah)",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace,
                                        color = Color(0xFFFBBF24)
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("True North Declination:", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.7f))
                                    Text(
                                        text = String.format(Locale.US, "%+.1f° (Geomagnetic)", state.trueNorthOffset),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }

                    // Solar Qibla (Rasd al-Qibla) Astronomical Tip Card
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            color = Color(0xFF1E293B).copy(alpha = 0.6f),
                            border = BorderStroke(1.dp, Color(0xFF334155).copy(alpha = 0.6f))
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(text = "☀️", fontSize = 14.sp)
                                    Text(
                                        text = "ASTRONOMICAL SOLAR ALIGNMENT (RASD AL-QIBLA)",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFFDE68A)
                                    )
                                }
                                Text(
                                    text = "On May 27/28 (12:18 Makkah Time) and July 15/16 (12:27 Makkah Time), the Sun reaches the exact zenith directly above the Kaaba. The shadow of any upright vertical rod in the sunlight points directly opposite the Qibla anywhere on Earth experiencing daylight.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.8f),
                                    fontSize = 11.sp,
                                    lineHeight = 15.sp
                                )
                            }
                        }
                    }

                    item {
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }

                // Done Button
                Button(
                    onClick = onDismissRequest,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                        .testTag("btn_done_qibla_dialog"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isAligned) Color(0xFF10B981) else Color(0xFF3B82F6)
                    )
                ) {
                    Text(
                        text = if (isAligned) "Aligned 🕋 — Close Finder" else "Close Qibla Finder",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun FullQiblaCompassCanvas(
    state: QiblaSensorEngine.QiblaCompassState,
    isAligned: Boolean,
    theme: QiblaDialTheme,
    pulseGlow: Float
) {
    Canvas(modifier = Modifier.fillMaxSize().padding(14.dp)) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = size.minDimension / 2f

        // 1. Draw outer glowing ring when aligned
        if (isAligned) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF10B981).copy(alpha = 0.4f * pulseGlow),
                        Color.Transparent
                    ),
                    center = center,
                    radius = radius + 15.dp.toPx()
                ),
                radius = radius + 10.dp.toPx(),
                center = center
            )
        }

        // 2. Rotating Compass Rose (turns with -deviceHeading so True North rotates realistically)
        rotate(-state.deviceHeading, pivot = center) {
            // Draw 360 degree tick marks
            for (angle in 0 until 360 step 5) {
                val angleRad = Math.toRadians((angle - 90.0)).toFloat()
                val isMajor = angle % 30 == 0
                val isMedium = angle % 15 == 0

                val tickLength = when {
                    isMajor -> 14.dp.toPx()
                    isMedium -> 9.dp.toPx()
                    else -> 5.dp.toPx()
                }

                val startX = center.x + (radius - tickLength) * cos(angleRad)
                val startY = center.y + (radius - tickLength) * sin(angleRad)
                val endX = center.x + radius * cos(angleRad)
                val endY = center.y + radius * sin(angleRad)

                val tickColor = when {
                    angle == 0 -> Color(0xFFEF4444) // North
                    isMajor -> Color(0xFFFBBF24)
                    else -> Color(0xFF64748B)
                }

                drawLine(
                    color = tickColor,
                    start = Offset(startX, startY),
                    end = Offset(endX, endY),
                    strokeWidth = if (isMajor) 2.5.dp.toPx() else 1.2.dp.toPx()
                )
            }

            // Draw North Cardinal Marker
            val northRad = Math.toRadians(-90.0).toFloat()
            val northPos = Offset(
                center.x + (radius - 22.dp.toPx()) * cos(northRad),
                center.y + (radius - 22.dp.toPx()) * sin(northRad)
            )
            drawCircle(
                color = Color(0xFFEF4444),
                radius = 5.dp.toPx(),
                center = northPos
            )

            // Draw Qibla Target Point on the rotating ring
            val qiblaRad = Math.toRadians((state.qiblaBearing - 90.0)).toFloat()
            val kaabaRingPos = Offset(
                center.x + (radius - 12.dp.toPx()) * cos(qiblaRad),
                center.y + (radius - 12.dp.toPx()) * sin(qiblaRad)
            )

            // Kaaba Golden Ray beam to center
            drawLine(
                brush = Brush.linearGradient(
                    colors = listOf(
                        if (isAligned) Color(0xFF10B981) else Color(0xFFF59E0B),
                        Color.Transparent
                    ),
                    start = kaabaRingPos,
                    end = center
                ),
                start = kaabaRingPos,
                end = center,
                strokeWidth = if (isAligned) 4.dp.toPx() else 2.5.dp.toPx()
            )

            // Kaaba Golden Beacon
            drawCircle(
                color = if (isAligned) Color(0xFF10B981) else Color(0xFFFBBF24),
                radius = if (isAligned) 9.dp.toPx() else 7.dp.toPx(),
                center = kaabaRingPos
            )
            drawCircle(
                color = Color.White,
                radius = if (isAligned) 4.dp.toPx() else 3.dp.toPx(),
                center = kaabaRingPos
            )
        }

        // 3. Forward Aim Needle (Fixed pointing straight forward to top of phone)
        val forwardTarget = Offset(center.x, center.y - (radius * 0.75f))
        drawLine(
            brush = Brush.verticalGradient(
                colors = listOf(
                    if (isAligned) Color(0xFF10B981) else Color(0xFF38BDF8),
                    if (isAligned) Color(0xFF059669) else Color(0xFF1E3A8A)
                ),
                startY = forwardTarget.y,
                endY = center.y
            ),
            start = center,
            end = forwardTarget,
            strokeWidth = 4.5.dp.toPx(),
            cap = StrokeCap.Round
        )

        // Arrow head on forward needle
        val arrowP1 = Offset(forwardTarget.x - 8.dp.toPx(), forwardTarget.y + 12.dp.toPx())
        val arrowP2 = Offset(forwardTarget.x + 8.dp.toPx(), forwardTarget.y + 12.dp.toPx())
        val arrowPath = Path().apply {
            moveTo(forwardTarget.x, forwardTarget.y - 4.dp.toPx())
            lineTo(arrowP1.x, arrowP1.y)
            lineTo(arrowP2.x, arrowP2.y)
            close()
        }
        drawPath(
            path = arrowPath,
            color = if (isAligned) Color(0xFF10B981) else Color(0xFF38BDF8)
        )
    }
}

/**
 * Integrated Spirit Level Bubble indicator showing device tilt.
 */
@Composable
private fun SpiritLevelBubble(
    pitch: Float,
    roll: Float,
    isFlat: Boolean
) {
    val maxTilt = 30f
    val clampedPitch = pitch.coerceIn(-maxTilt, maxTilt)
    val clampedRoll = roll.coerceIn(-maxTilt, maxTilt)

    val maxOffsetPx = 28.dp

    Box(
        modifier = Modifier
            .size(54.dp)
            .clip(CircleShape)
            .background(Color(0xFF0F172A).copy(alpha = 0.85f))
            .border(
                width = 1.5.dp,
                color = if (isFlat) Color(0xFF10B981) else Color(0xFF64748B),
                shape = CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)

            // Crosshairs
            drawLine(
                color = Color(0xFF334155),
                start = Offset(center.x, 4.dp.toPx()),
                end = Offset(center.x, size.height - 4.dp.toPx()),
                strokeWidth = 1.dp.toPx()
            )
            drawLine(
                color = Color(0xFF334155),
                start = Offset(4.dp.toPx(), center.y),
                end = Offset(size.width - 4.dp.toPx(), center.y),
                strokeWidth = 1.dp.toPx()
            )

            // Inner safe target circle
            drawCircle(
                color = if (isFlat) Color(0xFF10B981).copy(alpha = 0.5f) else Color(0xFF475569),
                radius = 8.dp.toPx(),
                center = center,
                style = Stroke(width = 1.2.dp.toPx())
            )

            // Moving Bubble
            val bubbleX = center.x + (clampedRoll / maxTilt) * (size.width / 2f - 6.dp.toPx())
            val bubbleY = center.y + (clampedPitch / maxTilt) * (size.height / 2f - 6.dp.toPx())

            drawCircle(
                color = if (isFlat) Color(0xFF10B981) else Color(0xFFFBBF24),
                radius = 4.5.dp.toPx(),
                center = Offset(bubbleX, bubbleY)
            )
        }
    }
}
