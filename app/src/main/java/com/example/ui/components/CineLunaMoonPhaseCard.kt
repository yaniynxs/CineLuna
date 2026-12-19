package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.service.LunarPhaseReport
import com.example.data.service.MoonVisibilityReport
import com.example.ui.theme.AppColors
import com.example.ui.theme.CineLunaGlowTokens
import com.example.ui.theme.cineLunaSoftGlow
import com.example.ui.viewmodel.AssistantViewModel
import com.example.ui.viewmodel.MoonPhaseViewModel
import java.util.Locale

/**
 * CineLuna Moon Phase & Visibility Card.
 *
 * An elegant, dark-themed celestial UI component that displays the current moon phase icon,
 * illuminated vector representation, and visibility percentage styled to match
 * the CineLuna midnight nebula aesthetic.
 */
@Composable
fun CineLunaMoonPhaseCard(
    phaseName: String,
    phaseEmoji: String,
    illuminationPercentage: Double,
    visibilityPercentage: Double,
    isWaxing: Boolean,
    visibilityCategory: String? = null,
    yallopCode: String? = null,
    moonAltitude: Double? = null,
    moonAzimuth: Double? = null,
    lagTimeMinutes: Int? = null,
    modifier: Modifier = Modifier,
    onInspectClick: (() -> Unit)? = null
) {
    val animatedIllum by animateFloatAsState(
        targetValue = illuminationPercentage.coerceIn(0.0, 100.0).toFloat(),
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "cineluna_illumination_anim"
    )

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("cineluna_moon_phase_card")
            .cineLunaSoftGlow(
                color = AppColors.GlowViolet,
                radius = 16.dp,
                alpha = 0.25f,
                shape = RoundedCornerShape(24.dp)
            ),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        border = BorderStroke(
            1.dp,
            Brush.linearGradient(
                listOf(
                    AppColors.GlowPeriwinkle.copy(alpha = 0.6f),
                    AppColors.CineLunaPurpleBorder.copy(alpha = 0.85f),
                    AppColors.CineLunaBorder.copy(alpha = 0.4f)
                )
            )
        )
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            AppColors.CineLunaNightNavy,
                            AppColors.CineLunaNebulaSurface,
                            AppColors.CineLunaVoid
                        )
                    )
                )
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header Row: CineLuna Pill Badge & Quick Action
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(32.dp),
                    color = AppColors.CineLunaPurpleVariant.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, AppColors.CineLunaPurpleBorder.copy(alpha = 0.6f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(AppColors.GlowMoonGold)
                        )
                        Text(
                            text = "CINELUNA CELESTIAL EPHEMERIS",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = AppColors.GlowMoonGold,
                            letterSpacing = 1.sp
                        )
                    }
                }

                if (onInspectClick != null) {
                    Surface(
                        modifier = Modifier
                            .clickable { onInspectClick() }
                            .testTag("btn_cineluna_inspect_svg"),
                        shape = RoundedCornerShape(12.dp),
                        color = AppColors.CineLunaRoyalViolet.copy(alpha = 0.5f),
                        border = BorderStroke(1.dp, AppColors.GlowPeriwinkle.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = "Inspect Vector",
                                tint = AppColors.GlowMoonGold,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "SVG Orbit",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = AppColors.GlowMoonGold
                            )
                        }
                    }
                }
            }

            // Main Content: Moon Phase Icon & Percentage Display Side-by-Side
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left Column: Phase Name, Emoji Icon, and Visibility Percentage
                Column(
                    modifier = Modifier.weight(1.2f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = phaseEmoji,
                            fontSize = 24.sp,
                            modifier = Modifier.testTag("moon_phase_emoji_icon")
                        )
                        Text(
                            text = phaseName.uppercase(),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = AppColors.SterlingSilver,
                            letterSpacing = 0.5.sp,
                            modifier = Modifier.testTag("moon_phase_name")
                        )
                    }

                    // Visibility Percentage & Illumination
                    Column(modifier = Modifier.padding(top = 4.dp)) {
                        Text(
                            text = "LUNAR VISIBILITY PERCENTAGE",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = AppColors.MutedTwilight,
                            letterSpacing = 1.sp
                        )
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = String.format(Locale.US, "%.1f", visibilityPercentage),
                                fontSize = 34.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = FontFamily.Monospace,
                                color = AppColors.GlowMoonGold,
                                modifier = Modifier.testTag("moon_visibility_percentage")
                            )
                            Text(
                                text = "%",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = AppColors.CelestialGold,
                                modifier = Modifier.padding(bottom = 4.dp)
                            )
                        }
                    }

                    // Direction Chip (Waxing / Waning) & Sighting Class
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = AppColors.CineLunaVoid.copy(alpha = 0.8f),
                            border = BorderStroke(1.dp, AppColors.CineLunaBorder.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = if (isWaxing) "🌒 Waxing Limb" else "🌘 Waning Limb",
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = AppColors.GlowLilac
                            )
                        }

                        if (!yallopCode.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = when (yallopCode) {
                                    "A", "B" -> Color(0xFF047857).copy(alpha = 0.35f)
                                    "C", "D" -> Color(0xFFB45309).copy(alpha = 0.35f)
                                    else -> Color(0xFF475569).copy(alpha = 0.35f)
                                },
                                border = BorderStroke(
                                    1.dp,
                                    when (yallopCode) {
                                        "A", "B" -> Color(0xFF10B981)
                                        "C", "D" -> Color(0xFFFBBF24)
                                        else -> Color(0xFF94A3B8)
                                    }.copy(alpha = 0.6f)
                                )
                            ) {
                                Text(
                                    text = "Class $yallopCode",
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = when (yallopCode) {
                                        "A", "B" -> Color(0xFF6EE7B7)
                                        "C", "D" -> AppColors.GlowMoonGold
                                        else -> Color(0xFFCBD5E1)
                                    }
                                )
                            }
                        }
                    }
                }

                // Right Column: Dynamic Vector Moon Phase Renderer
                Box(
                    modifier = Modifier
                        .size(108.dp)
                        .weight(0.8f)
                        .aspectRatio(1f)
                        .testTag("moon_phase_icon")
                        .padding(4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    DynamicSvgMoonRenderer(
                        illuminationPercentage = illuminationPercentage,
                        isWaxing = isWaxing,
                        modifier = Modifier.fillMaxSize(),
                        interactiveOnClick = onInspectClick != null,
                        onOpenInspector = onInspectClick
                    )
                }
            }

            // Illumination Arc Progress Bar
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Illumination: ${String.format(Locale.US, "%.1f%%", animatedIllum)}",
                        style = MaterialTheme.typography.bodySmall,
                        fontSize = 11.sp,
                        color = AppColors.PlatinumSilver
                    )
                    visibilityCategory?.let { desc ->
                        Text(
                            text = desc,
                            style = MaterialTheme.typography.bodySmall,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = AppColors.GlowPeriwinkle
                        )
                    }
                }

                LinearProgressIndicator(
                    progress = { (animatedIllum / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = AppColors.CelestialGold,
                    trackColor = AppColors.CineLunaPurpleVariant.copy(alpha = 0.4f)
                )
            }

            // Bottom Telemetry Grid (Altitude, Azimuth, Lag Time)
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = AppColors.CineLunaVoid.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, AppColors.CineLunaBorder.copy(alpha = 0.35f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "ALTITUDE",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 9.sp,
                            color = AppColors.MutedTwilight
                        )
                        Text(
                            text = if (moonAltitude != null) String.format(Locale.US, "%.1f°", moonAltitude) else "--",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            color = if ((moonAltitude ?: 0.0) >= 0.0) AppColors.GlowLilac else AppColors.MutedTwilight
                        )
                    }

                    Column {
                        Text(
                            text = "AZIMUTH",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 9.sp,
                            color = AppColors.MutedTwilight
                        )
                        Text(
                            text = if (moonAzimuth != null) String.format(Locale.US, "%.1f°", moonAzimuth) else "--",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            color = AppColors.SterlingSilver
                        )
                    }

                    Column {
                        Text(
                            text = "MUKTS (LAG)",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 9.sp,
                            color = AppColors.MutedTwilight
                        )
                        Text(
                            text = if (lagTimeMinutes != null) "${lagTimeMinutes}m" else "--",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            color = if ((lagTimeMinutes ?: 0) > 0) AppColors.GlowCyan else AppColors.MutedTwilight
                        )
                    }
                }
            }
        }
    }
}

/**
 * Convenient Composable overload binding directly to [MoonPhaseViewModel].
 */
@Composable
fun CineLunaMoonPhaseCard(
    viewModel: MoonPhaseViewModel,
    modifier: Modifier = Modifier,
    onInspectClick: (() -> Unit)? = null
) {
    val phaseReport by viewModel.lunarPhaseReport.collectAsStateWithLifecycle()
    val visibilityReport by viewModel.moonVisibilityReport.collectAsStateWithLifecycle()
    val crescentAssessment by viewModel.crescentAssessment.collectAsStateWithLifecycle()

    CineLunaMoonPhaseCard(
        phaseName = phaseReport.phaseName,
        phaseEmoji = phaseReport.phaseEmoji,
        illuminationPercentage = phaseReport.illuminationPercentage,
        visibilityPercentage = visibilityReport.illuminationPercentage,
        isWaxing = phaseReport.isWaxing,
        visibilityCategory = crescentAssessment.visibilitySummary,
        yallopCode = crescentAssessment.yallopClassification,
        moonAltitude = visibilityReport.topocentricAltitudeDeg,
        moonAzimuth = visibilityReport.topocentricAzimuthDeg,
        lagTimeMinutes = crescentAssessment.lagTimeMinutes,
        modifier = modifier,
        onInspectClick = onInspectClick
    )
}

/**
 * Convenient Composable overload binding directly to [AssistantViewModel].
 */
@Composable
fun CineLunaMoonPhaseCard(
    viewModel: AssistantViewModel,
    modifier: Modifier = Modifier,
    onInspectClick: (() -> Unit)? = null
) {
    val moonPos by viewModel.calculatedMoonPosition.collectAsStateWithLifecycle()
    val nextPred by viewModel.nextCrescentPrediction.collectAsStateWithLifecycle()
    val observatoryCalc by viewModel.observatoryCalculation.collectAsStateWithLifecycle()
    val selectedDay by viewModel.selectedDay.collectAsStateWithLifecycle()

    val illumination = moonPos?.illumination ?: 0.0
    val isWaxing = selectedDay <= 15
    val phaseName = when {
        illumination < 1.0 -> "New Moon"
        illumination in 1.0..48.0 && isWaxing -> "Waxing Crescent"
        illumination in 48.0..52.0 && isWaxing -> "First Quarter"
        illumination in 52.0..98.0 && isWaxing -> "Waxing Gibbous"
        illumination >= 98.0 -> "Full Moon"
        illumination in 52.0..98.0 && !isWaxing -> "Waning Gibbous"
        illumination in 48.0..52.0 && !isWaxing -> "Third Quarter"
        else -> "Waning Crescent"
    }

    val phaseEmoji = when {
        illumination < 1.0 -> "🌑"
        illumination in 1.0..48.0 && isWaxing -> "🌒"
        illumination in 48.0..52.0 && isWaxing -> "🌓"
        illumination in 52.0..98.0 && isWaxing -> "🌔"
        illumination >= 98.0 -> "🌕"
        illumination in 52.0..98.0 && !isWaxing -> "🌖"
        illumination in 48.0..52.0 && !isWaxing -> "🌗"
        else -> "🌘"
    }

    CineLunaMoonPhaseCard(
        phaseName = phaseName,
        phaseEmoji = phaseEmoji,
        illuminationPercentage = illumination,
        visibilityPercentage = illumination,
        isWaxing = isWaxing,
        visibilityCategory = nextPred?.visibilityDescription ?: moonPos?.visibilityDescription,
        yallopCode = nextPred?.visibilityCode ?: moonPos?.visibilityCode,
        moonAltitude = observatoryCalc?.topocentricAltitude ?: moonPos?.altitude,
        moonAzimuth = observatoryCalc?.topocentricAzimuth ?: moonPos?.azimuth,
        lagTimeMinutes = moonPos?.lagTimeMinutes,
        modifier = modifier,
        onInspectClick = onInspectClick
    )
}
