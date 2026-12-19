package com.example.ui.theme

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * CineLuna Celestial Soft Glow UI Modifiers & Design Utilities
 * Provides soft diffuse glows, cosmic nebula gradients, and starlight luminescence.
 */
object CineLunaGlowTokens {
    val NebulaBorderRadius = 24.dp
    val PillBorderRadius = 32.dp
    val CardBorderRadius = 20.dp
    val SmallTagRadius = 10.dp

    val SubtleBorderStroke = BorderStroke(1.dp, AppColors.CineLunaBorder.copy(alpha = 0.6f))
    val GlowingPurpleBorderStroke = BorderStroke(1.5.dp, AppColors.CineLunaPurpleBorder.copy(alpha = 0.85f))
    val StarlightBorderStroke = BorderStroke(1.dp, AppColors.GlowPeriwinkle.copy(alpha = 0.5f))
}

/**
 * Adds a soft, atmospheric celestial glow behind the composable.
 */
fun Modifier.cineLunaSoftGlow(
    color: Color = AppColors.GlowPeriwinkle,
    radius: Dp = 16.dp,
    alpha: Float = 0.35f,
    shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(20.dp)
): Modifier = this
    .shadow(
        elevation = radius,
        shape = shape,
        ambientColor = color.copy(alpha = alpha),
        spotColor = color.copy(alpha = alpha)
    )

/**
 * Applies a cinematic celestial gradient background with subtle border glow.
 */
fun Modifier.cineLunaNebulaCard(
    shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(20.dp),
    borderColor: Color = AppColors.CineLunaBorder,
    glowColor: Color = AppColors.GlowViolet,
    borderAlpha: Float = 0.6f
): Modifier = this
    .shadow(
        elevation = 8.dp,
        shape = shape,
        ambientColor = glowColor.copy(alpha = 0.25f),
        spotColor = glowColor.copy(alpha = 0.35f)
    )
    .background(
        brush = Brush.linearGradient(
            colors = listOf(
                AppColors.CineLunaNebulaSurface,
                AppColors.CineLunaPurpleSurface,
                AppColors.CineLunaNebulaElevated
            )
        ),
        shape = shape
    )
    .border(
        width = 1.dp,
        color = borderColor.copy(alpha = borderAlpha),
        shape = shape
    )

/**
 * Animated soft breathing glow for celestial telemetry, crescent sightings, and active indicators.
 */
@Composable
fun Modifier.cineLunaPulsingGlow(
    glowColor: Color = AppColors.GlowViolet,
    minElevation: Dp = 4.dp,
    maxElevation: Dp = 16.dp,
    shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(20.dp)
): Modifier {
    val infiniteTransition = rememberInfiniteTransition(label = "cineLunaPulse")
    val animatedElevation by infiniteTransition.animateValue(
        initialValue = minElevation,
        targetValue = maxElevation,
        typeConverter = Dp.VectorConverter,
        animationSpec = infiniteRepeatable(
            animation = tween(2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "elevationPulse"
    )

    return this.shadow(
        elevation = animatedElevation,
        shape = shape,
        ambientColor = glowColor.copy(alpha = 0.30f),
        spotColor = glowColor.copy(alpha = 0.50f)
    )
}
