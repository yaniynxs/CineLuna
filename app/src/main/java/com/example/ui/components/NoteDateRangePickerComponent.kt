package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.Button
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.viewmodel.NoteDateRangeFilter
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Date boundary and formatting utilities that cleanly bridge Material 3 DateRangePicker
 * UTC-midnight timestamps with local calendar day bounds (00:00:00.000 .. 23:59:59.999).
 */
object NoteDateRangeUtils {

    private val utcTimeZone: TimeZone = TimeZone.getTimeZone("UTC")

    fun utcPickerMillisToLocalDayStart(
        utcMillis: Long,
        localTimeZone: TimeZone = TimeZone.getDefault()
    ): Long {
        val utcCal = Calendar.getInstance(utcTimeZone).apply { timeInMillis = utcMillis }
        return Calendar.getInstance(localTimeZone).apply {
            set(Calendar.YEAR, utcCal.get(Calendar.YEAR))
            set(Calendar.MONTH, utcCal.get(Calendar.MONTH))
            set(Calendar.DAY_OF_MONTH, utcCal.get(Calendar.DAY_OF_MONTH))
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun utcPickerMillisToLocalDayEnd(
        utcMillis: Long,
        localTimeZone: TimeZone = TimeZone.getDefault()
    ): Long {
        val utcCal = Calendar.getInstance(utcTimeZone).apply { timeInMillis = utcMillis }
        return Calendar.getInstance(localTimeZone).apply {
            set(Calendar.YEAR, utcCal.get(Calendar.YEAR))
            set(Calendar.MONTH, utcCal.get(Calendar.MONTH))
            set(Calendar.DAY_OF_MONTH, utcCal.get(Calendar.DAY_OF_MONTH))
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }.timeInMillis
    }

    fun localMillisToUtcPickerMillis(
        localMillis: Long,
        localTimeZone: TimeZone = TimeZone.getDefault()
    ): Long {
        val localCal = Calendar.getInstance(localTimeZone).apply { timeInMillis = localMillis }
        return Calendar.getInstance(utcTimeZone).apply {
            set(Calendar.YEAR, localCal.get(Calendar.YEAR))
            set(Calendar.MONTH, localCal.get(Calendar.MONTH))
            set(Calendar.DAY_OF_MONTH, localCal.get(Calendar.DAY_OF_MONTH))
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun localTodayStartMillis(
        nowMillis: Long = System.currentTimeMillis(),
        localTimeZone: TimeZone = TimeZone.getDefault()
    ): Long {
        return Calendar.getInstance(localTimeZone).apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun localDayEndMillis(
        millis: Long,
        localTimeZone: TimeZone = TimeZone.getDefault()
    ): Long {
        return Calendar.getInstance(localTimeZone).apply {
            timeInMillis = millis
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }.timeInMillis
    }

    fun localDaysAgoStartMillis(
        daysBack: Int,
        nowMillis: Long = System.currentTimeMillis(),
        localTimeZone: TimeZone = TimeZone.getDefault()
    ): Long {
        return Calendar.getInstance(localTimeZone).apply {
            timeInMillis = nowMillis
            add(Calendar.DAY_OF_YEAR, -daysBack)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun formatDateRangeLabel(
        startLocalMillis: Long?,
        endLocalMillis: Long?,
        locale: Locale = Locale.getDefault(),
        timeZone: TimeZone = TimeZone.getDefault()
    ): String {
        if (startLocalMillis == null && endLocalMillis == null) return "All Dates"
        val fullFormat = SimpleDateFormat("MMM d, yyyy", locale).apply { this.timeZone = timeZone }
        val shortFormat = SimpleDateFormat("MMM d", locale).apply { this.timeZone = timeZone }

        return when {
            startLocalMillis != null && endLocalMillis != null -> {
                val startFull = fullFormat.format(Date(startLocalMillis))
                val endFull = fullFormat.format(Date(endLocalMillis))
                if (startFull == endFull) {
                    startFull
                } else {
                    val startCal = Calendar.getInstance(timeZone).apply { timeInMillis = startLocalMillis }
                    val endCal = Calendar.getInstance(timeZone).apply { timeInMillis = endLocalMillis }
                    if (startCal.get(Calendar.YEAR) == endCal.get(Calendar.YEAR)) {
                        "${shortFormat.format(Date(startLocalMillis))} – $endFull"
                    } else {
                        "$startFull – $endFull"
                    }
                }
            }
            startLocalMillis != null -> "From ${fullFormat.format(Date(startLocalMillis))}"
            else -> "Until ${fullFormat.format(Date(endLocalMillis!!))}"
        }
    }
}

/**
 * Horizontal Material 3 date-range filter strip for Field Notes.
 * Offers one-tap time period presets plus a custom Material 3 Date Range Picker launcher.
 */
@Composable
fun NoteDateRangeFilterBar(
    filter: NoteDateRangeFilter,
    onSelectPreset: (startMillis: Long?, endMillis: Long?, presetLabel: String?) -> Unit,
    onOpenDateRangePicker: () -> Unit,
    onClearFilter: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isCustomActive = filter.isActive && filter.presetLabel == null
    val customButtonLabel = if (isCustomActive) {
        NoteDateRangeUtils.formatDateRangeLabel(filter.startDateMillis, filter.endDateMillis)
    } else {
        "Pick Dates"
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("notes_date_range_filter_bar"),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = 1.dp,
            color = if (filter.isActive) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            }
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                contentPadding = PaddingValues(horizontal = 2.dp)
            ) {
                item {
                    FilterChip(
                        selected = !filter.isActive,
                        onClick = onClearFilter,
                        label = {
                            Text(
                                text = "All Dates",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (!filter.isActive) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("notes_date_filter_all")
                    )
                }

                item {
                    FilterChip(
                        selected = filter.presetLabel == "Today",
                        onClick = {
                            if (filter.presetLabel == "Today") {
                                onClearFilter()
                            } else {
                                val now = System.currentTimeMillis()
                                onSelectPreset(
                                    NoteDateRangeUtils.localTodayStartMillis(now),
                                    NoteDateRangeUtils.localDayEndMillis(now),
                                    "Today"
                                )
                            }
                        },
                        label = {
                            Text(
                                text = "Today",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (filter.presetLabel == "Today") FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("notes_date_filter_today")
                    )
                }

                item {
                    FilterChip(
                        selected = filter.presetLabel == "Last 7 Days",
                        onClick = {
                            if (filter.presetLabel == "Last 7 Days") {
                                onClearFilter()
                            } else {
                                val now = System.currentTimeMillis()
                                onSelectPreset(
                                    NoteDateRangeUtils.localDaysAgoStartMillis(6, now),
                                    NoteDateRangeUtils.localDayEndMillis(now),
                                    "Last 7 Days"
                                )
                            }
                        },
                        label = {
                            Text(
                                text = "Last 7 Days",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (filter.presetLabel == "Last 7 Days") FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("notes_date_filter_7d")
                    )
                }

                item {
                    FilterChip(
                        selected = filter.presetLabel == "Last 30 Days",
                        onClick = {
                            if (filter.presetLabel == "Last 30 Days") {
                                onClearFilter()
                            } else {
                                val now = System.currentTimeMillis()
                                onSelectPreset(
                                    NoteDateRangeUtils.localDaysAgoStartMillis(29, now),
                                    NoteDateRangeUtils.localDayEndMillis(now),
                                    "Last 30 Days"
                                )
                            }
                        },
                        label = {
                            Text(
                                text = "Last 30 Days",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (filter.presetLabel == "Last 30 Days") FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("notes_date_filter_30d")
                    )
                }

                item {
                    FilterChip(
                        selected = isCustomActive,
                        onClick = onOpenDateRangePicker,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.CalendarMonth,
                                contentDescription = "Pick custom date range",
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = {
                            Text(
                                text = customButtonLabel,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isCustomActive) FontWeight.Bold else FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("notes_date_range_picker_btn")
                    )
                }
            }

            AnimatedVisibility(visible = filter.isActive) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.DateRange,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        val activeSummary = NoteDateRangeUtils.formatDateRangeLabel(
                            filter.startDateMillis,
                            filter.endDateMillis
                        )
                        val labelText = if (filter.presetLabel != null) {
                            "${filter.presetLabel} ($activeSummary)"
                        } else {
                            activeSummary
                        }
                        Text(
                            text = "Period: $labelText",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("notes_active_date_range_label")
                        )
                    }

                    TextButton(
                        onClick = onClearFilter,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("notes_clear_date_range_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Clear,
                            contentDescription = "Clear date range filter",
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Clear",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

/**
 * Material 3 DateRangePickerDialog allowing users to select start and end calendar dates
 * (or switch to manual keyboard date entry) to filter Field Notes by a specific time period.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteDateRangePickerDialog(
    initialFilter: NoteDateRangeFilter,
    onApplyDateRange: (startLocalMillis: Long, endLocalMillis: Long) -> Unit,
    onClearDateRange: () -> Unit,
    onDismiss: () -> Unit
) {
    val dateRangePickerState = rememberDateRangePickerState(
        initialSelectedStartDateMillis = initialFilter.startDateMillis?.let {
            NoteDateRangeUtils.localMillisToUtcPickerMillis(it)
        },
        initialSelectedEndDateMillis = initialFilter.endDateMillis?.let {
            NoteDateRangeUtils.localMillisToUtcPickerMillis(it)
        }
    )

    val selectedStartUtc = dateRangePickerState.selectedStartDateMillis
    val selectedEndUtc = dateRangePickerState.selectedEndDateMillis

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            Button(
                onClick = {
                    val startUtc = dateRangePickerState.selectedStartDateMillis
                    if (startUtc != null) {
                        val endUtc = dateRangePickerState.selectedEndDateMillis ?: startUtc
                        val startLocal = NoteDateRangeUtils.utcPickerMillisToLocalDayStart(startUtc)
                        val endLocal = NoteDateRangeUtils.utcPickerMillisToLocalDayEnd(endUtc)
                        onApplyDateRange(startLocal, endLocal)
                    }
                },
                enabled = selectedStartUtc != null,
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("confirm_date_range_btn")
            ) {
                Text("Apply")
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (initialFilter.isActive || selectedStartUtc != null) {
                    TextButton(
                        onClick = {
                            onClearDateRange()
                            onDismiss()
                        },
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("clear_date_range_dialog_btn")
                    ) {
                        Text("Clear")
                    }
                }
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("cancel_date_range_dialog_btn")
                ) {
                    Text("Cancel")
                }
            }
        },
        modifier = Modifier.testTag("notes_date_range_picker_dialog")
    ) {
        DateRangePicker(
            state = dateRangePickerState,
            title = {
                Text(
                    text = "Filter Notes by Time Period",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 24.dp, end = 12.dp, top = 16.dp)
                )
            },
            headline = {
                val headlineText = when {
                    selectedStartUtc != null && selectedEndUtc != null -> {
                        NoteDateRangeUtils.formatDateRangeLabel(
                            NoteDateRangeUtils.utcPickerMillisToLocalDayStart(selectedStartUtc),
                            NoteDateRangeUtils.utcPickerMillisToLocalDayEnd(selectedEndUtc)
                        )
                    }
                    selectedStartUtc != null -> {
                        "${
                            NoteDateRangeUtils.formatDateRangeLabel(
                                NoteDateRangeUtils.utcPickerMillisToLocalDayStart(selectedStartUtc),
                                NoteDateRangeUtils.utcPickerMillisToLocalDayEnd(selectedStartUtc)
                            )
                        } – End date"
                    }
                    else -> "Select start & end dates"
                }
                Text(
                    text = headlineText,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 24.dp, end = 12.dp, bottom = 12.dp)
                )
            },
            showModeToggle = true,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 460.dp)
                .testTag("notes_m3_date_range_picker")
        )
    }
}
