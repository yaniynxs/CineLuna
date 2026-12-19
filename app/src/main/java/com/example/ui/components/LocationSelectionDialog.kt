package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import java.util.Locale

data class LocationPreset(
    val name: String,
    val country: String,
    val latitude: Double,
    val longitude: Double,
    val isObservatory: Boolean = false
)

private val GLOBAL_ASTRONOMY_PRESETS = listOf(
    LocationPreset("Al-Khatim Astronomical Observatory (ICOP)", "UAE (Abu Dhabi)", 24.0833, 54.8333, isObservatory = true),
    LocationPreset("Royal Observatory Greenwich (HMNAO)", "United Kingdom", 51.4769, 0.0005, isObservatory = true),
    LocationPreset("The Virtual Telescope Project (Bellatrix)", "Italy (Rome)", 41.5544, 13.3283, isObservatory = true),
    LocationPreset("NASA JPL Goldstone Astronomy Complex", "USA (California)", 35.4267, -116.8900, isObservatory = true),
    LocationPreset("Sudair Astronomical Observatory (KACST)", "Saudi Arabia", 25.8975, 45.3444, isObservatory = true),
    LocationPreset("Helwan National Observatory (NRIAG)", "Egypt", 29.8606, 31.3439, isObservatory = true),
    LocationPreset("US Naval Observatory (USNO)", "USA (Washington DC)", 38.9215, -77.0669, isObservatory = true),
    LocationPreset("Makkah (Mecca)", "Saudi Arabia", 21.4225, 39.8262, isObservatory = true),
    LocationPreset("Madinah", "Saudi Arabia", 24.4672, 39.6108, isObservatory = true),
    LocationPreset("Jakarta", "Indonesia", -6.2088, 106.8456),
    LocationPreset("Cairo", "Egypt", 30.0444, 31.2357, isObservatory = true),
    LocationPreset("Rabat", "Morocco", 34.0209, -6.8416),
    LocationPreset("Istanbul", "Turkey", 41.0082, 28.9784),
    LocationPreset("Riyadh", "Saudi Arabia", 24.7136, 46.6753),
    LocationPreset("Kuala Lumpur", "Malaysia", 3.1390, 101.6869),
    LocationPreset("Karachi", "Pakistan", 24.8607, 67.0011),
    LocationPreset("Tehran", "Iran", 35.6892, 51.3890),
    LocationPreset("New York", "USA", 40.7128, -74.0060),
    LocationPreset("Los Angeles", "USA", 34.0522, -118.2437),
    LocationPreset("Tokyo", "Japan", 35.6762, 139.6503),
    LocationPreset("Sydney", "Australia", -33.8688, 151.2093),
    LocationPreset("Johannesburg", "South Africa", -26.2041, 28.0473)
)

/**
 * A comprehensive, user-friendly Location & Coordinates Selection Dialog.
 * Allows users to enter latitude and longitude manually, search/select preset global observatories & cities,
 * or trigger GPS location fetching for highly accurate lunar visibility predictions.
 */
@Composable
fun LocationSelectionDialog(
    currentLat: Double,
    currentLon: Double,
    currentLocationSource: String,
    onDismissRequest: () -> Unit,
    onApplyCoordinates: (lat: Double, lon: Double, name: String) -> Unit,
    onTriggerGpsFetch: () -> Unit,
    modifier: Modifier = Modifier
) {
    var latText by remember { mutableStateOf(String.format(Locale.US, "%.5f", currentLat)) }
    var lonText by remember { mutableStateOf(String.format(Locale.US, "%.5f", currentLon)) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedPresetName by remember { mutableStateOf("") }

    // Validation
    val parsedLat = latText.toDoubleOrNull()
    val parsedLon = lonText.toDoubleOrNull()
    val isLatValid = parsedLat != null && parsedLat >= -90.0 && parsedLat <= 90.0
    val isLonValid = parsedLon != null && parsedLon >= -180.0 && parsedLon <= 180.0
    val isValidInput = isLatValid && isLonValid

    val filteredPresets = remember(searchQuery) {
        if (searchQuery.isBlank()) {
            GLOBAL_ASTRONOMY_PRESETS
        } else {
            GLOBAL_ASTRONOMY_PRESETS.filter {
                it.name.contains(searchQuery, ignoreCase = true) ||
                        it.country.contains(searchQuery, ignoreCase = true)
            }
        }
    }

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = modifier
                .fillMaxWidth(0.92f)
                .wrapContentHeight()
                .testTag("manual_location_dialog")
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                    shape = RoundedCornerShape(20.dp)
                ),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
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
                                imageVector = Icons.Default.MyLocation,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Station Location",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Configure position for moon calculations",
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

                Spacer(modifier = Modifier.height(16.dp))

                // GPS Quick Action Banner
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
                ) {
                    Row(
                        modifier = Modifier
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Current Station: $currentLocationSource",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = String.format(Locale.US, "%.4f° N, %.4f° E", currentLat, currentLon),
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Button(
                            onClick = {
                                onTriggerGpsFetch()
                                onDismissRequest()
                            },
                            modifier = Modifier.testTag("use_gps_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Satellite,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Use GPS", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Section 1: Manual Coordinates Fields
                Text(
                    text = "CUSTOM GEOGRAPHIC COORDINATES",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.tertiary,
                    letterSpacing = 1.sp
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Latitude Input
                    OutlinedTextField(
                        value = latText,
                        onValueChange = {
                            latText = it
                            selectedPresetName = ""
                        },
                        label = { Text("Latitude (°N)") },
                        placeholder = { Text("21.4225") },
                        isError = !isLatValid,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("latitude_input"),
                        shape = RoundedCornerShape(10.dp),
                        trailingIcon = {
                            if (latText.isNotBlank()) {
                                IconButton(onClick = { latText = ""; selectedPresetName = "" }) {
                                    Icon(Icons.Default.Clear, contentDescription = "Clear", modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    )

                    // Longitude Input
                    OutlinedTextField(
                        value = lonText,
                        onValueChange = {
                            lonText = it
                            selectedPresetName = ""
                        },
                        label = { Text("Longitude (°E)") },
                        placeholder = { Text("39.8262") },
                        isError = !isLonValid,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("longitude_input"),
                        shape = RoundedCornerShape(10.dp),
                        trailingIcon = {
                            if (lonText.isNotBlank()) {
                                IconButton(onClick = { lonText = ""; selectedPresetName = "" }) {
                                    Icon(Icons.Default.Clear, contentDescription = "Clear", modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    )
                }

                AnimatedVisibility(visible = !isValidInput) {
                    Text(
                        text = "Latitude must be [-90, 90] and Longitude [-180, 180]",
                        color = MaterialTheme.colorScheme.error,
                        fontSize = 10.sp,
                        modifier = Modifier.padding(top = 4.dp, start = 2.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Section 2: Global Presets Search & Selection
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "GLOBAL ASTRONOMY STATIONS",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.tertiary,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = "${filteredPresets.size} stations",
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Search Box
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search city or observatory...", fontSize = 12.sp) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                    )
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Scrollable Presets Grid/List
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 180.dp),
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
                ) {
                    LazyColumn(
                        modifier = Modifier.padding(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(filteredPresets) { preset ->
                            val isSelected = selectedPresetName == preset.name ||
                                    (parsedLat == preset.latitude && parsedLon == preset.longitude)

                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        latText = preset.latitude.toString()
                                        lonText = preset.longitude.toString()
                                        selectedPresetName = preset.name
                                    }
                                    .testTag("preset_city_chip_${preset.name.lowercase().replace(" ", "_")}"),
                                shape = RoundedCornerShape(8.dp),
                                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                                border = if (isSelected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null
                            ) {
                                Row(
                                    modifier = Modifier
                                        .padding(horizontal = 10.dp, vertical = 8.dp)
                                        .fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = if (preset.isObservatory) Icons.Default.TravelExplore else Icons.Default.LocationCity,
                                            contentDescription = null,
                                            tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column {
                                            Text(
                                                text = preset.name,
                                                fontSize = 12.sp,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = preset.country,
                                                fontSize = 10.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    Text(
                                        text = String.format(Locale.US, "%.2f°, %.2f°", preset.latitude, preset.longitude),
                                        fontSize = 10.sp,
                                        fontFamily = FontFamily.Monospace,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Bottom Action Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onDismissRequest,
                        modifier = Modifier.testTag("cancel_location_button")
                    ) {
                        Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Button(
                        enabled = isValidInput,
                        onClick = {
                            if (parsedLat != null && parsedLon != null) {
                                val nameStr = if (selectedPresetName.isNotBlank()) {
                                    "$selectedPresetName (Manual)"
                                } else {
                                    "Custom Station (${String.format(Locale.US, "%.2f", parsedLat)}, ${String.format(Locale.US, "%.2f", parsedLon)})"
                                }
                                onApplyCoordinates(parsedLat, parsedLon, nameStr)
                                onDismissRequest()
                            }
                        },
                        modifier = Modifier.testTag("apply_coordinates_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Apply Station", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
