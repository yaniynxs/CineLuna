package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Nightlight
import androidx.compose.material.icons.outlined.Today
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
import com.example.ui.theme.AppColors
import com.example.utils.HijriDateCalculator
import java.util.Calendar

/**
 * Gregorian to Hijri Date Calculator Card.
 * Converts Gregorian dates to Islamic Hijri dates in real-time, displays detailed
 * calendrical information, sacred month status, special Islamic occasions,
 * and allows users to convert the current date or any custom Gregorian date.
 */
@Composable
fun GregorianHijriCalculatorCard(
    currentYear: Int,
    currentMonth: Int,
    currentDay: Int,
    onDateChanged: (year: Int, month: Int, day: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedYear by remember(currentYear) { mutableIntStateOf(currentYear) }
    var selectedMonth by remember(currentMonth) { mutableIntStateOf(currentMonth) }
    var selectedDay by remember(currentDay) { mutableIntStateOf(currentDay) }

    var showDetails by remember { mutableStateOf(false) }
    var showHolidaysDialog by remember { mutableStateOf(false) }

    // Calculate Hijri Date using the Calculator Utility
    val conversionResult = remember(selectedYear, selectedMonth, selectedDay) {
        HijriDateCalculator.convertGregorianDate(selectedYear, selectedMonth, selectedDay)
    }

    // Current Date calculated for comparison
    val todayResult = remember {
        HijriDateCalculator.convertCurrentDate()
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("gregorian_hijri_calculator_card")
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        AppColors.MoonGold.copy(alpha = 0.6f),
                        Color(0xFF818CF8).copy(alpha = 0.35f)
                    )
                ),
                shape = RoundedCornerShape(16.dp)
            ),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column(
            modifier = Modifier
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF0F172A), // Dark Slate 900
                            Color(0xFF1E293B), // Dark Slate 800
                            Color(0xFF0F172A)
                        )
                    )
                )
                .padding(18.dp)
        ) {
            // Header Row: Calculator Icon + Title + Live Today Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .background(
                                color = AppColors.MoonGold.copy(alpha = 0.15f),
                                shape = RoundedCornerShape(8.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Calculate,
                            contentDescription = "Hijri Date Calculator",
                            tint = AppColors.MoonGold,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Column {
                        Text(
                            text = "GREGORIAN ➔ HIJRI CALCULATOR",
                            color = AppColors.MoonGold,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.2.sp
                        )
                        Text(
                            text = "Islamic Date Converter",
                            color = Color(0xFFE2E8F0),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                // Reset / Today Pill Button
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = if (conversionResult.isToday) {
                        AppColors.Success.copy(alpha = 0.2f)
                    } else {
                        Color.White.copy(alpha = 0.1f)
                    },
                    border = BorderStroke(
                        1.dp,
                        if (conversionResult.isToday) AppColors.Success.copy(alpha = 0.6f) else Color.White.copy(alpha = 0.2f)
                    ),
                    modifier = Modifier
                        .clickable {
                            val today = Calendar.getInstance()
                            val y = today.get(Calendar.YEAR)
                            val m = today.get(Calendar.MONTH) + 1
                            val d = today.get(Calendar.DAY_OF_MONTH)
                            selectedYear = y
                            selectedMonth = m
                            selectedDay = d
                            onDateChanged(y, m, d)
                        }
                        .testTag("calculator_reset_today_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Today,
                            contentDescription = "Today",
                            tint = if (conversionResult.isToday) AppColors.Success else Color(0xFFCBD5E1),
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = if (conversionResult.isToday) "Today (Live)" else "Reset Today",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (conversionResult.isToday) AppColors.Success else Color(0xFFCBD5E1)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Primary Hijri Conversion Output Box
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF090E1A))
                    .border(1.dp, Color(0xFF334155), RoundedCornerShape(12.dp))
                    .padding(16.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Arabic Calligraphic Representation
                    Text(
                        text = conversionResult.hijriFormattedAr,
                        color = AppColors.MoonGold,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        lineHeight = 28.sp
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    // English Transliterated Representation
                    Text(
                        text = conversionResult.hijriFormatted,
                        color = Color.White,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center,
                        letterSpacing = 0.3.sp
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    // Day of Week & Gregorian Date Subtitle
                    Text(
                        text = "${conversionResult.gregorianDayOfWeek} (${conversionResult.dayOfWeekAr}) • ${conversionResult.gregorianFormatted}",
                        color = Color(0xFF94A3B8),
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Badges Row: Sacred Month / Special Occasion / Moon Phase
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Moon Phase Tag
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color(0xFF1E293B),
                            border = BorderStroke(1.dp, Color(0xFF475569))
                        ) {
                            Text(
                                text = "${conversionResult.moonPhaseEmoji} ${conversionResult.moonPhaseName}",
                                color = Color(0xFFF1F5F9),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }

                        if (conversionResult.isSacredMonth) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = Color(0xFF14532D), // Green 900
                                border = BorderStroke(1.dp, Color(0xFF22C55E))
                            ) {
                                Text(
                                    text = "🕌 Sacred Month",
                                    color = Color(0xFF86EFAC),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        conversionResult.specialOccasion?.let { occasion ->
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = Color(0xFF581C87), // Purple 900
                                border = BorderStroke(1.dp, Color(0xFFA855F7))
                            ) {
                                Text(
                                    text = "✨ $occasion",
                                    color = Color(0xFFE9D5FF),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Gregorian Date Interactive Adjustment Steppers
            Text(
                text = "CONVERT GREGORIAN DATE",
                color = Color(0xFF94A3B8),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Day Stepper
                DateStepperItem(
                    label = "DAY",
                    value = selectedDay.toString(),
                    onDecrement = {
                        val cal = Calendar.getInstance().apply {
                            set(selectedYear, selectedMonth - 1, selectedDay)
                            add(Calendar.DAY_OF_MONTH, -1)
                        }
                        val ny = cal.get(Calendar.YEAR).coerceIn(1900, 2150)
                        val nm = cal.get(Calendar.MONTH) + 1
                        val nd = cal.get(Calendar.DAY_OF_MONTH)
                        selectedYear = ny
                        selectedMonth = nm
                        selectedDay = nd
                        onDateChanged(ny, nm, nd)
                    },
                    onIncrement = {
                        val cal = Calendar.getInstance().apply {
                            set(selectedYear, selectedMonth - 1, selectedDay)
                            add(Calendar.DAY_OF_MONTH, 1)
                        }
                        val ny = cal.get(Calendar.YEAR).coerceIn(1900, 2150)
                        val nm = cal.get(Calendar.MONTH) + 1
                        val nd = cal.get(Calendar.DAY_OF_MONTH)
                        selectedYear = ny
                        selectedMonth = nm
                        selectedDay = nd
                        onDateChanged(ny, nm, nd)
                    },
                    modifier = Modifier.weight(1f),
                    testTagPrefix = "calculator_day"
                )

                // Month Stepper
                val monthShortNames = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
                val currentMonthLabel = monthShortNames.getOrElse(selectedMonth - 1) { selectedMonth.toString() }

                DateStepperItem(
                    label = "MONTH",
                    value = currentMonthLabel,
                    onDecrement = {
                        val cal = Calendar.getInstance().apply {
                            set(selectedYear, selectedMonth - 1, selectedDay)
                            add(Calendar.MONTH, -1)
                        }
                        val ny = cal.get(Calendar.YEAR).coerceIn(1900, 2150)
                        val nm = cal.get(Calendar.MONTH) + 1
                        val nd = cal.get(Calendar.DAY_OF_MONTH)
                        selectedYear = ny
                        selectedMonth = nm
                        selectedDay = nd
                        onDateChanged(ny, nm, nd)
                    },
                    onIncrement = {
                        val cal = Calendar.getInstance().apply {
                            set(selectedYear, selectedMonth - 1, selectedDay)
                            add(Calendar.MONTH, 1)
                        }
                        val ny = cal.get(Calendar.YEAR).coerceIn(1900, 2150)
                        val nm = cal.get(Calendar.MONTH) + 1
                        val nd = cal.get(Calendar.DAY_OF_MONTH)
                        selectedYear = ny
                        selectedMonth = nm
                        selectedDay = nd
                        onDateChanged(ny, nm, nd)
                    },
                    modifier = Modifier.weight(1.2f),
                    testTagPrefix = "calculator_month"
                )

                // Year Stepper
                DateStepperItem(
                    label = "YEAR",
                    value = selectedYear.toString(),
                    onDecrement = {
                        val ny = (selectedYear - 1).coerceIn(1900, 2150)
                        selectedYear = ny
                        onDateChanged(ny, selectedMonth, selectedDay)
                    },
                    onIncrement = {
                        val ny = (selectedYear + 1).coerceIn(1900, 2150)
                        selectedYear = ny
                        onDateChanged(ny, selectedMonth, selectedDay)
                    },
                    modifier = Modifier.weight(1.2f),
                    testTagPrefix = "calculator_year"
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Quick Jump Preset Chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(
                    Triple("-7 Days", -7, "day"),
                    Triple("+7 Days", 7, "day"),
                    Triple("Ramadan", 0, "ramadan"),
                    Triple("Next Year", 1, "year")
                ).forEach { (title, offset, type) ->
                    Text(
                        text = title,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFFCBD5E1),
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color.White.copy(alpha = 0.07f))
                            .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(6.dp))
                            .clickable {
                                val cal = Calendar.getInstance().apply {
                                    set(selectedYear, selectedMonth - 1, selectedDay)
                                }
                                when (type) {
                                    "day" -> cal.add(Calendar.DAY_OF_MONTH, offset)
                                    "year" -> cal.add(Calendar.YEAR, offset)
                                    "ramadan" -> {
                                        // Approximate upcoming Ramadan
                                        cal.set(2026, Calendar.FEBRUARY, 17)
                                    }
                                }
                                val ny = cal.get(Calendar.YEAR).coerceIn(1900, 2150)
                                val nm = cal.get(Calendar.MONTH) + 1
                                val nd = cal.get(Calendar.DAY_OF_MONTH)
                                selectedYear = ny
                                selectedMonth = nm
                                selectedDay = nd
                                onDateChanged(ny, nm, nd)
                            }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                            .testTag("calculator_preset_${title.replace(" ", "_").lowercase()}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Expandable Astronomical & Calendrical Details Toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { showDetails = !showDetails }
                    .padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = "Details",
                        tint = AppColors.MoonGold,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = if (showDetails) "Hide Astronomical Details" else "View Astronomical & Calendrical Details",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = AppColors.MoonGold
                    )
                }

                Icon(
                    imageVector = if (showDetails) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = AppColors.MoonGold,
                    modifier = Modifier.size(16.dp)
                )
            }

            AnimatedVisibility(
                visible = showDetails,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF090E1A))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DetailRowItem(
                        label = "Julian Day Number (JD):",
                        value = String.format(java.util.Locale.US, "%.2f", conversionResult.julianDay)
                    )
                    DetailRowItem(
                        label = "Hijri Month Length:",
                        value = "${conversionResult.daysInHijriMonth} Days"
                    )
                    DetailRowItem(
                        label = "Hijri Year Type:",
                        value = if (conversionResult.isHijriLeapYear) "Leap Year (Kabisa - 355 Days)" else "Standard Year (Basita - 354 Days)"
                    )
                    DetailRowItem(
                        label = "Day in Month Progress:",
                        value = "Day ${conversionResult.hijriDay} of ${conversionResult.daysInHijriMonth}"
                    )
                    DetailRowItem(
                        label = "Today Offset:",
                        value = when {
                            conversionResult.isToday -> "Current Date (Today)"
                            conversionResult.dayDifferenceFromToday > 0 -> "+${conversionResult.dayDifferenceFromToday} days from today"
                            else -> "${conversionResult.dayDifferenceFromToday} days from today"
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Action Button: Explore All Islamic Holidays & Lunar Milestones
            OutlinedButton(
                onClick = { showHolidaysDialog = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("btn_calculator_open_holidays_dialog"),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, AppColors.MoonGold.copy(alpha = 0.6f)),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = AppColors.MoonGold
                )
            ) {
                Text(text = "🗓️", fontSize = 14.sp)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Explore Year ${conversionResult.hijriYear} AH Islamic Holidays & Lunar Events",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }

    if (showHolidaysDialog) {
        IslamicHolidaysFullDialog(
            initialHijriYear = conversionResult.hijriYear,
            currentYear = currentYear,
            currentMonth = currentMonth,
            currentDay = currentDay,
            onDismissRequest = { showHolidaysDialog = false },
            onSelectDate = { y, m, d ->
                selectedYear = y
                selectedMonth = m
                selectedDay = d
                onDateChanged(y, m, d)
                showHolidaysDialog = false
            }
        )
    }
}

@Composable
private fun DateStepperItem(
    label: String,
    value: String,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    modifier: Modifier = Modifier,
    testTagPrefix: String = "date_stepper"
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color(0xFF090E1A),
        border = BorderStroke(1.dp, Color(0xFF334155)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                color = Color(0xFF64748B),
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp
            )

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = value,
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onDecrement,
                    modifier = Modifier
                        .size(28.dp)
                        .testTag("${testTagPrefix}_dec")
                ) {
                    Icon(
                        imageVector = Icons.Default.Remove,
                        contentDescription = "Decrease $label",
                        tint = AppColors.MoonGold,
                        modifier = Modifier.size(14.dp)
                    )
                }

                IconButton(
                    onClick = onIncrement,
                    modifier = Modifier
                        .size(28.dp)
                        .testTag("${testTagPrefix}_inc")
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Increase $label",
                        tint = AppColors.MoonGold,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailRowItem(
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            color = Color(0xFF94A3B8)
        )
        Text(
            text = value,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color(0xFFF1F5F9)
        )
    }
}
