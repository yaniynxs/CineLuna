package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.utils.HijriAstronomyCalculator
import com.example.utils.TranslationHelper
import java.text.DateFormatSymbols
import java.util.Calendar
import java.util.Locale

data class LunarCalendarDay(
    val dayOfMonth: Int,
    val monthZeroBased: Int,
    val year: Int,
    val isCurrentMonth: Boolean,
    val isToday: Boolean,
    val hijriDayStr: String,
    val moonPosition: HijriAstronomyCalculator.MoonPosition?
)

/**
 * Interactive Calendar View that highlights moon phases and visibility classes throughout the year.
 * Allows users to tap on dates to inspect predicted crescent visibility details.
 */
@Composable
fun LunarYearCalendarView(
    currentSelectedYear: Int,
    currentSelectedMonth: Int,
    currentSelectedDay: Int,
    latitude: Double,
    longitude: Double,
    selectedLanguage: TranslationHelper.Language,
    onDateSelected: (year: Int, month: Int, day: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var displayYear by remember(currentSelectedYear) { mutableStateOf(currentSelectedYear) }
    var displayMonth by remember(currentSelectedMonth) { mutableStateOf(currentSelectedMonth) } // 1-based (1..12)
    var activeInspectedDay by remember { mutableStateOf<LunarCalendarDay?>(null) }

    val monthNames = remember {
        DateFormatSymbols(Locale.getDefault()).shortMonths.take(12)
    }

    val daysOfWeek = remember {
        listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
    }

    // Calculate days matrix for selected displayYear & displayMonth
    val calendarDays = remember(displayYear, displayMonth, latitude, longitude) {
        val daysList = mutableListOf<LunarCalendarDay>()
        val cal = Calendar.getInstance()
        cal.set(displayYear, displayMonth - 1, 1)

        val firstDayOfWeek = cal.get(Calendar.DAY_OF_WEEK) - 1 // 0 = Sun, 1 = Mon ...
        val maxDaysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)

        val todayCal = Calendar.getInstance()
        val todayYear = todayCal.get(Calendar.YEAR)
        val todayMonth = todayCal.get(Calendar.MONTH) + 1
        val todayDay = todayCal.get(Calendar.DAY_OF_MONTH)

        // Blank padding for previous month days
        for (i in 0 until firstDayOfWeek) {
            daysList.add(
                LunarCalendarDay(
                    dayOfMonth = 0,
                    monthZeroBased = displayMonth - 1,
                    year = displayYear,
                    isCurrentMonth = false,
                    isToday = false,
                    hijriDayStr = "",
                    moonPosition = null
                )
            )
        }

        // Active month days
        for (day in 1..maxDaysInMonth) {
            val isToday = (displayYear == todayYear && displayMonth == todayMonth && day == todayDay)
            val hDate = HijriAstronomyCalculator.getTabularHijriDate(displayYear, displayMonth, day)
            val pos = HijriAstronomyCalculator.calculateMoonPositionAtSunset(
                displayYear,
                displayMonth,
                day,
                latitude,
                longitude
            )

            val shortHijri = "${hDate.day} ${hDate.monthName.take(3)}"

            daysList.add(
                LunarCalendarDay(
                    dayOfMonth = day,
                    monthZeroBased = displayMonth - 1,
                    year = displayYear,
                    isCurrentMonth = true,
                    isToday = isToday,
                    hijriDayStr = shortHijri,
                    moonPosition = pos
                )
            )
        }

        daysList
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("lunar_year_calendar_view")
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                        MaterialTheme.colorScheme.tertiary.copy(alpha = 0.2f)
                    )
                ),
                shape = RoundedCornerShape(16.dp)
            ),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth()
        ) {
            // Title Header & Year Navigation Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.CalendarMonth,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "LUNAR YEAR CALENDAR",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            letterSpacing = 1.2.sp
                        )
                        Text(
                            text = "Tap dates to inspect moon visibility predictions",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Year Navigation (< 2026 >)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = { displayYear = (displayYear - 1).coerceAtLeast(1926) },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ChevronLeft,
                            contentDescription = "Previous Year",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Text(
                        text = "$displayYear",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    IconButton(
                        onClick = { displayYear = (displayYear + 1).coerceAtMost(2126) },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = "Next Year",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Month Selector Bar (Horizontal scroll chip row: Jan..Dec)
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                itemsIndexed(monthNames) { index, mName ->
                    val mIndex = index + 1
                    val isSelected = (mIndex == displayMonth)

                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .clickable { displayMonth = mIndex }
                            .testTag("calendar_month_chip_${mName.lowercase()}"),
                        shape = RoundedCornerShape(20.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                        )
                    ) {
                        Text(
                            text = mName,
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Visibility Legend
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LegendChip("Class A (Easy)", Color(0xFF10B981))
                LegendChip("Class B (Perfect)", Color(0xFF3B82F6))
                LegendChip("Class C (Optics)", Color(0xFFF59E0B))
                LegendChip("Class D/E (Dim)", Color(0xFFEF4444))
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Day Headers Row (Sun Mon Tue Wed Thu Fri Sat)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                daysOfWeek.forEach { dayName ->
                    Text(
                        text = dayName,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Calendar Grid Matrix
            LazyVerticalGrid(
                columns = GridCells.Fixed(7),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(calendarDays) { day ->
                    if (!day.isCurrentMonth) {
                        Box(modifier = Modifier.aspectRatio(1f))
                    } else {
                        val visCode = day.moonPosition?.visibilityCode ?: "F"
                        val (badgeBg, textColor) = when (visCode) {
                            "A" -> Pair(Color(0xFF10B981).copy(alpha = 0.25f), Color(0xFF10B981))
                            "B" -> Pair(Color(0xFF3B82F6).copy(alpha = 0.25f), Color(0xFF60A5FA))
                            "C" -> Pair(Color(0xFFF59E0B).copy(alpha = 0.25f), Color(0xFFFBBF24))
                            "D" -> Pair(Color(0xFFF97316).copy(alpha = 0.25f), Color(0xFFFB923C))
                            else -> Pair(Color(0xFFEF4444).copy(alpha = 0.15f), Color(0xFFF87171))
                        }

                        val isAppSelectedDate = (day.dayOfMonth == currentSelectedDay &&
                                displayMonth == currentSelectedMonth &&
                                displayYear == currentSelectedYear)

                        Surface(
                            modifier = Modifier
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { activeInspectedDay = day }
                                .testTag("calendar_day_cell_${day.dayOfMonth}"),
                            shape = RoundedCornerShape(8.dp),
                            color = if (isAppSelectedDate) MaterialTheme.colorScheme.primaryContainer else badgeBg,
                            border = BorderStroke(
                                width = if (isAppSelectedDate || day.isToday) 2.dp else 1.dp,
                                color = if (isAppSelectedDate) MaterialTheme.colorScheme.primary
                                else if (day.isToday) Color(0xFFF59E0B)
                                else textColor.copy(alpha = 0.3f)
                            )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(2.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                // Gregorian Day Number
                                Text(
                                    text = "${day.dayOfMonth}",
                                    fontSize = 11.sp,
                                    fontWeight = if (isAppSelectedDate || day.isToday) FontWeight.ExtraBold else FontWeight.Bold,
                                    color = if (isAppSelectedDate) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                )

                                // Moon Illumination Mini Indicator
                                day.moonPosition?.let { pos ->
                                    val phaseIcon = when {
                                        pos.illumination < 5.0 -> "🌑"
                                        pos.illumination < 40.0 -> "🌙"
                                        pos.illumination < 60.0 -> "🌓"
                                        pos.illumination < 90.0 -> "🌔"
                                        else -> "🌕"
                                    }
                                    Text(
                                        text = phaseIcon,
                                        fontSize = 9.sp
                                    )
                                }

                                // Visibility Class Badge (A/B/C/D)
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(textColor)
                                        .padding(horizontal = 3.dp, vertical = 1.dp)
                                ) {
                                    Text(
                                        text = visCode,
                                        fontSize = 7.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Tapped Date Prediction Details Dialog
    activeInspectedDay?.let { inspectedDay ->
        LunarDateDetailsDialog(
            day = inspectedDay,
            selectedLanguage = selectedLanguage,
            onDismiss = { activeInspectedDay = null },
            onApplyAsActiveDate = {
                onDateSelected(inspectedDay.year, inspectedDay.monthZeroBased + 1, inspectedDay.dayOfMonth)
                activeInspectedDay = null
            }
        )
    }
}

@Composable
private fun LegendChip(text: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = text,
            fontSize = 9.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun LunarDateDetailsDialog(
    day: LunarCalendarDay,
    selectedLanguage: TranslationHelper.Language,
    onDismiss: () -> Unit,
    onApplyAsActiveDate: () -> Unit
) {
    val pos = day.moonPosition
    val dateFormatted = remember(day) {
        String.format(Locale.US, "%04d-%02d-%02d", day.year, day.monthZeroBased + 1, day.dayOfMonth)
    }
    val hijriStr = remember(day) {
        HijriAstronomyCalculator.gregorianToHijri(day.year, day.monthZeroBased + 1, day.dayOfMonth)
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .testTag("lunar_date_details_dialog")
                .border(
                    1.dp,
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                    RoundedCornerShape(20.dp)
                ),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .fillMaxWidth()
            ) {
                // Dialog Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Bedtime,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = dateFormatted,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = hijriStr,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                pos?.let { moon ->
                    // Visibility Class Banner
                    val (badgeColor, labelText) = when (moon.visibilityCode) {
                        "A" -> Pair(Color(0xFF10B981), "CLASS A - Easily Visible")
                        "B" -> Pair(Color(0xFF3B82F6), "CLASS B - Visible Under Perfect Conditions")
                        "C" -> Pair(Color(0xFFF59E0B), "CLASS C - Optical Aid May Be Needed")
                        "D" -> Pair(Color(0xFFF97316), "CLASS D - Optical Aid Strictly Required")
                        else -> Pair(Color(0xFFEF4444), "CLASS E/F - Not Visible / Below Horizon")
                    }

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = badgeColor.copy(alpha = 0.15f),
                        border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.4f))
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = labelText,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = badgeColor,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = moon.visibilityDescription,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Key Specs Grid (2x2)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SpecBox(
                            label = "Illumination",
                            value = "${String.format(Locale.US, "%.1f", moon.illumination)}%",
                            subtext = "Age: ${String.format(Locale.US, "%.1f", moon.moonAgeHours)}h",
                            modifier = Modifier.weight(1f)
                        )
                        SpecBox(
                            label = "Altitude",
                            value = "${String.format(Locale.US, "%.2f", moon.altitude)}°",
                            subtext = if (moon.altitude > 0) "Above Horizon" else "Below Horizon",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SpecBox(
                            label = "Lag Time",
                            value = "${moon.lagTimeMinutes} min",
                            subtext = "Moonset - Sunset",
                            modifier = Modifier.weight(1f)
                        )
                        SpecBox(
                            label = "Elongation",
                            value = "${String.format(Locale.US, "%.2f", moon.elongation)}°",
                            subtext = "Moon-Sun Angle",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Sunset/Moonset row
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                    ) {
                        Row(
                            modifier = Modifier
                                .padding(10.dp)
                                .fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceAround,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Sunset: ${moon.sunsetTimeStr}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "|",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.outline
                            )
                            Text(
                                text = "Moonset: ${moon.moonsetTimeStr}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Dialog Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Close", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Button(
                        onClick = onApplyAsActiveDate,
                        modifier = Modifier.testTag("set_active_date_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Set as App Date", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun SpecBox(
    label: String,
    value: String,
    subtext: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(
                text = label.uppercase(),
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.tertiary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtext,
                fontSize = 9.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
