package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.automirrored.outlined.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.AppColors
import com.example.utils.HijriDateCalculator
import com.example.utils.IslamicEventCategory
import com.example.utils.IslamicEventItem
import com.example.utils.IslamicEventsEngine
import java.util.Calendar

/**
 * Interactive card displaying upcoming Islamic holidays and significant lunar events
 * based on the Hijri calendar for the current year.
 */
@Composable
fun IslamicHolidaysAndLunarEventsCard(
    currentYear: Int,
    currentMonth: Int,
    currentDay: Int,
    onSelectDate: (year: Int, month: Int, day: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var showFullDialog by remember { mutableStateOf(false) }
    var selectedCategory by remember { mutableStateOf(IslamicEventCategory.ALL) }
    var showUpcomingOnly by remember { mutableStateOf(true) }

    val context = LocalContext.current

    // Fetch Islamic holidays and lunar events for the current Hijri year
    val (currentHijriYear, allEvents) = remember(currentYear, currentMonth, currentDay) {
        IslamicEventsEngine.getUpcomingAndAnnualEvents(currentYear, currentMonth, currentDay)
    }

    // Filter events based on active category and upcoming filter
    val filteredEvents = remember(allEvents, selectedCategory, showUpcomingOnly) {
        allEvents.filter { event ->
            val matchesCategory = when (selectedCategory) {
                IslamicEventCategory.ALL -> true
                else -> event.category == selectedCategory
            }
            val matchesUpcoming = if (showUpcomingOnly) event.daysRemaining >= 0 else true
            matchesCategory && matchesUpcoming
        }
    }

    // Next immediate major event
    val nextEvent = remember(allEvents) {
        allEvents.firstOrNull { it.daysRemaining >= 0 }
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("card_islamic_holidays_lunar_events"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF0D1527)
        ),
        border = BorderStroke(
            1.dp,
            Brush.linearGradient(
                colors = listOf(
                    AppColors.MoonGold.copy(alpha = 0.7f),
                    Color(0xFF818CF8).copy(alpha = 0.5f),
                    Color(0xFF10B981).copy(alpha = 0.4f)
                )
            )
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header: Title + Hijri Year Badge + Fullscreen expand button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(AppColors.MoonGold.copy(alpha = 0.18f))
                            .border(1.dp, AppColors.MoonGold.copy(alpha = 0.5f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = "🌙", fontSize = 18.sp)
                    }

                    Column {
                        Text(
                            text = "HIJRI CALENDAR $currentHijriYear AH",
                            color = AppColors.MoonGold,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.1.sp
                        )
                        Text(
                            text = "Upcoming Islamic Holidays & Lunar Events",
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                IconButton(
                    onClick = { showFullDialog = true },
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("btn_expand_islamic_holidays")
                ) {
                    Icon(
                        imageVector = Icons.Default.OpenInFull,
                        contentDescription = "Expand Full Calendar",
                        tint = AppColors.MoonGold,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Next Event Spotlight Hero Banner
            nextEvent?.let { next ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF131E36),
                    border = BorderStroke(1.dp, Color(0xFF334155)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("hero_next_islamic_event")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(text = "⏳", fontSize = 14.sp)
                                Text(
                                    text = "NEXT UPCOMING EVENT",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF94A3B8),
                                    letterSpacing = 1.sp
                                )
                            }

                            // Countdown Badge
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = if (next.daysRemaining == 0) AppColors.Success.copy(alpha = 0.25f) else AppColors.MoonGold.copy(alpha = 0.2f),
                                border = BorderStroke(1.dp, if (next.daysRemaining == 0) AppColors.Success else AppColors.MoonGold.copy(alpha = 0.6f))
                            ) {
                                Text(
                                    text = when (next.daysRemaining) {
                                        0 -> "Happening Today! 🌟"
                                        1 -> "Tomorrow"
                                        else -> "In ${next.daysRemaining} days"
                                    },
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (next.daysRemaining == 0) AppColors.Success else AppColors.MoonGold
                                )
                            }
                        }

                        // Event Title & Arabic
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = next.titleEn,
                                    color = Color.White,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = next.titleAr,
                                    color = AppColors.MoonGold,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            // Moon Phase & Illumination Pill
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0xFF1E293B),
                                border = BorderStroke(1.dp, Color(0xFF475569))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(text = next.moonPhaseEmoji, fontSize = 14.sp)
                                    Text(
                                        text = "${(next.approxIllumination * 100).toInt()}%",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFE2E8F0)
                                    )
                                }
                            }
                        }

                        // Date Details & Quick Jump Action
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${next.hijriFormatted} • ${next.gregorianFormatted}",
                                color = Color(0xFF94A3B8),
                                fontSize = 11.sp
                            )

                            TextButton(
                                onClick = {
                                    onSelectDate(next.gregorianYear, next.gregorianMonth, next.gregorianDay)
                                    Toast.makeText(
                                        context,
                                        "Date set to ${next.titleEn} (${next.gregorianFormatted})",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier.height(28.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CalendarMonth,
                                    contentDescription = null,
                                    tint = AppColors.MoonGold,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Inspect Date",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = AppColors.MoonGold
                                )
                            }
                        }
                    }
                }
            }

            // Quick Category Filter Row
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                item {
                    FilterChip(
                        selected = selectedCategory == IslamicEventCategory.ALL,
                        onClick = { selectedCategory = IslamicEventCategory.ALL },
                        label = { Text("All (${allEvents.size})", fontSize = 11.sp) },
                        leadingIcon = { Text("🗓️", fontSize = 12.sp) }
                    )
                }
                item {
                    FilterChip(
                        selected = selectedCategory == IslamicEventCategory.MAJOR_HOLIDAY_EID,
                        onClick = { selectedCategory = IslamicEventCategory.MAJOR_HOLIDAY_EID },
                        label = { Text("Major Eids & Holidays", fontSize = 11.sp) },
                        leadingIcon = { Text("🎉", fontSize = 12.sp) }
                    )
                }
                item {
                    FilterChip(
                        selected = selectedCategory == IslamicEventCategory.LUNAR_WHITE_DAYS,
                        onClick = { selectedCategory = IslamicEventCategory.LUNAR_WHITE_DAYS },
                        label = { Text("White Days (Full Moon)", fontSize = 11.sp) },
                        leadingIcon = { Text("🌕", fontSize = 12.sp) }
                    )
                }
                item {
                    FilterChip(
                        selected = selectedCategory == IslamicEventCategory.FASTING_DAYS,
                        onClick = { selectedCategory = IslamicEventCategory.FASTING_DAYS },
                        label = { Text("Fasting Days", fontSize = 11.sp) },
                        leadingIcon = { Text("🌙", fontSize = 12.sp) }
                    )
                }
                item {
                    FilterChip(
                        selected = selectedCategory == IslamicEventCategory.HOLY_NIGHTS,
                        onClick = { selectedCategory = IslamicEventCategory.HOLY_NIGHTS },
                        label = { Text("Blessed Nights", fontSize = 11.sp) },
                        leadingIcon = { Text("✨", fontSize = 12.sp) }
                    )
                }
                item {
                    FilterChip(
                        selected = selectedCategory == IslamicEventCategory.LUNAR_HILAL_SIGHTING,
                        onClick = { selectedCategory = IslamicEventCategory.LUNAR_HILAL_SIGHTING },
                        label = { Text("Hilal Sightings", fontSize = 11.sp) },
                        leadingIcon = { Text("🌒", fontSize = 12.sp) }
                    )
                }
                item {
                    FilterChip(
                        selected = selectedCategory == IslamicEventCategory.LUNAR_ASTRONOMICAL_ECLIPSE,
                        onClick = { selectedCategory = IslamicEventCategory.LUNAR_ASTRONOMICAL_ECLIPSE },
                        label = { Text("Eclipses & Supermoons", fontSize = 11.sp) },
                        leadingIcon = { Text("🌘", fontSize = 12.sp) }
                    )
                }
            }

            // Preview List of top 4 events
            val previewEvents = filteredEvents.take(4)
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (previewEvents.isEmpty()) {
                    Text(
                        text = "No events found matching current filter.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF94A3B8),
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                } else {
                    previewEvents.forEach { event ->
                        IslamicEventCompactRow(
                            event = event,
                            onSelectDate = { y, m, d ->
                                onSelectDate(y, m, d)
                                Toast.makeText(
                                    context,
                                    "Jumped to ${event.titleEn} (${event.gregorianFormatted})",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        )
                    }
                }
            }

            // Bottom Action: Open Full Year Calendar & Schedule Explorer
            FilledTonalButton(
                onClick = { showFullDialog = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("btn_view_all_islamic_events"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = Color(0xFF1E293B),
                    contentColor = AppColors.MoonGold
                )
            ) {
                Icon(
                    imageVector = Icons.Default.CalendarMonth,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "View All Year $currentHijriYear AH Holidays & Lunar Events (${allEvents.size})",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }

    // Fullscreen Dialog / Sheet for browsing the entire year's Islamic calendar
    if (showFullDialog) {
        IslamicHolidaysFullDialog(
            initialHijriYear = currentHijriYear,
            currentYear = currentYear,
            currentMonth = currentMonth,
            currentDay = currentDay,
            onDismissRequest = { showFullDialog = false },
            onSelectDate = { y, m, d ->
                onSelectDate(y, m, d)
                showFullDialog = false
            }
        )
    }
}

/**
 * Compact preview row item for Islamic Holiday or Lunar Event.
 */
@Composable
fun IslamicEventCompactRow(
    event: IslamicEventItem,
    onSelectDate: (year: Int, month: Int, day: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFF111A2E),
        border = BorderStroke(
            1.dp,
            if (event.isToday) AppColors.Success.copy(alpha = 0.5f) else Color(0xFF1E293B)
        ),
        modifier = modifier
            .fillMaxWidth()
            .clickable {
                onSelectDate(event.gregorianYear, event.gregorianMonth, event.gregorianDay)
            }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(text = event.iconEmoji, fontSize = 20.sp)

                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = event.titleEn,
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (event.isSacredMonth) {
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = Color(0xFF6366F1).copy(alpha = 0.2f),
                                border = BorderStroke(0.5.dp, Color(0xFF6366F1))
                            ) {
                                Text(
                                    text = "Sacred",
                                    fontSize = 9.sp,
                                    color = Color(0xFF818CF8),
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Text(
                        text = "${event.hijriFormatted} • ${event.gregorianFormatted}",
                        color = Color(0xFF94A3B8),
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Countdown / Status Badge
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = when {
                    event.daysRemaining == 0 -> AppColors.Success.copy(alpha = 0.25f)
                    event.daysRemaining in 1..10 -> AppColors.MoonGold.copy(alpha = 0.2f)
                    event.daysRemaining > 10 -> Color(0xFF1E293B)
                    else -> Color(0xFF0F172A)
                },
                border = BorderStroke(
                    0.8.dp,
                    when {
                        event.daysRemaining == 0 -> AppColors.Success
                        event.daysRemaining in 1..10 -> AppColors.MoonGold.copy(alpha = 0.5f)
                        else -> Color(0xFF334155)
                    }
                )
            ) {
                Text(
                    text = when {
                        event.daysRemaining == 0 -> "Today"
                        event.daysRemaining == 1 -> "Tomorrow"
                        event.daysRemaining > 1 -> "+${event.daysRemaining}d"
                        else -> "${event.daysRemaining}d"
                    },
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    color = when {
                        event.daysRemaining == 0 -> AppColors.Success
                        event.daysRemaining in 1..10 -> AppColors.MoonGold
                        event.daysRemaining > 10 -> Color(0xFFE2E8F0)
                        else -> Color(0xFF64748B)
                    }
                )
            }
        }
    }
}

/**
 * Full Dialog for browsing, filtering, and searching upcoming Islamic Holidays & Lunar Events.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IslamicHolidaysFullDialog(
    initialHijriYear: Int,
    currentYear: Int,
    currentMonth: Int,
    currentDay: Int,
    onDismissRequest: () -> Unit,
    onSelectDate: (year: Int, month: Int, day: Int) -> Unit
) {
    var selectedHijriYear by remember { mutableIntStateOf(initialHijriYear) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(IslamicEventCategory.ALL) }
    var showOnlyUpcoming by remember { mutableStateOf(false) }

    val context = LocalContext.current

    // Recalculate events whenever selected Hijri Year changes
    val eventsForYear = remember(selectedHijriYear, currentYear, currentMonth, currentDay) {
        IslamicEventsEngine.getEventsForHijriYear(
            hijriYear = selectedHijriYear,
            refYear = currentYear,
            refMonth = currentMonth,
            refDay = currentDay
        )
    }

    // Filter events by search, category, and upcoming toggle
    val filteredList = remember(eventsForYear, searchQuery, selectedCategory, showOnlyUpcoming) {
        eventsForYear.filter { event ->
            val matchesCategory = (selectedCategory == IslamicEventCategory.ALL) || (event.category == selectedCategory)
            val matchesUpcoming = if (showOnlyUpcoming) event.daysRemaining >= 0 else true
            val matchesQuery = if (searchQuery.isBlank()) true else {
                event.titleEn.contains(searchQuery, ignoreCase = true) ||
                        event.titleAr.contains(searchQuery, ignoreCase = true) ||
                        event.hijriMonthNameEn.contains(searchQuery, ignoreCase = true) ||
                        event.description.contains(searchQuery, ignoreCase = true) ||
                        event.badgeLabel.contains(searchQuery, ignoreCase = true)
            }
            matchesCategory && matchesUpcoming && matchesQuery
        }
    }

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFF0B1120),
            border = BorderStroke(1.dp, Color(0xFF334155))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Dialog Top Bar: Title & Close Button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(AppColors.MoonGold.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.EventNote,
                                contentDescription = null,
                                tint = AppColors.MoonGold,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        Column {
                            Text(
                                text = "ISLAMIC & LUNAR CALENDAR",
                                color = AppColors.MoonGold,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.2.sp
                            )
                            Text(
                                text = "Holidays & Lunar Milestones",
                                color = Color.White,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismissRequest,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = Color(0xFF94A3B8)
                        )
                    }
                }

                // Hijri Year Selector & Quick Navigation (< 1447 | 1448 AH | 1449 >)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF131E36),
                    border = BorderStroke(1.dp, Color(0xFF334155))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { selectedHijriYear -= 1 },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ChevronLeft,
                                contentDescription = "Previous Hijri Year",
                                tint = Color.White
                            )
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "$selectedHijriYear AH (هـ)",
                                color = AppColors.MoonGold,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = FontFamily.Monospace
                            )
                            Text(
                                text = if (selectedHijriYear == initialHijriYear) "Current Hijri Year" else "Year View",
                                color = Color(0xFF94A3B8),
                                fontSize = 10.sp
                            )
                        }

                        IconButton(
                            onClick = { selectedHijriYear += 1 },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = "Next Hijri Year",
                                tint = Color.White
                            )
                        }
                    }
                }

                // Search Box
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search holidays, fasting days, white days, eclipses...", fontSize = 12.sp) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search",
                            tint = Color(0xFF94A3B8),
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(
                                    imageVector = Icons.Default.Clear,
                                    contentDescription = "Clear",
                                    tint = Color(0xFF94A3B8),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color(0xFF0F172A),
                        unfocusedContainerColor = Color(0xFF0F172A),
                        focusedBorderColor = AppColors.MoonGold,
                        unfocusedBorderColor = Color(0xFF334155)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_search_islamic_events")
                )

                // Filter Chips Row
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    item {
                        FilterChip(
                            selected = showOnlyUpcoming,
                            onClick = { showOnlyUpcoming = !showOnlyUpcoming },
                            label = { Text("Upcoming Only", fontSize = 11.sp) },
                            leadingIcon = { Text("⏳", fontSize = 12.sp) }
                        )
                    }

                    IslamicEventCategory.values().forEach { cat ->
                        item {
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = cat },
                                label = { Text(cat.displayName, fontSize = 11.sp) },
                                leadingIcon = { Text(cat.emoji, fontSize = 12.sp) }
                            )
                        }
                    }
                }

                // Results Count Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Displaying ${filteredList.size} events",
                        color = Color(0xFF94A3B8),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )

                    if (selectedHijriYear != initialHijriYear) {
                        TextButton(
                            onClick = { selectedHijriYear = initialHijriYear },
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Text("Reset to Current Year", fontSize = 11.sp, color = AppColors.MoonGold)
                        }
                    }
                }

                // Main Event Cards Scrollable List
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (filteredList.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 40.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(text = "🔍", fontSize = 32.sp)
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = "No Islamic events matched your search or filters.",
                                        color = Color(0xFF94A3B8),
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        }
                    } else {
                        items(filteredList, key = { it.id }) { item ->
                            IslamicEventDetailedCard(
                                event = item,
                                onSelectDate = { y, m, d ->
                                    onSelectDate(y, m, d)
                                    Toast.makeText(
                                        context,
                                        "Jumped to ${item.titleEn} (${item.gregorianFormatted})",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Detailed expandable card for an Islamic Holiday or Significant Lunar Event.
 */
@Composable
fun IslamicEventDetailedCard(
    event: IslamicEventItem,
    onSelectDate: (year: Int, month: Int, day: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val context = LocalContext.current

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFF131E36),
        border = BorderStroke(
            1.dp,
            if (event.isToday) AppColors.Success else Color(0xFF334155)
        ),
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize()
            .testTag("card_event_${event.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header Row: Emoji Icon + Title + Arabic + Countdown Pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(Color(event.badgeColorHex).copy(alpha = 0.2f))
                            .border(1.dp, Color(event.badgeColorHex).copy(alpha = 0.6f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = event.iconEmoji, fontSize = 22.sp)
                    }

                    Column {
                        // Badge Category
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color(event.badgeColorHex).copy(alpha = 0.2f),
                            border = BorderStroke(0.5.dp, Color(event.badgeColorHex))
                        ) {
                            Text(
                                text = event.badgeLabel,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(event.badgeColorHex),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        // English Title
                        Text(
                            text = event.titleEn,
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )

                        // Arabic Title
                        Text(
                            text = event.titleAr,
                            color = AppColors.MoonGold,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                // Countdown Pill
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = when {
                        event.isToday -> AppColors.Success.copy(alpha = 0.25f)
                        event.daysRemaining in 1..7 -> AppColors.MoonGold.copy(alpha = 0.25f)
                        event.daysRemaining > 7 -> Color(0xFF1E293B)
                        else -> Color(0xFF0F172A)
                    },
                    border = BorderStroke(
                        1.dp,
                        when {
                            event.isToday -> AppColors.Success
                            event.daysRemaining in 1..7 -> AppColors.MoonGold
                            else -> Color(0xFF475569)
                        }
                    )
                ) {
                    Text(
                        text = when {
                            event.daysRemaining == 0 -> "TODAY"
                            event.daysRemaining == 1 -> "Tomorrow"
                            event.daysRemaining > 1 -> "In ${event.daysRemaining} days"
                            else -> "${Math.abs(event.daysRemaining)}d ago"
                        },
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = when {
                            event.isToday -> AppColors.Success
                            event.daysRemaining in 1..7 -> AppColors.MoonGold
                            event.daysRemaining > 7 -> Color(0xFFE2E8F0)
                            else -> Color(0xFF64748B)
                        }
                    )
                }
            }

            // Date & Lunar Metrics Sub-row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF0B1120))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CalendarMonth,
                        contentDescription = null,
                        tint = AppColors.MoonGold,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "${event.hijriFormatted} • ${event.gregorianFormatted}",
                        color = Color(0xFFCBD5E1),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(text = event.moonPhaseEmoji, fontSize = 13.sp)
                    Text(
                        text = "${(event.approxIllumination * 100).toInt()}%",
                        color = Color(0xFF94A3B8),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Description summary
            Text(
                text = event.description,
                color = Color(0xFF94A3B8),
                fontSize = 12.sp,
                lineHeight = 16.sp
            )

            // Expandable Recommended Sunnah Deeds Section
            AnimatedVisibility(
                visible = expanded,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "RECOMMENDED SUNNAH DEEDS & SPIRITUAL ACTIONS:",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = AppColors.MoonGold,
                        letterSpacing = 1.sp
                    )

                    event.recommendedDeeds.forEach { deed ->
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(text = "✨", fontSize = 12.sp)
                            Text(
                                text = deed,
                                color = Color(0xFFE2E8F0),
                                fontSize = 12.sp,
                                lineHeight = 16.sp
                            )
                        }
                    }
                }
            }

            // Bottom Actions: Expand Toggle + Jump To Date + Copy/Share Details
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = { expanded = !expanded },
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Text(
                        text = if (expanded) "Show Less" else "Recommended Deeds & Tips",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = AppColors.MoonGold
                    )
                    Icon(
                        imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = null,
                        tint = AppColors.MoonGold,
                        modifier = Modifier.size(16.dp)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    // Copy Details Button
                    IconButton(
                        onClick = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            val text = "${event.titleEn} (${event.titleAr})\nDate: ${event.hijriFormatted} / ${event.gregorianFormatted}\n${event.description}"
                            clipboard.setPrimaryClip(ClipData.newPlainText("Islamic Event", text))
                            Toast.makeText(context, "Event details copied to clipboard!", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = "Copy details",
                            tint = Color(0xFF94A3B8),
                            modifier = Modifier.size(15.dp)
                        )
                    }

                    // Jump to Date in Moon & Prayer View
                    OutlinedButton(
                        onClick = {
                            onSelectDate(event.gregorianYear, event.gregorianMonth, event.gregorianDay)
                        },
                        modifier = Modifier.height(32.dp),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Visibility,
                            contentDescription = null,
                            tint = AppColors.MoonGold,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Set Date in App",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = AppColors.MoonGold
                        )
                    }
                }
            }
        }
    }
}
