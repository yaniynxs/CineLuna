package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.layout.ContentScale
import com.cineluna.R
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

data class AstroTerm(
    val id: String,
    val term: String,
    val category: String, // "Lunar Mechanics", "Positioning", "Visibility Criteria", "Calendar & Time"
    val shortDef: String,
    val detailedDef: String,
    val formulaOrMetric: String? = null,
    val icon: ImageVector = Icons.Default.Info
)

val ASTRONOMICAL_TERMS_GLOSSARY = listOf(
    AstroTerm(
        id = "illumination",
        term = "Lunar Illumination",
        category = "Lunar Mechanics",
        shortDef = "The percentage of the Moon's visible surface lit by direct sunlight.",
        detailedDef = "Lunar illumination measures the fraction of the visible lunar disc illuminated by the Sun as observed from Earth. At New Moon (conjunction), illumination is 0.0%. During crescent sighting (Hilal), illumination is typically between 0.5% and 4.0%. At Full Moon, illumination reaches 100.0%.",
        formulaOrMetric = "Illumination = 50 * (1 - cos(Elongation)) %",
        icon = Icons.Default.Brightness6
    ),
    AstroTerm(
        id = "azimuth",
        term = "Azimuth",
        category = "Positioning",
        shortDef = "The horizontal compass angle of a celestial body measured clockwise from true North.",
        detailedDef = "Azimuth indicates the compass heading direction along the horizon where the Moon or Sun is positioned at sunset. True North is 0°, East is 90°, South is 180°, and West is 270°. Knowing the relative azimuth difference (DAZ) between Moon and Sun helps observers locate thin crescents.",
        formulaOrMetric = "Measured in degrees (0° to 360°)",
        icon = Icons.Default.CompassCalibration
    ),
    AstroTerm(
        id = "altitude",
        term = "Altitude (Elevation)",
        category = "Positioning",
        shortDef = "The vertical angle of the Moon above the true horizon at local sunset.",
        detailedDef = "Altitude is the angular height of the celestial center above the horizon. Topocentric altitude accounts for atmospheric refraction and observer location elevation. Higher altitude at sunset significantly improves crescent visibility by reducing atmospheric extinction.",
        formulaOrMetric = "0° at horizon, 90° directly overhead (Zenith)",
        icon = Icons.Default.Navigation
    ),
    AstroTerm(
        id = "crescent_phase",
        term = "Crescent Phase (Hilal)",
        category = "Lunar Mechanics",
        shortDef = "The thin, waxing sliver of sunlight visible on the Moon right after New Moon.",
        detailedDef = "In Islamic astronomy, the Hilal is the first visible waxing crescent moon after astronomical conjunction. Its sighting marks the beginning of a new Hijri month. Sighting requires a combination of sufficient moon age, elongation, lag time, and favorable atmospheric transparency.",
        formulaOrMetric = "Crescent Width (W) in arcminutes",
        icon = Icons.Default.Brightness3
    ),
    AstroTerm(
        id = "elongation",
        term = "Elongation (ARCL)",
        category = "Lunar Mechanics",
        shortDef = "The angular separation between the centers of the Sun and the Moon.",
        detailedDef = "Geocentric elongation (ARCL) measures the angle formed between Earth-Sun and Earth-Moon lines. According to the Danjon Limit, a crescent moon cannot reflect detectable light if elongation is below approximately 7.0° due to shadow irregularities on lunar mountains.",
        formulaOrMetric = "Danjon Threshold limit ≥ 7.0°",
        icon = Icons.AutoMirrored.Filled.CompareArrows
    ),
    AstroTerm(
        id = "lag_time",
        term = "Lag Time",
        category = "Calendar & Time",
        shortDef = "The duration in minutes between local sunset and local moonset.",
        detailedDef = "Lag time represents the time window available for observers after the Sun dips below the horizon before the Moon sets. A positive lag time (e.g. > 30 minutes) is crucial because it allows the twilight sky to darken sufficiently for faint crescent contrast.",
        formulaOrMetric = "Lag Time = Moonset Time - Sunset Time",
        icon = Icons.Default.Schedule
    ),
    AstroTerm(
        id = "yallop_q",
        term = "Yallop Criterion (q-value)",
        category = "Visibility Criteria",
        shortDef = "An astronomical formula combining crescent width and geocentric altitude to test visibility.",
        detailedDef = "Developed by Dr. B.D. Yallop of the Royal Greenwich Observatory, the q-value categorizes crescent visibility into 6 standardized classes:\n• Class A (q > +0.216): Easily visible to naked eye\n• Class B (+0.216 ≥ q > -0.060): Visible under perfect atmospheric conditions\n• Class C (-0.060 ≥ q > -0.160): May require optical aid (binoculars/telescope)\n• Class D (-0.160 ≥ q > -0.232): Optical aid strictly required\n• Class E (-0.232 ≥ q > -0.293): Not visible even with telescope\n• Class F (q ≤ -0.293): Below astronomical threshold / Inverted horizon",
        formulaOrMetric = "q = (ARCV - (11.8371 - 6.3226*W + 0.7319*W² - 0.00964*W³)) / 10",
        icon = Icons.Default.Assessment
    ),
    AstroTerm(
        id = "odeh_v",
        term = "Odeh Criterion (V-value)",
        category = "Visibility Criteria",
        shortDef = "A modern visibility algorithm by Mohammad Odeh assessing topocentric crescent thickness.",
        detailedDef = "Formulated by Mohammad Odeh (Islamic Crescents Observation Project), the Odeh V-value classifies visibility using topocentric crescent width (W') and topocentric arc of vision (ARCV'). It provides refined accuracy for binocular and naked-eye observational predictions globally.",
        formulaOrMetric = "V = ARCV' - (-0.1021*W'³ + 0.9577*W'² - 3.2351*W' + 8.8101)",
        icon = Icons.Default.Analytics
    ),
    AstroTerm(
        id = "astronomical_twilight",
        term = "Astronomical Twilight",
        category = "Calendar & Time",
        shortDef = "The period when the Sun is between 12° and 18° below the horizon.",
        detailedDef = "During astronomical twilight, sky illumination from scattered solar radiation becomes negligible. Sky background brightness reaches true darkness, allowing observers and sensitive optical instruments to detect extremely faint crescent moon contrast.",
        formulaOrMetric = "Solar Depression Angle = 18°",
        icon = Icons.Default.WbTwilight
    ),
    AstroTerm(
        id = "tabular_hijri",
        term = "Tabular Hijri Calendar",
        category = "Calendar & Time",
        shortDef = "A mathematical rule-based Islamic calendar with alternating 30 and 29 day months.",
        detailedDef = "The Tabular Islamic Calendar is a rule-based astronomical approximation with 354 days in a normal year and 355 days in a leap year across a 30-year cycle (11 leap years). While useful for administrative planning, religious dates depend on local observational crescent sighting.",
        formulaOrMetric = "Mean Synodic Month = 29.530589 days",
        icon = Icons.Default.CalendarMonth
    )
)

/**
 * Reusable clickable Help Tooltip Badge to be placed next to technical labels.
 */
@Composable
fun AstroTermTooltipBadge(
    termId: String,
    modifier: Modifier = Modifier
) {
    var showDialog by remember { mutableStateOf(false) }
    val termObj = remember(termId) { ASTRONOMICAL_TERMS_GLOSSARY.find { it.id == termId } }

    termObj?.let { astroTerm ->
        Box(
            modifier = modifier
                .clip(CircleShape)
                .clickable { showDialog = true }
                .padding(2.dp)
                .testTag("tooltip_badge_${termId}")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                contentDescription = "Help for ${astroTerm.term}",
                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f),
                modifier = Modifier.size(15.dp)
            )
        }

        if (showDialog) {
            SingleTermExplanationDialog(
                term = astroTerm,
                onDismiss = { showDialog = false }
            )
        }
    }
}

/**
 * Quick single term explanation popup dialog.
 */
@Composable
fun SingleTermExplanationDialog(
    term: AstroTerm,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .testTag("single_term_explanation_dialog")
                .border(
                    1.dp,
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                    RoundedCornerShape(18.dp)
                ),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .fillMaxWidth()
            ) {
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
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = term.icon,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = term.term,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = term.category,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.tertiary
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

                Spacer(modifier = Modifier.height(14.dp))

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
                ) {
                    Text(
                        text = term.shortDef,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(12.dp)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = term.detailedDef,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    lineHeight = 18.sp
                )

                term.formulaOrMetric?.let { formula ->
                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.25f)
                    ) {
                        Text(
                            text = formula,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Button(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("Got it", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

/**
 * Full Astronomical Glossary Help Screen & Search Dialog.
 */
@Composable
fun AstronomicalGlossaryDialog(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }

    val categories = remember {
        listOf("All", "Lunar Mechanics", "Positioning", "Visibility Criteria", "Calendar & Time")
    }

    val filteredTerms = remember(searchQuery, selectedCategory) {
        ASTRONOMICAL_TERMS_GLOSSARY.filter { term ->
            val matchesCategory = (selectedCategory == "All" || term.category == selectedCategory)
            val matchesSearch = searchQuery.isBlank() ||
                    term.term.contains(searchQuery, ignoreCase = true) ||
                    term.shortDef.contains(searchQuery, ignoreCase = true) ||
                    term.detailedDef.contains(searchQuery, ignoreCase = true)
            matchesCategory && matchesSearch
        }
    }

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = modifier
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.88f)
                .testTag("astronomical_glossary_dialog")
                .border(
                    1.dp,
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                    RoundedCornerShape(20.dp)
                ),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .fillMaxSize()
            ) {
                // Header Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = CircleShape,
                            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)),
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
                                text = "ASTRONOMICAL GLOSSARY",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 16.sp,
                                letterSpacing = 1.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Guide to lunar mechanics & sighting terms",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    IconButton(onClick = onDismissRequest) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Search Bar Input
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search terms (e.g. azimuth, Yallop, lag time)...") },
                    leadingIcon = {
                        Icon(Icons.Default.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Clear, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("glossary_search_input")
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Category Chips Row
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items(categories) { category ->
                        val isSelected = (selectedCategory == category)
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedCategory = category },
                            label = { Text(category, fontSize = 11.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium) },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.testTag("glossary_category_chip_${category.lowercase().replace(' ', '_')}")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Terms Cards List
                if (filteredTerms.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No matching astronomical terms found.",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(filteredTerms, key = { it.id }) { term ->
                            var isExpanded by remember { mutableStateOf(false) }

                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("glossary_card_${term.id}")
                                    .clickable { isExpanded = !isExpanded },
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            modifier = Modifier.weight(1f),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = term.icon,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = term.term,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.sp,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }

                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.4f)
                                        ) {
                                            Text(
                                                text = term.category,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.tertiary,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(6.dp))

                                    Text(
                                        text = term.shortDef,
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        lineHeight = 16.sp
                                    )

                                    AnimatedVisibility(visible = isExpanded) {
                                        Column(modifier = Modifier.padding(top = 10.dp)) {
                                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                                            Spacer(modifier = Modifier.height(8.dp))

                                            Text(
                                                text = term.detailedDef,
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                lineHeight = 16.sp
                                            )

                                            term.formulaOrMetric?.let { formula ->
                                                Spacer(modifier = Modifier.height(8.dp))
                                                Surface(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = MaterialTheme.colorScheme.surface
                                                ) {
                                                    Text(
                                                        text = formula,
                                                        fontSize = 10.sp,
                                                        fontFamily = FontFamily.Monospace,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.padding(8.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (isExpanded) "Tap to collapse" else "Tap for detailed explanation",
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
                                        )
                                        Icon(
                                            imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Bottom Close Button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Button(
                        onClick = onDismissRequest,
                        modifier = Modifier.testTag("close_glossary_button"),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Close Glossary", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
