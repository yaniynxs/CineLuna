package com.example.ui.components

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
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
 * Historical & Future Preset Lunar Event Model
 */
data class LunarPresetEvent(
    val title: String,
    val dateLabel: String,
    val year: Int,
    val month: Int,
    val day: Int,
    val category: String, // "Historical", "Eclipse", "Islamic", "Future"
    val description: String
)

val LUNAR_PRESET_EVENTS = listOf(
    LunarPresetEvent("Apollo 11 Landing", "July 20, 1969", 1969, 7, 20, "Historical", "First humans land on the Moon during Waxing Crescent phase"),
    LunarPresetEvent("Total Solar Eclipse", "April 8, 2024", 2024, 4, 8, "Eclipse", "Great North American Eclipse during New Moon conjunction"),
    LunarPresetEvent("Ramadan 1447 Crescent", "Feb 17, 2026", 2026, 2, 17, "Islamic", "Predicted Hilal sighting date for Ramadan 1447 AH"),
    LunarPresetEvent("Shawwal 1447 (Eid)", "March 19, 2026", 2026, 3, 19, "Islamic", "Predicted Hilal sighting date for Eid al-Fitr 1447 AH"),
    LunarPresetEvent("Supermoon Peak 2026", "Oct 26, 2026", 2026, 10, 26, "Future", "Closest perigee full moon of year 2026"),
    LunarPresetEvent("Total Solar Eclipse 1999", "Aug 11, 1999", 1999, 8, 11, "Eclipse", "Notable total solar eclipse across Europe & Asia"),
    LunarPresetEvent("Hijri New Year 1448", "June 16, 2026", 2026, 6, 16, "Islamic", "1st Muharram 1448 AH Tabular Crescent")
)

/**
 * Interactive Search Component for retrieving lunar phase & astronomical metrics
 * across historical and future dates using existing data models.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LunarDateSearchComponent(
    currentYear: Int,
    currentMonth: Int,
    currentDay: Int,
    latitude: Double,
    longitude: Double,
    selectedLanguage: TranslationHelper.Language,
    onDateSelected: (year: Int, month: Int, day: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var targetYear by remember { mutableIntStateOf(currentYear) }
    var targetMonth by remember { mutableIntStateOf(currentMonth) }
    var targetDay by remember { mutableIntStateOf(currentDay) }

    var isSearchingText by remember { mutableStateOf(false) }
    var selectedPreset by remember { mutableStateOf<LunarPresetEvent?>(null) }
    val keyboardController = LocalSoftwareKeyboardController.current

    // Parse search query into date if typed by user (e.g., "1969-07-20", "2024 04 08", "2028/05/14")
    fun parseAndApplyQuery(query: String) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return

        try {
            // Regex match for YYYY-MM-DD or YYYY/MM/DD or YYYY MM DD
            val parts = trimmed.split(Regex("[\\s\\-/.]+"))
            if (parts.size >= 3) {
                val y = parts[0].toIntOrNull()
                val m = parts[1].toIntOrNull()
                val d = parts[2].toIntOrNull()
                if (y != null && m != null && d != null) {
                    targetYear = y.coerceIn(1900, 2100)
                    targetMonth = m.coerceIn(1, 12)
                    targetDay = d.coerceIn(1, 31)
                    selectedPreset = null
                    return
                }
            } else if (parts.size == 1) {
                // Year only query (e.g. "2030")
                val y = parts[0].toIntOrNull()
                if (y != null && y in 1900..2100) {
                    targetYear = y
                    selectedPreset = null
                }
            }
        } catch (_: Exception) {}
    }

    // Compute astronomical moon calculations for current search date state
    val moonData = remember(targetYear, targetMonth, targetDay, latitude, longitude) {
        val pos = HijriAstronomyCalculator.calculateMoonPositionAtSunset(
            targetYear, targetMonth, targetDay, latitude, longitude
        )
        val hDate = HijriAstronomyCalculator.getTabularHijriDate(targetYear, targetMonth, targetDay)

        val cal = Calendar.getInstance()
        cal.set(targetYear, targetMonth - 1, targetDay)
        val sdf = SimpleDateFormat("EEEE, MMMM d, yyyy", Locale.US)
        val formattedDate = sdf.format(cal.time)

        val ageHours = pos.moonAgeHours
        val ageDays = ageHours / 24.0
        val illum = pos.illumination.coerceIn(0.0, 100.0)

        val (phaseName, phaseSymbol) = when {
            ageDays < 1.5 || ageDays > 28.0 -> "New Moon" to "🌑"
            ageDays in 1.5..6.8 -> "Waxing Crescent" to "🌒"
            ageDays in 6.8..8.2 -> "First Quarter" to "🌓"
            ageDays in 8.2..13.8 -> "Waxing Gibbous" to "🌔"
            ageDays in 13.8..16.0 -> "Full Moon" to "🌕"
            ageDays in 16.0..21.2 -> "Waning Gibbous" to "🌖"
            ageDays in 21.2..22.8 -> "Third Quarter" to "🌗"
            else -> "Waning Crescent" to "🌘"
        }

        object {
            val dateLabel = formattedDate
            val hijriLabel = "${hDate.day} ${hDate.monthName} ${hDate.year} AH"
            val position = pos
            val phaseName = phaseName
            val phaseSymbol = phaseSymbol
            val illumination = illum
            val ageDays = ageDays
        }
    }

    val cyanColor = Color(0xFF38BDF8)
    val goldColor = Color(0xFFF59E0B)

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("lunar_date_search_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
        ),
        border = BorderStroke(
            1.dp,
            Brush.linearGradient(
                listOf(
                    cyanColor.copy(alpha = 0.5f),
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
                )
            )
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // Title Header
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
                            .background(cyanColor.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = null,
                            tint = cyanColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Column {
                        Text(
                            text = "LUNAR DATE LOOKUP",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = cyanColor,
                            letterSpacing = 1.1.sp
                        )
                        Text(
                            text = "Search historical & future dates for moon phase metrics",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Reset to Current Date Button
                IconButton(
                    onClick = {
                        val today = Calendar.getInstance()
                        targetYear = today.get(Calendar.YEAR)
                        targetMonth = today.get(Calendar.MONTH) + 1
                        targetDay = today.get(Calendar.DAY_OF_MONTH)
                        searchQuery = ""
                        selectedPreset = null
                    },
                    modifier = Modifier.testTag("search_reset_today_btn")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.History,
                        contentDescription = "Reset Today",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Quick Search TextField Input
            OutlinedTextField(
                value = searchQuery,
                onValueChange = {
                    searchQuery = it
                    parseAndApplyQuery(it)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("lunar_date_search_input"),
                placeholder = {
                    Text(
                        text = "Type date e.g. 1969-07-20 or 2026-10-26",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = cyanColor,
                        modifier = Modifier.size(18.dp)
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Clear, contentDescription = "Clear search", modifier = Modifier.size(18.dp))
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = cyanColor,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                    focusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.5f),
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.3f)
                ),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Search
                ),
                keyboardActions = KeyboardActions(
                    onSearch = {
                        parseAndApplyQuery(searchQuery)
                        keyboardController?.hide()
                    }
                )
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Interactive Date Stepper Controls (Year, Month, Day)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Year Control
                Surface(
                    modifier = Modifier.weight(1.2f),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                ) {
                    Row(
                        modifier = Modifier.padding(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(
                            onClick = { targetYear = (targetYear - 1).coerceAtLeast(1900) },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(Icons.Default.ChevronLeft, contentDescription = "Prev Year", modifier = Modifier.size(16.dp))
                        }
                        Text(
                            text = "$targetYear",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            color = cyanColor
                        )
                        IconButton(
                            onClick = { targetYear = (targetYear + 1).coerceAtMost(2100) },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(Icons.Default.ChevronRight, contentDescription = "Next Year", modifier = Modifier.size(16.dp))
                        }
                    }
                }

                // Month Control
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                ) {
                    Row(
                        modifier = Modifier.padding(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(
                            onClick = {
                                if (targetMonth > 1) {
                                    targetMonth--
                                } else {
                                    targetMonth = 12
                                    targetYear = (targetYear - 1).coerceAtLeast(1900)
                                }
                            },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(Icons.Default.ChevronLeft, contentDescription = "Prev Month", modifier = Modifier.size(16.dp))
                        }
                        Text(
                            text = "M$targetMonth",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        IconButton(
                            onClick = {
                                if (targetMonth < 12) {
                                    targetMonth++
                                } else {
                                    targetMonth = 1
                                    targetYear = (targetYear + 1).coerceAtMost(2100)
                                }
                            },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(Icons.Default.ChevronRight, contentDescription = "Next Month", modifier = Modifier.size(16.dp))
                        }
                    }
                }

                // Day Control
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                ) {
                    Row(
                        modifier = Modifier.padding(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(
                            onClick = { if (targetDay > 1) targetDay-- },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(Icons.Default.ChevronLeft, contentDescription = "Prev Day", modifier = Modifier.size(16.dp))
                        }
                        Text(
                            text = "D$targetDay",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        IconButton(
                            onClick = { if (targetDay < 31) targetDay++ },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(Icons.Default.ChevronRight, contentDescription = "Next Day", modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Preset Historical & Future Event Suggestion Chips
            Text(
                text = "FEATURED LUNAR EVENTS",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                letterSpacing = 0.8.sp
            )

            Spacer(modifier = Modifier.height(6.dp))

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(LUNAR_PRESET_EVENTS) { preset ->
                    val isSelected = (selectedPreset == preset || (targetYear == preset.year && targetMonth == preset.month && targetDay == preset.day))
                    Surface(
                        onClick = {
                            selectedPreset = preset
                            targetYear = preset.year
                            targetMonth = preset.month
                            targetDay = preset.day
                            searchQuery = preset.dateLabel
                        },
                        shape = RoundedCornerShape(16.dp),
                        color = if (isSelected) cyanColor.copy(alpha = 0.25f) else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) cyanColor else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                        ),
                        modifier = Modifier.testTag("preset_event_chip_${preset.year}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = preset.title,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) cyanColor else MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "(${preset.year})",
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Computed Astronomical Result Details Card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, cyanColor.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = moonData.dateLabel,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = moonData.hijriLabel,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.tertiary
                            )

                            if (selectedPreset != null) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = selectedPreset!!.description,
                                    fontSize = 11.sp,
                                    color = cyanColor,
                                    lineHeight = 14.sp
                                )
                            }
                        }

                        // Big Phase Symbol & Illumination Badge
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = moonData.phaseSymbol,
                                fontSize = 28.sp
                            )
                            Text(
                                text = "${String.format(Locale.US, "%.1f", moonData.illumination)}% Illum",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                color = cyanColor
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
                    Spacer(modifier = Modifier.height(12.dp))

                    // Key Metrics Grid
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        MetricItem(title = "Moon Phase", value = moonData.phaseName, color = cyanColor)
                        MetricItem(
                            title = "Moon Age",
                            value = "${String.format(Locale.US, "%.1f", moonData.ageDays)} days",
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        MetricItem(
                            title = "Altitude @ Sunset",
                            value = "${String.format(Locale.US, "%.1f", moonData.position.altitude)}°",
                            color = goldColor
                        )
                        MetricItem(
                            title = "Sighting Class",
                            value = "Class ${moonData.position.visibilityCode}",
                            color = when (moonData.position.visibilityCode) {
                                "A" -> Color(0xFF10B981)
                                "B" -> cyanColor
                                "C" -> goldColor
                                else -> Color(0xFFEC4899)
                            }
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Apply Selected Date to Dashboard Button
                    Button(
                        onClick = {
                            onDateSelected(targetYear, targetMonth, targetDay)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("apply_search_date_btn"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = cyanColor,
                            contentColor = Color.Black
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Apply Date to Entire Dashboard",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricItem(
    title: String,
    value: String,
    color: Color
) {
    Column {
        Text(
            text = title,
            fontSize = 9.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = color
        )
    }
}
