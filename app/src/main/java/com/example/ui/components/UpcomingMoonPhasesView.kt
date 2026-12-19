package com.example.ui.components

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.utils.HijriAstronomyCalculator
import com.example.utils.TranslationHelper
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Data representation of a specific moon phase event in the upcoming calendar.
 */
data class UpcomingMoonPhaseItem(
    val year: Int,
    val month: Int, // 1-based
    val day: Int,
    val dateLabel: String,
    val hijriLabel: String,
    val daysFromToday: Int,
    val phaseName: String,
    val phaseSymbol: String,
    val illumination: Double,
    val ageInDays: Double,
    val isWaxing: Boolean,
    val yallopCode: String,
    val yallopDesc: String,
    val isNextUp: Boolean,
    val isToday: Boolean
)

enum class CalendarLayoutType {
    GRID,
    LIST
}

/**
 * Calendar view highlighting upcoming moon phases in Grid or List layout
 * to complement the existing 30-day illumination chart.
 */
@Composable
fun UpcomingMoonPhasesView(
    selectedYear: Int,
    selectedMonth: Int,
    selectedDay: Int,
    latitude: Double,
    longitude: Double,
    selectedLanguage: TranslationHelper.Language,
    onDateSelected: (year: Int, month: Int, day: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var layoutType by remember { mutableStateOf(CalendarLayoutType.GRID) }
    var filterPhaseType by remember { mutableStateOf("ALL") } // "ALL", "MAJOR", "NEW_MOON", "FULL_MOON"
    var showCalendarExportDialog by remember { mutableStateOf(false) }
    var selectedItemForCalendarExport by remember { mutableStateOf<UpcomingMoonPhaseItem?>(null) }

    // Calculate upcoming moon phase calendar items over the next 35 days
    val upcomingPhases = remember(selectedYear, selectedMonth, selectedDay, latitude, longitude) {
        val calendar = Calendar.getInstance()
        calendar.set(selectedYear, selectedMonth - 1, selectedDay)

        val items = mutableListOf<UpcomingMoonPhaseItem>()
        val sdf = SimpleDateFormat("EEE, MMM dd", Locale.US)

        val todayCal = Calendar.getInstance()
        val todayYear = todayCal.get(Calendar.YEAR)
        val todayMonth = todayCal.get(Calendar.MONTH) + 1
        val todayDay = todayCal.get(Calendar.DAY_OF_MONTH)

        var nextUpFound = false

        for (offset in 0 until 35) {
            val y = calendar.get(Calendar.YEAR)
            val m = calendar.get(Calendar.MONTH) + 1
            val d = calendar.get(Calendar.DAY_OF_MONTH)

            val isToday = (y == todayYear && m == todayMonth && d == todayDay)
            val hDate = HijriAstronomyCalculator.getTabularHijriDate(y, m, d)
            val pos = HijriAstronomyCalculator.calculateMoonPositionAtSunset(y, m, d, latitude, longitude)

            val age = pos.moonAgeHours / 24.0
            val illum = pos.illumination.coerceIn(0.0, 100.0)

            // Determine Phase Name & Category
            val (phaseName, symbol, isWaxing) = when {
                age < 1.5 || age > 28.0 -> Triple("New Moon", "🌑", true)
                age in 1.5..6.8 -> Triple("Waxing Crescent", "🌒", true)
                age in 6.8..8.2 -> Triple("First Quarter", "🌓", true)
                age in 8.2..13.8 -> Triple("Waxing Gibbous", "🌔", true)
                age in 13.8..16.0 -> Triple("Full Moon", "🌕", false)
                age in 16.0..21.2 -> Triple("Waning Gibbous", "🌖", false)
                age in 21.2..22.8 -> Triple("Third Quarter", "🌗", false)
                else -> Triple("Waning Crescent", "🌘", false)
            }

            val dateStr = sdf.format(calendar.time)
            val hijriStr = "${hDate.day} ${hDate.monthName.take(4)}"

            val isNextUpcoming = !nextUpFound && offset >= 0 && (phaseName == "New Moon" || phaseName == "Waxing Crescent" || phaseName == "Full Moon")
            if (isNextUpcoming) {
                nextUpFound = true
            }

            items.add(
                UpcomingMoonPhaseItem(
                    year = y,
                    month = m,
                    day = d,
                    dateLabel = dateStr,
                    hijriLabel = hijriStr,
                    daysFromToday = offset,
                    phaseName = phaseName,
                    phaseSymbol = symbol,
                    illumination = illum,
                    ageInDays = age,
                    isWaxing = isWaxing,
                    yallopCode = pos.visibilityCode,
                    yallopDesc = pos.visibilityDescription,
                    isNextUp = isNextUpcoming,
                    isToday = isToday
                )
            )

            calendar.add(Calendar.DAY_OF_MONTH, 1)
        }

        items
    }

    // Filter items if specific category requested
    val filteredItems = remember(upcomingPhases, filterPhaseType) {
        when (filterPhaseType) {
            "MAJOR" -> upcomingPhases.filter {
                it.phaseName in listOf("New Moon", "First Quarter", "Full Moon", "Third Quarter") || it.isNextUp
            }
            "NEW_MOON" -> upcomingPhases.filter { it.phaseName == "New Moon" || it.phaseName == "Waxing Crescent" }
            "FULL_MOON" -> upcomingPhases.filter { it.phaseName == "Full Moon" }
            else -> upcomingPhases
        }
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("upcoming_moon_phases_calendar"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
        ),
        border = BorderStroke(
            1.dp,
            Brush.linearGradient(
                listOf(
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                    Color(0xFF38BDF8).copy(alpha = 0.3f)
                )
            )
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CalendarMonth,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column {
                        Text(
                            text = "UPCOMING MOON PHASES",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary,
                            letterSpacing = 1.1.sp
                        )
                        Text(
                            text = "30-day lunar calendar & visibility milestones",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = { showCalendarExportDialog = true },
                        modifier = Modifier.testTag("export_upcoming_lunar_phases_calendar_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.CalendarToday,
                            contentDescription = "Export Upcoming Lunar Events to Native Calendar",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    // Layout Switcher Toggle (Grid vs List)
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    ) {
                    Row(
                        modifier = Modifier.padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        IconButton(
                            onClick = { layoutType = CalendarLayoutType.GRID },
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(if (layoutType == CalendarLayoutType.GRID) MaterialTheme.colorScheme.primary else Color.Transparent)
                                .testTag("calendar_layout_grid_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.GridView,
                                contentDescription = "Grid Layout",
                                tint = if (layoutType == CalendarLayoutType.GRID) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        IconButton(
                            onClick = { layoutType = CalendarLayoutType.LIST },
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(if (layoutType == CalendarLayoutType.LIST) MaterialTheme.colorScheme.primary else Color.Transparent)
                                .testTag("calendar_layout_list_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.List,
                                contentDescription = "List Layout",
                                tint = if (layoutType == CalendarLayoutType.LIST) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

            // Category Filter Chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(
                    "ALL" to "All Days",
                    "MAJOR" to "Major Phases",
                    "NEW_MOON" to "New Moon / Crescent",
                    "FULL_MOON" to "Full Moon"
                ).forEach { (key, label) ->
                    val isSelected = (filterPhaseType == key)
                    FilterChip(
                        selected = isSelected,
                        onClick = { filterPhaseType = key },
                        label = { Text(label, fontSize = 11.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium) },
                        leadingIcon = if (isSelected) {
                            { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(12.dp)) }
                        } else null,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.testTag("phase_filter_chip_${key.lowercase()}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Render Items in Selected Layout
            AnimatedContent(
                targetState = layoutType,
                label = "calendar_layout_transition"
            ) { targetLayout ->
                when (targetLayout) {
                    CalendarLayoutType.GRID -> {
                        // Responsive 2-column grid container for upcoming phases
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            filteredItems.chunked(2).forEach { rowItems ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    rowItems.forEach { item ->
                                        Box(modifier = Modifier.weight(1f)) {
                                            PhaseCardGridItem(
                                                item = item,
                                                onClick = { onDateSelected(item.year, item.month, item.day) }
                                            )
                                        }
                                    }
                                    if (rowItems.size == 1) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }

                    CalendarLayoutType.LIST -> {
                        // Chronological vertical list view
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            filteredItems.forEach { item ->
                                PhaseCardListItem(
                                    item = item,
                                    onClick = { onDateSelected(item.year, item.month, item.day) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCalendarExportDialog) {
        val milestones = remember(upcomingPhases) {
            upcomingPhases.filter { it.phaseName in listOf("New Moon", "First Quarter", "Full Moon", "Third Quarter") || it.isNextUp }
                .take(6)
                .map { item ->
                    val cal = Calendar.getInstance().apply {
                        set(item.year, item.month - 1, item.day, 20, 0)
                    }
                    com.example.data.service.UpcomingPhaseMilestone(
                        phaseName = item.phaseName,
                        phaseEmoji = item.phaseSymbol,
                        targetTimestampMillis = cal.timeInMillis,
                        dateFormatted = item.dateLabel,
                        description = "CineLuna lunar milestone • ${item.hijriLabel} • ${item.yallopDesc}"
                    )
                }
        }

        BatchLunarCalendarExportDialog(
            notes = emptyList(),
            upcomingMilestones = milestones,
            onDismissRequest = { showCalendarExportDialog = false }
        )
    }

    if (selectedItemForCalendarExport != null) {
        val item = selectedItemForCalendarExport!!
        val cal = remember(item) {
            Calendar.getInstance().apply {
                set(item.year, item.month - 1, item.day, 20, 0)
            }
        }
        val exportItem = remember(item) {
            com.example.utils.LunarCalendarExportItem(
                title = "${item.phaseSymbol} ${item.phaseName} • Lunar Milestone",
                description = "🌙 CINELUNA LUNAR EVENT\n• Date: ${item.dateLabel}\n• Hijri: ${item.hijriLabel}\n• Phase: ${item.phaseSymbol} ${item.phaseName}\n• Illumination: ${String.format(Locale.US, "%.1f%%", item.illumination)}\n• Moon Age: ${String.format(Locale.US, "%.1f days", item.ageInDays)}\n• Visibility: ${item.yallopDesc}\n\nExported from CineLuna Lunar & Astronomical Suite",
                startMillis = cal.timeInMillis,
                endMillis = cal.timeInMillis + (2 * 3600000L),
                isAllDay = false,
                location = "Observation Site",
                reminderMinutes = 1440,
                lunarPhaseName = item.phaseName,
                lunarPhaseEmoji = item.phaseSymbol,
                illumination = item.illumination
            )
        }

        LunarCalendarExportDialog(
            item = exportItem,
            onDismissRequest = { selectedItemForCalendarExport = null }
        )
    }
}

/**
 * Grid layout item card for individual upcoming moon phase date.
 */
@Composable
fun PhaseCardGridItem(
    item: UpcomingMoonPhaseItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cyanColor = Color(0xFF38BDF8)
    val goldColor = Color(0xFFF59E0B)

    val codeColor = when (item.yallopCode) {
        "A" -> Color(0xFF10B981) // Emerald
        "B" -> cyanColor
        "C" -> goldColor
        "D" -> Color(0xFFEC4899) // Pink
        else -> MaterialTheme.colorScheme.outline
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (item.isToday) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (item.isNextUp || item.isToday) 1.5.dp else 1.dp,
            color = when {
                item.isNextUp -> goldColor
                item.isToday -> MaterialTheme.colorScheme.primary
                else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.18f)
            }
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("phase_card_grid_${item.day}")
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = item.dateLabel,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (item.isNextUp) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = goldColor.copy(alpha = 0.2f),
                        border = BorderStroke(1.dp, goldColor)
                    ) {
                        Text(
                            text = "NEXT UP",
                            fontSize = 8.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = goldColor,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                        )
                    }
                } else if (item.isToday) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                    ) {
                        Text(
                            text = "TODAY",
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                        )
                    }
                } else {
                    Text(
                        text = if (item.daysFromToday == 0) "Today" else "+${item.daysFromToday}d",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Vector Canvas Graphic for Moon Phase
                MoonPhaseCanvasIcon(
                    illumination = item.illumination,
                    isWaxing = item.isWaxing,
                    modifier = Modifier.size(36.dp)
                )

                Column {
                    Text(
                        text = item.phaseName,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = cyanColor
                    )
                    Text(
                        text = item.hijriLabel,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.12f))

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Illumination",
                        fontSize = 9.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${String.format(Locale.US, "%.1f", item.illumination)}%",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = codeColor.copy(alpha = 0.15f),
                    border = BorderStroke(1.dp, codeColor.copy(alpha = 0.3f))
                ) {
                    Text(
                        text = "Class ${item.yallopCode}",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = codeColor,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                    )
                }
            }
        }
    }
}

/**
 * List layout item card for chronological timeline view of upcoming moon phase date.
 */
@Composable
fun PhaseCardListItem(
    item: UpcomingMoonPhaseItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cyanColor = Color(0xFF38BDF8)
    val goldColor = Color(0xFFF59E0B)

    val codeColor = when (item.yallopCode) {
        "A" -> Color(0xFF10B981)
        "B" -> cyanColor
        "C" -> goldColor
        "D" -> Color(0xFFEC4899)
        else -> MaterialTheme.colorScheme.outline
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (item.isToday) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (item.isNextUp || item.isToday) 1.5.dp else 1.dp,
            color = when {
                item.isNextUp -> goldColor
                item.isToday -> MaterialTheme.colorScheme.primary
                else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.18f)
            }
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("phase_card_list_${item.day}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MoonPhaseCanvasIcon(
                    illumination = item.illumination,
                    isWaxing = item.isWaxing,
                    modifier = Modifier.size(40.dp)
                )

                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = item.phaseName,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = cyanColor
                        )

                        Spacer(modifier = Modifier.width(6.dp))

                        if (item.isNextUp) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = goldColor.copy(alpha = 0.2f),
                                border = BorderStroke(1.dp, goldColor)
                            ) {
                                Text(
                                    text = "NEXT UP",
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = goldColor,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = "${item.dateLabel} • ${item.hijriLabel}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${String.format(Locale.US, "%.1f", item.illumination)}%",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(2.dp))

                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = codeColor.copy(alpha = 0.15f),
                    border = BorderStroke(1.dp, codeColor.copy(alpha = 0.3f))
                ) {
                    Text(
                        text = "Class ${item.yallopCode}",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = codeColor,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

/**
 * Custom Canvas painter that renders a realistic vector moon phase icon
 * based on illumination percentage and waxing/waning state.
 */
@Composable
fun MoonPhaseCanvasIcon(
    illumination: Double,
    isWaxing: Boolean,
    modifier: Modifier = Modifier
) {
    val darkColor = Color(0xFF1E293B)
    val lightColor = Color(0xFFF1F5F9)
    val cyanGlow = Color(0xFF38BDF8)

    Canvas(modifier = modifier) {
        val radius = size.minDimension / 2f
        val center = Offset(size.width / 2f, size.height / 2f)

        // 1. Base Dark Moon Sphere (Shadow side)
        drawCircle(
            color = darkColor,
            radius = radius,
            center = center
        )

        // Subtle dark crater details
        drawCircle(color = Color.Black.copy(alpha = 0.25f), radius = radius * 0.2f, center = Offset(center.x - radius * 0.3f, center.y - radius * 0.2f))
        drawCircle(color = Color.Black.copy(alpha = 0.25f), radius = radius * 0.15f, center = Offset(center.x + radius * 0.25f, center.y + radius * 0.3f))

        // 2. Draw Illuminated Crescent / Gibbous / Full Sphere
        val illumFactor = (illumination / 100.0).coerceIn(0.0, 1.0).toFloat()

        if (illumFactor > 0.01f) {
            if (illumFactor >= 0.99f) {
                drawCircle(color = lightColor, radius = radius, center = center)
                drawCircle(
                    color = cyanGlow.copy(alpha = 0.3f),
                    radius = radius * 1.15f,
                    center = center,
                    style = Stroke(2.dp.toPx())
                )
            } else {
                val litPath = buildIlluminatedMoonPath(
                    center = center,
                    radius = radius,
                    fraction = illumFactor,
                    isWaxing = isWaxing
                )
                drawPath(
                    path = litPath,
                    color = lightColor
                )
            }
        }

        // Outer rim border
        drawCircle(
            color = Color.White.copy(alpha = 0.3f),
            radius = radius,
            center = center,
            style = Stroke(width = 1.dp.toPx())
        )
    }
}
