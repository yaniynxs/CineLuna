package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EditLocation
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AppColors
import com.example.ui.viewmodel.AssistantViewModel
import com.example.utils.AstronomyExtra
import com.example.utils.QiblaSensorEngine
import com.example.utils.TranslationHelper
import java.util.Locale

/**
 * Dedicated Ka'bah Direction tab hosting the live geomagnetic/rotation-vector Qibla compass,
 * geodesic distance/bearing telemetry to Al-Masjid al-Haram, and station coordinate controls.
 */
@Composable
fun KabahDirectionTab(
    viewModel: AssistantViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lang by viewModel.selectedLanguage.collectAsState()
    val isDark by viewModel.isDarkTheme.collectAsState()
    val latitude by viewModel.latitude.collectAsState()
    val longitude by viewModel.longitude.collectAsState()
    val telemetry by viewModel.locationTelemetry.collectAsState()
    val qiblaInfo by viewModel.qiblaInfo.collectAsState()

    var showManualLocationDialog by remember { mutableStateOf(false) }
    var showFullQiblaFinderDialog by remember { mutableStateOf(false) }

    val qiblaSensorEngine = remember(context) { QiblaSensorEngine(context) }
    val locationPermissionController = rememberLocationPermissionFlow {
        viewModel.fetchLocation(context)
    }

    val geodesicQibla = remember(latitude, longitude) {
        AstronomyExtra.calculateQibla(latitude, longitude)
    }

    val listState = rememberLazyListState()

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isTabletWide = maxWidth >= 700.dp
        val horizontalPad = if (maxWidth >= 840.dp) 24.dp else 16.dp

        TabScrollSliderContainer(
            listState = listState,
            modifier = Modifier.fillMaxSize(),
            tagPrefix = "kabah_slider"
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("kabah_direction_tab_content"),
                contentPadding = PaddingValues(start = horizontalPad, end = horizontalPad, top = 16.dp, bottom = 80.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val compassCard: @Composable () -> Unit = {
                    QiblaCompassFinderCard(
                        sensorEngine = qiblaSensorEngine,
                        userLatitude = latitude,
                        userLongitude = longitude,
                        onOpenFullCompass = { showFullQiblaFinderDialog = true },
                        modifier = Modifier.testTag("qibla_compass_finder_card")
                    )
                }

                val summaryCard: @Composable () -> Unit = {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("kabah_geodesic_summary_card"),
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isDark) Color(0xFF0E1438).copy(alpha = 0.9f)
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                        ),
                        border = BorderStroke(
                            1.dp,
                            if (isDark) AppColors.MoonGold.copy(alpha = 0.35f)
                            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                        )
                    ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Explore,
                                contentDescription = "Qibla Direction Telemetry",
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = TranslationHelper.get("kabah_direction_full", lang).uppercase(Locale.US),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = TranslationHelper.get("qibla_bearing", lang),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "${String.format(Locale.US, "%.2f", qiblaInfo?.qiblaDirectionDeg ?: geodesicQibla.bearing)}°",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFamily = FontFamily.Monospace,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }

                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = TranslationHelper.get("distance_kaaba", lang),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "${qiblaInfo?.distanceKm?.toInt() ?: geodesicQibla.distanceKm.toInt()} km",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFamily = FontFamily.Monospace,
                                        color = MaterialTheme.colorScheme.tertiary
                                    )
                                }
                            }
                        }

                        Text(
                            text = "Station: ${telemetry.cityName.ifEmpty { "Current Observatory" }} (${
                                String.format(Locale.US, "%.4f°%s, %.4f°%s",
                                    kotlin.math.abs(latitude), if (latitude >= 0) "N" else "S",
                                    kotlin.math.abs(longitude), if (longitude >= 0) "E" else "W"
                                )
                            }) • Target: Ka'bah, Makkah (21.4225°N, 39.8262°E)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { locationPermissionController.requestLocationAccess() },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("kabah_btn_auto_gps"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MyLocation,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Refresh GPS", fontSize = 12.sp)
                            }

                            FilledTonalButton(
                                onClick = { showManualLocationDialog = true },
                                modifier = Modifier.testTag("kabah_btn_manual_location"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.EditLocation,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Set Manual", fontSize = 12.sp)
                            }
                        }
                    }
                }
                }

                if (isTabletWide) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 1080.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Box(modifier = Modifier.weight(1f)) { compassCard() }
                            Box(modifier = Modifier.weight(1f)) { summaryCard() }
                        }
                    }
                } else {
                    item { compassCard() }
                    item { summaryCard() }
                }

                // 3. Location permission prompt if needed
                item {
                    Box(modifier = Modifier.fillMaxWidth().widthIn(max = 1080.dp)) {
                        LocationPermissionCardBanner(
                            controller = locationPermissionController,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }

    if (showManualLocationDialog) {
        LocationSelectionDialog(
            currentLat = latitude,
            currentLon = longitude,
            currentLocationSource = telemetry.sourceDescription,
            onDismissRequest = { showManualLocationDialog = false },
            onApplyCoordinates = { lat, lon, name ->
                viewModel.setLocationManually(lat, lon, name)
                showManualLocationDialog = false
            },
            onTriggerGpsFetch = {
                locationPermissionController.requestLocationAccess()
                showManualLocationDialog = false
            }
        )
    }

    if (showFullQiblaFinderDialog) {
        QiblaFinderDialog(
            sensorEngine = qiblaSensorEngine,
            userLatitude = latitude,
            userLongitude = longitude,
            locationName = telemetry.sourceDescription,
            onDismissRequest = { showFullQiblaFinderDialog = false }
        )
    }
}
