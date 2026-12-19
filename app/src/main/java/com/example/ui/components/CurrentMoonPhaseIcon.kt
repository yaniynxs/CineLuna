package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.LunarPhaseEventEntity
import com.example.ui.theme.AppColors
import com.example.ui.viewmodel.LunarCycleViewModel
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Custom Canvas composable displaying the current moon phase icon with exact orthographic
 * terminator geometry across all phases (0% New Moon, Crescents, Quarters, Gibbous, 100% Full Moon).
 */
@Composable
fun CurrentMoonPhaseIcon(
    illuminationPercent: Double,
    isWaxing: Boolean = true,
    phaseName: String = "",
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    showGlow: Boolean = true,
    showRim: Boolean = true
) {
    val clampedTarget = illuminationPercent.coerceIn(0.0, 100.0).toFloat()
    val animatedIllum by animateFloatAsState(
        targetValue = clampedTarget,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "current_moon_phase_illum"
    )

    val labelDesc = rememberAccessibilityLabel(phaseName, clampedTarget, isWaxing)

    Canvas(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = labelDesc }
            .testTag("current_moon_phase_icon")
    ) {
        val radius = (this.size.minDimension / 2f) * if (showGlow) 0.84f else 0.94f
        if (radius <= 0f) return@Canvas
        val center = Offset(this.size.width / 2f, this.size.height / 2f)
        val fraction = (animatedIllum / 100f).coerceIn(0f, 1f)

        // 1. Subtle celestial outer aura proportional to illumination
        if (showGlow) {
            val auraAlpha = (0.08f + fraction * 0.24f).coerceIn(0.06f, 0.34f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        AppColors.GlowMoonGold.copy(alpha = auraAlpha),
                        AppColors.GlowPeriwinkle.copy(alpha = auraAlpha * 0.45f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = radius * 1.32f
                ),
                radius = radius * 1.32f,
                center = center
            )
        }

        // 2. Shadowed lunar sphere (earthshine side)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFF232B45),
                    Color(0xFF141A2E),
                    Color(0xFF0A0D18)
                ),
                center = Offset(center.x - radius * 0.25f, center.y - radius * 0.25f),
                radius = radius * 1.2f
            ),
            radius = radius,
            center = center
        )

        // 3. Subtle lunar maria texture on dark sphere
        drawCircle(
            color = Color(0xFF070A12).copy(alpha = 0.42f),
            radius = radius * 0.21f,
            center = Offset(center.x - radius * 0.28f, center.y - radius * 0.24f)
        )
        drawCircle(
            color = Color(0xFF070A12).copy(alpha = 0.35f),
            radius = radius * 0.16f,
            center = Offset(center.x + radius * 0.25f, center.y + radius * 0.22f)
        )
        drawCircle(
            color = Color(0xFF070A12).copy(alpha = 0.30f),
            radius = radius * 0.13f,
            center = Offset(center.x - radius * 0.12f, center.y + radius * 0.30f)
        )

        // 4. Illuminated sunlit region via exact parametric limb + terminator curve
        if (fraction > 0.008f) {
            if (fraction >= 0.992f) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFFFFFFF),
                            Color(0xFFFEF9C3),
                            Color(0xFFFDE047),
                            Color(0xFFD97706).copy(alpha = 0.9f)
                        ),
                        center = Offset(center.x - radius * 0.15f, center.y - radius * 0.15f),
                        radius = radius * 1.15f
                    ),
                    radius = radius,
                    center = center
                )
            } else {
                val litPath = buildIlluminatedMoonPath(
                    center = center,
                    radius = radius,
                    fraction = fraction,
                    isWaxing = isWaxing
                )
                drawPath(
                    path = litPath,
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFFFFFFF),
                            Color(0xFFFEF9C3),
                            Color(0xFFFDE047),
                            Color(0xFFEAB308)
                        ),
                        center = Offset(
                            center.x + (if (isWaxing) radius * 0.2f else -radius * 0.2f),
                            center.y - radius * 0.1f
                        ),
                        radius = radius * 1.2f
                    )
                )
            }
        }

        // 5. Crisp outer rim ring
        if (showRim) {
            drawCircle(
                color = Color.White.copy(alpha = 0.28f),
                radius = radius,
                center = center,
                style = Stroke(width = 1.dp.toPx())
            )
        }
    }
}

/**
 * Room-backed composable that retrieves the active lunar cycle and daily moon phase event
 * from [LunarCycleViewModel] and renders [CurrentMoonPhaseIcon] alongside phase telemetry.
 */
@Composable
fun RoomBackedCurrentMoonPhaseCard(
    lunarCycleViewModel: LunarCycleViewModel,
    targetTimestampMillis: Long = System.currentTimeMillis(),
    modifier: Modifier = Modifier
) {
    val activeCycle by lunarCycleViewModel.currentCycleWithEvents.collectAsStateWithLifecycle()
    val currentEvent by lunarCycleViewModel.currentPhaseEvent.collectAsStateWithLifecycle()

    LaunchedEffect(targetTimestampMillis) {
        lunarCycleViewModel.ensureCurrentCycleStoredAndRetrieved(targetTimestampMillis)
    }

    val cycle = activeCycle?.cycle
    val phaseEvent: LunarPhaseEventEntity? = currentEvent ?: activeCycle?.events?.minByOrNull {
        kotlin.math.abs(it.eventDateMillis - targetTimestampMillis)
    }

    val illum = phaseEvent?.illuminationPercent ?: cycle?.illuminationAtSunsetPercent ?: 0.0
    val phaseAngle = phaseEvent?.phaseAngleDegrees ?: 0.0
    val isWaxing = phaseAngle <= 180.0
    val phaseName = phaseEvent?.phaseName ?: "Syncing Phase..."
    val moonAgeText = phaseEvent?.let {
        "Day ${String.format(Locale.US, "%.1f", it.moonAgeDays)} • ${it.hijriDateStr}"
    } ?: (cycle?.predictedHijriStartStr ?: "Calculating Room lunar cache...")

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("room_current_moon_phase_banner"),
        shape = RoundedCornerShape(16.dp),
        color = AppColors.CineLunaNightNavy.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, AppColors.GlowMoonGold.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                CurrentMoonPhaseIcon(
                    illuminationPercent = illum,
                    isWaxing = isWaxing,
                    phaseName = phaseName,
                    size = 54.dp,
                    showGlow = true
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(AppColors.GlowMoonGold)
                        )
                        Text(
                            text = "CURRENT ROOM PHASE",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.8.sp,
                            color = AppColors.GlowMoonGold
                        )
                    }
                    Text(
                        text = phaseName,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = moonAgeText,
                        fontSize = 11.sp,
                        color = Color(0xFFCBD5E1),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                border = BorderStroke(1.dp, AppColors.GlowPeriwinkle.copy(alpha = 0.45f))
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = "${String.format(Locale.US, "%.1f", illum)}%",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = FontFamily.Monospace,
                        color = Color.White
                    )
                    Text(
                        text = cycle?.let { "BLN #${it.cycleNumber}" } ?: "Room",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AppColors.GlowMoonGold
                    )
                }
            }
        }
    }
}

internal fun buildIlluminatedMoonPath(
    center: Offset,
    radius: Float,
    fraction: Float,
    isWaxing: Boolean,
    steps: Int = 36
): Path {
    val path = Path()
    val dir = if (isWaxing) 1f else -1f
    val rx = radius * (1f - 2f * fraction.coerceIn(0f, 1f))

    // Outer sunlit limb: theta from -PI/2 (top) to +PI/2 (bottom)
    for (i in 0..steps) {
        val theta = (-PI / 2.0) + (PI * i / steps.toDouble())
        val x = center.x + dir * radius * cos(theta).toFloat()
        val y = center.y + radius * sin(theta).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }

    // Return along terminator ellipse: theta from +PI/2 (bottom) back to -PI/2 (top)
    for (i in steps downTo 0) {
        val theta = (-PI / 2.0) + (PI * i / steps.toDouble())
        val x = center.x + dir * rx * cos(theta).toFloat()
        val y = center.y + radius * sin(theta).toFloat()
        path.lineTo(x, y)
    }
    path.close()
    return path
}

private fun rememberAccessibilityLabel(
    phaseName: String,
    illuminationPercent: Float,
    isWaxing: Boolean
): String {
    val phase = phaseName.ifBlank {
        when {
            illuminationPercent < 2f -> "New Moon"
            illuminationPercent > 98f -> "Full Moon"
            illuminationPercent in 45f..55f -> if (isWaxing) "First Quarter Moon" else "Third Quarter Moon"
            illuminationPercent < 50f -> if (isWaxing) "Waxing Crescent Moon" else "Waning Crescent Moon"
            else -> if (isWaxing) "Waxing Gibbous Moon" else "Waning Gibbous Moon"
        }
    }
    return "$phase, ${String.format(Locale.US, "%.0f", illuminationPercent)}% illuminated"
}
