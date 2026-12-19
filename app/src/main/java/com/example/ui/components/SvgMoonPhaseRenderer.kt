package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.graphics.PathParser
import java.util.Locale
import kotlin.math.*

/**
 * Generates mathematically exact SVG Path data for the illuminated moon portion
 * based on the illumination fraction (0.0 to 1.0) and whether the phase is waxing or waning.
 * ViewBox coordinates: 200 x 200, center at (100, 100), radius R = 85.
 */
object SvgMoonMathHelper {
    const val CX = 100.0
    const val CY = 100.0
    const val R = 85.0
    const val TOP_Y = CY - R      // 15.0
    const val BOTTOM_Y = CY + R   // 185.0

    /**
     * Builds standard SVG path `d` string for the illuminated portion.
     */
    fun computeIlluminatedSvgPath(k: Double, isWaxing: Boolean): String {
        val clampedK = k.coerceIn(0.0, 1.0)

        // New Moon (0% illumination): No lit path
        if (clampedK <= 0.002) return ""

        // Full Moon (100% illumination): Full circle
        if (clampedK >= 0.998) {
            return String.format(
                Locale.US,
                "M %.1f,%.1f A %.1f,%.1f 0 1,1 %.1f,%.1f A %.1f,%.1f 0 1,1 %.1f,%.1f Z",
                CX, TOP_Y, R, R, CX, BOTTOM_Y, R, R, CX, TOP_Y
            )
        }

        // Elliptical semi-axis for the terminator curve
        val rx = R * abs(1.0 - 2.0 * clampedK)

        return if (isWaxing) {
            // Waxing: Lit on the right limb (standard astronomical view)
            when {
                clampedK < 0.499 -> {
                    // Waxing Crescent: Outer limb right, terminator curves inwards toward right
                    String.format(
                        Locale.US,
                        "M %.1f,%.1f A %.1f,%.1f 0 0,1 %.1f,%.1f A %.2f,%.1f 0 0,0 %.1f,%.1f Z",
                        CX, TOP_Y, R, R, CX, BOTTOM_Y, rx, R, CX, TOP_Y
                    )
                }
                clampedK in 0.499..0.501 -> {
                    // First Quarter: Outer limb right, terminator is straight vertical line
                    String.format(
                        Locale.US,
                        "M %.1f,%.1f A %.1f,%.1f 0 0,1 %.1f,%.1f L %.1f,%.1f Z",
                        CX, TOP_Y, R, R, CX, BOTTOM_Y, CX, TOP_Y
                    )
                }
                else -> {
                    // Waxing Gibbous: Outer limb right, terminator curves outwards into dark left side
                    String.format(
                        Locale.US,
                        "M %.1f,%.1f A %.1f,%.1f 0 0,1 %.1f,%.1f A %.2f,%.1f 0 0,1 %.1f,%.1f Z",
                        CX, TOP_Y, R, R, CX, BOTTOM_Y, rx, R, CX, TOP_Y
                    )
                }
            }
        } else {
            // Waning: Lit on the left limb
            when {
                clampedK < 0.499 -> {
                    // Waning Crescent: Outer limb left, terminator curves inwards toward left
                    String.format(
                        Locale.US,
                        "M %.1f,%.1f A %.1f,%.1f 0 0,0 %.1f,%.1f A %.2f,%.1f 0 0,1 %.1f,%.1f Z",
                        CX, TOP_Y, R, R, CX, BOTTOM_Y, rx, R, CX, TOP_Y
                    )
                }
                clampedK in 0.499..0.501 -> {
                    // Third Quarter: Outer limb left, terminator is straight vertical line
                    String.format(
                        Locale.US,
                        "M %.1f,%.1f A %.1f,%.1f 0 0,0 %.1f,%.1f L %.1f,%.1f Z",
                        CX, TOP_Y, R, R, CX, BOTTOM_Y, CX, TOP_Y
                    )
                }
                else -> {
                    // Waning Gibbous: Outer limb left, terminator curves outwards into dark right side
                    String.format(
                        Locale.US,
                        "M %.1f,%.1f A %.1f,%.1f 0 0,0 %.1f,%.1f A %.2f,%.1f 0 0,0 %.1f,%.1f Z",
                        CX, TOP_Y, R, R, CX, BOTTOM_Y, rx, R, CX, TOP_Y
                    )
                }
            }
        }
    }

    /**
     * Produces a standalone, valid XML SVG document formatted for web/vector use.
     */
    fun generateFullSvgXml(
        illuminationPercentage: Double,
        isWaxing: Boolean,
        phaseName: String = "Moon Phase"
    ): String {
        val fraction = (illuminationPercentage / 100.0).coerceIn(0.0, 1.0)
        val pathD = computeIlluminatedSvgPath(fraction, isWaxing)

        return """
<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 200 200" width="200" height="200">
  <!-- Generated by CineLuna Astronomical SVG Engine -->
  <!-- Phase: $phaseName | Illumination: ${String.format(Locale.US, "%.1f%%", illuminationPercentage)} | Motion: ${if (isWaxing) "Waxing" else "Waning"} -->
  <defs>
    <!-- Lit lunar surface radiant gradient -->
    <radialGradient id="lunarLit" cx="45%" cy="40%" r="65%">
      <stop offset="0%" stop-color="#FFFFFF" stop-opacity="1"/>
      <stop offset="35%" stop-color="#FEF9C3" stop-opacity="1"/>
      <stop offset="70%" stop-color="#FDE047" stop-opacity="0.95"/>
      <stop offset="100%" stop-color="#EAB308" stop-opacity="0.9"/>
    </radialGradient>
    <!-- Dark lunar hemisphere gradient -->
    <radialGradient id="lunarDark" cx="30%" cy="30%" r="70%">
      <stop offset="0%" stop-color="#1E2337"/>
      <stop offset="60%" stop-color="#121626"/>
      <stop offset="100%" stop-color="#0B0D17"/>
    </radialGradient>
    <!-- Outer astronomical glow -->
    <radialGradient id="lunarGlow" cx="50%" cy="50%" r="50%">
      <stop offset="70%" stop-color="#FDE047" stop-opacity="0.25"/>
      <stop offset="100%" stop-color="#FDE047" stop-opacity="0"/>
    </radialGradient>
  </defs>

  <!-- Ambient Golden Glow -->
  <circle cx="100" cy="100" r="98" fill="url(#lunarGlow)"/>

  <!-- Lunar Sphere Base (Dark Disc) -->
  <circle cx="100" cy="100" r="85" fill="url(#lunarDark)" stroke="#334155" stroke-width="1"/>

  <!-- Maria / Crater Details on Dark Base -->
  <ellipse cx="78" cy="72" rx="14" ry="11" fill="#080A12" opacity="0.45" transform="rotate(-15 78 72)"/>
  <ellipse cx="120" cy="78" rx="12" ry="9" fill="#080A12" opacity="0.38"/>
  <ellipse cx="94" cy="122" rx="19" ry="13" fill="#080A12" opacity="0.42" transform="rotate(10 94 122)"/>
  <circle cx="70" cy="130" r="6" fill="#060810" opacity="0.4"/>
  <circle cx="132" cy="120" r="5" fill="#060810" opacity="0.35"/>

  <!-- Dynamic Illuminated Phase Path -->
  ${if (pathD.isNotEmpty()) """<path d="$pathD" fill="url(#lunarLit)" filter="drop-shadow(0px 0px 3px rgba(253,224,71,0.4))"/>""" else "<!-- New Moon: 0% Illumination -->"}

  <!-- Terminator Penumbra Line -->
  ${if (pathD.isNotEmpty() && fraction in 0.02..0.98) """<path d="$pathD" fill="none" stroke="#FBBF24" stroke-width="0.75" opacity="0.6"/>""" else ""}
</svg>
        """.trimIndent()
    }
}

/**
 * Dynamic SVG-Based Moon Phase Renderer.
 * Renders the lunar phase with real-time vector path computation from illumination percentage.
 */
@Composable
fun DynamicSvgMoonRenderer(
    illuminationPercentage: Double,
    isWaxing: Boolean = true,
    modifier: Modifier = Modifier,
    showAura: Boolean = true,
    interactiveOnClick: Boolean = false,
    onOpenInspector: (() -> Unit)? = null
) {
    // Smooth transition between illumination percentages
    val animatedIllumination by animateFloatAsState(
        targetValue = illuminationPercentage.coerceIn(0.0, 100.0).toFloat(),
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "moonIlluminationAnim"
    )

    // Calculate the dynamic SVG path string
    val fraction = (animatedIllumination / 100.0).toDouble()
    val svgPathData = remember(animatedIllumination, isWaxing) {
        SvgMoonMathHelper.computeIlluminatedSvgPath(fraction, isWaxing)
    }

    // Parse the SVG path data into an Android/Compose Path
    val composeLitPath = remember(svgPathData) {
        if (svgPathData.isNotBlank()) {
            try {
                val androidPath = PathParser.createPathFromPathData(svgPathData)
                androidPath.asComposePath()
            } catch (e: Exception) {
                null
            }
        } else {
            null
        }
    }

    Box(
        modifier = modifier
            .testTag("dynamic_svg_moon_renderer")
            .then(
                if (interactiveOnClick && onOpenInspector != null) {
                    Modifier.clickable { onOpenInspector() }
                } else Modifier
            ),
        contentAlignment = Alignment.Center
    ) {
        androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
            val canvasWidth = size.width
            val canvasHeight = size.height
            val scale = min(canvasWidth, canvasHeight) / 200f
            val offsetX = (canvasWidth - 200f * scale) / 2f
            val offsetY = (canvasHeight - 200f * scale) / 2f

            val center = Offset(offsetX + 100f * scale, offsetY + 100f * scale)
            val radius = 85f * scale

            // 1. Ambient Outer Halo
            if (showAura) {
                val glowAlpha = (0.05f + (animatedIllumination / 100f) * 0.18f).coerceIn(0.04f, 0.25f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFFEF08A).copy(alpha = glowAlpha),
                            Color(0xFFFEF08A).copy(alpha = glowAlpha * 0.4f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = radius * 1.35f
                    ),
                    radius = radius * 1.35f,
                    center = center
                )
            }

            // 2. Dark Lunar Sphere Disc (Background)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF1E2438),
                        Color(0xFF131726),
                        Color(0xFF090B14)
                    ),
                    center = Offset(center.x - radius * 0.25f, center.y - radius * 0.25f),
                    radius = radius * 1.2f
                ),
                radius = radius,
                center = center
            )

            // Subtle dark rim stroke
            drawCircle(
                color = Color(0xFF334155).copy(alpha = 0.6f),
                radius = radius,
                center = center,
                style = Stroke(width = max(1f, 1.2f * scale))
            )

            // 3. Dark Maria / Craters (subtle texture)
            drawCircle(
                color = Color(0xFF070912).copy(alpha = 0.45f),
                radius = radius * 0.22f,
                center = Offset(center.x - radius * 0.32f, center.y - radius * 0.28f)
            )
            drawCircle(
                color = Color(0xFF070912).copy(alpha = 0.40f),
                radius = radius * 0.18f,
                center = Offset(center.x + radius * 0.26f, center.y - radius * 0.22f)
            )
            drawCircle(
                color = Color(0xFF070912).copy(alpha = 0.48f),
                radius = radius * 0.26f,
                center = Offset(center.x - radius * 0.08f, center.y + radius * 0.26f)
            )
            drawCircle(
                color = Color(0xFF070912).copy(alpha = 0.35f),
                radius = radius * 0.10f,
                center = Offset(center.x - radius * 0.40f, center.y + radius * 0.35f)
            )
            drawCircle(
                color = Color(0xFF070912).copy(alpha = 0.32f),
                radius = radius * 0.09f,
                center = Offset(center.x + radius * 0.38f, center.y + radius * 0.25f)
            )

            // 4. Draw Illuminated SVG Vector Path
            if (composeLitPath != null) {
                // Save and transform canvas to match 200x200 viewBox coordinate scale
                withTransform({
                    scale(scale, scale, Offset.Zero)
                    translate(left = offsetX / scale, top = offsetY / scale)
                }) {
                    // Lit surface radiant fill
                    drawPath(
                        path = composeLitPath,
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFFFFFFFF),
                                Color(0xFFFEF9C3),
                                Color(0xFFFDE047),
                                Color(0xFFEAB308)
                            ),
                            center = Offset(100f + (if (isWaxing) 20f else -20f), 90f),
                            radius = 95f
                        )
                    )

                    // Subtle golden rim on terminator
                    drawPath(
                        path = composeLitPath,
                        color = Color(0xFFFACC15).copy(alpha = 0.65f),
                        style = Stroke(width = 1.2f, cap = StrokeCap.Round)
                    )
                }

                // 5. Lit craters (surface details visible on the lit side)
                val litCraterAlpha = ((animatedIllumination / 100f) * 0.45f).coerceIn(0.1f, 0.45f)
                if (animatedIllumination > 15f) {
                    val craterSideX = if (isWaxing) center.x + radius * 0.35f else center.x - radius * 0.35f
                    drawCircle(
                        color = Color(0xFFCA8A04).copy(alpha = litCraterAlpha),
                        radius = radius * 0.14f,
                        center = Offset(craterSideX, center.y - radius * 0.15f)
                    )
                    drawCircle(
                        color = Color(0xFFCA8A04).copy(alpha = litCraterAlpha * 0.85f),
                        radius = radius * 0.09f,
                        center = Offset(craterSideX - (if (isWaxing) radius * 0.18f else -radius * 0.18f), center.y + radius * 0.28f)
                    )
                }
            }
        }
    }
}

/**
 * High-End Astronomical SVG Moon Phase Inspector Modal Dialog.
 * Allows observing real-time SVG updates, adjusting illumination slider,
 * inspecting raw SVG markup, and saving lunar observation field records.
 */
@Composable
fun SvgMoonPhaseInspectorDialog(
    initialIllumination: Double,
    initialIsWaxing: Boolean,
    currentDateStr: String,
    currentHijriDateStr: String,
    latitude: Double,
    longitude: Double,
    onDismissRequest: () -> Unit,
    onSaveObservationLog: ((
        date: String,
        hijri: String,
        illum: Double,
        phase: String,
        notes: String,
        opticalAid: String,
        sky: String
    ) -> Unit)? = null
) {
    val context = LocalContext.current
    var liveIllumination by remember { mutableStateOf(initialIllumination) }
    var isWaxing by remember { mutableStateOf(initialIsWaxing) }
    var showRawSvgCode by remember { mutableStateOf(false) }

    // Observation logging sheet state
    var showLogForm by remember { mutableStateOf(false) }
    var fieldNotes by remember { mutableStateOf("") }
    var selectedOpticalAid by remember { mutableStateOf("Naked Eye") }
    var selectedSkyCondition by remember { mutableStateOf("Clear Sky") }

    val phaseName = remember(liveIllumination, isWaxing) {
        val rounded = liveIllumination.toInt()
        when {
            rounded <= 1 -> "New Moon (Conjunction)"
            rounded in 2..48 && isWaxing -> "Waxing Crescent (Hilal)"
            rounded in 49..51 && isWaxing -> "First Quarter (Half Moon)"
            rounded in 52..98 && isWaxing -> "Waxing Gibbous"
            rounded >= 99 -> "Full Moon (Badr)"
            rounded in 52..98 && !isWaxing -> "Waning Gibbous"
            rounded in 49..51 && !isWaxing -> "Third Quarter (Half Moon)"
            else -> "Waning Crescent"
        }
    }

    val fullSvgXml = remember(liveIllumination, isWaxing, phaseName) {
        SvgMoonMathHelper.generateFullSvgXml(liveIllumination, isWaxing, phaseName)
    }

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            color = Color(0xFF090D1E)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Top Header Navigation Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onDismissRequest,
                        modifier = Modifier
                            .size(42.dp)
                            .background(Color(0xFF1B223C), CircleShape)
                            .testTag("btn_close_svg_inspector")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = Color.White
                        )
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "ASTRONOMICAL SVG RENDERER",
                            color = Color(0xFFF3C04F),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = "Dynamic Lunar Phase Vector Engine",
                            color = Color.White.copy(alpha = 0.75f),
                            fontSize = 13.sp
                        )
                    }

                    IconButton(
                        onClick = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            val clip = ClipData.newPlainText("CineLuna Moon SVG", fullSvgXml)
                            clipboard.setPrimaryClip(clip)
                            Toast.makeText(context, "SVG markup copied to clipboard!", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier
                            .size(42.dp)
                            .background(Color(0xFF1B223C), CircleShape)
                            .testTag("btn_copy_svg_top")
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = "Copy SVG",
                            tint = Color(0xFF67E8F9)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Hero Vector Display Container
                Box(
                    modifier = Modifier
                        .size(240.dp)
                        .background(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color(0xFF1A2248),
                                    Color(0xFF0B1028)
                                )
                            ),
                            shape = CircleShape
                        )
                        .border(
                            width = 2.dp,
                            brush = Brush.linearGradient(
                                listOf(Color(0xFF818CF8).copy(alpha = 0.6f), Color(0xFFF3C04F).copy(alpha = 0.5f))
                            ),
                            shape = CircleShape
                        )
                        .padding(20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    DynamicSvgMoonRenderer(
                        illuminationPercentage = liveIllumination,
                        isWaxing = isWaxing,
                        modifier = Modifier.fillMaxSize(),
                        showAura = true
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Phase Name and Illumination Badge
                Surface(
                    color = Color(0xFF1A213B),
                    shape = RoundedCornerShape(12.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF374151))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .background(Color(0xFFFDE047), CircleShape)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "$phaseName • ${String.format(Locale.US, "%.1f%%", liveIllumination)}",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Interactive Illumination Slider Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF121832)),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF262E52))
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "LUNAR ILLUMINATION PERCENTAGE",
                                color = Color(0xFF94A3B8),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = String.format(Locale.US, "%.1f%%", liveIllumination),
                                color = Color(0xFFFDE047),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Slider(
                            value = liveIllumination.toFloat(),
                            onValueChange = { liveIllumination = it.toDouble() },
                            valueRange = 0f..100f,
                            colors = SliderDefaults.colors(
                                thumbColor = Color(0xFFFDE047),
                                activeTrackColor = Color(0xFFF59E0B),
                                inactiveTrackColor = Color(0xFF1E293B)
                            ),
                            modifier = Modifier.testTag("svg_illumination_slider")
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        // Waxing vs. Waning Direction Toggle
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Lunar Cycle Motion:",
                                color = Color.White.copy(alpha = 0.85f),
                                fontSize = 13.sp
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = isWaxing,
                                    onClick = { isWaxing = true },
                                    label = { Text("Waxing (Lit Right)", fontSize = 12.sp) },
                                    leadingIcon = {
                                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(14.dp))
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = Color(0xFF3B82F6),
                                        selectedLabelColor = Color.White
                                    ),
                                    modifier = Modifier.testTag("btn_waxing_toggle")
                                )
                                FilterChip(
                                    selected = !isWaxing,
                                    onClick = { isWaxing = false },
                                    label = { Text("Waning (Lit Left)", fontSize = 12.sp) },
                                    leadingIcon = {
                                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(14.dp))
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = Color(0xFF8B5CF6),
                                        selectedLabelColor = Color.White
                                    ),
                                    modifier = Modifier.testTag("btn_waning_toggle")
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Reset to live ephemeris
                        OutlinedButton(
                            onClick = {
                                liveIllumination = initialIllumination
                                isWaxing = initialIsWaxing
                            },
                            modifier = Modifier.fillMaxWidth().testTag("btn_reset_live_ephemeris"),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Reset to Live Astronomical Ephemeris (${String.format(Locale.US, "%.1f%%", initialIllumination)})")
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Action Buttons: View SVG Code & Save Observation Log
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { showRawSvgCode = !showRawSvgCode },
                        modifier = Modifier.weight(1f).testTag("btn_toggle_raw_svg"),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E293B)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Code, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (showRawSvgCode) "Hide SVG Code" else "Inspect SVG XML", fontSize = 12.sp)
                    }

                    Button(
                        onClick = { showLogForm = !showLogForm },
                        modifier = Modifier.weight(1f).testTag("btn_open_observation_log_form"),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD97706)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.EditNote, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Log Observation", fontSize = 12.sp, color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }

                // Expandable Raw SVG Markup View
                if (showRawSvgCode) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF070B19)),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF334155))
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "LIVE SVG XML SPECIFICATION",
                                    color = Color(0xFF67E8F9),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                TextButton(
                                    onClick = {
                                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        val clip = ClipData.newPlainText("CineLuna Moon SVG", fullSvgXml)
                                        clipboard.setPrimaryClip(clip)
                                        Toast.makeText(context, "SVG copied!", Toast.LENGTH_SHORT).show()
                                    }
                                ) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp), tint = Color(0xFF67E8F9))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Copy", color = Color(0xFF67E8F9), fontSize = 12.sp)
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = fullSvgXml,
                                color = Color(0xFFA5F3FC),
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                lineHeight = 15.sp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFF030712), RoundedCornerShape(8.dp))
                                    .padding(10.dp)
                            )
                        }
                    }
                }

                // Observation Logging Form (Offline Room Persistence)
                if (showLogForm) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF141C38)),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFEAB308).copy(alpha = 0.6f))
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "RECORD TO OFFLINE ROOM DATABASE",
                                color = Color(0xFFFBBF24),
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                            Text(
                                text = "Log field sighting & notes securely stored on device without internet.",
                                color = Color.White.copy(alpha = 0.7f),
                                fontSize = 11.sp
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            // Optical aid selector
                            Text("Optical Equipment:", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("Naked Eye", "Binoculars", "Telescope").forEach { aid ->
                                    FilterChip(
                                        selected = selectedOpticalAid == aid,
                                        onClick = { selectedOpticalAid = aid },
                                        label = { Text(aid, fontSize = 11.sp) }
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // Sky Condition selector
                            Text("Atmospheric Condition:", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("Clear Sky", "Partly Cloudy", "Hazy", "Overcast").forEach { sky ->
                                    FilterChip(
                                        selected = selectedSkyCondition == sky,
                                        onClick = { selectedSkyCondition = sky },
                                        label = { Text(sky, fontSize = 11.sp) }
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // Field Notes input
                            OutlinedTextField(
                                value = fieldNotes,
                                onValueChange = { fieldNotes = it },
                                label = { Text("Observer Notes & Field Description") },
                                placeholder = { Text("e.g. Crisp crescent visible 12° above horizon, limb clear...") },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("input_observation_notes"),
                                minLines = 3,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = Color(0xFFFBBF24),
                                    unfocusedBorderColor = Color(0xFF475569)
                                )
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            Button(
                                onClick = {
                                    onSaveObservationLog?.invoke(
                                        currentDateStr,
                                        currentHijriDateStr,
                                        liveIllumination,
                                        phaseName,
                                        fieldNotes,
                                        selectedOpticalAid,
                                        selectedSkyCondition
                                    )
                                    Toast.makeText(context, "Observation saved offline to Room DB!", Toast.LENGTH_SHORT).show()
                                    showLogForm = false
                                    fieldNotes = ""
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("btn_save_observation_to_room"),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981))
                            ) {
                                Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Save Observation to Room Database", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}
