package com.example.ui

import com.example.ui.theme.AppColors
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import com.example.ui.components.TabScrollSliderContainer
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cineluna.R
import com.example.utils.AstronomyExtra
import com.example.utils.TranslationHelper
import com.example.utils.ExportHelper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.widget.Toast
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun MethodologyTab(
    lang: TranslationHelper.Language
) {
    val context = LocalContext.current
    var selectedDiagramTab by remember { mutableStateOf(0) } // 0 = Horizon Angles, 1 = Moon-Sun Elongation

    val pdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        uri?.let {
            try {
                val pdfBytes = ExportHelper.generateCalendarComparisonPdfBytes()
                context.contentResolver.openOutputStream(it)?.use { out ->
                    out.write(pdfBytes)
                }
                Toast.makeText(context, "Calendar Comparative Analysis PDF exported successfully!", Toast.LENGTH_LONG).show()
            } catch (e: Exception) {
                Toast.makeText(context, "Export failed: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
            }
        }
    }

    val methodologyListState = rememberLazyListState()

    TabScrollSliderContainer(
        listState = methodologyListState,
        tagPrefix = "methodology_slider"
    ) {
        LazyColumn(
            state = methodologyListState,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(top = 16.dp, bottom = 80.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. HEADER HERO BANNER (Generated scientific illustration)
            item {
                Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                            .background(MaterialTheme.colorScheme.primary)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_moon_methodology),
                            contentDescription = "Astrophysical crescent methodology banner",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, top = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                            modifier = Modifier.size(42.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_cineluna_logo_1791707639754),
                                contentDescription = "CineLuna Logo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "CINELUNA OBSERVATORY",
                                color = MaterialTheme.colorScheme.primary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.5.sp
                            )
                            Text(
                                text = "Topocentric Ephemeris Engine",
                                color = MaterialTheme.colorScheme.onSurface,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "ASTRONOMICAL CALCULATION SCHEME",
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 2.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "How CineLuna Computes Crescent Moon Positions",
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "This application uses topocentric celestial coordinates, calculating solar and lunar orbits relative to your physical terrestrial position based on geodetic latitude, longitude, and elevation. Standard light atmospheric refraction is compensated to guarantee alignment accuracy.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 12.sp,
                            lineHeight = 16.sp
                        )
                    }
                }
            }
        }

        // 2. INTERACTIVE DIAGRAMS SELECTOR (Compose Canvas Custom Drawings)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "INTERACTIVE CELESTIAL SCHEMATICS",
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    // Diagrams switch row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
                            .padding(3.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (selectedDiagramTab == 0) MaterialTheme.colorScheme.primary else Color.Transparent)
                                .clickable { selectedDiagramTab = 0 }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "Horizon Coordinates",
                                color = if (selectedDiagramTab == 0) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (selectedDiagramTab == 1) MaterialTheme.colorScheme.primary else Color.Transparent)
                                .clickable { selectedDiagramTab = 1 }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "Orbit Elongation (L)",
                                color = if (selectedDiagramTab == 1) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Diagram Container
                    val diagramBackground = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    val diagramBorder = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                    val primaryColor = MaterialTheme.colorScheme.primary
                    val onSurfaceVariantColor = MaterialTheme.colorScheme.onSurfaceVariant
                    val onSurfaceColor = MaterialTheme.colorScheme.onSurface
                    val tertiaryColor = MaterialTheme.colorScheme.tertiary
                    
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                            .background(diagramBackground, RoundedCornerShape(12.dp))
                            .border(1.dp, diagramBorder, RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (selectedDiagramTab == 0) {
                            // HORIZON COORDINATES DIAGRAM
                            Canvas(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                                val w = size.width
                                val h = size.height
                                val groundY = h * 0.75f

                                // Draw Ground Horizon
                                drawLine(
                                    color = Color(0xFF475569),
                                    start = Offset(0f, groundY),
                                    end = Offset(w, groundY),
                                    strokeWidth = 3.dp.toPx()
                                )

                                // Draw Zenith Vertical line
                                drawLine(
                                    color = Color(0xFF94A3B8),
                                    start = Offset(w * 0.25f, 0f),
                                    end = Offset(w * 0.25f, groundY),
                                    strokeWidth = 1.dp.toPx(),
                                    cap = StrokeCap.Round
                                )

                                // Draw Sun (Setting below horizon)
                                drawCircle(
                                    color = Color(0xFFEF4444).copy(alpha = 0.4f),
                                    radius = 16.dp.toPx(),
                                    center = Offset(w * 0.8f, groundY + 8.dp.toPx())
                                )
                                drawCircle(
                                    color = Color(0xFFF97316),
                                    radius = 12.dp.toPx(),
                                    center = Offset(w * 0.8f, groundY + 8.dp.toPx())
                                )

                                // Draw Moon (Crescent above horizon)
                                val moonCenter = Offset(w * 0.55f, h * 0.35f)
                                drawCircle(
                                    color = tertiaryColor,
                                    radius = 8.dp.toPx(),
                                    center = moonCenter
                                )

                                // Draw angle lines
                                // Horizon to Moon altitude angle
                                val path = Path().apply {
                                    moveTo(w * 0.25f, groundY)
                                    lineTo(moonCenter.x, moonCenter.y)
                                    lineTo(moonCenter.x, groundY)
                                    close()
                                }
                                drawPath(
                                    path = path,
                                    color = primaryColor.copy(alpha = 0.1f)
                                )

                                drawLine(
                                    color = primaryColor,
                                    start = Offset(w * 0.25f, groundY),
                                    end = moonCenter,
                                    strokeWidth = 2.dp.toPx()
                                )

                                // Label indicators
                                drawCircle(
                                    color = primaryColor,
                                    radius = 3.dp.toPx(),
                                    center = moonCenter
                                )
                            }
                            // Overlay Text label
                            Box(modifier = Modifier.fillMaxSize().padding(10.dp)) {
                                Text("Horizon", color = onSurfaceVariantColor, fontSize = 9.sp, modifier = Modifier.align(Alignment.BottomStart))
                                Text("Altitude Angle (h)\nAbove horizon at sunset", color = primaryColor, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.CenterEnd), textAlign = TextAlign.End)
                                Text("Setting Sun", color = Color(0xFFF97316), fontSize = 9.sp, modifier = Modifier.align(Alignment.BottomEnd))
                                Text("Crescent", color = primaryColor, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.TopCenter))
                            }
                        } else {
                            // ORBITAL ELONGATION DIAGRAM
                            Canvas(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                                val w = size.width
                                val h = size.height
                                val earth = Offset(w * 0.2f, h * 0.5f)
                                val moon = Offset(w * 0.65f, h * 0.25f)
                                val sun = Offset(w * 0.8f, h * 0.75f)

                                // Draw Orbit line
                                drawCircle(
                                    color = diagramBorder,
                                    radius = w * 0.45f,
                                    center = earth,
                                    style = Stroke(width = 1.dp.toPx())
                                )

                                // Draw Earth
                                drawCircle(
                                    color = Color(0xFF3B82F6),
                                    radius = 12.dp.toPx(),
                                    center = earth
                                )

                                // Draw Sun
                                drawCircle(
                                    color = Color(0xFFFBBF24),
                                    radius = 18.dp.toPx(),
                                    center = sun
                                )

                                // Draw Moon
                                drawCircle(
                                    color = tertiaryColor,
                                    radius = 7.dp.toPx(),
                                    center = moon
                                )

                                // Vector lines
                                drawLine(
                                    color = Color(0xFF38BDF8),
                                    start = earth,
                                    end = moon,
                                    strokeWidth = 2.dp.toPx()
                                )
                                drawLine(
                                    color = Color(0xFFF59E0B),
                                    start = earth,
                                    end = sun,
                                    strokeWidth = 1.5.dp.toPx()
                                )

                                // Elongation angle arc indicator
                                drawCircle(
                                    color = primaryColor.copy(alpha = 0.15f),
                                    radius = 40.dp.toPx(),
                                    center = earth
                                )
                            }
                            Box(modifier = Modifier.fillMaxSize().padding(10.dp)) {
                                Text("Observer Earth", color = Color(0xFF3B82F6), fontSize = 9.sp, modifier = Modifier.align(Alignment.BottomStart))
                                Text("Moon Elongation (L)\nSun-Earth-Moon geocentric angle", color = primaryColor, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.TopCenter), textAlign = TextAlign.Center)
                                Text("Sun Light Source", color = Color(0xFFFBBF24), fontSize = 9.sp, modifier = Modifier.align(Alignment.BottomEnd))
                                Text("New Crescent Moon", color = primaryColor, fontSize = 9.sp, modifier = Modifier.align(Alignment.TopEnd))
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = if (selectedDiagramTab == 0) {
                            "Horizon coordinates are crucial for physical crescent search. The Altitude (h) must be high enough above the horizon (typically > 5°) at the instant of sunset, and the Azimuth (A) must be tracked to line up the observer's visual sight line."
                        } else {
                            "Lunar Elongation (L) represents the geocentric angle between the center of the Sun and Moon. If the elongation is less than 7.5° (the Danjon Limit), the thin crescent lacks physical continuity and is totally invisible to the human eye due to light diffraction."
                        },
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 11.sp,
                        lineHeight = 15.sp
                    )
                }
            }
        }

        // 3. AUTHENTIC AL-QURAN VERSES (Holy references for lunar phases)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.MenuBook,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "DIVINE COMMANDMENTS ON MOON PHASES",
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))

                    AstronomyExtra.QURAN_VERSES.forEachIndexed { idx, verse ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(10.dp))
                                .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f), RoundedCornerShape(10.dp))
                                .padding(14.dp)
                        ) {
                            Text(
                                text = verse.arabic,
                                color = MaterialTheme.colorScheme.primary,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Right,
                                modifier = Modifier.fillMaxWidth(),
                                fontFamily = FontFamily.Serif,
                                lineHeight = 28.sp
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = verse.english,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                lineHeight = 16.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = verse.translation,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 11.sp,
                                fontStyle = FontStyle.Italic,
                                lineHeight = 15.sp
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = verse.reference,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = verse.pageReference,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                                    fontSize = 9.sp
                                )
                            }

                            // Recitation player controls
                            val audioUrl = com.example.utils.QuranAudioPlayer.getAudioUrlForRef(verse.reference)
                            if (audioUrl != null) {
                                Spacer(modifier = Modifier.height(10.dp))
                                val currentPlayingUrl by com.example.utils.QuranAudioPlayer.currentPlayingUrl.collectAsState()
                                val playbackState by com.example.utils.QuranAudioPlayer.playbackState.collectAsState()
                                val isThisPlaying = currentPlayingUrl == audioUrl

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.06f))
                                        .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.15f), RoundedCornerShape(8.dp))
                                        .clickable { com.example.utils.QuranAudioPlayer.play(audioUrl) }
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier.size(36.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isThisPlaying && playbackState == com.example.utils.QuranAudioPlayer.PlaybackState.Loading) {
                                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.primary)
                                        } else {
                                            Icon(
                                                imageVector = if (isThisPlaying && playbackState == com.example.utils.QuranAudioPlayer.PlaybackState.Playing) Icons.Default.Stop else Icons.Default.PlayArrow,
                                                contentDescription = "Play/Stop Quran Recitation",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(24.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = com.example.utils.TranslationHelper.get("play_recitation", lang),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = com.example.utils.TranslationHelper.get("reciter_info", lang),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontSize = 10.sp
                                        )
                                    }
                                }
                            }
                        }
                        if (idx < AstronomyExtra.QURAN_VERSES.lastIndex) {
                            Spacer(modifier = Modifier.height(12.dp))
                        }
                    }
                }
            }
        }

        // 4. METHODOLOGY CRITERIA EXPLANATION (Yallop Criterion)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "THE YALLOP VISIBILITY CRITERION",
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "CineLuna applies the internationally recognized Yallop Criterion (1997), which is used by HM Nautical Almanac Office and global astronomical bodies. The visibility parameter Q is defined based on topocentric lunar altitude at sunset and geocentric Sun-Moon elongation. \n\n" +
                                "• Class A: Easily visible to the naked eye.\n" +
                                "• Class B: Visible under perfect atmospheric conditions.\n" +
                                "• Class C: Visible with binoculars or optical aid only.\n" +
                                "• Class D: Only visible with high-power astronomical telescopes.\n" +
                                "• Class E/F: Entirely invisible, either below the horizon or blocked by the Danjon limit.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                        lineHeight = 17.sp
                    )
                }
            }
        }

        // 4.5 HIJRI VS GREGORIAN CALENDAR COMPARATIVE ANALYSIS
        item {
            Card(
                modifier = Modifier.fillMaxWidth().testTag("calendar_comparison_card"),
                colors = CardDefaults.cardColors(containerColor = AppColors.Surface),
                border = BorderStroke(1.dp, AppColors.Border)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    // Header Row
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Compare,
                            contentDescription = null,
                            tint = AppColors.Primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "HIJRI & GREGORIAN COMPARATIVE ANALYSIS",
                            color = AppColors.Primary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            letterSpacing = 1.sp
                        )
                    }
                    
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    Text(
                        text = "To understand lunar calculation, it is essential to contrast the Islamic Hijri calendar with the civil Gregorian calendar. One is governed by synodic lunar cycles, while the other is locked to the Earth's tropical solar orbit around the sun.",
                        color = AppColors.TextSecondary,
                        fontSize = 11.sp,
                        lineHeight = 15.sp
                    )
                    
                    Spacer(modifier = Modifier.height(16.dp))

                    // Column 1: Hijri
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = AppColors.SurfaceVariant.copy(alpha = 0.5f)),
                        border = BorderStroke(1.dp, AppColors.Border)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Brightness3,
                                    contentDescription = null,
                                    tint = AppColors.Primary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "The Islamic Hijri Calendar (Lunar)",
                                    color = AppColors.Primary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "• History & Origin: Formally established in 622 CE by Caliph Umar ibn al-Khattab. Its epoch (Year 1 AH) begins with the Hijrah—the migration of Prophet Muhammad from Mecca to Medina.\n\n" +
                                        "• Mechanics: Based on the synodic lunar cycle (~29.53 days). A year consists of 12 lunar months totaling 354 or 355 days. It is ~11 days shorter than the solar year, causing dates and Islamic holidays to drift backward through seasons in a 33-year cycle.\n\n" +
                                        "• Sighting: Monthly transition relies on the visual observation of the new crescent moon (Hilal) at sunset on the 29th day of each month.",
                                color = AppColors.TextSecondary,
                                fontSize = 11.sp,
                                lineHeight = 15.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Column 2: Gregorian
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.WbSunny,
                                    contentDescription = null,
                                    tint = AppColors.Info,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "The Gregorian Calendar (Solar)",
                                    color = AppColors.Info,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "• History & Origin: Introduced in 1582 CE by Pope Gregory XIII, refining the Julian calendar of Julius Caesar (46 BCE) to fix solar inaccuracies that shifted calendar dates relative to solstices & equinoxes.\n\n" +
                                        "• Mechanics: Aligned to the Earth's tropical solar orbit (~365.2422 days). Features 12 months with fixed lengths of 28 to 31 days. To account for fractional orbits, an extra day is added to February every 4 years (excluding non-400 century years).\n\n" +
                                        "• Tracking: Purely mathematical structure designed to ensure Solstices, Equinoxes, and crop cycles occur at identical calendar dates annually.",
                                color = AppColors.TextSecondary,
                                fontSize = 11.sp,
                                lineHeight = 15.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Comparison Matrix Header
                    Text(
                        text = "COMPARATIVE SYSTEM MATRIX",
                        color = AppColors.TextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        letterSpacing = 0.5.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    // Comparison Matrix Grid
                    val compRows = listOf(
                        Triple("Characteristic", "Hijri Calendar", "Gregorian Calendar"),
                        Triple("Basis", "Lunar Phases", "Solar Orbit"),
                        Triple("Year Length", "354 - 355 Days", "365 - 366 Days"),
                        Triple("Month Length", "29 or 30 Days", "28 to 31 Days"),
                        Triple("Season Locked", "No (drifts ~11 days/yr)", "Yes (locked to sun)"),
                        Triple("Epoch", "622 CE (The Hijrah)", "1 CE (Calculated Birth of Christ)"),
                        Triple("Transition", "At Sunset (Visual Hilal)", "At Midnight (Mathematical)")
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, AppColors.Border, RoundedCornerShape(8.dp))
                            .clip(RoundedCornerShape(8.dp))
                    ) {
                        compRows.forEachIndexed { idx, row ->
                            val isHeader = idx == 0
                            val rowBg = if (isHeader) AppColors.Primary else if (idx % 2 == 1) AppColors.Background else AppColors.Surface
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(rowBg)
                                    .padding(vertical = 8.dp, horizontal = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = row.first,
                                    modifier = Modifier.weight(1f),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isHeader) Color.White else AppColors.TextPrimary
                                )
                                Text(
                                    text = row.second,
                                    modifier = Modifier.weight(1.1f),
                                    fontSize = 10.sp,
                                    fontWeight = if (isHeader) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isHeader) Color.White else AppColors.TextPrimary
                                )
                                Text(
                                    text = row.third,
                                    modifier = Modifier.weight(1.1f),
                                    fontSize = 10.sp,
                                    fontWeight = if (isHeader) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isHeader) Color.White else AppColors.TextPrimary
                                )
                            }
                            if (idx < compRows.lastIndex) {
                                HorizontalDivider(color = AppColors.Border, thickness = 0.5.dp)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Download Action Button
                    Button(
                        onClick = {
                            pdfLauncher.launch("cineluna_hijri_vs_gregorian_analysis.pdf")
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = AppColors.Primary),
                        modifier = Modifier.fillMaxWidth().testTag("download_comparison_pdf_btn"),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.FileDownload,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "DOWNLOAD COMPARATIVE ANALYSIS (PDF)",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp
                            )
                        }
                    }
                }
            }
        }

        // 5. SECURE OFFLINE DATABASE & PRIVACY GUARANTEES
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.3f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Shield,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = TranslationHelper.get("pqc_security", lang),
                            color = MaterialTheme.colorScheme.secondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = TranslationHelper.get("pqc_desc", lang),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = Color(0xFF059669),
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = TranslationHelper.get("patch_status", lang) + ": " + TranslationHelper.get("patch_desc", lang),
                            color = Color(0xFF059669),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
    }
}
