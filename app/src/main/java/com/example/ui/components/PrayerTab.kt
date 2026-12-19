package com.example.ui.components

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.layout.ContentScale
import com.cineluna.R
import com.example.ui.theme.AppColors
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.automirrored.outlined.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.viewmodel.AssistantViewModel
import com.example.utils.MadinahAthanPlayer
import com.example.utils.MultiSourceLocationEngine
import com.example.utils.PrayerNotificationPreferences
import com.example.utils.PrayerTimeCalculator
import com.example.utils.PrayerType
import com.example.utils.TranslationHelper
import java.util.Calendar
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrayerTab(
    viewModel: AssistantViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lang by viewModel.selectedLanguage.collectAsState()
    val isDark by viewModel.isDarkTheme.collectAsState()

    val latitude by viewModel.latitude.collectAsState()
    val longitude by viewModel.longitude.collectAsState()
    val isLocationLoading by viewModel.isLocationLoading.collectAsState()
    val telemetry by viewModel.locationTelemetry.collectAsState()
    val altitudeMeters by viewModel.altitudeMeters.collectAsState()

    val prayerTimes by viewModel.calculatedPrayerTimes.collectAsState()
    val nextPrayer by viewModel.nextPrayerInfo.collectAsState()
    val monthlyTimes by viewModel.monthlyPrayerTimes.collectAsState()

    val selectedMethod by viewModel.prayerTimesMethod.collectAsState()
    val recommendedMethod by viewModel.geolocalizedRecommendedMethod.collectAsState()
    val selectedJuristic by viewModel.prayerTimesJuristic.collectAsState()
    val highLatRule by viewModel.highLatitudeRule.collectAsState()

    val selectedYear by viewModel.selectedYear.collectAsState()
    val selectedMonth by viewModel.selectedMonth.collectAsState()
    val selectedDay by viewModel.selectedDay.collectAsState()

    val prayerPrefs by viewModel.prayerNotificationPreferences.collectAsState()
    val scheduledPrayers by viewModel.scheduledPrayerAlerts.collectAsState()

    val isMadinahAthanPlaying by MadinahAthanPlayer.isPlaying.collectAsStateWithLifecycle()
    val currentAthanPrayer by MadinahAthanPlayer.currentPrayerAlert.collectAsStateWithLifecycle()

    var showManualLocationDialog by remember { mutableStateOf(false) }
    var showMonthlyScheduleDialog by remember { mutableStateOf(false) }
    var showSettingsCard by remember { mutableStateOf(false) }
    var showNotificationSettingsDialog by remember { mutableStateOf(false) }
    var showIslamicHolidaysDialog by remember { mutableStateOf(false) }

    // Accompanist Location Permission Controller for GPS Coordinates
    val locationPermissionController = rememberLocationPermissionFlow {
        viewModel.fetchLocation(context)
    }

    // Runtime Notification Permission Launcher (Android 13+)
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            viewModel.updatePrayerNotificationPreferences(context, prayerPrefs.copy(masterEnabled = true))
            Toast.makeText(context, "Prayer notifications enabled! Alarms active.", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(context, "Notification permission is required for prayer alarms", Toast.LENGTH_LONG).show()
        }
    }

    fun toggleMasterNotifications() {
        if (!prayerPrefs.masterEnabled) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    return
                }
            }
            viewModel.updatePrayerNotificationPreferences(context, prayerPrefs.copy(masterEnabled = true))
            Toast.makeText(context, "Prayer notifications enabled! Alarms synchronized.", Toast.LENGTH_SHORT).show()
        } else {
            viewModel.updatePrayerNotificationPreferences(context, prayerPrefs.copy(masterEnabled = false))
            Toast.makeText(context, "Prayer notifications paused.", Toast.LENGTH_SHORT).show()
        }
    }

    val prayerListState = androidx.compose.foundation.lazy.rememberLazyListState()

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val horizontalPad = if (maxWidth >= 840.dp) 24.dp else 16.dp

        TabScrollSliderContainer(
            listState = prayerListState,
            modifier = Modifier.fillMaxSize(),
            tagPrefix = "prayer_slider"
        ) {
            LazyColumn(
                state = prayerListState,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("prayer_tab_content"),
                contentPadding = PaddingValues(start = horizontalPad, end = horizontalPad, top = 16.dp, bottom = 80.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
            // 1. Daily Prayer Timetable (Top Card of Prayer Tab)
            prayerTimes?.let { times ->
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("daily_prayer_schedule_card"),
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            // Section Title & Date
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "DAILY PRAYER TIMETABLE",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${times.dayOfWeek}, ${times.dateStr} • ${times.methodName}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                FilledTonalIconButton(
                                    onClick = { showSettingsCard = !showSettingsCard },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Tune,
                                        contentDescription = "Prayer Calculation Settings",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            // Calculation & Method Settings Collapsible Card
                            AnimatedVisibility(visible = showSettingsCard) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Text(
                                            text = "CALCULATION CONVENTIONS",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )

                                        // Method Selector
                                        Column {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text("Calculation Standard:", style = MaterialTheme.typography.bodySmall)
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                                                ) {
                                                    Text(
                                                        text = "Local: ${recommendedMethod.name}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(4.dp))
                                            PrayerTimeCalculator.CalculationMethod.values().forEach { method ->
                                                val isRecommended = method == recommendedMethod
                                                FilterChip(
                                                    selected = selectedMethod == method,
                                                    onClick = { viewModel.requestPrayerTimesMethodChange(method) },
                                                    label = {
                                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                                            Text(method.displayName, fontSize = 12.sp)
                                                            if (isRecommended) {
                                                                Spacer(modifier = Modifier.width(6.dp))
                                                                Surface(
                                                                    shape = RoundedCornerShape(4.dp),
                                                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                                                                ) {
                                                                    Text(
                                                                        text = "Local Standard",
                                                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                                                                        fontSize = 9.sp,
                                                                        fontWeight = FontWeight.Bold,
                                                                        color = MaterialTheme.colorScheme.primary
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    },
                                                    modifier = Modifier.padding(vertical = 2.dp)
                                                )
                                            }
                                        }

                                        // Asr Juristic Selector
                                        Column {
                                            Text("Asr Juristic Method:", style = MaterialTheme.typography.bodySmall)
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                PrayerTimeCalculator.AsrJuristic.values().forEach { juristic ->
                                                    FilterChip(
                                                        selected = selectedJuristic == juristic,
                                                        onClick = { viewModel.setPrayerTimesJuristic(juristic) },
                                                        label = { Text(juristic.displayName, fontSize = 12.sp) }
                                                    )
                                                }
                                            }
                                        }

                                        // High Latitude Rule
                                        Column {
                                            Text("High Latitude Rule:", style = MaterialTheme.typography.bodySmall)
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                PrayerTimeCalculator.HighLatitudeRule.values().forEach { rule ->
                                                    FilterChip(
                                                        selected = highLatRule == rule,
                                                        onClick = { viewModel.setHighLatitudeRule(rule) },
                                                        label = { Text(rule.displayName, fontSize = 12.sp) }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Prayer Cards List with Individual Notification Bell Toggles
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                PrayerTimeItemRow(
                                    prayerType = PrayerType.IMSAK,
                                    name = "Imsak",
                                    time = times.imsak,
                                    iconEmoji = "🌙",
                                    subtitle = "10m before Fajr (Fast start prep)",
                                    isHighlighted = false,
                                    isNotificationActive = prayerPrefs.isPrayerEnabled(PrayerType.IMSAK),
                                    onToggleNotification = {
                                        val now = prayerPrefs.isPrayerEnabled(PrayerType.IMSAK)
                                        viewModel.toggleIndividualPrayerNotification(context, PrayerType.IMSAK, !now)
                                        Toast.makeText(context, if (!now) "Notification enabled for Imsak" else "Notification muted for Imsak", Toast.LENGTH_SHORT).show()
                                    }
                                )

                                PrayerTimeItemRow(
                                    prayerType = PrayerType.FAJR,
                                    name = "Fajr (Subuh)",
                                    time = times.fajr,
                                    iconEmoji = "🌄",
                                    subtitle = "Dawn prayer",
                                    isHighlighted = nextPrayer?.name?.contains("Fajr") == true,
                                    isNotificationActive = prayerPrefs.isPrayerEnabled(PrayerType.FAJR),
                                    onToggleNotification = {
                                        val now = prayerPrefs.isPrayerEnabled(PrayerType.FAJR)
                                        viewModel.toggleIndividualPrayerNotification(context, PrayerType.FAJR, !now)
                                        Toast.makeText(context, if (!now) "Notification enabled for Fajr" else "Notification muted for Fajr", Toast.LENGTH_SHORT).show()
                                    }
                                )

                                PrayerTimeItemRow(
                                    prayerType = PrayerType.SUNRISE,
                                    name = "Sunrise (Shuruq)",
                                    time = times.sunrise,
                                    iconEmoji = "☀️",
                                    subtitle = "Solar disc emergence",
                                    isHighlighted = nextPrayer?.name?.contains("Sunrise") == true,
                                    isNotificationActive = prayerPrefs.isPrayerEnabled(PrayerType.SUNRISE),
                                    onToggleNotification = {
                                        val now = prayerPrefs.isPrayerEnabled(PrayerType.SUNRISE)
                                        viewModel.toggleIndividualPrayerNotification(context, PrayerType.SUNRISE, !now)
                                        Toast.makeText(context, if (!now) "Notification enabled for Sunrise" else "Notification muted for Sunrise", Toast.LENGTH_SHORT).show()
                                    }
                                )

                                PrayerTimeItemRow(
                                    prayerType = PrayerType.DHUHR,
                                    name = "Dhuhr (Dzuhur)",
                                    time = times.dhuhr,
                                    iconEmoji = "☀️",
                                    subtitle = "Solar transit / midday",
                                    isHighlighted = nextPrayer?.name?.contains("Dhuhr") == true,
                                    isNotificationActive = prayerPrefs.isPrayerEnabled(PrayerType.DHUHR),
                                    onToggleNotification = {
                                        val now = prayerPrefs.isPrayerEnabled(PrayerType.DHUHR)
                                        viewModel.toggleIndividualPrayerNotification(context, PrayerType.DHUHR, !now)
                                        Toast.makeText(context, if (!now) "Notification enabled for Dhuhr" else "Notification muted for Dhuhr", Toast.LENGTH_SHORT).show()
                                    }
                                )

                                PrayerTimeItemRow(
                                    prayerType = PrayerType.ASR,
                                    name = "Asr (Ashar)",
                                    time = times.asr,
                                    iconEmoji = "🌤️",
                                    subtitle = "Mid-afternoon prayer",
                                    isHighlighted = nextPrayer?.name?.contains("Asr") == true,
                                    isNotificationActive = prayerPrefs.isPrayerEnabled(PrayerType.ASR),
                                    onToggleNotification = {
                                        val now = prayerPrefs.isPrayerEnabled(PrayerType.ASR)
                                        viewModel.toggleIndividualPrayerNotification(context, PrayerType.ASR, !now)
                                        Toast.makeText(context, if (!now) "Notification enabled for Asr" else "Notification muted for Asr", Toast.LENGTH_SHORT).show()
                                    }
                                )

                                PrayerTimeItemRow(
                                    prayerType = PrayerType.MAGHRIB,
                                    name = "Maghrib (Sunset)",
                                    time = times.maghrib,
                                    iconEmoji = "🌇",
                                    subtitle = "Sunset prayer & Iftar",
                                    isHighlighted = nextPrayer?.name?.contains("Maghrib") == true,
                                    isNotificationActive = prayerPrefs.isPrayerEnabled(PrayerType.MAGHRIB),
                                    onToggleNotification = {
                                        val now = prayerPrefs.isPrayerEnabled(PrayerType.MAGHRIB)
                                        viewModel.toggleIndividualPrayerNotification(context, PrayerType.MAGHRIB, !now)
                                        Toast.makeText(context, if (!now) "Notification enabled for Maghrib" else "Notification muted for Maghrib", Toast.LENGTH_SHORT).show()
                                    }
                                )

                                PrayerTimeItemRow(
                                    prayerType = PrayerType.ISHA,
                                    name = "Isha (Isya)",
                                    time = times.isha,
                                    iconEmoji = "🌌",
                                    subtitle = "Night prayer",
                                    isHighlighted = nextPrayer?.name?.contains("Isha") == true,
                                    isNotificationActive = prayerPrefs.isPrayerEnabled(PrayerType.ISHA),
                                    onToggleNotification = {
                                        val now = prayerPrefs.isPrayerEnabled(PrayerType.ISHA)
                                        viewModel.toggleIndividualPrayerNotification(context, PrayerType.ISHA, !now)
                                        Toast.makeText(context, if (!now) "Notification enabled for Isha" else "Notification muted for Isha", Toast.LENGTH_SHORT).show()
                                    }
                                )
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                            // Night Portions (Islamic Midnight and Last Third)
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "NIGHT WATCH & QIYAAM (TAHAJJUD)",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Surface(
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            Text("Islamic Midnight", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text(times.midnight, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                            Text("Halving Maghrib-Fajr", style = MaterialTheme.typography.bodySmall, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                    Surface(
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.5f)
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            Text("Last 1/3 (Tahajjud)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onTertiaryContainer)
                                            Text(times.lastThirdOfNight, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, color = MaterialTheme.colorScheme.onTertiaryContainer)
                                            Text("Optimal Supplication", style = MaterialTheme.typography.bodySmall, fontSize = 10.sp, color = MaterialTheme.colorScheme.onTertiaryContainer)
                                        }
                                    }
                                }
                            }

                            // Button to view Full Month Schedule
                            OutlinedButton(
                                onClick = { showMonthlyScheduleDialog = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("btn_monthly_timetable"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(imageVector = Icons.Default.CalendarMonth, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("View Full Month Timetable (${times.dateStr.substring(0, 7)})")
                            }

                            // Button to view Islamic Holidays & Lunar Milestones
                            OutlinedButton(
                                onClick = { showIslamicHolidaysDialog = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("btn_prayer_islamic_holidays"),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.6f))
                            ) {
                                Text(text = "🌙", fontSize = 14.sp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Upcoming Islamic Holidays & Lunar Milestones")
                            }
                        }
                    }
                }
            }

            // Hero CineLuna Logo Branding Header Card
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("cineluna_prayer_branding_banner"),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isDark) Color(0xFF09152F).copy(alpha = 0.92f)
                        else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                    ),
                    border = BorderStroke(
                        1.dp,
                        if (isDark) AppColors.MoonGold.copy(alpha = 0.45f)
                        else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            border = BorderStroke(1.5.dp, AppColors.MoonGold.copy(alpha = 0.75f)),
                            shadowElevation = 4.dp,
                            modifier = Modifier.size(54.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_cineluna_logo_1791707639754),
                                contentDescription = "CineLuna Logo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "CINELUNA CELESTIAL",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isDark) AppColors.GlowMoonGold else MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.2.sp
                                )
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = if (isDark) AppColors.CineLunaPurpleVariant else MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                                ) {
                                    Text(
                                        text = "Topocentric GPS",
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isDark) AppColors.GlowLilac else MaterialTheme.colorScheme.primary
                                    )
                                }
                            }

                            Text(
                                text = "Precision Local Prayer Schedule",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )

                            Text(
                                text = "Synchronized to current geodetic location, elevation dip & sun/moon dynamics",
                                style = MaterialTheme.typography.bodySmall,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Location Permission Banner for accurate GPS coordinates
            item {
                LocationPermissionCardBanner(
                    controller = locationPermissionController,
                    modifier = Modifier.fillMaxWidth()
                )
            }

        // 1. Hero Location & Signal Telemetry Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("location_telemetry_card"),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isDark) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f)
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Header Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = telemetry.sourceType.icon,
                                    fontSize = 20.sp
                                )
                            }
                            Column {
                                Text(
                                    text = "LOCATION & SIGNAL TELEMETRY",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp
                                )
                                Text(
                                    text = telemetry.cityName.ifEmpty { "Active Observatory Station" },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        // Auto-refresh Location button
                        IconButton(
                            onClick = { locationPermissionController.requestLocationAccess() },
                            modifier = Modifier
                                .testTag("btn_refresh_location")
                                .size(44.dp),
                            enabled = !isLocationLoading
                        ) {
                            if (isLocationLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "Refresh Location via GPS, BTS & Wi-Fi",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    // Source Description Badge
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Sensors,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = telemetry.sourceDescription,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    // Coordinates & Accuracy Metrics
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "LATITUDE",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = String.format(Locale.US, "%.5f° %s", kotlin.math.abs(latitude), if (latitude >= 0) "N" else "S"),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "LONGITUDE",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = String.format(Locale.US, "%.5f° %s", kotlin.math.abs(longitude), if (longitude >= 0) "E" else "W"),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                        Column(modifier = Modifier.weight(0.8f)) {
                            Text(
                                text = "ACCURACY",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = if (telemetry.accuracyMeters > 0) "±${telemetry.accuracyMeters.toInt()}m" else "N/A",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        }
                    }

                    // Actions Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { locationPermissionController.requestLocationAccess() },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("btn_auto_bts_wifi"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.MyLocation,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Auto Lock (BTS/Wi-Fi/GPS)", fontSize = 12.sp)
                        }

                        FilledTonalButton(
                            onClick = { showManualLocationDialog = true },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("btn_manual_location")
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

        // 1B. High-Precision Astronomical Sun & Moon Movement Telemetry Card
        item {
            AstronomicalSunMoonPrecisionCard(
                prayerTimes = prayerTimes,
                latitude = latitude,
                longitude = longitude,
                altitudeMeters = altitudeMeters,
                isDark = isDark,
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Regional Method Deviation Alert Banner (Shown if current method departs from geolocalized standard)
        if (selectedMethod != recommendedMethod) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("prayer_method_deviation_banner"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f)
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.WarningAmber,
                            contentDescription = "Alert",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Non-Local Calculation Method Active",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.error
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Using ${selectedMethod.name} instead of the geolocalized standard (${recommendedMethod.name}). Prayer times may deviate from local mosques and municipal azan broadcasts.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        FilledTonalButton(
                            onClick = { viewModel.resetToGeolocalizedMethod() },
                            modifier = Modifier.testTag("btn_reset_to_geolocalized_method"),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text("Reset", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // 2. Next Prayer Real-time Countdown Card
        nextPrayer?.let { next ->
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("next_prayer_countdown_card"),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AccessTime,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "NEXT PRAYER",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    letterSpacing = 1.sp
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primary
                            ) {
                                Text(
                                    text = next.timeStr,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Column {
                                Text(
                                    text = next.name,
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = "Time Remaining",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                                )
                            }

                            Text(
                                text = next.remainingFormatted,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        // Countdown Progress Bar
                        LinearProgressIndicator(
                            progress = { next.progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                        )
                    }
                }
            }
        }

        // 3. Dedicated Prayer Start Notification System Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("prayer_start_notification_card"),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (prayerPrefs.masterEnabled) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    }
                ),
                border = BorderStroke(
                    1.dp,
                    if (prayerPrefs.masterEnabled) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Header with Master Switch
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (prayerPrefs.masterEnabled) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (prayerPrefs.masterEnabled) Icons.Default.NotificationsActive else Icons.Default.NotificationsOff,
                                    contentDescription = null,
                                    tint = if (prayerPrefs.masterEnabled) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = "PRAYER TIME NOTIFICATIONS",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    letterSpacing = 1.sp
                                )
                                Text(
                                    text = "Start Time Alert Alarms",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Switch(
                            checked = prayerPrefs.masterEnabled,
                            onCheckedChange = { toggleMasterNotifications() },
                            modifier = Modifier.testTag("switch_prayer_notif_master")
                        )
                    }

                    // Description text
                    Text(
                        text = if (prayerPrefs.masterEnabled) {
                            "Real-time notifications are enabled. An alarm and notification banner will trigger automatically when each prayer starts."
                        } else {
                            "Enable notifications to receive instant audio & vibration alerts whenever a prayer time begins."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    // Active Alarms Status Badge & Quick Chips
                    val activePrayersCount = listOf(
                        prayerPrefs.fajrEnabled,
                        prayerPrefs.dhuhrEnabled,
                        prayerPrefs.asrEnabled,
                        prayerPrefs.maghribEnabled,
                        prayerPrefs.ishaEnabled
                    ).count { it }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (prayerPrefs.masterEnabled) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Alarm,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (prayerPrefs.masterEnabled) "$activePrayersCount of 5 Daily Prayers Active" else "All Alarms Inactive",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Text(
                                text = if (prayerPrefs.advanceMinutes == 0) "At exact time" else "${prayerPrefs.advanceMinutes}m advance",
                                style = MaterialTheme.typography.bodySmall,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    // Active Madinah Mosque Athan Sounding Banner
                    AnimatedVisibility(visible = isMadinahAthanPlaying) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFF065F46),
                            border = BorderStroke(1.dp, Color(0xFF10B981)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("banner_madinah_athan_playing")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("🕌", fontSize = 22.sp)
                                    Column {
                                        Text(
                                            text = "Athan: Al-Masjid an-Nabawi",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                        Text(
                                            text = "${currentAthanPrayer ?: "Prayer Alert"} • Authentic Madinah Recording",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontSize = 11.sp,
                                            color = Color(0xFFD1FAE5)
                                        )
                                    }
                                }

                                FilledTonalButton(
                                    onClick = { MadinahAthanPlayer.stop() },
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = MaterialTheme.colorScheme.errorContainer,
                                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                                    ),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                    modifier = Modifier.testTag("btn_stop_madinah_athan")
                                ) {
                                    Icon(Icons.Default.Stop, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Stop", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    // Madinah Mosque Athan Voice Tile
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF10B981).copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("🕌", fontSize = 18.sp)
                                Column {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "Madinah Mosque Athan Voice",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isDark) Color(0xFF6EE7B7) else Color(0xFF047857)
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(4.dp),
                                            color = Color(0xFF10B981).copy(alpha = 0.2f)
                                        ) {
                                            Text(
                                                text = "Verified Archive",
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = Color(0xFF10B981),
                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = "Al-Masjid an-Nabawi official recording • Offline bundled",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            FilledTonalButton(
                                onClick = {
                                    MadinahAthanPlayer.togglePlayPreview(context)
                                },
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = if (isMadinahAthanPlaying) MaterialTheme.colorScheme.errorContainer else Color(0xFF10B981).copy(alpha = 0.25f),
                                    contentColor = if (isMadinahAthanPlaying) MaterialTheme.colorScheme.onErrorContainer else Color(0xFF10B981)
                                ),
                                modifier = Modifier.testTag("btn_listen_madinah_athan")
                            ) {
                                Icon(
                                    imageVector = if (isMadinahAthanPlaying) Icons.Default.Stop else Icons.Default.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (isMadinahAthanPlaying) "Stop" else "Listen",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    // Action Buttons: Test Notification & Advanced Configuration
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                viewModel.triggerTestPrayerNotification(context, PrayerType.FAJR)
                                Toast.makeText(context, "Test notification dispatched with Madinah Athan! 🔔", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("btn_test_prayer_notif"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Test Alert", fontSize = 12.sp)
                        }

                        FilledTonalButton(
                            onClick = { showNotificationSettingsDialog = true },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("btn_prayer_notif_settings"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Tune,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Options & Sound", fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
    }
    }

    // 5. Manual Location Dialog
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

    // 6. Monthly Prayer Schedule Dialog
    if (showMonthlyScheduleDialog) {
        AlertDialog(
            onDismissRequest = { showMonthlyScheduleDialog = false },
            title = {
                Text(
                    text = "MONTHLY TIMETABLE (${String.format(java.util.Locale.US, "%04d-%02d", selectedYear, selectedMonth)})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(monthlyTimes) { row ->
                        val isToday = row.dayOfMonth == selectedDay
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isToday) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                            border = if (isToday) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${row.dayOfMonth} (${row.dayOfWeek})",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "F: ${row.fajr} • D: ${row.dhuhr} • A: ${row.asr} • M: ${row.maghrib} • I: ${row.isha}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showMonthlyScheduleDialog = false }) {
                    Text("Close")
                }
            }
        )
    }

    // 7. Prayer Notification Settings Dialog
    if (showNotificationSettingsDialog) {
        PrayerNotificationSettingsDialog(
            preferences = prayerPrefs,
            scheduledItems = scheduledPrayers,
            prayerTimes = prayerTimes,
            onDismissRequest = { showNotificationSettingsDialog = false },
            onSavePreferences = { newPrefs ->
                viewModel.updatePrayerNotificationPreferences(context, newPrefs)
                Toast.makeText(context, "Prayer notification preferences updated!", Toast.LENGTH_SHORT).show()
            },
            onTestNotification = { type ->
                viewModel.triggerTestPrayerNotification(context, type)
                Toast.makeText(context, "Test notification dispatched for ${type.displayName}! 🔔", Toast.LENGTH_SHORT).show()
            }
        )
    }

    if (showIslamicHolidaysDialog) {
        val (currentHijriYear, _) = remember(selectedYear, selectedMonth, selectedDay) {
            com.example.utils.IslamicEventsEngine.getUpcomingAndAnnualEvents(selectedYear, selectedMonth, selectedDay)
        }
        IslamicHolidaysFullDialog(
            initialHijriYear = currentHijriYear,
            currentYear = selectedYear,
            currentMonth = selectedMonth,
            currentDay = selectedDay,
            onDismissRequest = { showIslamicHolidaysDialog = false },
            onSelectDate = { y, m, d ->
                viewModel.setDate(y, m, d)
                showIslamicHolidaysDialog = false
            }
        )
    }
}

@Composable
private fun PrayerTimeItemRow(
    prayerType: PrayerType,
    name: String,
    time: String,
    iconEmoji: String,
    subtitle: String,
    isHighlighted: Boolean,
    isNotificationActive: Boolean,
    onToggleNotification: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isHighlighted) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
        border = if (isHighlighted) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Text(text = iconEmoji, fontSize = 20.sp)
                Column {
                    Text(
                        text = name,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (isHighlighted) FontWeight.Bold else FontWeight.SemiBold,
                        color = if (isHighlighted) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Individual Prayer Notification Bell Toggle Button
                IconButton(
                    onClick = onToggleNotification,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("btn_toggle_notif_${prayerType.key.lowercase()}")
                ) {
                    Icon(
                        imageVector = if (isNotificationActive) Icons.Default.NotificationsActive else Icons.Outlined.NotificationsOff,
                        contentDescription = "Toggle notification for $name",
                        tint = if (isNotificationActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                        modifier = Modifier.size(20.dp)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (isHighlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
                ) {
                    Text(
                        text = time,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        color = if (isHighlighted) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
fun AstronomicalSunMoonPrecisionCard(
    prayerTimes: PrayerTimeCalculator.PrayerTimes?,
    latitude: Double,
    longitude: Double,
    altitudeMeters: Double,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val precision = prayerTimes?.precisionDetails
    val solar = precision?.solarMovement
    val lunar = precision?.lunarMovement
    var showExplanationDialog by remember { mutableStateOf(false) }

    Card(
        modifier = modifier.testTag("astronomical_sun_moon_precision_card"),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isDark) AppColors.CineLunaNebulaSurface.copy(alpha = 0.85f)
            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.9f)
        ),
        border = BorderStroke(
            1.dp,
            if (isDark) AppColors.CineLunaBorder.copy(alpha = 0.5f)
            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header with Astronomical Engine Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(AppColors.CelestialGold.copy(alpha = 0.85f), AppColors.GlowViolet)
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("☀️🌙", fontSize = 16.sp)
                    }
                    Column {
                        Text(
                            text = "ASTRONOMICAL DYNAMICS & PRECISION",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isDark) AppColors.GlowMoonGold else MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = "Sun & Moon Movement Tracker",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                IconButton(
                    onClick = { showExplanationDialog = true },
                    modifier = Modifier.size(36.dp).testTag("btn_astronomical_info")
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = "Astronomical Precision Details",
                        tint = if (isDark) AppColors.GlowPeriwinkle else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Topocentric Elevation & Horizon Dip Badge
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (isDark) AppColors.CineLunaVoid.copy(alpha = 0.7f) else MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, if (isDark) AppColors.CineLunaBorder.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("📍 Topocentric Elevation:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = "${altitudeMeters.toInt()} m",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (isDark) AppColors.GlowCyan else MaterialTheme.colorScheme.primary
                            )
                        }
                        Text(
                            text = String.format(
                                Locale.US,
                                "Dip: %.2f° • Refraction: %.1f' • Dip Corr: ±%.1fm",
                                precision?.elevationDipAngleDeg ?: 0.0,
                                precision?.atmosphericRefractionArcmin ?: 34.0,
                                precision?.horizonCorrectionMinutes ?: 0.0
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isDark) AppColors.CineLunaPurpleVariant else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                    ) {
                        Text(
                            text = "NOAA/Meeus",
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            color = if (isDark) AppColors.GlowLilac else MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            // 1. Sun Movement Section
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (isDark) Color(0xFF131A3D).copy(alpha = 0.7f) else MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, if (isDark) AppColors.CelestialGold.copy(alpha = 0.3f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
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
                            Text("☀️", fontSize = 18.sp)
                            Text(
                                text = "SOLAR MOVEMENT & TRANSIT",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isDark) AppColors.GlowMoonGold else Color(0xFFB45309)
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (solar?.isDaylight == true) Color(0xFFEAB308).copy(alpha = 0.2f) else Color(0xFF64748B).copy(alpha = 0.2f)
                        ) {
                            Text(
                                text = if (solar?.isDaylight == true) "☀️ Daylight Active" else "🌙 Below Horizon",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (solar?.isDaylight == true) (if (isDark) AppColors.GlowMoonGold else Color(0xFFB45309)) else Color.Gray
                            )
                        }
                    }

                    // Metrics Row (Altitude, Azimuth, Solar Noon / Zawal, EoT)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("SUN ALTITUDE", style = MaterialTheme.typography.labelSmall, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = String.format(Locale.US, "%.1f°", solar?.sunAltitudeDeg ?: 0.0),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                color = if ((solar?.sunAltitudeDeg ?: 0.0) >= 0.0) (if (isDark) AppColors.GlowMoonGold else Color(0xFFD97706)) else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Column {
                            Text("SUN AZIMUTH", style = MaterialTheme.typography.labelSmall, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = String.format(Locale.US, "%.1f° %s", solar?.sunAzimuthDeg ?: 0.0, solar?.cardinalDirection ?: "S"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }

                        Column {
                            Text("SOLAR NOON (ZAWAL)", style = MaterialTheme.typography.labelSmall, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = solar?.solarNoonZawalStr ?: "--:--",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }

                        Column {
                            Text("EQUATION OF TIME", style = MaterialTheme.typography.labelSmall, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = String.format(Locale.US, "%+.1f min", solar?.equationOfTimeMinutes ?: 0.0),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }

                    // Daylight Progress Bar
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Daylight Arc Duration: ${solar?.daylightDurationFormatted ?: "--"}",
                                style = MaterialTheme.typography.bodySmall,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = String.format(Locale.US, "Declination δ: %.2f°", solar?.declinationDeg ?: 0.0),
                                style = MaterialTheme.typography.bodySmall,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        LinearProgressIndicator(
                            progress = { solar?.sunProgressPercent ?: 0f },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = AppColors.CelestialGold,
                            trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                        )
                    }
                }
            }

            // 2. Moon Movement Section
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (isDark) Color(0xFF14133B).copy(alpha = 0.7f) else MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, if (isDark) AppColors.GlowViolet.copy(alpha = 0.3f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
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
                            Text(lunar?.phaseEmoji ?: "🌙", fontSize = 18.sp)
                            Text(
                                text = "LUNAR MOVEMENT & MAGHRIB SHIFT",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isDark) AppColors.GlowViolet else MaterialTheme.colorScheme.tertiary
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (lunar?.isMoonVisible == true) AppColors.GlowViolet.copy(alpha = 0.2f) else Color(0xFF64748B).copy(alpha = 0.2f)
                        ) {
                            Text(
                                text = if (lunar?.isMoonVisible == true) "✨ Above Horizon" else "🌑 Below Horizon",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (lunar?.isMoonVisible == true) (if (isDark) AppColors.GlowLilac else MaterialTheme.colorScheme.primary) else Color.Gray
                            )
                        }
                    }

                    // Metrics Row (Altitude, Azimuth, Illumination, Mukts/Lag Time)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("MOON ALTITUDE", style = MaterialTheme.typography.labelSmall, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = String.format(Locale.US, "%.1f°", lunar?.moonAltitudeDeg ?: 0.0),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                color = if ((lunar?.moonAltitudeDeg ?: 0.0) >= 0.0) (if (isDark) AppColors.GlowLilac else MaterialTheme.colorScheme.primary) else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Column {
                            Text("MOON AZIMUTH", style = MaterialTheme.typography.labelSmall, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = String.format(Locale.US, "%.1f° %s", lunar?.moonAzimuthDeg ?: 0.0, lunar?.cardinalDirection ?: "E"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }

                        Column {
                            Text("ILLUMINATION", style = MaterialTheme.typography.labelSmall, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = String.format(Locale.US, "%.1f%%", lunar?.illuminationPercent ?: 0.0),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }

                        Column {
                            Text("SUNSET LAG (MUKTS)", style = MaterialTheme.typography.labelSmall, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = "${lunar?.lagTimeMinutes ?: 0} min",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                color = if ((lunar?.lagTimeMinutes ?: 0) > 0) (if (isDark) AppColors.GlowCyan else MaterialTheme.colorScheme.secondary) else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Moonrise / Moonset Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Phase: ${lunar?.phaseName ?: "Crescent"}",
                            style = MaterialTheme.typography.bodySmall,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Rise: ${lunar?.moonriseStr ?: "--"} • Set: ${lunar?.moonsetStr ?: "--"}",
                            style = MaterialTheme.typography.bodySmall,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Crescent Visibility Rating at Sunset
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isDark) AppColors.CineLunaVoid.copy(alpha = 0.5f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Maghrib Crescent Sighting:",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = lunar?.crescentVisibilityRating ?: "Evaluating ephemeris",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isDark) AppColors.GlowMoonGold else MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }

    // Explanation Dialog for Astronomical Precision
    if (showExplanationDialog) {
        AlertDialog(
            onDismissRequest = { showExplanationDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("🔭", fontSize = 20.sp)
                    Text("High-Precision Astronomical Standards", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "This application computes prayer schedules and lunar day transitions using rigorous astronomical ephemeris standards:",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "• Topocentric Elevation Correction: Accounts for handset altitude above sea level (${altitudeMeters.toInt()}m). The geometric horizon dips by 0.0347° * √h, making sunrise and sunset occur at earlier/later geometric horizons.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "• NOAA & Jean Meeus Iterative Solar Ephemeris: Instead of fixing declination at midday, solar coordinates converge iteratively for Fajr, Sunrise, Asr, Sunset, and Isha at the precise second of each celestial event.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "• Local Barometric Refraction: Calculates light bending based on atmospheric density and pressure gradients at observer altitude.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "• Solar Transit & Zawal Clearance: Dhuhr starts when the solar disk fully clears the local meridian (1.5 minutes buffer past true zenith transit).",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "• Moon Movement & Maghrib Day Start: In the Islamic calendar, days transition at Maghrib (sunset). The Moon's topocentric altitude, azimuth, and lag time (Mukts) govern the beginning of new months and White Days (Ayyam al-Beed).",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showExplanationDialog = false }) {
                    Text("Close")
                }
            }
        )
    }
}
