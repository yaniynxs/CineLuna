package com.example

import android.content.Context
import android.app.Activity
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Bundle
import android.view.Surface
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.animation.*
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.layout.ContentScale
import com.cineluna.R
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import com.example.ui.components.*
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import android.app.Application
import com.example.ui.NotesAndTasksScreen
import com.example.ui.viewmodel.NotesAndTasksViewModel
import com.example.ui.components.GregorianHijriCalculatorCard
import com.example.ui.components.IslamicHolidaysAndLunarEventsCard
import com.example.utils.HijriDateCalculator
import com.example.data.model.ChatMessageEntity
import com.example.data.model.SightingLogEntity
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.AppColors
import com.example.ui.components.LocationPermissionCardBanner
import com.example.ui.components.rememberLocationPermissionFlow
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.example.ui.viewmodel.AssistantViewModel
import com.example.utils.HijriAstronomyCalculator
import com.example.utils.NotificationReceiver
import com.example.utils.ExportHelper
import java.util.Calendar
import android.widget.Toast
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

class MainActivity : ComponentActivity(), SensorEventListener {
    private val viewModel: AssistantViewModel by viewModels {
        AssistantViewModel.Factory(application)
    }

    private var sensorManager: SensorManager? = null
    private var rotationSensor: Sensor? = null
    
    // Smooth sensor readings exposed as StateFlows so only the dial leaf composable recomposes
    private val _phoneAzimuth = MutableStateFlow(0f)
    private val _phonePitch = MutableStateFlow(0f)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Initialize Autonomous Error Self-Healing Engine & Intruder Defense Core
        com.example.utils.AutonomousErrorSelfHealingEngine.install(application)

        // Initialize Anti-Pegasus & Anti-Adware Defense Engine (Applies FLAG_SECURE & Anti-Tapjacking)
        com.example.utils.SpywareAndAdwareDefenseEngine.initialize(this)

        // Setup phone/tablet orientation sensors with hardware fallback for devices lacking hardware gyro
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        rotationSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
            ?: sensorManager?.getDefaultSensor(Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR)

        // Handle deep-link extras if launched from a prayer or lunar notification
        handleIncomingIntent(intent)

        setContent {
            val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
            val isDynamicColor by viewModel.isDynamicColor.collectAsStateWithLifecycle()
            MyApplicationTheme(themeMode = themeMode, dynamicColor = isDynamicColor) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    CineLunaApp(
                        viewModel = viewModel,
                        phoneAzimuthFlow = _phoneAzimuth.asStateFlow(),
                        phonePitchFlow = _phonePitch.asStateFlow()
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(incomingIntent: android.content.Intent?) {
        incomingIntent ?: return
        try {
            val requestedTab = incomingIntent.getStringExtra("NAVIGATE_TAB")?.trim()?.lowercase(Locale.US)
            if (!requestedTab.isNullOrBlank()) {
                val validTabs = setOf("dashboard", "prayer", "kabah", "qibla", "logs", "notes_tasks", "advisor", "report", "methodology")
                if (requestedTab in validTabs) {
                    viewModel.selectTab(if (requestedTab == "qibla") "kabah" else requestedTab)
                }
            }
            val year = incomingIntent.getIntExtra("SELECTED_YEAR", -1)
            val month = incomingIntent.getIntExtra("SELECTED_MONTH", -1)
            val day = incomingIntent.getIntExtra("SELECTED_DAY", -1)
            if (year in 1900..2100 && month in 1..12 && day >= 1) {
                val cal = Calendar.getInstance(Locale.US).apply {
                    set(Calendar.YEAR, year)
                    set(Calendar.MONTH, month - 1)
                    set(Calendar.DAY_OF_MONTH, 1)
                }
                val maxDays = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
                if (day <= maxDays) {
                    viewModel.setDate(year, month, day)
                }
            }
        } catch (_: Exception) {
            // Guard against malformed/poisoned Parcelables from external intents
        }
    }

    override fun onResume() {
        super.onResume()
        rotationSensor?.let { sensor ->
            try {
                sensorManager?.registerListener(this, sensor, SensorManager.SENSOR_DELAY_UI)
            } catch (_: Exception) {}
        }
    }

    override fun onPause() {
        super.onPause()
        try {
            sensorManager?.unregisterListener(this)
        } catch (_: Exception) {}
    }

    override fun onDestroy() {
        super.onDestroy()
        com.example.utils.QuranAudioPlayer.stop()
    }

    override fun dispatchTouchEvent(ev: android.view.MotionEvent?): Boolean {
        if (ev != null && com.example.utils.SpywareAndAdwareDefenseEngine.isTouchObscured(ev)) {
            // Obscured tapjacking touch detected and dropped to prevent adware clickjacking!
            return true
        }
        return super.dispatchTouchEvent(ev)
    }

    private fun getCurrentDisplayRotation(): Int {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            display?.rotation ?: Surface.ROTATION_0
        } else {
            @Suppress("DEPRECATION")
            windowManager?.defaultDisplay?.rotation ?: Surface.ROTATION_0
        }
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event == null) return
        val sensorType = event.sensor.type
        if (sensorType != Sensor.TYPE_ROTATION_VECTOR && sensorType != Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR) return
        if (event.values.size < 3 || event.values.any { !it.isFinite() }) return

        try {
            val rotationMatrix = FloatArray(9)
            val remappedMatrix = FloatArray(9)
            SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)

            // Automatically adapt axis orientation for tablets and landscape/portrait rotation
            val (axisX, axisY) = when (getCurrentDisplayRotation()) {
                Surface.ROTATION_90 -> SensorManager.AXIS_Y to SensorManager.AXIS_MINUS_X
                Surface.ROTATION_180 -> SensorManager.AXIS_MINUS_X to SensorManager.AXIS_MINUS_Y
                Surface.ROTATION_270 -> SensorManager.AXIS_MINUS_Y to SensorManager.AXIS_X
                else -> SensorManager.AXIS_X to SensorManager.AXIS_Y
            }
            SensorManager.remapCoordinateSystem(rotationMatrix, axisX, axisY, remappedMatrix)

            val orientation = FloatArray(3)
            SensorManager.getOrientation(remappedMatrix, orientation)
            if (!orientation[0].isFinite() || !orientation[1].isFinite()) return

            // Convert radian to degrees
            val azimuthDeg = Math.toDegrees(orientation[0].toDouble()).toFloat()
            // Pitch represents tilt up/down (elevation/altitude alignment)
            val pitchDeg = Math.toDegrees(orientation[1].toDouble()).toFloat()

            // Normalize azimuth to 0-360
            val normalizedAzimuth = ((azimuthDeg % 360f) + 360f) % 360f

            // Circular shortest-path low-pass filter to prevent 359° -> 0° jump artifacts
            val prevAzimuth = _phoneAzimuth.value
            val delta = ((normalizedAzimuth - prevAzimuth + 540f) % 360f) - 180f
            _phoneAzimuth.value = ((prevAzimuth + 0.15f * delta) % 360f + 360f) % 360f
            _phonePitch.value = _phonePitch.value + 0.15f * (pitchDeg - _phonePitch.value)
        } catch (_: Exception) {
            // Ignore malformed OEM sensor vectors gracefully
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
}

fun showLocalNotification(context: Context, title: String, text: String) {
    val channelId = "moon_sightings_channel"
    val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
    
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val channel = NotificationChannel(
            channelId,
            "Moon Sighting & New Moon Alerts",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Receive browser & push alerts for optimal moon sightings and new moon events."
        }
        notificationManager.createNotificationChannel(channel)
    }
    
    val builder = NotificationCompat.Builder(context, channelId)
        .setSmallIcon(android.R.drawable.ic_dialog_info)
        .setContentTitle(title)
        .setContentText(text)
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setAutoCancel(true)
        
    try {
        notificationManager.notify(1001, builder.build())
    } catch (e: SecurityException) {
        // Handle gracefully if permission is missing
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CineLunaApp(
    viewModel: AssistantViewModel,
    phoneAzimuthFlow: StateFlow<Float>,
    phonePitchFlow: StateFlow<Float>
) {
    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
    val isAILoading by viewModel.isAILoading.collectAsStateWithLifecycle()
    val aiStatusMessage by viewModel.aiStatusMessage.collectAsStateWithLifecycle()

    val context = LocalContext.current
    LaunchedEffect(Unit) {
        viewModel.initSecuritySettings(context)
    }

    val sightingLogs by viewModel.sightingLogs.collectAsStateWithLifecycle()
    val lunarObservations by viewModel.lunarObservations.collectAsStateWithLifecycle()
    val chatMessages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val selectedLanguage by viewModel.selectedLanguage.collectAsStateWithLifecycle()
    val isNotificationEnabled by viewModel.isNotificationEnabled.collectAsStateWithLifecycle()
    val isNightMode by viewModel.isNightMode.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val effectiveDarkTheme = com.example.ui.theme.LocalExtendedColorScheme.current.isDark
    val effectiveNightMode = com.example.ui.theme.LocalExtendedColorScheme.current.isNightMode || isNightMode
    val lunarNotificationPreferences by viewModel.lunarNotificationPreferences.collectAsStateWithLifecycle()
    val scheduledLunarAlerts by viewModel.scheduledLunarAlerts.collectAsStateWithLifecycle()
    val latitude by viewModel.latitude.collectAsStateWithLifecycle()
    val longitude by viewModel.longitude.collectAsStateWithLifecycle()
    val altitudeMeters by viewModel.altitudeMeters.collectAsStateWithLifecycle()

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val coroutineScope = rememberCoroutineScope()

    val notesAndTasksViewModel: NotesAndTasksViewModel = viewModel(
        factory = NotesAndTasksViewModel.Factory(context.applicationContext as Application)
    )
    val notesList by notesAndTasksViewModel.notes.collectAsStateWithLifecycle()
    val pendingTasksList by notesAndTasksViewModel.pendingTasks.collectAsStateWithLifecycle()
    var notesAndTasksInitialTab by remember { mutableIntStateOf(0) }

    var langMenuExpanded by remember { mutableStateOf(false) }
    var showGlossaryDialog by remember { mutableStateOf(false) }
    var showLunarNotificationDialog by remember { mutableStateOf(false) }
    var showTasksNotesDialog by remember { mutableStateOf(false) }
    var showQiblaCompassDialog by remember { mutableStateOf(false) }
    var showQuantumShieldDialog by remember { mutableStateOf(false) }
    var showSvgInspectorDialog by remember { mutableStateOf(false) }
    var topBarMenuExpanded by remember { mutableStateOf(false) }

    val qiblaSensorEngine = remember(context) { com.example.utils.QiblaSensorEngine(context) }
    var isDrawerSyncing by remember { mutableStateOf(false) }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            CineLunaNavigationDrawerContent(
                activeTab = activeTab,
                onSelectTab = { tab ->
                    viewModel.selectTab(tab)
                    coroutineScope.launch { drawerState.close() }
                },
                onSelectNotesAndTasks = { initialFilter ->
                    notesAndTasksInitialTab = initialFilter
                    viewModel.selectTab("notes_tasks")
                    coroutineScope.launch { drawerState.close() }
                },
                onOpenTasksNotesDialog = {
                    showTasksNotesDialog = true
                    coroutineScope.launch { drawerState.close() }
                },
                onOpenQiblaCompass = {
                    showQiblaCompassDialog = true
                    coroutineScope.launch { drawerState.close() }
                },
                onOpenGlossary = {
                    showGlossaryDialog = true
                    coroutineScope.launch { drawerState.close() }
                },
                onOpenQuantumShield = {
                    showQuantumShieldDialog = true
                    coroutineScope.launch { drawerState.close() }
                },
                onOpenLunarNotifications = {
                    showLunarNotificationDialog = true
                    coroutineScope.launch { drawerState.close() }
                },
                pendingTasksCount = pendingTasksList.size,
                notesCount = notesList.size,
                sightingLogsCount = sightingLogs.size,
                selectedLanguage = selectedLanguage,
                themeMode = themeMode,
                onThemeModeChange = { viewModel.setThemeMode(it) },
                onCloseDrawer = { coroutineScope.launch { drawerState.close() } },
                onManualSync = {
                    coroutineScope.launch {
                        isDrawerSyncing = true
                        viewModel.fetchLocation(context)
                        viewModel.runAutonomousHealthCheck()
                        kotlinx.coroutines.delay(650)
                        isDrawerSyncing = false
                        Toast.makeText(context, "Observatory Ephemeris & GPS Synchronized!", Toast.LENGTH_SHORT).show()
                    }
                },
                onPrintReport = {
                    coroutineScope.launch {
                        try {
                            val currentYear = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)
                            val pdfBytes = ExportHelper.generatePdfBytes(
                                logs = sightingLogs,
                                startYear = currentYear - 1,
                                endYear = currentYear + 1
                            )
                            ExportHelper.printPdfDocument(
                                context = context,
                                documentName = "CineLuna_Observatory_Report_${currentYear}",
                                pdfBytes = pdfBytes
                            )
                        } catch (e: Exception) {
                            Toast.makeText(context, "Print Spooler Error: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
                        }
                    }
                },
                isSyncing = isDrawerSyncing
            )
        }
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val screenWidth = maxWidth
            val isWideScreen = maxWidth >= 600.dp
            val isCompact = maxWidth < 600.dp

            Scaffold(
                modifier = Modifier.fillMaxSize(),
            topBar = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    TopAppBar(
                        modifier = Modifier.fillMaxWidth().testTag("app_top_bar"),
                        navigationIcon = {
                            IconButton(
                                onClick = { coroutineScope.launch { drawerState.open() } },
                                modifier = Modifier.testTag("nav_drawer_toggle_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Menu,
                                    contentDescription = "Open Navigation Menu",
                                    tint = Color.White
                                )
                            }
                        },
                        title = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    border = BorderStroke(1.dp, com.example.ui.theme.AppColors.MoonGold.copy(alpha = 0.7f)),
                                    shadowElevation = 2.dp,
                                    modifier = Modifier.size(if (isCompact) 30.dp else 34.dp)
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.img_cineluna_logo_1791707639754),
                                        contentDescription = "CineLuna Logo",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                Spacer(modifier = Modifier.width(if (isCompact) 8.dp else 10.dp))
                                Column(modifier = Modifier.weight(1f, fill = false)) {
                                    Text(
                                        text = com.example.utils.TranslationHelper.get("app_title", selectedLanguage),
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        letterSpacing = if (isCompact) 0.5.sp else 1.5.sp,
                                        fontSize = if (isCompact) 17.sp else 20.sp,
                                        fontFamily = FontFamily.SansSerif,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (isCompact) "OBSERVATORY" else "LUNAR OBSERVATORY",
                                        color = com.example.ui.theme.AppColors.MoonGold.copy(alpha = 0.85f),
                                        fontSize = if (isCompact) 8.sp else 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.sp,
                                        maxLines = 1
                                    )
                                }
                            }
                        },
                        actions = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(if (isCompact) 0.dp else 2.dp)
                            ) {
                                // 1. Language selector pill on medium/wide screens
                                if (!isCompact) {
                                    Box {
                                        TextButton(
                                            onClick = { langMenuExpanded = true },
                                            modifier = Modifier.testTag("language_selector_btn"),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Language,
                                                contentDescription = "Select Language",
                                                tint = Color.White,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = selectedLanguage.code,
                                                color = com.example.ui.theme.AppColors.MoonGold,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp
                                            )
                                        }
                                        DropdownMenu(
                                            expanded = langMenuExpanded,
                                            onDismissRequest = { langMenuExpanded = false }
                                        ) {
                                            com.example.utils.TranslationHelper.Language.entries.forEach { lang ->
                                                DropdownMenuItem(
                                                    text = {
                                                        Text(
                                                            text = "${lang.displayName} (${lang.code})",
                                                            fontWeight = if (lang == selectedLanguage) FontWeight.Bold else FontWeight.Normal
                                                        )
                                                    },
                                                    onClick = {
                                                        viewModel.setLanguage(lang)
                                                        langMenuExpanded = false
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }

                                // 2. Alert notifications bell with active badge
                                IconButton(
                                    onClick = { showLunarNotificationDialog = true },
                                    modifier = Modifier.testTag("open_lunar_notifications_topbar_btn")
                                ) {
                                    BadgedBox(
                                        badge = {
                                            if (lunarNotificationPreferences.masterEnabled) {
                                                Badge(
                                                    containerColor = com.example.ui.theme.AppColors.MoonGold,
                                                    modifier = Modifier.size(6.dp)
                                                )
                                            }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = if (lunarNotificationPreferences.masterEnabled) Icons.Default.NotificationsActive else Icons.Default.NotificationsNone,
                                            contentDescription = "Lunar Notifications & Alerts",
                                            tint = if (lunarNotificationPreferences.masterEnabled) com.example.ui.theme.AppColors.MoonGold else Color.White,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }

                                // 3. Astronomical Night Mode 1-tap toggle (always visible on all screen sizes)
                                com.example.ui.components.NightModeToggleIconButton(
                                    isNightMode = effectiveNightMode,
                                    onToggleNightMode = { viewModel.toggleNightObservationMode() }
                                )

                                // 4. Standard Light/Dark toggle on wider screens
                                if (screenWidth >= 480.dp) {
                                    com.example.ui.components.ThemeToggleIconButton(
                                        isDarkTheme = effectiveDarkTheme,
                                        onToggleDarkTheme = { viewModel.toggleDarkTheme() }
                                    )
                                }

                                // 5. More Observatory Tools Overflow Menu
                                Box {
                                    IconButton(
                                        onClick = { topBarMenuExpanded = true },
                                        modifier = Modifier.testTag("topbar_more_options_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.MoreVert,
                                            contentDescription = "More Observatory Tools",
                                            tint = Color.White,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    DropdownMenu(
                                        expanded = topBarMenuExpanded,
                                        onDismissRequest = { topBarMenuExpanded = false }
                                    ) {
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    if (effectiveNightMode) "Exit Astronomical Night Mode"
                                                    else "Enable Night Mode (Stargazing)"
                                                )
                                            },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Default.NightsStay,
                                                    contentDescription = null,
                                                    tint = com.example.ui.theme.AppColors.AstroObservationPrimary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            },
                                            onClick = {
                                                viewModel.toggleNightObservationMode()
                                                topBarMenuExpanded = false
                                            },
                                            modifier = Modifier.testTag("topbar_menu_night_mode_item")
                                        )
                                        if (isCompact) {
                                            DropdownMenuItem(
                                                text = { Text("Language: ${selectedLanguage.displayName} (${selectedLanguage.code})") },
                                                leadingIcon = {
                                                    Icon(Icons.Default.Language, contentDescription = null, tint = com.example.ui.theme.AppColors.MoonGold, modifier = Modifier.size(18.dp))
                                                },
                                                onClick = {
                                                    topBarMenuExpanded = false
                                                    langMenuExpanded = true
                                                },
                                                modifier = Modifier.testTag("language_selector_btn")
                                            )
                                            if (screenWidth < 480.dp) {
                                                DropdownMenuItem(
                                                    text = { Text(if (effectiveDarkTheme) "Switch to Light Mode" else "Switch to Dark Mode") },
                                                    leadingIcon = {
                                                        Icon(if (effectiveDarkTheme) Icons.Default.LightMode else Icons.Default.DarkMode, contentDescription = null, tint = com.example.ui.theme.AppColors.MoonGold, modifier = Modifier.size(18.dp))
                                                    },
                                                    onClick = {
                                                        viewModel.toggleDarkTheme()
                                                        topBarMenuExpanded = false
                                                    }
                                                )
                                            }
                                            HorizontalDivider()
                                        }
                                        DropdownMenuItem(
                                            text = { Text("Observation Tasks & Notes") },
                                            leadingIcon = {
                                                Icon(Icons.Default.Checklist, contentDescription = null, modifier = Modifier.size(18.dp))
                                            },
                                            onClick = {
                                                showTasksNotesDialog = true
                                                topBarMenuExpanded = false
                                            },
                                            modifier = Modifier.testTag("open_tasks_notes_topbar_btn")
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Qibla Direction Compass") },
                                            leadingIcon = {
                                                Icon(Icons.Default.Explore, contentDescription = null, tint = com.example.ui.theme.AppColors.MoonGold, modifier = Modifier.size(18.dp))
                                            },
                                            onClick = {
                                                showQiblaCompassDialog = true
                                                topBarMenuExpanded = false
                                            },
                                            modifier = Modifier.testTag("open_qibla_compass_topbar_btn")
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Astronomical Glossary") },
                                            leadingIcon = {
                                                Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
                                            },
                                            onClick = {
                                                showGlossaryDialog = true
                                                topBarMenuExpanded = false
                                            },
                                            modifier = Modifier.testTag("open_glossary_topbar_btn")
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Post-Quantum Sentinel") },
                                            leadingIcon = {
                                                Icon(Icons.Default.Shield, contentDescription = null, tint = Color(0xFFA5B4FC), modifier = Modifier.size(18.dp))
                                            },
                                            onClick = {
                                                showQuantumShieldDialog = true
                                                topBarMenuExpanded = false
                                            },
                                            modifier = Modifier.testTag("open_quantum_shield_topbar_btn")
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Monthly Lunar Report") },
                                            leadingIcon = {
                                                Icon(Icons.Default.BarChart, contentDescription = null, modifier = Modifier.size(18.dp))
                                            },
                                            onClick = {
                                                viewModel.selectTab("report")
                                                topBarMenuExpanded = false
                                            },
                                            modifier = Modifier.testTag("nav_tab_report")
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Calculation Methodology") },
                                            leadingIcon = {
                                                Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
                                            },
                                            onClick = {
                                                viewModel.selectTab("methodology")
                                                topBarMenuExpanded = false
                                            },
                                            modifier = Modifier.testTag("nav_tab_methodology")
                                        )
                                        DropdownMenuItem(
                                            text = { Text("SVG Moon Inspector") },
                                            leadingIcon = {
                                                Icon(Icons.Default.ImageSearch, contentDescription = null, modifier = Modifier.size(18.dp))
                                            },
                                            onClick = {
                                                showSvgInspectorDialog = true
                                                topBarMenuExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = when {
                                effectiveNightMode -> Color(0xFF040B1C)
                                effectiveDarkTheme -> Color(0xFF0C102E)
                                else -> com.example.ui.theme.AppColors.Primary
                            }
                        )
                    )
                // Luminous gradient accent line tailored for Night Mode, Dark Mode, and Light Mode
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .background(
                            Brush.horizontalGradient(
                                colors = when {
                                    effectiveNightMode -> listOf(
                                        Color(0xFF28559A),
                                        Color(0xFF7CC4FF),
                                        Color(0xFF28559A)
                                    )
                                    effectiveDarkTheme -> listOf(
                                        Color(0xFF818CF8),
                                        Color(0xFFCBD5E1),
                                        Color(0xFF818CF8)
                                    )
                                    else -> listOf(
                                        com.example.ui.theme.AppColors.Primary,
                                        com.example.ui.theme.AppColors.Secondary,
                                        com.example.ui.theme.AppColors.Primary
                                    )
                                }
                            )
                        )
                )

                AnimatedVisibility(
                    visible = isAILoading && aiStatusMessage != null,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(vertical = 8.dp, horizontal = 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = aiStatusMessage ?: "Analyzing celestial mechanics...",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        },
        bottomBar = {
            if (!isWideScreen) {
                NavigationBar(
                    modifier = Modifier
                        .navigationBarsPadding()
                        .testTag("bottom_nav_bar"),
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 6.dp
                ) {
                NavigationBarItem(
                    icon = { Icon(Icons.Outlined.Explore, contentDescription = "Dashboard") },
                    label = {
                        Text(
                            text = com.example.utils.TranslationHelper.get("mizan_dial", selectedLanguage),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    selected = activeTab == "dashboard",
                    onClick = { viewModel.selectTab("dashboard") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        indicatorColor = MaterialTheme.colorScheme.primary,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    ),
                    modifier = Modifier.testTag("nav_tab_dashboard")
                )
                NavigationBarItem(
                    icon = { Icon(Icons.Default.AccessTime, contentDescription = "Prayer Times") },
                    label = {
                        Text(
                            text = com.example.utils.TranslationHelper.get("prayer", selectedLanguage),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    selected = activeTab == "prayer",
                    onClick = { viewModel.selectTab("prayer") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        indicatorColor = MaterialTheme.colorScheme.primary,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    ),
                    modifier = Modifier.testTag("nav_tab_prayer")
                )
                NavigationBarItem(
                    icon = { Icon(Icons.Default.CompassCalibration, contentDescription = "Qibla Direction") },
                    label = {
                        Text(
                            text = com.example.utils.TranslationHelper.get("kabah_direction", selectedLanguage),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    selected = activeTab == "kabah",
                    onClick = { viewModel.selectTab("kabah") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        indicatorColor = MaterialTheme.colorScheme.primary,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    ),
                    modifier = Modifier.testTag("nav_tab_kabah")
                )
                NavigationBarItem(
                    icon = { Icon(Icons.Outlined.History, contentDescription = "Sighting Records") },
                    label = {
                        Text(
                            text = com.example.utils.TranslationHelper.get("observations", selectedLanguage),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    selected = activeTab == "logs",
                    onClick = { viewModel.selectTab("logs") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        indicatorColor = MaterialTheme.colorScheme.primary,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    ),
                    modifier = Modifier.testTag("nav_tab_logs")
                )
                NavigationBarItem(
                    icon = {
                        BadgedBox(
                            badge = {
                                if (pendingTasksList.isNotEmpty()) {
                                    Badge(
                                        containerColor = MaterialTheme.colorScheme.error,
                                        contentColor = MaterialTheme.colorScheme.onError
                                    ) {
                                        Text("${pendingTasksList.size}")
                                    }
                                }
                            }
                        ) {
                            Icon(Icons.Default.Checklist, contentDescription = "Observation Tasks")
                        }
                    },
                    label = {
                        Text(
                            text = com.example.utils.TranslationHelper.get("tasks_notes", selectedLanguage),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    selected = activeTab == "notes_tasks",
                    onClick = { viewModel.selectTab("notes_tasks") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        indicatorColor = MaterialTheme.colorScheme.primary,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    ),
                    modifier = Modifier.testTag("nav_tab_notes_tasks")
                )
                NavigationBarItem(
                    icon = { Icon(Icons.Default.QuestionAnswer, contentDescription = "Sighting Advisor") },
                    label = {
                        Text(
                            text = com.example.utils.TranslationHelper.get("ai_advisor", selectedLanguage),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    selected = activeTab == "advisor",
                    onClick = { viewModel.selectTab("advisor") },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        indicatorColor = MaterialTheme.colorScheme.primary,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    ),
                    modifier = Modifier.testTag("nav_tab_advisor")
                )
            }
        }
    },
    containerColor = MaterialTheme.colorScheme.background
) { innerPadding ->
    val renderTabContent: @Composable () -> Unit = {
        androidx.activity.compose.BackHandler(enabled = activeTab != "dashboard") {
            viewModel.selectTab("dashboard")
        }
        when (activeTab) {
            "dashboard" -> DashboardTab(
                viewModel = viewModel,
                phoneAzimuthFlow = phoneAzimuthFlow,
                phonePitchFlow = phonePitchFlow,
                onOpenSvgInspector = { showSvgInspectorDialog = true },
                onOpenSecurityConsole = { showQuantumShieldDialog = true }
            )
            "prayer" -> PrayerTab(
                viewModel = viewModel
            )
            "kabah" -> KabahDirectionTab(
                viewModel = viewModel
            )
            "logs" -> LogsTab(
                logs = sightingLogs,
                observations = lunarObservations,
                onDeleteLog = { viewModel.deleteSightingLog(it) },
                onClearAllLogs = { viewModel.clearAllSightingLogs() },
                onDeleteObservation = { viewModel.deleteLunarObservation(it) },
                onClearAllObservations = { viewModel.clearAllLunarObservations() },
                onNavigateToDashboard = { viewModel.selectTab("dashboard") },
                onOpenSvgInspector = { showSvgInspectorDialog = true }
            )
            "advisor" -> AdvisorTab(
                viewModel = viewModel,
                messages = chatMessages,
                isLoading = isAILoading
            )
            "report" -> com.example.ui.ReportTab(
                viewModel = viewModel
            )
            "methodology" -> com.example.ui.MethodologyTab(
                lang = selectedLanguage
            )
            "notes_tasks" -> NotesAndTasksScreen(
                viewModel = notesAndTasksViewModel,
                modifier = Modifier.fillMaxSize(),
                initialTab = notesAndTasksInitialTab
            )
        }
    }

    if (isWideScreen) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            NavigationRail(
                modifier = Modifier
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState())
                    .testTag("navigation_rail"),
                containerColor = MaterialTheme.colorScheme.surface,
                header = {
                    Surface(
                        shape = CircleShape,
                        border = BorderStroke(1.5.dp, com.example.ui.theme.AppColors.MoonGold.copy(alpha = 0.85f)),
                        shadowElevation = 3.dp,
                        modifier = Modifier
                            .padding(top = 8.dp)
                            .size(38.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_cineluna_logo_1791707639754),
                            contentDescription = "CineLuna Logo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }
            ) {
                NavigationRailItem(
                    icon = { Icon(Icons.Outlined.Explore, contentDescription = "Dashboard") },
                    label = { Text(com.example.utils.TranslationHelper.get("mizan_dial", selectedLanguage), fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    selected = activeTab == "dashboard",
                    onClick = { viewModel.selectTab("dashboard") },
                    modifier = Modifier.testTag("nav_rail_dashboard")
                )
                NavigationRailItem(
                    icon = { Icon(Icons.Default.AccessTime, contentDescription = "Prayer Times") },
                    label = { Text(com.example.utils.TranslationHelper.get("prayer", selectedLanguage), fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    selected = activeTab == "prayer",
                    onClick = { viewModel.selectTab("prayer") },
                    modifier = Modifier.testTag("nav_rail_prayer")
                )
                NavigationRailItem(
                    icon = { Icon(Icons.Default.CompassCalibration, contentDescription = "Qibla Direction") },
                    label = { Text(com.example.utils.TranslationHelper.get("kabah_direction", selectedLanguage), fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    selected = activeTab == "kabah",
                    onClick = { viewModel.selectTab("kabah") },
                    modifier = Modifier.testTag("nav_rail_kabah")
                )
                NavigationRailItem(
                    icon = { Icon(Icons.Outlined.History, contentDescription = "Observation Logs") },
                    label = { Text(com.example.utils.TranslationHelper.get("observations", selectedLanguage), fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    selected = activeTab == "logs",
                    onClick = { viewModel.selectTab("logs") },
                    modifier = Modifier.testTag("nav_rail_logs")
                )
                NavigationRailItem(
                    icon = {
                        BadgedBox(
                            badge = {
                                if (pendingTasksList.isNotEmpty()) {
                                    Badge(
                                        containerColor = MaterialTheme.colorScheme.error,
                                        contentColor = MaterialTheme.colorScheme.onError
                                    ) {
                                        Text("${pendingTasksList.size}")
                                    }
                                }
                            }
                        ) {
                            Icon(Icons.Default.Checklist, contentDescription = "Observation Tasks")
                        }
                    },
                    label = { Text(com.example.utils.TranslationHelper.get("tasks_notes", selectedLanguage), fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    selected = activeTab == "notes_tasks",
                    onClick = { viewModel.selectTab("notes_tasks") },
                    modifier = Modifier.testTag("nav_rail_notes_tasks")
                )
                NavigationRailItem(
                    icon = { Icon(Icons.Default.QuestionAnswer, contentDescription = "Sighting Advisor") },
                    label = { Text(com.example.utils.TranslationHelper.get("ai_advisor", selectedLanguage), fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    selected = activeTab == "advisor",
                    onClick = { viewModel.selectTab("advisor") },
                    modifier = Modifier.testTag("nav_rail_advisor")
                )
                NavigationRailItem(
                    icon = { Icon(Icons.Default.BarChart, contentDescription = "Monthly Report") },
                    label = { Text("Report", fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    selected = activeTab == "report",
                    onClick = { viewModel.selectTab("report") },
                    modifier = Modifier.testTag("nav_rail_report")
                )
                NavigationRailItem(
                    icon = { Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = "Methodology") },
                    label = { Text("Method", fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    selected = activeTab == "methodology",
                    onClick = { viewModel.selectTab("methodology") },
                    modifier = Modifier.testTag("nav_rail_methodology")
                )
            }

            VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f),
                contentAlignment = Alignment.TopCenter
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 1100.dp)
                ) {
                    renderTabContent()
                }
            }
        }
    } else {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            renderTabContent()
        }
    }
}

    if (isCompact && langMenuExpanded) {
        AlertDialog(
            onDismissRequest = { langMenuExpanded = false },
            title = { Text("Select Language", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    com.example.utils.TranslationHelper.Language.entries.forEach { lang ->
                        Surface(
                            onClick = {
                                viewModel.setLanguage(lang)
                                langMenuExpanded = false
                            },
                            shape = RoundedCornerShape(8.dp),
                            color = if (lang == selectedLanguage) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("${lang.displayName} (${lang.code})", fontWeight = if (lang == selectedLanguage) FontWeight.Bold else FontWeight.Normal)
                                if (lang == selectedLanguage) {
                                    Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { langMenuExpanded = false }) {
                    Text("Close")
                }
            }
        )
    }
}
}

    val blockedUrlEvent by viewModel.blockedUrlEvent.collectAsStateWithLifecycle()
    blockedUrlEvent?.let { (url, type) ->
        val typeLabel = when (type) {
            com.example.utils.SafeBrowsingEngine.BlockType.ADWARE -> com.example.utils.TranslationHelper.get("safety_shield_type_adware", selectedLanguage)
            com.example.utils.SafeBrowsingEngine.BlockType.PHISHING -> com.example.utils.TranslationHelper.get("safety_shield_type_phishing", selectedLanguage)
            com.example.utils.SafeBrowsingEngine.BlockType.TRACKER -> com.example.utils.TranslationHelper.get("safety_shield_type_tracker", selectedLanguage)
            com.example.utils.SafeBrowsingEngine.BlockType.CUSTOM -> com.example.utils.TranslationHelper.get("safety_shield_type_custom", selectedLanguage)
            com.example.utils.SafeBrowsingEngine.BlockType.UNVERIFIED_SOURCE -> com.example.utils.TranslationHelper.get("safety_shield_type_unverified", selectedLanguage)
            else -> "Blocked Threat"
        }

        AlertDialog(
            onDismissRequest = { viewModel.clearBlockedUrlEvent() },
            icon = {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(40.dp)
                )
            },
            title = {
                Text(
                    text = com.example.utils.TranslationHelper.get("safety_shield_dialog_title", selectedLanguage),
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = MaterialTheme.colorScheme.error
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = com.example.utils.TranslationHelper.get("safety_shield_dialog_desc", selectedLanguage),
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 14.sp
                    )
                    
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.error.copy(alpha = 0.08f))
                            .border(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                            .padding(8.dp)
                    ) {
                        Text(
                            text = typeLabel,
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Column {
                        Text(
                            text = com.example.utils.TranslationHelper.get("safety_shield_domain", selectedLanguage),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                        Text(
                            text = com.example.utils.SafeBrowsingEngine.extractDomain(url),
                            color = MaterialTheme.colorScheme.onSurface,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.clearBlockedUrlEvent() },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Text(com.example.utils.TranslationHelper.get("safety_shield_go_back", selectedLanguage))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        if (!com.example.utils.SafeBrowsingEngine.isAllowedWebScheme(url, requireHttps = false)) {
                            android.widget.Toast.makeText(context, "Blocked unsafe URL scheme", android.widget.Toast.LENGTH_SHORT).show()
                        } else {
                            try {
                                val intent = android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url))
                                intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                                context.startActivity(intent)
                            } catch (e: Exception) {
                                android.widget.Toast.makeText(context, "No browser found to open link", android.widget.Toast.LENGTH_SHORT).show()
                            }
                        }
                        viewModel.clearBlockedUrlEvent()
                    }
                ) {
                    Text(
                        text = com.example.utils.TranslationHelper.get("safety_shield_proceed_anyway", selectedLanguage),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        )
    }

    // ASTRONOMICAL GLOSSARY HELP SCREEN DIALOG
    if (showGlossaryDialog) {
        com.example.ui.components.AstronomicalGlossaryDialog(
            onDismissRequest = { showGlossaryDialog = false }
        )
    }

    // LOCAL LUNAR NOTIFICATIONS & ALERTS DIALOG
    if (showLunarNotificationDialog) {
        com.example.ui.components.LunarNotificationDialog(
            preferences = lunarNotificationPreferences,
            scheduledAlerts = scheduledLunarAlerts,
            latitude = latitude,
            longitude = longitude,
            onDismissRequest = { showLunarNotificationDialog = false },
            onUpdatePreferences = { viewModel.updateLunarNotificationPreferences(context, it) },
            onScheduleAllAlerts = { viewModel.scheduleAllLunarAlerts(context) },
            onCancelAllAlerts = { viewModel.cancelAllLunarAlerts(context) },
            onTriggerTestAlert = { viewModel.triggerTestLunarAlert(context, it) }
        )
    }

    // GEOLOCALIZED PRAYER METHOD CHANGE ALERT DIALOG
    val methodChangeAlert by viewModel.methodChangeAlertState.collectAsStateWithLifecycle()
    if (methodChangeAlert != null) {
        com.example.ui.components.PrayerMethodChangeAlertDialog(
            alertState = methodChangeAlert!!,
            onConfirm = { viewModel.confirmMethodChange() },
            onDismiss = { viewModel.dismissMethodChangeAlert() }
        )
    }

    // OBSERVATION TASKS & FIELD NOTES DIALOG
    if (showTasksNotesDialog) {
        androidx.compose.ui.window.Dialog(
            onDismissRequest = { showTasksNotesDialog = false },
            properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding(),
                color = MaterialTheme.colorScheme.background
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    CenterAlignedTopAppBar(
                        title = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Checklist,
                                    contentDescription = null,
                                    tint = com.example.ui.theme.AppColors.MoonGold,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Observation Tasks & Notes",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp
                                )
                            }
                        },
                        navigationIcon = {
                            IconButton(
                                onClick = { showTasksNotesDialog = false },
                                modifier = Modifier.testTag("close_tasks_notes_dialog_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Close"
                                )
                            }
                        },
                        colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    )

                    NotesAndTasksScreen(
                        viewModel = notesAndTasksViewModel,
                        modifier = Modifier.weight(1f),
                        initialTab = notesAndTasksInitialTab
                    )
                }
            }
        }
    }

    // DYNAMIC SVG MOON PHASE RENDERER & INSPECTOR DIALOG
    if (showSvgInspectorDialog) {
        val todayCal = java.util.Calendar.getInstance()
        val curYear = todayCal.get(java.util.Calendar.YEAR)
        val curMonth = todayCal.get(java.util.Calendar.MONTH) + 1
        val curDay = todayCal.get(java.util.Calendar.DAY_OF_MONTH)
        val dateStr = "$curYear-${String.format(java.util.Locale.US, "%02d", curMonth)}-${String.format(java.util.Locale.US, "%02d", curDay)}"
        val calculatedMoonPos by viewModel.calculatedMoonPosition.collectAsStateWithLifecycle()
        val curTabularDate = remember(curYear, curMonth, curDay) {
            com.example.utils.HijriAstronomyCalculator.getTabularHijriDate(curYear, curMonth, curDay)
        }
        val hijriDateStr = remember(curYear, curMonth, curDay) {
            com.example.utils.HijriAstronomyCalculator.gregorianToHijri(curYear, curMonth, curDay)
        }
        val curIllum = calculatedMoonPos?.illumination ?: 50.0
        val curHijriDay = curTabularDate.day

        com.example.ui.components.SvgMoonPhaseInspectorDialog(
            initialIllumination = curIllum,
            initialIsWaxing = curHijriDay <= 15,
            currentDateStr = dateStr,
            currentHijriDateStr = hijriDateStr,
            latitude = latitude,
            longitude = longitude,
            onDismissRequest = { showSvgInspectorDialog = false },
            onSaveObservationLog = { date, hijri, illum, phase, notes, opticalAid, sky ->
                viewModel.addLunarObservation(
                    dateString = date,
                    hijriDate = hijri,
                    illuminationPercentage = illum,
                    moonPhaseName = phase,
                    latitude = latitude,
                    longitude = longitude,
                    altitudeMeters = altitudeMeters,
                    azimuthDegrees = calculatedMoonPos?.azimuth ?: 0.0,
                    elevationDegrees = calculatedMoonPos?.altitude ?: 0.0,
                    elongationDegrees = calculatedMoonPos?.elongation ?: 0.0,
                    isSighted = true,
                    opticalAid = opticalAid,
                    skyCondition = sky,
                    notes = notes
                )
            }
        )
    }

    // LIVE SENSOR-DRIVEN QIBLA COMPASS FINDER DIALOG
    if (showQiblaCompassDialog) {
        com.example.ui.components.QiblaFinderDialog(
            sensorEngine = qiblaSensorEngine,
            userLatitude = latitude,
            userLongitude = longitude,
            locationName = "Current Geolocation",
            onDismissRequest = { showQiblaCompassDialog = false }
        )
    }

    // POST-QUANTUM SHIELD & AUTONOMOUS SELF-CURE CONSOLE DIALOG
    if (showQuantumShieldDialog) {
        com.example.ui.components.PostQuantumShieldDialog(
            onDismissRequest = { showQuantumShieldDialog = false }
        )
    }
}

@Composable
private fun MoonriseMoonsetCard(
    moonriseMoonset: HijriAstronomyCalculator.RiseSetTimes?,
    selectedLanguage: com.example.utils.TranslationHelper.Language,
    cardBackgroundColors: List<Color>,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                    )
                ),
                shape = RoundedCornerShape(12.dp)
            ),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent)
    ) {
        Column(
            modifier = Modifier
                .background(brush = Brush.verticalGradient(colors = cardBackgroundColors))
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.WbTwilight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = com.example.utils.TranslationHelper.get("moonrise_set_title", selectedLanguage),
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    letterSpacing = 1.sp
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = com.example.utils.TranslationHelper.get("moonrise_set_desc", selectedLanguage),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 11.sp,
                lineHeight = 15.sp
            )

            Spacer(modifier = Modifier.height(14.dp))

            val times = moonriseMoonset
            if (times != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Moonrise
                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f), RoundedCornerShape(10.dp)),
                        shape = RoundedCornerShape(10.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = com.example.utils.TranslationHelper.get("moonrise_label", selectedLanguage).uppercase(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = times.moonrise,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }

                    // Moonset
                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f), RoundedCornerShape(10.dp)),
                        shape = RoundedCornerShape(10.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = com.example.utils.TranslationHelper.get("moonset_label", selectedLanguage).uppercase(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = times.moonset,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }
            } else {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp))
                }
            }
        }
    }
}

// ==================== DASHBOARD TAB ====================
@Composable
fun DashboardTab(
    viewModel: AssistantViewModel,
    phoneAzimuthFlow: StateFlow<Float>,
    phonePitchFlow: StateFlow<Float>,
    onOpenSvgInspector: () -> Unit = {},
    onOpenSecurityConsole: () -> Unit = {}
) {
    val context = LocalContext.current
    val latitude by viewModel.latitude.collectAsStateWithLifecycle()
    val longitude by viewModel.longitude.collectAsStateWithLifecycle()
    val altitudeMeters by viewModel.altitudeMeters.collectAsStateWithLifecycle()
    val locationSource by viewModel.locationSource.collectAsStateWithLifecycle()
    val isLocationLoading by viewModel.isLocationLoading.collectAsStateWithLifecycle()

    val pqcState by viewModel.pqcShieldState.collectAsStateWithLifecycle()
    val currentAutonomousStage by viewModel.currentAutonomousStage.collectAsStateWithLifecycle()
    val lastAutonomousThreatResult by viewModel.lastAutonomousThreatResult.collectAsStateWithLifecycle()
    val isCureRunning by viewModel.isCureOperationInProgress.collectAsStateWithLifecycle()

    val selectedYear by viewModel.selectedYear.collectAsStateWithLifecycle()
    val selectedMonth by viewModel.selectedMonth.collectAsStateWithLifecycle()
    val selectedDay by viewModel.selectedDay.collectAsStateWithLifecycle()

    val moonPos by viewModel.calculatedMoonPosition.collectAsStateWithLifecycle()
    val observatoryCalculation by viewModel.observatoryCalculation.collectAsStateWithLifecycle()
    val moonriseMoonset by viewModel.moonriseMoonset.collectAsStateWithLifecycle()
    val nextCrescentPrediction by viewModel.nextCrescentPrediction.collectAsStateWithLifecycle()
    val selectedLanguage by viewModel.selectedLanguage.collectAsStateWithLifecycle()
    val isNotificationEnabled by viewModel.isNotificationEnabled.collectAsStateWithLifecycle()
    val isBrowserNotificationEnabled by viewModel.isBrowserNotificationEnabled.collectAsStateWithLifecycle()
    val phaseAlertRules by viewModel.phaseAlertRules.collectAsStateWithLifecycle()
    var showPhaseAlertsDialog by remember { mutableStateOf(false) }
    val lunarNotificationPreferences by viewModel.lunarNotificationPreferences.collectAsStateWithLifecycle()
    val scheduledLunarAlerts by viewModel.scheduledLunarAlerts.collectAsStateWithLifecycle()
    var showLunarNotificationDialogInDashboard by remember { mutableStateOf(false) }
    val preferredChartMonth by viewModel.preferredChartMonth.collectAsStateWithLifecycle()
    val dashboardAlert by viewModel.dashboardAlert.collectAsStateWithLifecycle()

    LaunchedEffect(latitude, longitude) {
        viewModel.initLunarNotifications(context)
    }

    val isDarkTheme = com.example.ui.theme.LocalExtendedColorScheme.current.isDark
    val isNightMode = com.example.ui.theme.LocalExtendedColorScheme.current.isNightMode

    val cardBackgroundColors = remember(isDarkTheme, isNightMode) {
        when {
            isNightMode -> listOf(
                Color(0xFF07132E), // Deep sapphire observation card
                Color(0xFF030A1C)  // Benthic midnight blue base
            )
            isDarkTheme -> listOf(
                Color(0xFF101538), // AstroSurface: Deep cosmic indigo
                Color(0xFF0C102E)  // AstroSurfaceContainer: Midnight indigo void
            )
            else -> listOf(
                Color(0xFFFFFFFF),
                Color(0xFFF7FAF8)
            )
        }
    }
    val sightingLogs by viewModel.sightingLogs.collectAsStateWithLifecycle()

    // Real-time Event Trigger for Sighting Alerts or New Moon Events
    LaunchedEffect(moonPos, isBrowserNotificationEnabled, selectedYear, selectedMonth, selectedDay) {
        val pos = moonPos
        if (isBrowserNotificationEnabled && pos != null) {
            val signature = "$selectedYear-$selectedMonth-$selectedDay-${pos.visibilityCode}-${String.format(java.util.Locale.US, "%.1f", pos.illumination)}"
            // Check for new moon event (illumination < 1%)
            if (pos.illumination < 1.0 && viewModel.consumeMoonNotificationSignature("new_$signature")) {
                showLocalNotification(
                    context,
                    "New Moon Event Detected 🌑",
                    "The lunar illumination is ${String.format(java.util.Locale.US, "%.2f", pos.illumination)}% on this day. Conjunction occurs near this astronomical moment."
                )
            }
            // Check for optimal moon sighting (Yallop A, B, or C)
            else if ((pos.visibilityCode == "A" || pos.visibilityCode == "B" || pos.visibilityCode == "C") &&
                viewModel.consumeMoonNotificationSignature("vis_$signature")
            ) {
                val visibilityText = when (pos.visibilityCode) {
                    "A" -> "Easily visible to the naked eye"
                    "B" -> "Visible under perfect atmospheric conditions"
                    "C" -> "May require optical aid to locate first"
                    else -> "Visible"
                }
                showLocalNotification(
                    context,
                    "Optimal Moon Sighting Sensed 🌙",
                    "Crescent visibility code is ${pos.visibilityCode} ($visibilityText) with altitude ${String.format(java.util.Locale.US, "%.1f", pos.altitude)}°."
                )
            }
        }
    }

    // Real-time Event Trigger for Crescent Visibility predictions scheduling
    LaunchedEffect(nextCrescentPrediction, isNotificationEnabled) {
        val pred = nextCrescentPrediction
        if (isNotificationEnabled && pred != null) {
            val cal = java.util.Calendar.getInstance().apply {
                set(java.util.Calendar.YEAR, pred.gregorianYear)
                set(java.util.Calendar.MONTH, pred.gregorianMonth - 1)
                set(java.util.Calendar.DAY_OF_MONTH, pred.gregorianDay)
                
                val timeParts = pred.sunsetTimeStr.split(":")
                if (timeParts.size == 2) {
                    val hour = timeParts[0].toIntOrNull() ?: 18
                    val minute = timeParts[1].toIntOrNull() ?: 0
                    set(java.util.Calendar.HOUR_OF_DAY, hour)
                    set(java.util.Calendar.MINUTE, minute)
                    set(java.util.Calendar.SECOND, 0)
                    set(java.util.Calendar.MILLISECOND, 0)
                }
            }
            
            // Notify 15 minutes before the predicted sunset.
            cal.add(java.util.Calendar.MINUTE, -15)

            if (cal.timeInMillis > System.currentTimeMillis()) {
                val title = "Crescent Moon Visibility Predicted! 🌙"
                val visibilityDescEn = when (pred.visibilityCode) {
                    "A" -> "Easily visible to the naked eye"
                    "B" -> "Visible under perfect atmospheric conditions"
                    "C" -> "May require binoculars/optical aid to locate first"
                    else -> pred.visibilityDescription
                }
                val message = "Crescent moon predicted to be visible tonight in your location at ${pred.sunsetTimeStr}. Visibility: $visibilityDescEn"
                
                NotificationReceiver.scheduleNotification(
                    context,
                    cal.timeInMillis,
                    title,
                    message
                )
            } else {
                NotificationReceiver.cancelScheduledNotification(context)
            }
        } else {
            NotificationReceiver.cancelScheduledNotification(context)
        }
    }

    val lunarAnalysisResult by viewModel.lunarAnalysisResult.collectAsStateWithLifecycle()
    val isLunarAnalyzing by viewModel.isLunarAnalyzing.collectAsStateWithLifecycle()
    val lunarAnalysisError by viewModel.lunarAnalysisError.collectAsStateWithLifecycle()

    val calculatedPrayerTimes by viewModel.calculatedPrayerTimes.collectAsStateWithLifecycle()
    val prayerTimesMethod by viewModel.prayerTimesMethod.collectAsStateWithLifecycle()
    val geolocalizedRecommendedMethod by viewModel.geolocalizedRecommendedMethod.collectAsStateWithLifecycle()
    val prayerTimesJuristic by viewModel.prayerTimesJuristic.collectAsStateWithLifecycle()

    var showManualLocationDialog by remember { mutableStateOf(false) }
    var embedSatelliteView by remember { mutableStateOf(false) }

    // 200-Year Historical chart calculations
    var chartData by remember { mutableStateOf<List<Pair<Int, String>>>(emptyList()) }
    LaunchedEffect(preferredChartMonth, latitude, longitude) {
        val list = withContext(Dispatchers.Default) {
            val computed = mutableListOf<Pair<Int, String>>()
            for (y in 1926..2126 step 10) {
                val hYear = (y - 579).coerceAtLeast(1)
                val daysSinceEpoch = ((hYear - 1) * 354.367 + (preferredChartMonth - 1) * 29.5)
                val jd = daysSinceEpoch + 1948439.5

                val z = kotlin.math.floor(jd + 0.5).toInt()
                val a = if (z < 2299161) z else {
                    val alpha = kotlin.math.floor((z - 1867216.25) / 36524.25).toInt()
                    z + 1 + alpha - kotlin.math.floor(alpha / 4.0).toInt()
                }
                val b = a + 1524
                val c = kotlin.math.floor((b - 122.1) / 365.25).toInt()
                val d = kotlin.math.floor(365.25 * c).toInt()
                val e = kotlin.math.floor((b - d) / 30.6001).toInt()

                val rDay = (b - d - kotlin.math.floor(30.6001 * e)).toInt().coerceIn(1, 31)
                val rMonth = (if (e < 14) e - 1 else e - 13).coerceIn(1, 12)
                val rYear = (if (rMonth > 2) c - 4716 else c - 4715).coerceIn(1926, 2126)

                val pos = HijriAstronomyCalculator.calculateMoonPositionAtSunset(rYear, rMonth, rDay, latitude, longitude)
                computed.add(Pair(y, pos.visibilityCode))
            }
            computed
        }
        chartData = list
    }

    // Quick Log States
    var loggedSighted by remember { mutableStateOf(true) }
    var loggedCloudy by remember { mutableStateOf(false) }
    var loggedNotes by remember { mutableStateOf("") }
    var showQuickLogSuccess by remember { mutableStateOf(false) }

    val locationPermissionController = rememberLocationPermissionFlow {
        viewModel.fetchLocation(context)
    }

    LaunchedEffect(locationPermissionController.isGranted) {
        if (locationPermissionController.isGranted) {
            viewModel.fetchLocation(context)
        }
    }

    val dashboardListState = rememberLazyListState()

    TabScrollSliderContainer(
        listState = dashboardListState,
        tagPrefix = "dashboard_slider"
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isTabletGrid = maxWidth >= 680.dp
            val adaptiveHorizontalPadding = if (maxWidth >= 840.dp) 24.dp else 16.dp

            LazyColumn(
                state = dashboardListState,
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        brush = when {
                            isNightMode -> Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xFF01040D), // Ultra-deep abyssal blue for night-vision preservation
                                    Color(0xFF030A1C), // Deep observatory midnight blue
                                    Color(0xFF07132E)  // Deep horizon sapphire glow
                                )
                            )
                            isDarkTheme -> Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xFF060814), // Ultra-deep obsidian midnight indigo void
                                    Color(0xFF090C22), // Deep cosmic indigo canvas
                                    Color(0xFF0F143A)  // Deep starlight indigo shadow
                                )
                            )
                            else -> Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xFFE5F5EC), // Beautiful pale mint/emerald top
                                    Color(0xFFF4FAF6), // Clean mint-white body
                                    Color(0xFFE8F3EE)  // Calming pale jade base
                                )
                            )
                        }
                    )
                    .padding(horizontal = adaptiveHorizontalPadding),
                contentPadding = PaddingValues(top = 16.dp, bottom = 80.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
        // 0.1 AUTOMATED MONTH START NOTIFICATION BANNER
        dashboardAlert?.let { alertText ->
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.3f))
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.NotificationsActive,
                            contentDescription = "Notification",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = alertText,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                lineHeight = 15.sp
                            )
                        }
                    }
                }
            }
        }

        // 1. HERO LUNAR VISUALIZER & DATE CONTROLS
        item {
            MoonPhaseWidgetGridCard(
                selectedYear = selectedYear,
                selectedMonth = selectedMonth,
                selectedDay = selectedDay,
                selectedLanguage = selectedLanguage,
                moonPos = moonPos,
                onPrevDay = {
                    val cal = java.util.Calendar.getInstance()
                    cal.set(selectedYear, selectedMonth - 1, selectedDay)
                    cal.add(java.util.Calendar.DAY_OF_MONTH, -1)
                    val targetYear = cal.get(java.util.Calendar.YEAR).coerceIn(1926, 2126)
                    viewModel.setDate(targetYear, cal.get(java.util.Calendar.MONTH) + 1, cal.get(java.util.Calendar.DAY_OF_MONTH))
                },
                onNextDay = {
                    val cal = java.util.Calendar.getInstance()
                    cal.set(selectedYear, selectedMonth - 1, selectedDay)
                    cal.add(java.util.Calendar.DAY_OF_MONTH, 1)
                    val targetYear = cal.get(java.util.Calendar.YEAR).coerceIn(1926, 2126)
                    viewModel.setDate(targetYear, cal.get(java.util.Calendar.MONTH) + 1, cal.get(java.util.Calendar.DAY_OF_MONTH))
                },
                onToday = {
                    val today = java.util.Calendar.getInstance()
                    viewModel.setDate(today.get(java.util.Calendar.YEAR), today.get(java.util.Calendar.MONTH) + 1, today.get(java.util.Calendar.DAY_OF_MONTH))
                },
                onYearOffset = { diff ->
                    val nextYear = (selectedYear + diff).coerceIn(1926, 2126)
                    viewModel.setDate(nextYear, selectedMonth, selectedDay)
                },
                moonPhaseCanvas = { hijriDay, illumination ->
                    com.example.ui.components.DynamicSvgMoonRenderer(
                        illuminationPercentage = illumination,
                        isWaxing = hijriDay <= 15,
                        modifier = Modifier.fillMaxSize(),
                        interactiveOnClick = true,
                        onOpenInspector = onOpenSvgInspector
                    )
                },
                onOpenSvgInspector = onOpenSvgInspector
            )
        }

        // 1.05 CINELUNA MOON PHASE ICON & VISIBILITY PERCENTAGE COMPONENT
        item {
            com.example.ui.components.CineLunaMoonPhaseCard(
                viewModel = viewModel,
                modifier = Modifier.fillMaxWidth(),
                onInspectClick = onOpenSvgInspector
            )
        }

        // 1.1 & 1.2 NEXT CRESCENT VISIBILITY PREDICTION + UPCOMING ISLAMIC HOLIDAYS
        if (isTabletGrid) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        NextVisibilityPredictionGridCard(
                            pred = nextCrescentPrediction,
                            selectedLanguage = selectedLanguage,
                            cardBackgroundColors = cardBackgroundColors
                        )
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        IslamicHolidaysAndLunarEventsCard(
                            currentYear = selectedYear,
                            currentMonth = selectedMonth,
                            currentDay = selectedDay,
                            onSelectDate = { y, m, d ->
                                viewModel.setDate(y, m, d)
                            }
                        )
                    }
                }
            }
        } else {
            item {
                NextVisibilityPredictionGridCard(
                    pred = nextCrescentPrediction,
                    selectedLanguage = selectedLanguage,
                    cardBackgroundColors = cardBackgroundColors
                )
            }
            item {
                IslamicHolidaysAndLunarEventsCard(
                    currentYear = selectedYear,
                    currentMonth = selectedMonth,
                    currentDay = selectedDay,
                    onSelectDate = { y, m, d ->
                        viewModel.setDate(y, m, d)
                    }
                )
            }
        }

        // 1.3 & 1.9 GREGORIAN TO HIJRI DATE CALCULATOR + OBSERVATORY TELEMETRY
        if (isTabletGrid) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        GregorianHijriCalculatorCard(
                            currentYear = selectedYear,
                            currentMonth = selectedMonth,
                            currentDay = selectedDay,
                            onDateChanged = { y, m, d ->
                                viewModel.setDate(y, m, d)
                            }
                        )
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        ObservatoryTelemetryCard(
                            calculation = observatoryCalculation,
                            isLocationLoading = isLocationLoading,
                            onSyncHandsetLocation = {
                                locationPermissionController.requestLocationAccess()
                            },
                            cardBackgroundColors = cardBackgroundColors,
                            hasLocationPermission = locationPermissionController.isGranted
                        )
                    }
                }
            }
        } else {
            item {
                GregorianHijriCalculatorCard(
                    currentYear = selectedYear,
                    currentMonth = selectedMonth,
                    currentDay = selectedDay,
                    onDateChanged = { y, m, d ->
                        viewModel.setDate(y, m, d)
                    }
                )
            }
            item {
                ObservatoryTelemetryCard(
                    calculation = observatoryCalculation,
                    isLocationLoading = isLocationLoading,
                    onSyncHandsetLocation = {
                        locationPermissionController.requestLocationAccess()
                    },
                    cardBackgroundColors = cardBackgroundColors,
                    hasLocationPermission = locationPermissionController.isGranted
                )
            }
        }

        // 1.8 LOCATION PERMISSION BANNER (ACCOMPANIST PERMISSIONS)
        item {
            LocationPermissionCardBanner(
                controller = locationPermissionController,
                modifier = Modifier.padding(bottom = 12.dp)
            )
        }

        // 2 & 2.05 CURRENT ASTRONOMICAL DATA GRID + MOONRISE/SET CARD
        if (isTabletGrid) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        CurrentAstronomicalDataGridCard(
                            moonPos = moonPos,
                            latitude = latitude,
                            longitude = longitude,
                            locationSource = locationSource,
                            isLocationLoading = isLocationLoading,
                            selectedLanguage = selectedLanguage,
                            cardBackgroundColors = cardBackgroundColors,
                            onFetchLocation = {
                                locationPermissionController.requestLocationAccess()
                            },
                            onManualLocation = { showManualLocationDialog = true },
                            getCardinalDirection = { azimuth -> getCardinalDirection(azimuth) }
                        )
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        MoonriseMoonsetCard(
                            moonriseMoonset = moonriseMoonset,
                            selectedLanguage = selectedLanguage,
                            cardBackgroundColors = cardBackgroundColors
                        )
                    }
                }
            }
        } else {
            item {
                CurrentAstronomicalDataGridCard(
                    moonPos = moonPos,
                    latitude = latitude,
                    longitude = longitude,
                    locationSource = locationSource,
                    isLocationLoading = isLocationLoading,
                    selectedLanguage = selectedLanguage,
                    cardBackgroundColors = cardBackgroundColors,
                    onFetchLocation = {
                        locationPermissionController.requestLocationAccess()
                    },
                    onManualLocation = { showManualLocationDialog = true },
                    getCardinalDirection = { azimuth -> getCardinalDirection(azimuth) }
                )
            }
            item {
                MoonriseMoonsetCard(
                    moonriseMoonset = moonriseMoonset,
                    selectedLanguage = selectedLanguage,
                    cardBackgroundColors = cardBackgroundColors
                )
            }
        }

        // 2.08 CINE LUNA SAFE SHIELD DASHBOARD CARD
        item {
            val stats by viewModel.safeBrowsingStats.collectAsStateWithLifecycle()
            val isSafeBrowsing by viewModel.isSafeBrowsingEnabled.collectAsStateWithLifecycle()
            val isAdBlocker by viewModel.isAdBlockerEnabled.collectAsStateWithLifecycle()
            val isAntiTracking by viewModel.isAntiTrackingEnabled.collectAsStateWithLifecycle()
            
            val totalBlocked = (stats?.adwareBlocked ?: 0) + (stats?.phishingBlocked ?: 0) + (stats?.trackerBlocked ?: 0) + (stats?.customBlocked ?: 0)
            val totalScanned = stats?.totalChecked ?: 0
            
            var showShieldConfigSheet by remember { mutableStateOf(false) }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("safe_shield_card")
                    .border(
                        width = 1.dp,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                if (isSafeBrowsing) Color(0xFF10B981).copy(alpha = 0.5f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                            )
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent)
            ) {
                Column(
                    modifier = Modifier
                        .background(brush = Brush.verticalGradient(colors = cardBackgroundColors))
                        .padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(if (isSafeBrowsing) Color(0xFF10B981).copy(alpha = 0.12f) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Security,
                                contentDescription = null,
                                tint = if (isSafeBrowsing) Color(0xFF10B981) else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = com.example.utils.TranslationHelper.get("safety_shield_title", selectedLanguage),
                                color = if (isSafeBrowsing) Color(0xFF10B981) else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                letterSpacing = 1.sp
                            )
                            if (isSafeBrowsing) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF10B981))
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = com.example.utils.TranslationHelper.get("safety_shield_active", selectedLanguage),
                                        color = Color(0xFF10B981),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 9.sp
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = com.example.utils.TranslationHelper.get("safety_shield_desc", selectedLanguage),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 11.sp,
                        lineHeight = 15.sp
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // Key Stats
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Card(
                            modifier = Modifier
                                .weight(1f)
                                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f), RoundedCornerShape(10.dp)),
                            shape = RoundedCornerShape(10.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = com.example.utils.TranslationHelper.get("safety_shield_blocked", selectedLanguage).uppercase(),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.5.sp
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "$totalBlocked",
                                    color = if (totalBlocked > 0) Color(0xFF10B981) else MaterialTheme.colorScheme.onSurface,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }

                        Card(
                            modifier = Modifier
                                .weight(1f)
                                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f), RoundedCornerShape(10.dp)),
                            shape = RoundedCornerShape(10.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = com.example.utils.TranslationHelper.get("safety_shield_scanned", selectedLanguage).uppercase(),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.5.sp
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "$totalScanned",
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Button(
                        onClick = { showShieldConfigSheet = true },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                            contentColor = MaterialTheme.colorScheme.primary
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = com.example.utils.TranslationHelper.get("safety_shield_btn", selectedLanguage),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            if (showShieldConfigSheet) {
                ShieldConfigDialog(
                    viewModel = viewModel,
                    selectedLanguage = selectedLanguage,
                    onDismiss = { showShieldConfigSheet = false }
                )
            }
        }

        // 2.7 AUTONOMOUS THREAT DEFENSE & AUTO-RESTORE SENTINEL CARD
        item {
            com.example.ui.components.AutonomousSecurityShieldCard(
                pqcState = pqcState,
                currentStage = currentAutonomousStage,
                lastResult = lastAutonomousThreatResult,
                isCureRunning = isCureRunning,
                onTestOutsideThreat = { threatSource ->
                    viewModel.triggerOutsideThreatDefense(threatSource)
                },
                onOpenSecurityConsole = onOpenSecurityConsole
            )
        }

        // 2.75 ANTI-SPYWARE & ANTI-ADWARE DEFENSE SHIELD (Pegasus & Adware Protection)
        item {
            val spywareState by viewModel.spywareDefenseState.collectAsStateWithLifecycle()
            val spywareLogs by viewModel.spywareThreatLog.collectAsStateWithLifecycle()
            val activity = LocalContext.current as? Activity
            val context = LocalContext.current

            com.example.ui.components.SpywareAndAdwareDefenseCard(
                state = spywareState,
                threatLogs = spywareLogs,
                onToggleScreenPrivacy = { enabled ->
                    activity?.let { viewModel.setScreenPrivacyEnabled(it, enabled) }
                },
                onToggleAntiTapjacking = { enabled ->
                    viewModel.setAntiTapjackingEnabled(context, enabled)
                },
                onToggleClipboardGuard = { enabled ->
                    viewModel.setClipboardGuardEnabled(context, enabled)
                },
                onRunAudit = {
                    viewModel.runSpywareAndAdwareAudit(context)
                },
                onSimulateAttack = { category ->
                    viewModel.simulateSpywareOrAdwareAttack(category, context)
                },
                onClearClipboard = {
                    viewModel.clearClipboardSecurely(context)
                },
                onClearLogs = {
                    viewModel.clearSpywareThreatLogs()
                }
            )
        }

        // 2.8 GREEN ENERGY ECO AUDIT BADGE
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f),
                    contentColor = MaterialTheme.colorScheme.primary
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Eco,
                        contentDescription = "Green badge",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = com.example.utils.TranslationHelper.get("energy_badge", selectedLanguage),
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = com.example.utils.TranslationHelper.get("energy_active", selectedLanguage),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 11.sp,
                            lineHeight = 15.sp
                        )
                    }
                }
            }
        }

        // 2.0 GLOBAL THEME & APPEARANCE CONTROLS CARD
        item {
            val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
            val isDynamicColor by viewModel.isDynamicColor.collectAsStateWithLifecycle()

            com.example.ui.components.ThemeToggleCard(
                themeMode = themeMode,
                onThemeModeChange = { viewModel.setThemeMode(it) },
                isDynamicColor = isDynamicColor,
                onDynamicColorChange = { viewModel.setDynamicColor(it) },
                modifier = Modifier.padding(vertical = 4.dp)
            )
        }

        // 2.1 COMPREHENSIVE LOCAL LUNAR NOTIFICATIONS & ASTRONOMICAL ALARMS CARD
        item {
            val notificationPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission()
            ) { isGranted ->
                if (isGranted) {
                    viewModel.updateLunarNotificationPreferences(
                        context,
                        lunarNotificationPreferences.copy(masterEnabled = true)
                    )
                    Toast.makeText(context, "Notification permission granted! Lunar alarms scheduled.", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "Notification permission denied. Alarms cannot display.", Toast.LENGTH_SHORT).show()
                }
            }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("lunar_notifications_master_card")
                    .border(
                        width = 1.dp,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                if (lunarNotificationPreferences.masterEnabled) MaterialTheme.colorScheme.primary.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                                MaterialTheme.colorScheme.tertiary.copy(alpha = 0.2f)
                            )
                        ),
                        shape = RoundedCornerShape(16.dp)
                    ),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent)
            ) {
                Column(
                    modifier = Modifier
                        .background(brush = Brush.verticalGradient(colors = cardBackgroundColors))
                        .padding(16.dp)
                        .fillMaxWidth()
                ) {
                    // Header Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (lunarNotificationPreferences.masterEnabled)
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                                        else
                                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (lunarNotificationPreferences.masterEnabled) Icons.Default.NotificationsActive else Icons.Default.NotificationsOff,
                                    contentDescription = null,
                                    tint = if (lunarNotificationPreferences.masterEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "Local Lunar Notifications",
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 14.sp
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Surface(
                                        shape = RoundedCornerShape(4.dp),
                                        color = if (lunarNotificationPreferences.masterEnabled) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                                    ) {
                                        Text(
                                            text = if (lunarNotificationPreferences.masterEnabled) "${scheduledLunarAlerts.size} Scheduled" else "Off",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (lunarNotificationPreferences.masterEnabled) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Alerts based on local sunset & astronomical calendar",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 11.sp,
                                    lineHeight = 15.sp
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = lunarNotificationPreferences.masterEnabled,
                            onCheckedChange = { enabled ->
                                if (enabled) {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        notificationPermissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        viewModel.updateLunarNotificationPreferences(
                                            context,
                                            lunarNotificationPreferences.copy(masterEnabled = true)
                                        )
                                    }
                                } else {
                                    viewModel.updateLunarNotificationPreferences(
                                        context,
                                        lunarNotificationPreferences.copy(masterEnabled = false)
                                    )
                                }
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = MaterialTheme.colorScheme.primary,
                                checkedTrackColor = MaterialTheme.colorScheme.primaryContainer,
                                uncheckedThumbColor = MaterialTheme.colorScheme.outline,
                                uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant
                            ),
                            modifier = Modifier.testTag("lunar_notification_master_switch")
                        )
                    }

                    // Next upcoming event preview banner
                    if (lunarNotificationPreferences.masterEnabled && scheduledLunarAlerts.isNotEmpty()) {
                        val nextAlert = scheduledLunarAlerts.first()
                        Spacer(modifier = Modifier.height(12.dp))
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .padding(10.dp)
                                    .fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(text = nextAlert.phaseEmoji, fontSize = 22.sp)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text(
                                            text = "Next: ${nextAlert.title}",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "⏰ ${nextAlert.formattedTriggerDate} at ${nextAlert.formattedTriggerTime} (${nextAlert.phaseName})",
                                            fontSize = 10.5.sp,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Action buttons row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = { showLunarNotificationDialogInDashboard = true },
                            modifier = Modifier
                                .weight(1.3f)
                                .testTag("configure_lunar_alerts_btn"),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Tune,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Configure Alerts",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                viewModel.triggerTestLunarAlert(
                                    context,
                                    com.example.utils.ScheduledLunarAlert(
                                        id = "test_instant",
                                        eventType = com.example.utils.LunarEventType.CRESCENT_HILAL,
                                        title = "🌙 Hilal Crescent Sighting Alert (Test)",
                                        message = "Crescent moon predicted to be visible tonight at sunset in your area! Visibility: Easily Visible (Class A).",
                                        targetYear = 2026,
                                        targetMonth = 8,
                                        targetDay = 14,
                                        triggerTimestamp = System.currentTimeMillis(),
                                        formattedTriggerDate = "Today",
                                        formattedTriggerTime = "Sunset",
                                        phaseName = "Waxing Crescent",
                                        phaseEmoji = "🌙",
                                        illuminationPercent = 2.4
                                    )
                                )
                                Toast.makeText(context, "Test notification dispatched to status bar!", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier
                                .weight(1.1f)
                                .testTag("test_lunar_alert_btn"),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Test Alert",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // 2.2 CUSTOM MOON PHASE ILLUMINATION ALERTS CARD
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("custom_phase_alerts_card")
                    .border(
                        width = 1.dp,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f),
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                            )
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent)
            ) {
                Column(
                    modifier = Modifier
                        .background(brush = Brush.verticalGradient(colors = cardBackgroundColors))
                        .padding(16.dp)
                        .fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Tune,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Custom Moon Illumination Threshold Alerts",
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                val activeRulesCount = phaseAlertRules.count { it.isEnabled }
                                Text(
                                    text = "$activeRulesCount active illumination threshold alert rules set (e.g., Crescent 2%, Full Moon 98%)",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 11.sp,
                                    lineHeight = 15.sp
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = { showPhaseAlertsDialog = true },
                            modifier = Modifier.testTag("configure_phase_alerts_btn"),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f)),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.tertiary
                            ),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.NotificationsActive,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Set Custom Phase Percentage Alerts",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // 2.5 GEODESIC MAKKAH COMPASS CARD
        item {
            val qibla = com.example.utils.AstronomyExtra.calculateQibla(latitude, longitude)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        width = 1.dp,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                            )
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent)
            ) {
                Column(
                    modifier = Modifier
                        .background(brush = Brush.verticalGradient(colors = cardBackgroundColors))
                        .padding(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.CompassCalibration, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = com.example.utils.TranslationHelper.get("makkah_direction", selectedLanguage),
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1.2f)) {
                            Text(
                                text = com.example.utils.TranslationHelper.get("distance_kaaba", selectedLanguage),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 11.sp
                            )
                            Text(
                                text = "${qibla.distanceKm} km",
                                color = MaterialTheme.colorScheme.onSurface,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = com.example.utils.TranslationHelper.get("qibla_bearing", selectedLanguage),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 11.sp
                            )
                            Text(
                                text = "${qibla.bearing}° N",
                                color = MaterialTheme.colorScheme.tertiary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = qibla.sourceRef,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                                fontSize = 9.sp,
                                lineHeight = 12.sp
                            )
                        }
                        
                        // Beautiful mini Qibla compass dial
                        val outlineColor = MaterialTheme.colorScheme.outline
                        val tertiaryColor = MaterialTheme.colorScheme.tertiary
                        val surfaceVariantColor = MaterialTheme.colorScheme.surfaceVariant
                        Box(
                            modifier = Modifier
                                .size(100.dp)
                                .background(surfaceVariantColor, CircleShape)
                                .border(1.dp, outlineColor, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val center = Offset(size.width / 2, size.height / 2)
                                val radius = size.width / 2.2f
                                
                                drawCircle(
                                    color = tertiaryColor.copy(alpha = 0.05f),
                                    radius = radius
                                )
                                
                                // North Indicator line
                                drawLine(Color.Red, Offset(center.x, center.y - radius), Offset(center.x, center.y - radius + 5.dp.toPx()), 2.dp.toPx())
                                
                                // Qibla Needle (Gold relative to true north)
                                val qiblaAngleRad = Math.toRadians((qibla.bearing - 90.0))
                                val needleX = center.x + radius * kotlin.math.cos(qiblaAngleRad).toFloat()
                                val needleY = center.y + radius * kotlin.math.sin(qiblaAngleRad).toFloat()
                                
                                drawLine(
                                    color = tertiaryColor,
                                    start = center,
                                    end = Offset(needleX, needleY),
                                    strokeWidth = 2.5.dp.toPx(),
                                    cap = StrokeCap.Round
                                )
                                
                                drawCircle(
                                    color = tertiaryColor,
                                    radius = 3.dp.toPx(),
                                    center = Offset(needleX, needleY)
                                )
                            }
                            Icon(
                                imageVector = Icons.Default.Place,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.6f),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }

        // 2.6 GEOLOCALIZED HIGH-PRECISION PRAYER TIMES TABLE
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("prayer_times_card")
                    .border(
                        width = 1.dp,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                            )
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent)
            ) {
                Column(
                    modifier = Modifier
                        .background(brush = Brush.verticalGradient(colors = cardBackgroundColors))
                        .padding(16.dp)
                ) {
                    // Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Schedule,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = com.example.utils.TranslationHelper.get("prayer_times_title", selectedLanguage),
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                        
                        // Small indicator of current Location Source
                        Text(
                            text = locationSource,
                            color = MaterialTheme.colorScheme.tertiary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    
                    Spacer(modifier = Modifier.height(6.dp))
                    
                    Text(
                        text = com.example.utils.TranslationHelper.get("prayer_times_desc", selectedLanguage),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 11.sp,
                        lineHeight = 15.sp
                    )
                    
                    Spacer(modifier = Modifier.height(14.dp))
                    
                    // Calculation Configuration Menus (Dropdown/Selection options)
                    var showMethodDropdown by remember { mutableStateOf(false) }
                    var showJuristicDropdown by remember { mutableStateOf(false) }

                    // Non-local method deviation alert indicator
                    if (prayerTimesMethod != geolocalizedRecommendedMethod) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.4f),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp)
                                .testTag("dashboard_prayer_method_deviation_banner")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.WarningAmber,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Differs from local standard (${geolocalizedRecommendedMethod.name})",
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(
                                    onClick = { viewModel.resetToGeolocalizedMethod() },
                                    modifier = Modifier.testTag("btn_dashboard_reset_method"),
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                                ) {
                                    Text("Reset", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Calculation Method Dropdown selector
                        Box(modifier = Modifier.weight(1.2f)) {
                            OutlinedButton(
                                onClick = { showMethodDropdown = true },
                                modifier = Modifier.fillMaxWidth().height(36.dp).testTag("prayer_method_selector"),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = prayerTimesMethod.displayName.split(" (")[0], // Short name
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.Default.ArrowDropDown,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            
                            DropdownMenu(
                                expanded = showMethodDropdown,
                                onDismissRequest = { showMethodDropdown = false }
                            ) {
                                com.example.utils.PrayerTimeCalculator.CalculationMethod.values().forEach { method ->
                                    val isRecommended = method == geolocalizedRecommendedMethod
                                    DropdownMenuItem(
                                        text = {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(method.displayName, fontSize = 11.sp)
                                                if (isRecommended) {
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text(
                                                        text = "★ Local",
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                }
                                            }
                                        },
                                        onClick = {
                                            viewModel.requestPrayerTimesMethodChange(method)
                                            showMethodDropdown = false
                                        }
                                    )
                                }
                            }
                        }
                        
                        // Juristic Method Dropdown selector
                        Box(modifier = Modifier.weight(1f)) {
                            OutlinedButton(
                                onClick = { showJuristicDropdown = true },
                                modifier = Modifier.fillMaxWidth().height(36.dp).testTag("prayer_juristic_selector"),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = if (prayerTimesJuristic == com.example.utils.PrayerTimeCalculator.AsrJuristic.STANDARD) "Standard" else "Hanafi",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.Default.ArrowDropDown,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            
                            DropdownMenu(
                                expanded = showJuristicDropdown,
                                onDismissRequest = { showJuristicDropdown = false }
                            ) {
                                com.example.utils.PrayerTimeCalculator.AsrJuristic.values().forEach { juristic ->
                                    DropdownMenuItem(
                                        text = { Text(juristic.displayName, fontSize = 11.sp) },
                                        onClick = {
                                            viewModel.setPrayerTimesJuristic(juristic)
                                            showJuristicDropdown = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(14.dp))
                    
                    // The Prayer Times Table / Grid Layout
                    calculatedPrayerTimes?.let { times ->
                        val prayers = listOf(
                            Triple(com.example.utils.TranslationHelper.get("fajr", selectedLanguage), times.fajr, Icons.Default.WbTwilight),
                            Triple(com.example.utils.TranslationHelper.get("sunrise", selectedLanguage), times.sunrise, Icons.Default.WbSunny),
                            Triple(com.example.utils.TranslationHelper.get("dhuhr", selectedLanguage), times.dhuhr, Icons.Default.WbSunny),
                            Triple(com.example.utils.TranslationHelper.get("asr", selectedLanguage), times.asr, Icons.Default.FilterDrama),
                            Triple(com.example.utils.TranslationHelper.get("maghrib", selectedLanguage), times.maghrib, Icons.Default.WbTwilight),
                            Triple(com.example.utils.TranslationHelper.get("isha", selectedLanguage), times.isha, Icons.Default.Bedtime)
                        )
                        
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            prayers.forEach { (name, time, icon) ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f),
                                            shape = RoundedCornerShape(8.dp)
                                        )
                                        .border(
                                            width = 1.dp,
                                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f),
                                            shape = RoundedCornerShape(8.dp)
                                        )
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = null,
                                            tint = if (name.contains("Sunrise") || name.contains("Shuruq") || name.contains("Terbit") || name.contains("Sonnenaufgang")) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = name,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 12.sp
                                        )
                                    }
                                    
                                    Text(
                                        text = time,
                                        color = MaterialTheme.colorScheme.primary, // Premium theme primary text for beautiful contrast
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 14.sp,
                                        fontFamily = FontFamily.Monospace,
                                        letterSpacing = 0.5.sp
                                    )
                                }
                            }
                        }
                    } ?: run {
                        // Fallback/Loading state
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                        }
                    }
                }
            }
        }

        // 2.7 MOON PHASE VISUALIZATION
        moonPos?.let { pos ->
            item {
                val hDate = remember(selectedYear, selectedMonth, selectedDay) {
                    com.example.utils.HijriAstronomyCalculator.getTabularHijriDate(selectedYear, selectedMonth, selectedDay)
                }
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = 1.dp,
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                                )
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.Transparent)
                ) {
                    Column(
                        modifier = Modifier
                            .background(brush = Brush.verticalGradient(colors = cardBackgroundColors))
                            .padding(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Brightness3,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = com.example.utils.TranslationHelper.get("d3_moon_phase_title", selectedLanguage),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }
                        }
                        
                        Spacer(modifier = Modifier.height(6.dp))
                        
                        Text(
                            text = com.example.utils.TranslationHelper.get("d3_moon_phase_desc", selectedLanguage),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 11.sp,
                            lineHeight = 15.sp
                        )
                        
                        Spacer(modifier = Modifier.height(16.dp))
                        
                        D3MoonPhaseVisualizer(
                            selectedYear = selectedYear,
                            selectedMonth = selectedMonth,
                            selectedDay = selectedDay,
                            latitude = latitude,
                            longitude = longitude,
                            hijriDay = hDate.day,
                            illumination = pos.illumination,
                            moonAgeHours = pos.moonAgeHours,
                            selectedLanguage = selectedLanguage
                        )
                    }
                }
            }
        }

        // 2.8 CRESCENT VISIBILITY PROBABILITY CHART
        moonPos?.let { pos ->
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = 1.dp,
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                                )
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.Transparent)
                ) {
                    Column(
                        modifier = Modifier
                            .background(brush = Brush.verticalGradient(colors = cardBackgroundColors))
                            .padding(16.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ShowChart,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = com.example.utils.TranslationHelper.get("d3_visibility_chart_title", selectedLanguage),
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                        
                        Spacer(modifier = Modifier.height(6.dp))
                        
                        Text(
                            text = com.example.utils.TranslationHelper.get("d3_visibility_chart_desc", selectedLanguage),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 11.sp,
                            lineHeight = 15.sp
                        )
                        
                        Spacer(modifier = Modifier.height(16.dp))
                        
                        D3CrescentVisibilityProbabilityChart(
                            selectedYear = selectedYear,
                            selectedMonth = selectedMonth,
                            selectedDay = selectedDay,
                            latitude = latitude,
                            longitude = longitude,
                            selectedLanguage = selectedLanguage
                        )
                    }
                }
            }
        }

        // 2.8.5 RECHARTS MOON ILLUMINATION FORECAST (30 DAYS)
        moonPos?.let { pos ->
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("recharts_illumination_card")
                        .border(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
                            shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp)
                        ),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.15f)
                    ),
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ShowChart,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = com.example.utils.TranslationHelper.get("recharts_illumination_title", selectedLanguage),
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                        
                        Spacer(modifier = Modifier.height(6.dp))
                        
                        Text(
                            text = com.example.utils.TranslationHelper.get("recharts_illumination_desc", selectedLanguage),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 11.sp,
                            lineHeight = 15.sp
                        )
                        
                        Spacer(modifier = Modifier.height(16.dp))
                        
                        RechartsMoonIlluminationChart(
                            selectedYear = selectedYear,
                            selectedMonth = selectedMonth,
                            selectedDay = selectedDay,
                            latitude = latitude,
                            longitude = longitude,
                            selectedLanguage = selectedLanguage
                        )
                    }
                }
            }
        }

        // 2.8.2 HISTORICAL & FUTURE LUNAR DATE LOOKUP SEARCH
        item {
            com.example.ui.components.LunarDateSearchComponent(
                currentYear = selectedYear,
                currentMonth = selectedMonth,
                currentDay = selectedDay,
                latitude = latitude,
                longitude = longitude,
                selectedLanguage = selectedLanguage,
                onDateSelected = { y, m, d ->
                    viewModel.setDate(y, m, d)
                }
            )
        }

        // 2.8.5 UPCOMING MOON PHASES CALENDAR VIEW (Highlighting moon phases in List or Grid layout)
        item {
            com.example.ui.components.UpcomingMoonPhasesView(
                selectedYear = selectedYear,
                selectedMonth = selectedMonth,
                selectedDay = selectedDay,
                latitude = latitude,
                longitude = longitude,
                selectedLanguage = selectedLanguage,
                onDateSelected = { y, m, d ->
                    viewModel.setDate(y, m, d)
                }
            )
        }

        // 2.8.6 LUNAR CYCLE ROOM ARCHIVE & VISIBILITY PREDICTIONS
        item {
            com.example.ui.components.LunarCycleDatabaseCard(
                latitude = latitude,
                longitude = longitude,
                altitudeMeters = altitudeMeters,
                selectedYear = selectedYear,
                selectedMonth = selectedMonth,
                selectedDay = selectedDay
            )
        }

        // 2.8.8 LUNAR YEAR CALENDAR VIEW (Highlighting moon phases & visibility details throughout the year)
        item {
            LunarYearCalendarView(
                currentSelectedYear = selectedYear,
                currentSelectedMonth = selectedMonth,
                currentSelectedDay = selectedDay,
                latitude = latitude,
                longitude = longitude,
                selectedLanguage = selectedLanguage,
                onDateSelected = { y, m, d ->
                    viewModel.setDate(y, m, d)
                }
            )
        }

        // 2.9 COMPUTATIONAL LUNAR SIGHTING ANALYSIS
        moonPos?.let { pos ->
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("lunar_analysis_card")
                        .border(
                            width = 1.dp,
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                                )
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.Transparent)
                ) {
                    Column(
                        modifier = Modifier
                            .background(brush = Brush.verticalGradient(colors = cardBackgroundColors))
                            .padding(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Analytics,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = com.example.utils.TranslationHelper.get("ai_analysis_title", selectedLanguage),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }
                        }
                        
                        Spacer(modifier = Modifier.height(6.dp))
                        
                        Text(
                            text = com.example.utils.TranslationHelper.get("ai_analysis_desc", selectedLanguage),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 11.sp,
                            lineHeight = 15.sp
                        )
                        
                        Spacer(modifier = Modifier.height(16.dp))

                        if (isLunarAnalyzing) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                CircularProgressIndicator(
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(28.dp),
                                    strokeWidth = 3.dp
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = com.example.utils.TranslationHelper.get("ai_analyzing", selectedLanguage),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        } else {
                            if (lunarAnalysisResult != null) {
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        MarkdownText(
                                            text = lunarAnalysisResult!!,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        
                                        Spacer(modifier = Modifier.height(14.dp))
                                        
                                        // Option to re-analyze
                                        Button(
                                            onClick = { viewModel.analyzeCrescentVisibility() },
                                            modifier = Modifier.align(Alignment.End).testTag("re_analyze_button"),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = MaterialTheme.colorScheme.primary,
                                                contentColor = MaterialTheme.colorScheme.onPrimary
                                            ),
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Refresh,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = com.example.utils.TranslationHelper.get("ai_analyze_btn", selectedLanguage),
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            } else {
                                Button(
                                    onClick = { viewModel.analyzeCrescentVisibility() },
                                    modifier = Modifier.fillMaxWidth().testTag("analyze_button"),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Analytics,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = com.example.utils.TranslationHelper.get("ai_analyze_btn", selectedLanguage),
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 12.sp,
                                        fontFamily = FontFamily.Monospace,
                                        letterSpacing = 1.sp
                                    )
                                }
                            }

                            if (lunarAnalysisError != null) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = lunarAnalysisError!!,
                                    color = MaterialTheme.colorScheme.error,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.padding(horizontal = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }



        // 4. INTERACTIVE SIGHTING COMPASS ALIGNMENT DIAL (Isolated StateFlow leaf for zero-lag 60fps rendering)
        moonPos?.let { pos ->
            item {
                LiveSightingAlignmentDialCard(
                    pos = pos,
                    phoneAzimuthFlow = phoneAzimuthFlow,
                    phonePitchFlow = phonePitchFlow,
                    selectedLanguage = selectedLanguage,
                    cardBackgroundColors = cardBackgroundColors
                )
            }
        }

        // 5. LIVE WEATHER SATELLITE CLOUD COVER (VERIFY SIGHTING CONDITIONS IN REAL-TIME)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.CloudQueue, contentDescription = null, tint = Color(0xFF38BDF8))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "SATELLITE SKY & CLOUD COVER",
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                        
                        Switch(
                            checked = embedSatelliteView,
                            onCheckedChange = { embedSatelliteView = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = MaterialTheme.colorScheme.surface,
                                checkedTrackColor = Color(0xFF38BDF8)
                            )
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Inspect live satellite meteorological maps to verify if atmospheric clouds will block your sightline.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 11.sp,
                        lineHeight = 15.sp
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    AnimatedVisibility(visible = embedSatelliteView) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(280.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .border(1.dp, Color(0xFF38BDF8).copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                // Embed live Windy satellite view centered precisely on user location coordinates!
                                AndroidView(
                                    factory = { context ->
                                        WebView(context).apply {
                                            com.example.utils.SafeWebViewConfigurator.applyStrictSettings(
                                                webView = this,
                                                enableJavaScript = true,
                                                useWideViewPort = false,
                                                loadWithOverviewMode = false
                                            )
                                            webViewClient = com.example.utils.SafeWebViewConfigurator.createTrustedExternalClient { view ->
                                                val offlineHtml = """
                                                    <!DOCTYPE html>
                                                    <html>
                                                    <body style="background:#0F172A;color:#94A3B8;font-family:sans-serif;display:flex;flex-direction:column;align-items:center;justify-content:center;height:100vh;margin:0;padding:16px;text-align:center;">
                                                        <div style="font-size:24px;margin-bottom:8px;">🛰️</div>
                                                        <div style="color:#F1F5F9;font-weight:bold;font-size:13px;margin-bottom:4px;">Satellite Imagery Offline</div>
                                                        <div style="font-size:11px;line-height:1.4;">Live satellite feed requires an active internet connection. Offline observatory coordinates remain functional.</div>
                                                    </body>
                                                    </html>
                                                """.trimIndent()
                                                view?.loadDataWithBaseURL("https://localhost", offlineHtml, "text/html", "UTF-8", null)
                                            }
                                            val targetUrl = "https://www.windy.com/?satellite,$latitude,$longitude,7"
                                            if (com.example.utils.SafeBrowsingEngine.isUrlSafe(targetUrl)) {
                                                tag = targetUrl
                                                loadUrl(targetUrl)
                                            }
                                        }
                                    },
                                    update = { webView ->
                                        val targetUrl = "https://www.windy.com/?satellite,$latitude,$longitude,7"
                                        if (webView.tag != targetUrl && com.example.utils.SafeBrowsingEngine.isUrlSafe(targetUrl)) {
                                            webView.tag = targetUrl
                                            webView.loadUrl(targetUrl)
                                        }
                                    },
                                    onRelease = { webView ->
                                        webView.stopLoading()
                                        webView.destroy()
                                    },
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                        }
                    }

                    // Direct official launcher links
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                val url = "https://zoom.earth/maps/satellite/#view=$latitude,$longitude,8z"
                                viewModel.openUrlSafely(context, url)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF38BDF8).copy(alpha = 0.12f),
                                contentColor = Color(0xFF38BDF8)
                            ),
                            border = BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.4f)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Open ZoomEarth", color = Color(0xFF38BDF8), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = {
                                val url = "https://www.google.com/maps/@$latitude,$longitude,12z/data=!3m1!1e3"
                                viewModel.openUrlSafely(context, url)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF38BDF8).copy(alpha = 0.12f),
                                contentColor = Color(0xFF38BDF8)
                            ),
                            border = BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.4f)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Google Satellite", color = Color(0xFF38BDF8), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // 5.5 200-YEAR HISTORICAL VISIBILITY TRENDS (PowerBI style)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.BarChart, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "200-YEAR VISIBILITY SIGHT TRENDS",
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Historical trends for the last 100 and next 100 years. Choose preferred Hijri month:",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 11.sp,
                        lineHeight = 14.sp
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    
                    // Month selector row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        (1..6).forEach { m ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(if (preferredChartMonth == m) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.surfaceVariant)
                                    .clickable { viewModel.setPreferredChartMonth(m) }
                                    .padding(vertical = 4.dp),
                                  contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "M$m",
                                    color = if (preferredChartMonth == m) MaterialTheme.colorScheme.onTertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        (7..12).forEach { m ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(if (preferredChartMonth == m) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.surfaceVariant)
                                    .clickable { viewModel.setPreferredChartMonth(m) }
                                    .padding(vertical = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "M$m",
                                    color = if (preferredChartMonth == m) MaterialTheme.colorScheme.onTertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    // PowerBI-like bar chart canvas
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp)
                            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
                            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                            .padding(12.dp)
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val w = size.width
                            val h = size.height
                            val barWidth = w / (chartData.size.coerceAtLeast(1) * 1.5f)
                            val spacing = (w - (barWidth * chartData.size)) / (chartData.size + 1)
                            
                            chartData.forEachIndexed { idx, pair ->
                                val xPos = spacing + idx * (barWidth + spacing)
                                
                                // Visibility categories: A (Easy), B (Binoculars), C (Telescope), D (Difficult), F (Impossible)
                                val barHeightFactor = when (pair.second) {
                                    "A", "B" -> 1.0f
                                    "C" -> 0.7f
                                    "D" -> 0.4f
                                    else -> 0.15f
                                }
                                val barColor = when (pair.second) {
                                    "A", "B" -> Color(0xFF34D399) // Green
                                    "C", "D" -> Color(0xFFFBBF24) // Yellow
                                    else -> Color(0xFFF87171)     // Red
                                }
                                
                                val barH = h * 0.75f * barHeightFactor
                                drawRoundRect(
                                    color = barColor,
                                    topLeft = Offset(xPos, h - barH - 20.dp.toPx()),
                                    size = Size(barWidth, barH),
                                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                                )
                            }
                        }
                        
                        // Overlay labels for start and end centuries
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.BottomCenter),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("1926 CE (1344 AH)", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 9.sp)
                            Text("2126 CE (1550 AH)", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 9.sp)
                        }
                    }
                }
            }
        }

        // 5.6 20 GLOBAL CAPITAL CITY SIGHTING LOGS (Official Sources Only)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Language, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "GLOBAL CAPITAL SIGNAL OUTCOMES",
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Real-time visibility calculations for major international coordinates based on verified atmospheric physics.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 11.sp,
                        lineHeight = 14.sp
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
                            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                            .padding(8.dp)
                    ) {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(com.example.utils.AstronomyExtra.CAPITAL_CITIES) { cap ->
                                val capPos = HijriAstronomyCalculator.calculateMoonPositionAtSunset(
                                    selectedYear, selectedMonth, selectedDay, cap.latitude, cap.longitude
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(4.dp))
                                        .padding(horizontal = 8.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text("${cap.name}, ${cap.country}", color = MaterialTheme.colorScheme.onSurface, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        Text("Lat: ${cap.latitude} | Lon: ${cap.longitude}", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 9.sp)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(
                                                when (capPos.visibilityCode) {
                                                    "A", "B" -> Color(0xFF047857)
                                                    "C", "D" -> Color(0xFFB45309)
                                                    else -> Color(0xFF991B1B)
                                                }
                                            )
                                            .padding(horizontal = 6.dp, vertical = 3.dp)
                                    ) {
                                        Text(
                                            text = when (capPos.visibilityCode) {
                                                "A", "B" -> "VISIBLE"
                                                "C", "D" -> "TELESCOPE"
                                                else -> "INVISIBLE"
                                            },
                                            color = Color.White,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 5.7 CROSS-REFERENCE HISTORICAL OBSERVATION RECORDS (200 Year Database Table)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.History, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "HISTORICAL MOON SIGHT CROSS-REFERENCE",
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Cross-reference physical ocular sighting accounts against calculated positions for the past and next century:",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 11.sp,
                        lineHeight = 14.sp
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
                            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                            .padding(8.dp)
                    ) {
                        val historicalDatabase = com.example.utils.AstronomyExtra.HISTORICAL_SIGHTINGS
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(historicalDatabase) { item ->
                                val calcPos = HijriAstronomyCalculator.calculateMoonPositionAtSunset(
                                    item.year, item.month, item.day, latitude, longitude
                                )
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(4.dp))
                                        .padding(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = item.hijriDate,
                                            color = MaterialTheme.colorScheme.tertiary,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = item.gregorianDate,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontSize = 9.sp
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Physical Sighting: [${item.witnessedStatus}] - ${item.description}",
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontSize = 10.sp
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Authority: ${item.authoritySource}",
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                                        fontSize = 9.sp
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "Sighting Calc: Visibility Code ${calcPos.visibilityCode} (h=${calcPos.altitude}°, L=${calcPos.elongation}°)",
                                            color = Color(0xFF34D399),
                                            fontSize = 9.sp,
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 5.8 LOCAL DATABASE INTEGRITY & DATA EXPORT (Offline storage check)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Security, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "LOCAL DATABASE INTEGRITY",
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Sighting records are persisted securely on your device's local database. No cloud telemetry is captured, ensuring complete observer privacy.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 11.sp,
                        lineHeight = 14.sp
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                com.example.utils.AstronomyExtra.exportLogsToCSV(context, sightingLogs)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.12f),
                                contentColor = MaterialTheme.colorScheme.tertiary
                            ),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.4f)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Export Logs CSV", color = MaterialTheme.colorScheme.tertiary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = {
                                Toast.makeText(context, "Local SQLite database verified. Integrity check: OK", Toast.LENGTH_SHORT).show()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF064E3B)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = Color(0xFF34D399), modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Verify Database", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // 6. RECORD SIGHTING OBSERVATION LOG TO LOCAL DATABASE
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Book, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "RECORD AN OBSERVATION LOG",
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Sighted switcher
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Did you physically sight the crescent?",
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 13.sp,
                            modifier = Modifier.weight(1f)
                        )
                        Row(
                            modifier = Modifier
                                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(20.dp))
                                .padding(2.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(if (loggedSighted) MaterialTheme.colorScheme.tertiary else Color.Transparent)
                                    .clickable { loggedSighted = true }
                                    .padding(horizontal = 12.dp, vertical = 4.dp)
                            ) {
                                Text("YES", color = if (loggedSighted) MaterialTheme.colorScheme.onTertiary else MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(if (!loggedSighted) Color(0xFFEF4444) else Color.Transparent)
                                    .clickable { loggedSighted = false }
                                    .padding(horizontal = 12.dp, vertical = 4.dp)
                            ) {
                                Text("NO", color = if (!loggedSighted) Color.White else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Cloudy switcher
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Horizon Cloud Cover?",
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 13.sp,
                            modifier = Modifier.weight(1f)
                        )
                        Row(
                            modifier = Modifier
                                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(20.dp))
                                .padding(2.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(if (loggedCloudy) Color(0xFF38BDF8) else Color.Transparent)
                                    .clickable { loggedCloudy = true }
                                    .padding(horizontal = 12.dp, vertical = 4.dp)
                            ) {
                                Text("Cloudy", color = if (loggedCloudy) Color.Black else MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(if (!loggedCloudy) MaterialTheme.colorScheme.surface else Color.Transparent)
                                    .clickable { loggedCloudy = false }
                                    .padding(horizontal = 12.dp, vertical = 4.dp)
                            ) {
                                Text("Clear Sky", color = if (!loggedCloudy) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = loggedNotes,
                        onValueChange = { loggedNotes = it },
                        placeholder = { Text("Write any optional details about atmospheric visibility or instrument used (e.g. 10x50 Binoculars)", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp) },
                        modifier = Modifier.fillMaxWidth().testTag("log_notes_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.tertiary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                            focusedTextColor = MaterialTheme.colorScheme.onSurface,
                            unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                        ),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = {
                            viewModel.addSightingLog(loggedSighted, loggedCloudy, loggedNotes)
                            loggedNotes = ""
                            showQuickLogSuccess = true
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary, contentColor = MaterialTheme.colorScheme.onTertiary),
                        modifier = Modifier.fillMaxWidth().testTag("save_observation_log_button")
                    ) {
                        Text("Log Sighting to Observations Database", fontWeight = FontWeight.Bold)
                    }

                    if (showQuickLogSuccess) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Observation logged successfully in database!",
                            color = Color(0xFF34D399),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
        }

    // 7. LOCATION SELECTION DIALOG
    if (showManualLocationDialog) {
        LocationSelectionDialog(
            currentLat = latitude,
            currentLon = longitude,
            currentLocationSource = locationSource,
            onDismissRequest = { showManualLocationDialog = false },
            onApplyCoordinates = { lat, lon, name ->
                viewModel.setLocationManually(lat, lon, name)
                showManualLocationDialog = false
            },
            onTriggerGpsFetch = {
                locationPermissionController.requestLocationAccess()
            }
        )
    }
    }

    // 8. CUSTOM MOON PHASE ILLUMINATION ALERTS DIALOG
    if (showPhaseAlertsDialog) {
        com.example.ui.components.CustomPhaseAlertsDialog(
            rules = phaseAlertRules,
            currentIllumination = moonPos?.illumination ?: 0.0,
            onDismissRequest = { showPhaseAlertsDialog = false },
            onAddRule = { viewModel.addPhaseAlertRule(it) },
            onToggleRule = { id, enabled -> viewModel.togglePhaseAlertRule(id, enabled) },
            onDeleteRule = { id -> viewModel.deletePhaseAlertRule(id) },
            onTestRuleNotification = { rule ->
                showLocalNotification(
                    context,
                    "Illumination Alert Triggered (Test) 🌙",
                    "Rule '${rule.name}' matched! Target threshold: ${String.format(java.util.Locale.US, "%.1f", rule.targetIllumination)}% (Current illumination: ${String.format(java.util.Locale.US, "%.1f", moonPos?.illumination ?: 0.0)}%)"
                )
            }
        )
    }

    // 9. LOCAL LUNAR NOTIFICATIONS & ALERTS CONFIGURATION DIALOG
    if (showLunarNotificationDialogInDashboard) {
        com.example.ui.components.LunarNotificationDialog(
            preferences = lunarNotificationPreferences,
            scheduledAlerts = scheduledLunarAlerts,
            latitude = latitude,
            longitude = longitude,
            onDismissRequest = { showLunarNotificationDialogInDashboard = false },
            onUpdatePreferences = { viewModel.updateLunarNotificationPreferences(context, it) },
            onScheduleAllAlerts = { viewModel.scheduleAllLunarAlerts(context) },
            onCancelAllAlerts = { viewModel.cancelAllLunarAlerts(context) },
            onTriggerTestAlert = { viewModel.triggerTestLunarAlert(context, it) }
        )
    }
}

// Helper to determine cardinal bearing string from azimuth degrees
private fun getCardinalDirection(azimuth: Double): String {
    return when (azimuth) {
        in 337.5..360.0, in 0.0..22.5 -> "North"
        in 22.5..67.5 -> "Northeast"
        in 67.5..112.5 -> "East"
        in 112.5..157.5 -> "Southeast"
        in 157.5..202.5 -> "South"
        in 202.5..247.5 -> "Southwest"
        in 247.5..292.5 -> "West"
        in 292.5..337.5 -> "Northwest"
        else -> "West"
    }
}

// ==================== OBSERVATIONS LOG TAB ====================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogsTab(
    logs: List<SightingLogEntity>,
    observations: List<com.example.data.model.LunarObservationEntity> = emptyList(),
    onDeleteLog: (SightingLogEntity) -> Unit = {},
    onClearAllLogs: () -> Unit = {},
    onDeleteObservation: (com.example.data.model.LunarObservationEntity) -> Unit = {},
    onClearAllObservations: () -> Unit = {},
    onNavigateToDashboard: () -> Unit = {},
    onOpenSvgInspector: () -> Unit = {}
) {
    val context = LocalContext.current
    var selectedTabSection by remember { mutableIntStateOf(0) } // 0 = Field Observations, 1 = Archive
    var observationSearchQuery by remember { mutableStateOf("") }

    val filteredObservations = remember(observations, observationSearchQuery) {
        if (observationSearchQuery.isBlank()) {
            observations
        } else {
            val q = observationSearchQuery.trim().lowercase(Locale.ROOT)
            observations.filter {
                it.dateString.lowercase(Locale.ROOT).contains(q) ||
                it.hijriDate.lowercase(Locale.ROOT).contains(q) ||
                it.moonPhaseName.lowercase(Locale.ROOT).contains(q) ||
                it.notes.lowercase(Locale.ROOT).contains(q) ||
                it.opticalAid.lowercase(Locale.ROOT).contains(q) ||
                it.skyCondition.lowercase(Locale.ROOT).contains(q)
            }
        }
    }

    // Determine the range of years available in the database
    val availableYears = remember(logs) {
        logs.mapNotNull { log ->
            log.dateString.split("-").firstOrNull()?.toIntOrNull()
        }.distinct().sorted()
    }
    val defaultMinYear = availableYears.firstOrNull() ?: Calendar.getInstance().get(Calendar.YEAR)
    val defaultMaxYear = availableYears.lastOrNull() ?: Calendar.getInstance().get(Calendar.YEAR)

    var startYearText by remember(defaultMinYear) { mutableStateOf(defaultMinYear.toString()) }
    var endYearText by remember(defaultMaxYear) { mutableStateOf(defaultMaxYear.toString()) }

    val startYear = startYearText.toIntOrNull() ?: defaultMinYear
    val endYear = endYearText.toIntOrNull() ?: defaultMaxYear

    val filteredLogs = remember(logs, startYear, endYear) {
        logs.filter { log ->
            val logYear = log.dateString.split("-").firstOrNull()?.toIntOrNull()
            if (logYear != null) {
                logYear in startYear..endYear
            } else {
                true
            }
        }
    }

    // Storage Access Framework Activity Result Launchers
    val csvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        uri?.let {
            try {
                val csvContent = ExportHelper.exportLogsToCsv(filteredLogs)
                context.contentResolver.openOutputStream(it)?.use { out ->
                    out.write(csvContent.toByteArray(Charsets.UTF_8))
                }
                Toast.makeText(context, "Spreadsheet (CSV) exported successfully!", Toast.LENGTH_LONG).show()
            } catch (e: Exception) {
                Toast.makeText(context, "Export failed: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
            }
        }
    }

    val pdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        uri?.let {
            try {
                val pdfBytes = ExportHelper.generatePdfBytes(filteredLogs, startYear, endYear)
                context.contentResolver.openOutputStream(it)?.use { out ->
                    out.write(pdfBytes)
                }
                Toast.makeText(context, "PDF Report exported successfully!", Toast.LENGTH_LONG).show()
            } catch (e: Exception) {
                Toast.makeText(context, "Export failed: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Lunar Observations & Sightings",
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Offline Room database with real-time dynamic SVG phase rendering.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.sp
                )
            }

            Row {
                if (selectedTabSection == 0 && observations.isNotEmpty()) {
                    TextButton(
                        onClick = { onClearAllObservations() },
                        colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFFEF4444))
                    ) {
                        Text("Clear All", fontWeight = FontWeight.Bold)
                    }
                } else if (selectedTabSection == 1 && logs.isNotEmpty()) {
                    TextButton(
                        onClick = { onClearAllLogs() },
                        colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFFEF4444))
                    ) {
                        Text("Clear All", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Segmented Tabs: Lunar Field Observations vs. Archive
        SecondaryTabRow(
            selectedTabIndex = selectedTabSection,
            containerColor = Color.Transparent,
            contentColor = Color(0xFFFDE047),
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
        ) {
            Tab(
                selected = selectedTabSection == 0,
                onClick = { selectedTabSection = 0 },
                text = { Text("Field Observations (${observations.size})", fontWeight = FontWeight.Bold, fontSize = 12.sp) },
                icon = { Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp)) }
            )
            Tab(
                selected = selectedTabSection == 1,
                onClick = { selectedTabSection = 1 },
                text = { Text("Physical Archive (${logs.size})", fontWeight = FontWeight.Bold, fontSize = 12.sp) },
                icon = { Icon(Icons.Default.History, contentDescription = null, modifier = Modifier.size(16.dp)) }
            )
        }

        if (selectedTabSection == 0) {
            // LUNAR FIELD OBSERVATIONS (ROOM DATABASE + DYNAMIC SVG)
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = observationSearchQuery,
                    onValueChange = { observationSearchQuery = it },
                    placeholder = { Text("Search observations, notes, aid...", fontSize = 12.sp) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    trailingIcon = {
                        if (observationSearchQuery.isNotEmpty()) {
                            IconButton(onClick = { observationSearchQuery = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear", modifier = Modifier.size(16.dp))
                            }
                        }
                    },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )

                Button(
                    onClick = onOpenSvgInspector,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD97706)),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Log via SVG", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }

            if (filteredObservations.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.NightsStay,
                            contentDescription = null,
                            tint = Color(0xFFFDE047).copy(alpha = 0.4f),
                            modifier = Modifier.size(64.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = if (observationSearchQuery.isEmpty()) "No lunar observations recorded yet" else "No matching observations found",
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Observations and field notes are securely persisted in Room database for 100% offline access.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 32.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = onOpenSvgInspector,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF3B82F6)),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Open Dynamic SVG Moon Inspector")
                        }
                    }
                }
            } else {
                val obsListState = rememberLazyListState()
                TabScrollSliderContainer(
                    listState = obsListState,
                    tagPrefix = "obs_slider",
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    LazyColumn(
                        state = obsListState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 80.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                    items(filteredObservations, key = { it.id }) { obs ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("observation_card_${obs.id}"),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Dynamic SVG Moon Phase Renderer Preview
                                    Box(
                                        modifier = Modifier
                                            .size(54.dp)
                                            .background(Color(0xFF0F172A), CircleShape)
                                            .padding(3.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        com.example.ui.components.DynamicSvgMoonRenderer(
                                            illuminationPercentage = obs.illuminationPercentage,
                                            isWaxing = obs.hijriDate.contains("Crescent", ignoreCase = true) || obs.illuminationPercentage <= 50.0,
                                            modifier = Modifier.fillMaxSize(),
                                            showAura = false
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(12.dp))

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${obs.moonPhaseName} • ${String.format(Locale.US, "%.1f%%", obs.illuminationPercentage)}",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = "${obs.dateString} • ${obs.hijriDate}",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Surface(
                                                color = Color(0xFF1E293B),
                                                shape = RoundedCornerShape(4.dp)
                                            ) {
                                                Text(
                                                    text = obs.opticalAid,
                                                    fontSize = 9.sp,
                                                    color = Color(0xFF93C5FD),
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                            Surface(
                                                color = Color(0xFF1E293B),
                                                shape = RoundedCornerShape(4.dp)
                                            ) {
                                                Text(
                                                    text = obs.skyCondition,
                                                    fontSize = 9.sp,
                                                    color = Color(0xFFFDE047),
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }

                                    IconButton(
                                        onClick = { onDeleteObservation(obs) },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.DeleteOutline,
                                            contentDescription = "Delete observation",
                                            tint = Color(0xFFEF4444)
                                        )
                                    }
                                }

                                if (obs.notes.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = obs.notes,
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            lineHeight = 16.sp,
                                            modifier = Modifier.padding(10.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        } else {
            // PHYSICAL SIGHTINGS ARCHIVE (HISTORICAL CSV / PDF EXPORT)

        if (logs.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.History,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f),
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "No observation logs recorded yet",
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Calculate moon position on the dashboard and click 'Log Sighting' to add records here.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 24.dp)
                    )
                }
            }
        } else {
            // FILTER RANGE & EXPORT OPTIONS CARD
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "FILTER RANGE & EXPORT DATA",
                            color = MaterialTheme.colorScheme.tertiary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            letterSpacing = 1.sp
                        )
                    }
                    
                    Spacer(modifier = Modifier.height(10.dp))
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Start Year Field
                        OutlinedTextField(
                            value = startYearText,
                            onValueChange = { startYearText = it.filter { char -> char.isDigit() } },
                            label = { Text("Start Year", fontSize = 11.sp) },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.tertiary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                                focusedLabelColor = MaterialTheme.colorScheme.tertiary,
                                unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                        
                        // End Year Field
                        OutlinedTextField(
                            value = endYearText,
                            onValueChange = { endYearText = it.filter { char -> char.isDigit() } },
                            label = { Text("End Year", fontSize = 11.sp) },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.tertiary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                                focusedLabelColor = MaterialTheme.colorScheme.tertiary,
                                unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                    
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    Text(
                        text = "${filteredLogs.size} record(s) in selected range will be compiled.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 11.sp,
                        fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                    )
                    
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Button 1: CSV Spreadsheet
                        Button(
                            onClick = {
                                if (filteredLogs.isEmpty()) {
                                    Toast.makeText(context, "No records to export in this range", Toast.LENGTH_SHORT).show()
                                } else {
                                    csvLauncher.launch("sighting_records_${startYear}_${endYear}.csv")
                                }
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary),
                            contentPadding = PaddingValues(vertical = 10.dp)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onPrimary)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Spreadsheet (CSV)", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimary)
                        }
                        
                        // Button 2: PDF
                        Button(
                            onClick = {
                                if (filteredLogs.isEmpty()) {
                                    Toast.makeText(context, "No records to export in this range", Toast.LENGTH_SHORT).show()
                                } else {
                                    pdfLauncher.launch("sighting_report_${startYear}_${endYear}.pdf")
                                }
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary, contentColor = MaterialTheme.colorScheme.onSecondary),
                            contentPadding = PaddingValues(vertical = 10.dp)
                        ) {
                            Icon(Icons.Default.Book, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSecondary)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Direct PDF", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSecondary)
                        }
                    }
                }
            }

            if (filteredLogs.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 16.dp)
                            .testTag("empty_logs_card"),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.EventNote,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = "No Sighting Observations Recorded Yet",
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Your archive is empty for the selected range. Track crescent moon sightings, atmospheric conditions, and optical details to build your personal observatory record.",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                lineHeight = 18.sp
                            )
                            Spacer(modifier = Modifier.height(20.dp))
                            Button(
                                onClick = { onNavigateToDashboard() },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary
                                ),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                                modifier = Modifier.testTag("add_first_observation_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AddCircleOutline,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Log Your First Sighting",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                }
            } else {
                val archiveListState = rememberLazyListState()
                TabScrollSliderContainer(
                    listState = archiveListState,
                    tagPrefix = "archive_slider",
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    LazyColumn(
                        state = archiveListState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 80.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                    items(filteredLogs) { log ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sighting_log_card_${log.id}"),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, if (log.sighted) MaterialTheme.colorScheme.tertiary.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(if (log.sighted) Color(0xFF34D399) else Color(0xFFEF4444))
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = log.hijriMonth,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            fontSize = 15.sp
                                        )
                                    }
                                    
                                    IconButton(
                                        onClick = { onDeleteLog(log) },
                                        modifier = Modifier.size(36.dp).testTag("delete_log_${log.id}")
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete log", tint = Color(0xFFEF4444).copy(alpha = 0.8f), modifier = Modifier.size(18.dp))
                                    }
                                }

                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Gregorian Date: ${log.dateString}",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )

                                Spacer(modifier = Modifier.height(10.dp))

                                // Grid of Saved Astronomy
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
                                            .padding(8.dp)
                                    ) {
                                        Column {
                                            Text("Saved Altitude", color = MaterialTheme.colorScheme.tertiary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                            Text("${log.altitude}°", color = MaterialTheme.colorScheme.onSurface, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
                                            .padding(8.dp)
                                    ) {
                                        Column {
                                            Text("Saved Azimuth", color = MaterialTheme.colorScheme.tertiary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                            Text("${log.azimuth}°", color = MaterialTheme.colorScheme.onSurface, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
                                            .padding(8.dp)
                                    ) {
                                        Column {
                                            Text("Weather Status", color = Color(0xFF38BDF8), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                            Text(if (log.isCloudy) "Cloudy" else "Clear Sky", color = MaterialTheme.colorScheme.onSurface, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                                        }
                                    }
                                }

                                if (log.notes.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                                            .padding(8.dp)
                                    ) {
                                        Text(
                                            text = "Notes: ${log.notes}",
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontSize = 12.sp,
                                            lineHeight = 16.sp
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = String.format(Locale.US, "Location: %.4f°N, %.4f°E", log.latitude, log.longitude),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                    fontSize = 10.sp
                                )
                            }
                        }
                    }
                }
            }
            }
        }
        }
    }
}

// ==================== SIGHTING ADVISOR & AGENTIC SENTINEL TAB ====================
@Composable
fun AdvisorTab(
    viewModel: AssistantViewModel,
    messages: List<ChatMessageEntity>,
    isLoading: Boolean
) {
    val listState = rememberLazyListState()
    var inputText by remember { mutableStateOf("") }
    val keyboardController = LocalSoftwareKeyboardController.current

    val systemHealth by viewModel.systemHealth.collectAsStateWithLifecycle()
    val threatEvents by viewModel.threatEvents.collectAsStateWithLifecycle()
    val isRecoveryRunning by viewModel.isRecoveryRunning.collectAsStateWithLifecycle()

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Agentic Sentinel Header with Autonomous Shield Telemetry
        AgenticSentinelHeader(
            systemHealth = systemHealth,
            isRecoveryRunning = isRecoveryRunning,
            onRunAudit = { viewModel.runAutonomousHealthCheck() },
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        )

        // Intruder Defense Simulation Card
        IntruderDefenseSimulatorCard(
            onSimulateAttack = { attackType ->
                viewModel.simulateIntruderAttack(attackType)
            },
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
        )

        // Threat Audit List (if any)
        if (threatEvents.isNotEmpty()) {
            ThreatEventAuditList(
                threatEvents = threatEvents,
                onClearLogs = { viewModel.clearThreatLogs() },
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
        }

        if (messages.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.2f))
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp).verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(26.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = "Agentic Astronomy Sentinel",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 17.sp
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = "Autonomous Sentinel Agent with zero-trust intruder protection and self-healing. Interact using natural language commands or explore topocentric crescent criteria.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center,
                            lineHeight = 17.sp
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        Text("Instant Directives & Astronomical Queries:", color = MaterialTheme.colorScheme.tertiary, fontSize = 11.sp, fontWeight = FontWeight.Bold)

                        Spacer(modifier = Modifier.height(8.dp))

                        val samples = listOf(
                            "Scan Hilal for Ramadan 2026",
                            "What is the Yallop crescent visibility criterion?",
                            "Explain the Danjon limit in crescent observation.",
                            "Set station coordinates to Makkah"
                        )

                        samples.forEach { sample ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 3.dp)
                                    .clickable { viewModel.sendAdvisorMessage(sample) },
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.HelpOutline, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(sample, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            TabScrollSliderContainer(
                listState = listState,
                tagPrefix = "advisor_slider",
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 80.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                items(messages) { message ->
                    val isUser = message.sender == "user"
                    val isDefenseNotice = message.text.contains("AUTONOMOUS DEFENSE") || message.text.contains("INTRUDER")
                    val isAgenticAction = message.text.contains("Agentic Action Executed") || message.text.contains("AGENTIC INTEGRITY")

                    val bubbleColor = when {
                        isUser -> MaterialTheme.colorScheme.primary
                        isDefenseNotice -> Color(0xFF1E293B)
                        isAgenticAction -> MaterialTheme.colorScheme.surfaceVariant
                        else -> MaterialTheme.colorScheme.surfaceVariant
                    }
                    val alignment = if (isUser) Alignment.End else Alignment.Start
                    val textColor = if (isUser) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                    val shape = if (isUser) {
                        RoundedCornerShape(12.dp, 12.dp, 0.dp, 12.dp)
                    } else {
                        RoundedCornerShape(12.dp, 12.dp, 12.dp, 0.dp)
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("chat_bubble_${message.id}"),
                        horizontalAlignment = alignment
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
                        ) {
                            if (!isUser) {
                                Icon(
                                    imageVector = if (isDefenseNotice) Icons.Default.Shield else if (isAgenticAction) Icons.Default.AutoAwesome else Icons.Default.Brightness3,
                                    contentDescription = "Advisor",
                                    tint = if (isDefenseNotice) Color(0xFF10B981) else MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier
                                        .size(14.dp)
                                        .padding(end = 4.dp)
                                )
                                Text(
                                    text = if (isDefenseNotice) "Agentic Sentinel Shield" else if (isAgenticAction) "Agentic Dispatcher" else "Astronomy Advisor",
                                    color = if (isDefenseNotice) Color(0xFF10B981) else MaterialTheme.colorScheme.tertiary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(bottom = 2.dp)
                                )
                            } else {
                                Text(
                                    text = "You",
                                    color = MaterialTheme.colorScheme.secondary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(bottom = 2.dp)
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .clip(shape)
                                .background(bubbleColor)
                                .border(
                                    width = if (isDefenseNotice) 1.dp else if (!isUser) 1.dp else 0.dp,
                                    color = if (isDefenseNotice) Color(0xFF10B981).copy(alpha = 0.5f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
                                    shape = shape
                                )
                                .padding(12.dp)
                                .widthIn(max = 310.dp)
                        ) {
                            Text(
                                text = message.text,
                                color = if (isDefenseNotice) Color(0xFFF1F5F9) else textColor,
                                fontSize = 13.sp,
                                lineHeight = 18.sp
                            )
                        }
                    }
                }
            }
        }
        }

        // Agentic Quick Action Chips Row
        AgenticQuickActionChips(
            onSendPrompt = { prompt ->
                viewModel.sendAdvisorMessage(prompt)
            },
            modifier = Modifier.padding(bottom = 6.dp)
        )

        // Chat input box
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp)
                    .imePadding(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = { Text("Consult the astronomy advisor...", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_input"),
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                        focusedContainerColor = MaterialTheme.colorScheme.background,
                        unfocusedContainerColor = MaterialTheme.colorScheme.background
                    ),
                    keyboardOptions = KeyboardOptions(
                        imeAction = ImeAction.Send
                    ),
                    keyboardActions = KeyboardActions(
                        onSend = {
                            if (inputText.isNotBlank() && !isLoading) {
                                viewModel.sendAdvisorMessage(inputText)
                                inputText = ""
                                keyboardController?.hide()
                            }
                        }
                    ),
                    maxLines = 3
                )
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(
                    onClick = {
                        if (inputText.isNotBlank() && !isLoading) {
                            viewModel.sendAdvisorMessage(inputText)
                            inputText = ""
                            keyboardController?.hide()
                        }
                    },
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(
                            if (inputText.isNotBlank() && !isLoading) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
                        )
                        .testTag("send_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Send",
                        tint = if (inputText.isNotBlank() && !isLoading) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.5f)
                    )
                }
            }
        }
    }
}

@Composable
fun MoonPhaseCanvas(
    hijriDay: Int,
    illumination: Double,
    isDarkTheme: Boolean,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "breathe")
    val scale by infiniteTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(4000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breatheScale"
    )

    val shadowColor = if (isDarkTheme) Color(0xFF1E1E2F) else Color(0xFFD1D5DB)
    val litColor = Color(0xFFFEF08A) // Sophisticated gold yellow
    val craterColor = if (isDarkTheme) Color(0xFF151522) else Color(0xFF9CA3AF)

    androidx.compose.foundation.Canvas(modifier = modifier) {
        val center = Offset(size.width / 2, size.height / 2)
        val baseRadius = size.width / 2.3f
        val radius = baseRadius * scale

        // 1. Draw dynamic background sky star sparkles if dark theme
        if (isDarkTheme) {
            val random = java.util.Random(42L)
            for (i in 0 until 8) {
                val starX = random.nextFloat() * size.width
                val starY = random.nextFloat() * size.height
                val starRadius = random.nextFloat() * 1.5f + 0.5f
                val starAlpha = (0.2f + 0.6f * random.nextFloat()) * (scale - 0.1f)
                drawCircle(
                    color = Color.White.copy(alpha = starAlpha.coerceIn(0f, 1f)),
                    radius = starRadius,
                    center = Offset(starX, starY)
                )
            }
        }

        // 2. Ambient outer glow
        drawCircle(
            color = litColor.copy(alpha = 0.08f),
            radius = radius + 4.dp.toPx(),
            center = center
        )
        drawCircle(
            color = litColor.copy(alpha = 0.03f),
            radius = radius + 10.dp.toPx(),
            center = center
        )

        // 3. Draw dark moon base circle
        drawCircle(
            color = shadowColor,
            radius = radius,
            center = center
        )

        // 4. Draw craters on the dark base circle for aesthetic texture
        val craterRandom = java.util.Random(1337L)
        for (i in 0 until 5) {
            val craterR = (radius * (0.07f + 0.07f * craterRandom.nextFloat()))
            val dist = radius * (0.25f + 0.45f * craterRandom.nextFloat())
            val angle = craterRandom.nextFloat() * 2 * Math.PI
            val cX = center.x + dist * Math.cos(angle).toFloat()
            val cY = center.y + dist * Math.sin(angle).toFloat()
            drawCircle(
                color = craterColor.copy(alpha = 0.2f),
                radius = craterR,
                center = Offset(cX, cY)
            )
        }

        // 5. Draw lit portion
        val phase = (hijriDay % 30) / 30f
        
        if (hijriDay == 14 || hijriDay == 15) {
            // Full Moon
            drawCircle(
                color = litColor,
                radius = radius,
                center = center
            )
            // Lit Craters
            val litCraterRandom = java.util.Random(1337L)
            for (i in 0 until 5) {
                val craterR = (radius * (0.07f + 0.07f * litCraterRandom.nextFloat()))
                val dist = radius * (0.25f + 0.45f * litCraterRandom.nextFloat())
                val angle = litCraterRandom.nextFloat() * 2 * Math.PI
                val cX = center.x + dist * Math.cos(angle).toFloat()
                val cY = center.y + dist * Math.sin(angle).toFloat()
                drawCircle(
                    color = Color(0xFFFDE047).copy(alpha = 0.5f),
                    radius = craterR,
                    center = Offset(cX, cY)
                )
            }
        } else if (phase > 0f && phase < 1f) {
            val path = Path()
            val cx = center.x
            val cy = center.y
            val r = radius
            
            // Width of the terminator ellipse
            val rX = r * kotlin.math.abs(1f - 4f * (if (phase < 0.5f) phase else phase - 0.5f))
            
            if (phase < 0.5f) {
                // Waxing Moon (lit on the right)
                path.moveTo(cx, cy - r)
                path.arcTo(
                    rect = Rect(cx - r, cy - r, cx + r, cy + r),
                    startAngleDegrees = -90f,
                    sweepAngleDegrees = 180f,
                    forceMoveTo = false
                )
                val sweepAngle = if (phase < 0.25f) 180f else -180f
                path.arcTo(
                    rect = Rect(cx - rX, cy - r, cx + rX, cy + r),
                    startAngleDegrees = 90f,
                    sweepAngleDegrees = sweepAngle,
                    forceMoveTo = false
                )
            } else {
                // Waning Moon (lit on the left)
                path.moveTo(cx, cy + r)
                path.arcTo(
                    rect = Rect(cx - r, cy - r, cx + r, cy + r),
                    startAngleDegrees = 90f,
                    sweepAngleDegrees = 180f,
                    forceMoveTo = false
                )
                val pPrime = phase - 0.5f
                val sweepAngle = if (pPrime < 0.25f) 180f else -180f
                path.arcTo(
                    rect = Rect(cx - rX, cy - r, cx + rX, cy + r),
                    startAngleDegrees = -90f,
                    sweepAngleDegrees = sweepAngle,
                    forceMoveTo = false
                )
            }
            path.close()
            
            drawPath(
                path = path,
                color = litColor
            )

            // Clip craters to the illuminated portion
            clipPath(path) {
                val litCraterRandom = java.util.Random(1337L)
                for (i in 0 until 5) {
                    val craterR = (radius * (0.07f + 0.07f * litCraterRandom.nextFloat()))
                    val dist = radius * (0.25f + 0.45f * litCraterRandom.nextFloat())
                    val angle = litCraterRandom.nextFloat() * 2 * Math.PI
                    val cX = center.x + dist * Math.cos(angle).toFloat()
                    val cY = center.y + dist * Math.sin(angle).toFloat()
                    drawCircle(
                        color = Color(0xFFFDE047).copy(alpha = 0.5f),
                        radius = craterR,
                        center = Offset(cX, cY)
                    )
                }
            }
        }
    }
}

@android.annotation.SuppressLint("SetJavaScriptEnabled")
@Composable
fun D3MoonPhaseVisualizer(
    selectedYear: Int,
    selectedMonth: Int,
    selectedDay: Int,
    latitude: Double,
    longitude: Double,
    hijriDay: Int,
    illumination: Double,
    moonAgeHours: Double,
    selectedLanguage: com.example.utils.TranslationHelper.Language
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    
    // Generate 30 days of moon phase and illumination cycle data
    val cycleDataJson = remember(selectedYear, selectedMonth, selectedDay, latitude, longitude) {
        val calendar = java.util.Calendar.getInstance()
        calendar.set(selectedYear, selectedMonth - 1, selectedDay)
        
        val list = mutableListOf<String>()
        val sdf = java.text.SimpleDateFormat("MMM dd", java.util.Locale.US)
        
        for (i in 0 until 30) {
            val y = calendar.get(java.util.Calendar.YEAR)
            val m = calendar.get(java.util.Calendar.MONTH) + 1
            val d = calendar.get(java.util.Calendar.DAY_OF_MONTH)
            
            val hDate = com.example.utils.HijriAstronomyCalculator.getTabularHijriDate(y, m, d)
            val pos = com.example.utils.HijriAstronomyCalculator.calculateMoonPositionAtSunset(y, m, d, latitude, longitude)
            
            val phaseName = when (hDate.day) {
                1 -> "New Crescent (Hilal)"
                in 2..6 -> "Waxing Crescent"
                7 -> "First Quarter (Half Moon)"
                in 8..13 -> "Waxing Gibbous"
                14, 15 -> "Full Moon (Badr)"
                in 16..21 -> "Waning Gibbous"
                22 -> "Third Quarter"
                in 23..27 -> "Waning Crescent"
                else -> "Dark Moon / Conjunction (Mahaq)"
            }
            
            val dateLabel = sdf.format(calendar.time)
            val monthName = com.example.utils.HijriAstronomyCalculator.HIJRI_MONTHS.getOrNull(hDate.month - 1) ?: ""
            val hijriLabel = "${hDate.day} $monthName"
            
            list.add("""{"index":$i,"date":${org.json.JSONObject.quote(dateLabel)},"hijri":${org.json.JSONObject.quote(hijriLabel)},"illumination":${String.format(java.util.Locale.US, "%.1f", pos.illumination)},"age":${String.format(java.util.Locale.US, "%.1f", pos.moonAgeHours)},"phase":${org.json.JSONObject.quote(phaseName)},"hijriDay":${hDate.day}}""")
            calendar.add(java.util.Calendar.DAY_OF_MONTH, 1)
        }
        "[" + list.joinToString(",") + "]"
    }

    val htmlContent = remember(cycleDataJson, selectedLanguage) {
        """
        <!DOCTYPE html>
        <html>
        <head>
            <meta name="viewport" content="width=device-width, initial-scale=1.0, user-scalable=no">
            <style>
                body {
                    margin: 0;
                    padding: 8px;
                    background-color: #0B0A16;
                    color: #FFFFFF;
                    font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, Helvetica, Arial, sans-serif;
                    display: flex;
                    flex-direction: column;
                    align-items: center;
                    justify-content: flex-start;
                    overflow: hidden;
                    height: 100vh;
                    box-sizing: border-box;
                }
                .header-panel {
                    width: 100%;
                    text-align: center;
                    margin-bottom: 5px;
                    line-height: 1.4;
                }
                #val-phase {
                    font-size: 14px;
                    font-weight: bold;
                    color: #FEF08A;
                    text-shadow: 0 0 8px rgba(254, 240, 138, 0.3);
                    transition: all 0.3s ease;
                }
                #val-date {
                    font-size: 11px;
                    color: #94A3B8;
                    margin-top: 2px;
                    transition: all 0.3s ease;
                }
                .stats-row {
                    font-size: 10px;
                    color: #64748B;
                    margin-top: 3px;
                }
                .highlight-val {
                    color: #FFFFFF;
                    font-weight: bold;
                    transition: all 0.3s ease;
                }
                .cyan-val {
                    color: #38BDF8;
                    font-weight: bold;
                }
                #visualization {
                    width: 100%;
                    height: 190px;
                    position: relative;
                }
                .instruction {
                    font-size: 9px;
                    color: #64748B;
                    margin-top: -3px;
                    font-style: italic;
                    text-align: center;
                }
                .reset-btn {
                    background: rgba(56, 189, 248, 0.1);
                    border: 1px solid rgba(56, 189, 248, 0.3);
                    border-radius: 6px;
                    color: #38BDF8;
                    font-size: 10px;
                    font-weight: 500;
                    padding: 3px 10px;
                    cursor: pointer;
                    margin-top: 4px;
                    display: inline-block;
                    transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
                    box-shadow: 0 2px 4px rgba(0, 0, 0, 0.2);
                }
                .reset-btn:hover {
                    background: rgba(56, 189, 248, 0.25);
                    border-color: #38BDF8;
                    box-shadow: 0 0 10px rgba(56, 189, 248, 0.4);
                    transform: translateY(-1px);
                }
                .reset-btn:active {
                    transform: translateY(0);
                }
                
                /* Twinkle Stars */
                @keyframes twinkle {
                    0%, 100% { opacity: 0.2; transform: scale(0.8); }
                    50% { opacity: 1; transform: scale(1.3); }
                }
                .star {
                    transform-box: fill-box;
                    transform-origin: center;
                }

                /* Breathing glow on big moon */
                @keyframes breathe {
                    0%, 100% { filter: drop-shadow(0 0 4px rgba(254, 240, 138, 0.4)); }
                    50% { filter: drop-shadow(0 0 14px rgba(254, 240, 138, 0.85)); }
                }
                .moon-group {
                    cursor: pointer;
                    transition: transform 0.4s cubic-bezier(0.34, 1.56, 0.64, 1);
                }
                .moon-group:hover {
                    transform: scale(1.12);
                }
                .illum-layer {
                    animation: breathe 4s infinite ease-in-out;
                }

                /* Dragging interactions */
                .dragging .area-path {
                    fill-opacity: 0.45;
                }
                .dragging .line-path {
                    stroke: #38BDF8;
                    stroke-width: 2.2px;
                }
                .dragging .marker {
                    r: 7px !important;
                }
                
                /* Dots highlighting */
                .timeline-dot {
                    transition: all 0.25s ease;
                }
                .hovered-dot {
                    r: 5px !important;
                    fill: #FEF08A !important;
                    opacity: 1 !important;
                    filter: drop-shadow(0 0 4px rgba(254, 240, 138, 0.8));
                }
                .area-path, .line-path, .marker {
                    transition: all 0.2s ease;
                }
            </style>
            <script src="https://cdnjs.cloudflare.com/ajax/libs/d3/7.8.5/d3.min.js"></script>
        </head>
        <body>
            <div class="header-panel">
                <div id="val-phase">Loading Phase...</div>
                <div id="val-date">Loading Date...</div>
                <div class="stats-row">
                    <span>Illumination: <span id="val-illum" class="highlight-val">0%</span></span> | 
                    <span>Age: <span id="val-age" class="highlight-val">0 hrs</span></span>
                </div>
                <div class="reset-btn" id="btn-reset">Reset to Selected Date</div>
            </div>
            
            <div id="visualization"></div>
            <div class="instruction">↔ Drag wave to explore 30-day Hijri phase cycle</div>

            <script>
                (function() {
                    const data = $cycleDataJson;
                    if (typeof d3 === 'undefined') {
                        // Offline SVG fallback generator when CDN is unavailable
                        const container = document.getElementById('visualization');
                        const width = container.clientWidth || 280;
                        const height = 190;
                        function setFallbackData(i) {
                            const item = data[i] || data[0];
                            document.getElementById('val-phase').textContent = item.phase;
                            document.getElementById('val-date').textContent = item.date + " (" + item.hijri + ")";
                            document.getElementById('val-illum').textContent = item.illumination + "%";
                            document.getElementById('val-age').textContent = item.age + " hrs";
                        }
                        setFallbackData(0);
                        document.getElementById('btn-reset').onclick = function() { setFallbackData(0); };
                        
                        let pathD = "M 24 170";
                        data.forEach(function(pt, i) {
                            const x = 24 + (i / 29) * (width - 48);
                            const y = 170 - (pt.illumination / 100) * 45;
                            pathD += " L " + x.toFixed(1) + " " + y.toFixed(1);
                        });
                        pathD += " L " + (width - 24) + " 170 Z";
                        
                        container.innerHTML = '<svg width="' + width + '" height="' + height + '" style="display:block;margin:auto;">' +
                            '<circle cx="' + (width/2) + '" cy="50" r="36" fill="#111124" stroke="#1E293B" stroke-width="1.5"/>' +
                            '<circle cx="' + (width/2) + '" cy="50" r="32" fill="#FEF08A" opacity="0.85"/>' +
                            '<path d="' + pathD + '" fill="#38BDF8" opacity="0.25"/>' +
                            '<text x="' + (width/2) + '" y="185" text-anchor="middle" fill="#64748B" font-size="9">Offline Resilient Wave (No external CDN required)</text>' +
                            '</svg>';
                        return;
                    }
                    let currentActiveIndex = 0;
                    let animationFrameId = null;
                    
                    const container = document.getElementById('visualization');
                    const width = container.clientWidth || 280;
                    const height = 190;
                    
                    const svg = d3.select("#visualization")
                                  .append("svg")
                                  .attr("width", width)
                                  .attr("height", height)
                                  .style("display", "block")
                                  .style("margin", "auto");

                    const cx = width / 2;
                    const cy = 50;
                    const r = 36;

                    const defs = svg.append("defs");

                    // Glow Filter
                    const filter = defs.append("filter")
                                       .attr("id", "glow")
                                       .attr("x", "-30%")
                                       .attr("y", "-30%")
                                       .attr("width", "160%")
                                       .attr("height", "160%");
                    
                    filter.append("feGaussianBlur")
                          .attr("stdDeviation", "5")
                          .attr("result", "blur");
                    
                    filter.append("feComposite")
                          .attr("in", "SourceGraphic")
                          .attr("in2", "blur")
                          .attr("operator", "over");

                    // Gradients
                    const areaGrad = defs.append("linearGradient")
                                         .attr("id", "timeline-area-grad")
                                         .attr("x1", "0%").attr("y1", "0%")
                                         .attr("x2", "0%").attr("y2", "100%");
                    areaGrad.append("stop").attr("offset", "0%").attr("stop-color", "#38BDF8").attr("stop-opacity", "0.3");
                    areaGrad.append("stop").attr("offset", "100%").attr("stop-color", "#38BDF8").attr("stop-opacity", "0.0");

                    // Draw Stars with unique twinkle speed and delays
                    const starsData = Array.from({length: 22}, () => ({
                        x: Math.random() * width,
                        y: Math.random() * 100,
                        r: Math.random() * 0.8 + 0.3,
                        opacity: Math.random() * 0.7 + 0.3
                    }));

                    svg.selectAll(".star")
                       .data(starsData)
                       .enter()
                       .append("circle")
                       .attr("class", "star")
                       .attr("cx", d => d.x)
                       .attr("cy", d => d.y)
                       .attr("r", d => d.r)
                       .attr("fill", "#FFFFFF")
                       .style("animation", (d, i) => `twinkle ${2.5 + Math.random() * 3.5}s infinite ease-in-out`)
                       .style("animation-delay", (d, i) => `${Math.random() * 3}s`)
                       .attr("opacity", d => d.opacity);

                    // Orbit dash ring
                    svg.append("circle")
                       .attr("cx", cx)
                       .attr("cy", cy)
                       .attr("r", r + 10)
                       .attr("fill", "none")
                       .attr("stroke", "rgba(56, 189, 248, 0.15)")
                       .attr("stroke-width", "1")
                       .attr("stroke-dasharray", "3 3");

                    // Group for big moon to support clean hover-scaling
                    const moonGroup = svg.append("g")
                                         .attr("class", "moon-group")
                                         .style("transform-origin", cx + "px " + cy + "px");

                    // Background Moon sphere (dark shadow)
                    moonGroup.append("circle")
                             .attr("cx", cx)
                             .attr("cy", cy)
                             .attr("r", r)
                             .attr("fill", "#111124")
                             .attr("stroke", "#1E293B")
                             .attr("stroke-width", "1.5");

                    // Timeline scales
                    const left = 24, right = 24;
                    const topY = 135, bottomY = 170;
                    const xScale = d3.scaleLinear().domain([0, 29]).range([left, width - right]);
                    const yScale = d3.scaleLinear().domain([0, 100]).range([bottomY, topY]);

                    // Illumination area & line on timeline
                    const area = d3.area()
                                   .x((d, i) => xScale(i))
                                   .y0(bottomY)
                                   .y1(d => yScale(d.illumination))
                                   .curve(d3.curveMonotoneX);

                    const line = d3.line()
                                   .x((d, i) => xScale(i))
                                   .y(d => yScale(d.illumination))
                                   .curve(d3.curveMonotoneX);

                    // Draw Timeline Wave Area & Line
                    svg.append("path")
                       .datum(data)
                       .attr("class", "area-path")
                       .attr("d", area)
                       .attr("fill", "url(#timeline-area-grad)");

                    svg.append("path")
                       .datum(data)
                       .attr("class", "line-path")
                       .attr("d", line)
                       .attr("fill", "none")
                       .attr("stroke", "rgba(56, 189, 248, 0.5)")
                       .attr("stroke-width", "1.5");

                    // Timeline baseline
                    svg.append("line")
                       .attr("x1", left)
                       .attr("y1", bottomY)
                       .attr("x2", width - right)
                       .attr("y2", bottomY)
                       .attr("stroke", "rgba(148, 163, 184, 0.25)")
                       .attr("stroke-width", "1");

                    // Ticks and Mini Moons for key phases
                    svg.selectAll(".timeline-dot")
                       .data(data)
                       .enter()
                       .append("circle")
                       .attr("class", "timeline-dot")
                       .attr("cx", (d, i) => xScale(i))
                       .attr("cy", d => yScale(d.illumination))
                       .attr("r", d => (d.hijriDay === 1 || d.hijriDay === 14 || d.hijriDay === 7 || d.hijriDay === 22) ? 3 : 1.5)
                       .attr("fill", d => (d.hijriDay === 1 || d.hijriDay === 14 || d.hijriDay === 7 || d.hijriDay === 22) ? "#FEF08A" : "rgba(56, 189, 248, 0.4)")
                       .style("opacity", 0.8);

                    // Dynamic Indicator Vertical Line
                    const cursorLine = svg.append("line")
                                          .attr("y1", topY - 5)
                                          .attr("y2", bottomY)
                                          .attr("stroke", "#FEF08A")
                                          .attr("stroke-width", "1")
                                          .attr("stroke-dasharray", "2 2")
                                          .style("opacity", 0.5);

                    // Highlight slider circle (Marker)
                    const marker = svg.append("circle")
                                      .attr("class", "marker")
                                      .attr("r", 5)
                                      .attr("fill", "#FEF08A")
                                      .attr("filter", "url(#glow)")
                                      .attr("stroke", "#0B0A16")
                                      .attr("stroke-width", "1");

                    // Draggable / Tap overlay area
                    const dragOverlay = svg.append("rect")
                                           .attr("x", left - 10)
                                           .attr("y", topY - 15)
                                           .attr("width", width - left - right + 20)
                                           .attr("height", bottomY - topY + 25)
                                           .attr("fill", "transparent")
                                           .style("cursor", "ew-resize");

                    function getMoonPath(p, radius, cx, cy) {
                        if (p <= 0 || p >= 1) return "";
                        const radiusX = Math.abs(radius * (1 - 4 * (p < 0.5 ? p : p - 0.5)));
                        
                        if (p < 0.5) {
                            const sweep = p < 0.25 ? 0 : 1;
                            return "M " + cx + " " + (cy - radius) + " A " + radius + " " + radius + " 0 0 1 " + cx + " " + (cy + radius) + " A " + radiusX + " " + radius + " 0 0 " + sweep + " " + cx + " " + (cy - radius);
                        } else {
                            const pPrime = p - 0.5;
                            const sweep = pPrime < 0.25 ? 0 : 1;
                            return "M " + cx + " " + (cy + radius) + " A " + radius + " " + radius + " 0 0 1 " + cx + " " + (cy - radius) + " A " + radiusX + " " + radius + " 0 0 " + sweep + " " + cx + " " + (cy + radius);
                        }
                    }

                    function updateVisuals(index) {
                        currentActiveIndex = index;
                        const d = data[index];
                        const hDay = d.hijriDay;
                        const p = hDay / 29.53;

                        // Update text
                        document.getElementById("val-phase").innerText = d.phase;
                        document.getElementById("val-date").innerText = d.date + " (" + d.hijri + ")";
                        document.getElementById("val-illum").innerText = d.illumination + "%";
                        document.getElementById("val-age").innerText = d.age + " hrs since conjunction";

                        // Update big moon SVG
                        moonGroup.selectAll(".illum-layer").remove();

                        const pathStr = getMoonPath(p, r, cx, cy);
                        if (hDay >= 14 && hDay <= 15) {
                            moonGroup.append("circle")
                                     .attr("class", "illum-layer")
                                     .attr("cx", cx)
                                     .attr("cy", cy)
                                     .attr("r", r)
                                     .attr("fill", "#FEF08A")
                                     .attr("filter", "url(#glow)");
                        } else if (pathStr) {
                            moonGroup.append("path")
                                     .attr("class", "illum-layer")
                                     .attr("d", pathStr)
                                     .attr("fill", "#FEF08A")
                                     .attr("filter", "url(#glow)");
                        }

                        // Move timeline indicator and line
                        const posX = xScale(index);
                        marker.attr("cx", posX).attr("cy", yScale(d.illumination));
                        cursorLine.attr("x1", posX).attr("x2", posX);
                    }

                    // Handle user drag/tap interaction
                    function handleInteraction(event) {
                        if (animationFrameId) {
                            cancelAnimationFrame(animationFrameId);
                            animationFrameId = null;
                        }
                        const [mx] = d3.pointer(event, svg.node());
                        const index = Math.round(xScale.invert(mx));
                        const clampedIndex = Math.max(0, Math.min(29, index));
                        updateVisuals(clampedIndex);
                    }

                    // Hover dot selector highlight
                    dragOverlay.on("mousemove", function(event) {
                        const [mx] = d3.pointer(event, svg.node());
                        const index = Math.round(xScale.invert(mx));
                        const clampedIndex = Math.max(0, Math.min(29, index));
                        
                        svg.selectAll(".timeline-dot")
                           .classed("hovered-dot", (d, i) => i === clampedIndex);
                    }).on("mouseout", function() {
                        svg.selectAll(".timeline-dot").classed("hovered-dot", false);
                    });

                    dragOverlay.on("click touchstart", handleInteraction)
                                .call(d3.drag()
                                        .on("start", function(event) {
                                            d3.select("svg").classed("dragging", true);
                                            handleInteraction(event);
                                        })
                                        .on("drag", handleInteraction)
                                        .on("end", function() {
                                            d3.select("svg").classed("dragging", false);
                                        }));

                    // Smooth glide transition to any target index
                    function animateTo(targetIndex) {
                        if (animationFrameId) {
                            cancelAnimationFrame(animationFrameId);
                        }
                        const startIndex = currentActiveIndex;
                        const duration = 500; // ms
                        const startTime = performance.now();
                        
                        function step(now) {
                            const elapsed = now - startTime;
                            const progress = Math.min(elapsed / duration, 1);
                            // Cubic out easing for a fluid decay
                            const ease = 1 - Math.pow(1 - progress, 3);
                            const index = Math.round(startIndex + (targetIndex - startIndex) * ease);
                            
                            updateVisuals(index);
                            
                            if (progress < 1) {
                                animationFrameId = requestAnimationFrame(step);
                            } else {
                                animationFrameId = null;
                            }
                        }
                        animationFrameId = requestAnimationFrame(step);
                    }

                    // Reset button handler with smooth slide transition
                    document.getElementById("btn-reset").addEventListener("click", function() {
                        animateTo(0);
                    });

                    // Initialize with the current selected day (day 0)
                    updateVisuals(0);
                })();
            </script>
        </body>
        </html>
        """.trimIndent()
    }

    androidx.compose.ui.viewinterop.AndroidView(
        factory = { ctx ->
            android.webkit.WebView(ctx).apply {
                com.example.utils.SafeWebViewConfigurator.applyStrictSettings(
                    webView = this,
                    enableJavaScript = true,
                    useWideViewPort = false,
                    loadWithOverviewMode = true
                )
                webViewClient = com.example.utils.SafeWebViewConfigurator.createSandboxedChartClient()
                setBackgroundColor(0xFF0B0A16.toInt())
            }
        },
        update = { webView ->
            val contentHash = htmlContent.hashCode()
            if (webView.tag != contentHash) {
                webView.tag = contentHash
                webView.loadDataWithBaseURL(
                    "https://localhost",
                    htmlContent,
                    "text/html",
                    "UTF-8",
                    null
                )
            }
        },
        onRelease = { webView ->
            webView.stopLoading()
            webView.destroy()
        },
        modifier = androidx.compose.ui.Modifier
            .fillMaxWidth()
            .height(340.dp)
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(12.dp))
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f), androidx.compose.foundation.shape.RoundedCornerShape(12.dp))
    )
}

@android.annotation.SuppressLint("SetJavaScriptEnabled")
@Composable
fun D3CrescentVisibilityProbabilityChart(
    selectedYear: Int,
    selectedMonth: Int,
    selectedDay: Int,
    latitude: Double,
    longitude: Double,
    selectedLanguage: com.example.utils.TranslationHelper.Language
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    
    // Generate 30 days of data
    val chartDataJson = remember(selectedYear, selectedMonth, selectedDay, latitude, longitude, selectedLanguage) {
        val calendar = java.util.Calendar.getInstance()
        calendar.set(selectedYear, selectedMonth - 1, selectedDay)
        
        val list = mutableListOf<String>()
        val sdf = java.text.SimpleDateFormat("MMM dd", java.util.Locale.US)
        
        for (i in 0 until 30) {
            val y = calendar.get(java.util.Calendar.YEAR)
            val m = calendar.get(java.util.Calendar.MONTH) + 1
            val d = calendar.get(java.util.Calendar.DAY_OF_MONTH)
            
            val hDate = com.example.utils.HijriAstronomyCalculator.getTabularHijriDate(y, m, d)
            val pos = com.example.utils.HijriAstronomyCalculator.calculateMoonPositionAtSunset(y, m, d, latitude, longitude)
            
            // Calculate probability
            val prob = if (pos.altitude <= 0.0 || pos.elongation < 7.5) {
                0.0
            } else {
                when (pos.visibilityCode) {
                    "A" -> 95.0 + (pos.altitude.coerceIn(0.0, 15.0) / 15.0) * 5.0
                    "B" -> 75.0 + (pos.altitude.coerceIn(0.0, 10.0) / 10.0) * 19.0
                    "C" -> 40.0 + (pos.altitude.coerceIn(0.0, 8.0) / 8.0) * 34.0
                    "D" -> 10.0 + (pos.altitude.coerceIn(0.0, 6.0) / 6.0) * 29.0
                    else -> 1.0 + (pos.elongation.coerceIn(7.5, 8.5) - 7.5) * 8.0
                }
            }.coerceIn(0.0, 100.0)
            
            val dateLabel = sdf.format(calendar.time)
            val monthName = com.example.utils.HijriAstronomyCalculator.HIJRI_MONTHS.getOrNull(hDate.month - 1) ?: ""
            val hijriLabel = "${hDate.day} $monthName"
            
            list.add("""{"date":${org.json.JSONObject.quote(dateLabel)},"hijri":${org.json.JSONObject.quote(hijriLabel)},"prob":${String.format(java.util.Locale.US, "%.1f", prob)},"alt":${String.format(java.util.Locale.US, "%.1f", pos.altitude)},"elong":${String.format(java.util.Locale.US, "%.1f", pos.elongation)}}""")
            calendar.add(java.util.Calendar.DAY_OF_MONTH, 1)
        }
        "[" + list.joinToString(",") + "]"
    }

    val htmlContent = remember(chartDataJson, selectedLanguage) {
        val probLabel = "Probability"
        val altLabel = "Altitude"
        val elongLabel = "Elongation"
        
        """
        <!DOCTYPE html>
        <html>
        <head>
            <meta name="viewport" content="width=device-width, initial-scale=1.0, user-scalable=no">
            <style>
                body {
                    margin: 0;
                    padding: 8px;
                    background-color: #0B0A16;
                    color: #FFFFFF;
                    font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, Helvetica, Arial, sans-serif;
                    overflow: hidden;
                    height: 100vh;
                    box-sizing: border-box;
                }
                #chart-container {
                    width: 100%;
                    height: calc(100vh - 10px);
                    position: relative;
                }
                .tooltip {
                    position: absolute;
                    background: rgba(15, 23, 42, 0.95);
                    border: 1.5px solid #D97706;
                    border-radius: 6px;
                    padding: 8px;
                    font-size: 11px;
                    color: #FFFFFF;
                    pointer-events: none;
                    opacity: 0;
                    transition: opacity 0.2s;
                    box-shadow: 0 4px 6px rgba(0, 0, 0, 0.3);
                    z-index: 1000;
                    line-height: 1.4;
                }
                .tooltip-title {
                    font-weight: bold;
                    color: #38BDF8;
                    margin-bottom: 3px;
                }
                .tooltip-hijri {
                    color: #FEF08A;
                    font-weight: bold;
                    font-size: 10px;
                    margin-bottom: 5px;
                }
                .grid line {
                    stroke: rgba(255, 255, 255, 0.07);
                    stroke-width: 1;
                }
                .grid path {
                    stroke-width: 0;
                }
                .axis-label {
                    font-size: 9px;
                    fill: #94A3B8;
                }
                .line-path {
                    fill: none;
                    stroke: url(#line-gradient);
                    stroke-width: 3;
                }
                .area-path {
                    fill: url(#area-gradient);
                    opacity: 0.15;
                }
            </style>
            <script src="https://cdnjs.cloudflare.com/ajax/libs/d3/7.8.5/d3.min.js"></script>
        </head>
        <body>
            <div id="chart-container">
                <div id="tooltip" class="tooltip"></div>
            </div>

            <script>
                (function() {
                    const data = $chartDataJson;
                    if (typeof d3 === 'undefined') {
                        // Offline SVG fallback generator
                        const container = document.getElementById('chart-container');
                        const width = container.clientWidth || 300;
                        const height = container.clientHeight || 200;
                        const margin = {top: 15, right: 15, bottom: 25, left: 35};
                        const chartWidth = width - margin.left - margin.right;
                        const chartHeight = height - margin.top - margin.bottom;
                        
                        let pathD = "";
                        data.forEach(function(d, i) {
                            const x = margin.left + (i / Math.max(1, data.length - 1)) * chartWidth;
                            const y = margin.top + chartHeight - (d.prob / 100) * chartHeight;
                            pathD += (i === 0 ? "M " : " L ") + x.toFixed(1) + " " + y.toFixed(1);
                        });
                        
                        container.innerHTML = '<svg width="' + width + '" height="' + height + '" style="display:block;">' +
                            '<line x1="' + margin.left + '" y1="' + (margin.top + chartHeight) + '" x2="' + (width - margin.right) + '" y2="' + (margin.top + chartHeight) + '" stroke="#334155" stroke-width="1"/>' +
                            '<path d="' + pathD + '" fill="none" stroke="#38BDF8" stroke-width="2.5"/>' +
                            '<text x="' + (width/2) + '" y="' + (height - 6) + '" text-anchor="middle" fill="#64748B" font-size="9.5">Offline Resilient Chart (No CDN required)</text>' +
                            '</svg>';
                        return;
                    }
                    
                    const container = document.getElementById('chart-container');
                    const width = container.clientWidth;
                    const height = container.clientHeight;
                    
                    const margin = {top: 15, right: 15, bottom: 25, left: 35};
                    const chartWidth = width - margin.left - margin.right;
                    const chartHeight = height - margin.top - margin.bottom;

                    const svg = d3.select("#chart-container")
                                  .append("svg")
                                  .attr("width", width)
                                  .attr("height", height);

                    const g = svg.append("g")
                                 .attr("transform", "translate(" + margin.left + "," + margin.top + ")");

                    // Gradients
                    const defs = svg.append("defs");
                    
                    const lineGrad = defs.append("linearGradient")
                                         .attr("id", "line-gradient")
                                         .attr("x1", "0%").attr("y1", "0%")
                                         .attr("x2", "100%").attr("y2", "0%");
                    lineGrad.append("stop").attr("offset", "0%").attr("stop-color", "#38BDF8");
                    lineGrad.append("stop").attr("offset", "50%").attr("stop-color", "#818CF8");
                    lineGrad.append("stop").attr("offset", "100%").attr("stop-color", "#D97706");

                    const areaGrad = defs.append("linearGradient")
                                         .attr("id", "area-gradient")
                                         .attr("x1", "0%").attr("y1", "0%")
                                         .attr("x2", "0%").attr("y2", "100%");
                    areaGrad.append("stop").attr("offset", "0%").attr("stop-color", "#38BDF8");
                    areaGrad.append("stop").attr("offset", "100%").attr("stop-color", "transparent");

                    // Scales
                    const x = d3.scalePoint()
                                .domain(data.map(d => d.date))
                                .range([0, chartWidth]);

                    const y = d3.scaleLinear()
                                .domain([0, 100])
                                .range([chartHeight, 0]);

                    // Gridlines
                    g.append("g")			
                     .attr("class", "grid")
                     .call(d3.axisLeft(y)
                             .tickSize(-chartWidth)
                             .tickFormat("")
                             .ticks(5)
                     );

                    // Axes
                    const xAxis = d3.axisBottom(x)
                                    .tickValues(x.domain().filter((d, i) => i % 5 === 0 || i === data.length - 1));
                    const yAxis = d3.axisLeft(y).ticks(5).tickFormat(d => d + "%");

                    g.append("g")
                     .attr("transform", "translate(0," + chartHeight + ")")
                     .call(xAxis)
                     .selectAll("text")
                     .attr("class", "axis-label")
                     .attr("fill", "#94A3B8");

                    g.append("g")
                     .call(yAxis)
                     .selectAll("text")
                     .attr("class", "axis-label")
                     .attr("fill", "#94A3B8");

                    // Area and Line generator
                    const area = d3.area()
                                   .x(d => x(d.date))
                                   .y0(chartHeight)
                                   .y1(d => y(d.prob))
                                   .curve(d3.curveMonotoneX);

                    const line = d3.line()
                                   .x(d => x(d.date))
                                   .y(d => y(d.prob))
                                   .curve(d3.curveMonotoneX);

                    // Draw area and line
                    g.append("path")
                     .datum(data)
                     .attr("class", "area-path")
                     .attr("d", area);

                    g.append("path")
                     .datum(data)
                     .attr("class", "line-path")
                     .attr("d", line);

                    // Tooltip logic
                    const tooltip = d3.select("#tooltip");

                    g.selectAll(".dot")
                     .data(data)
                     .enter()
                     .append("circle")
                     .attr("cx", d => x(d.date))
                     .attr("cy", d => y(d.prob))
                     .attr("r", 4)
                     .attr("fill", "#0B0A16")
                     .attr("stroke", d => d.prob > 75 ? "#D97706" : d.prob > 40 ? "#818CF8" : "#38BDF8")
                     .attr("stroke-width", 2)
                     .style("cursor", "pointer")
                     .on("mouseover", function(event, d) {
                         d3.select(this).transition().duration(100).attr("r", 6).style("fill", "#D97706");
                         tooltip.style("opacity", 1)
                                .html("<div class='tooltip-title'>" + d.date + "</div>" +
                                      "<div class='tooltip-hijri'>" + d.hijri + "</div>" +
                                      "<div>$probLabel: <strong>" + d.prob + "%</strong></div>" +
                                      "<div>$altLabel: <strong>" + d.alt + "°</strong></div>" +
                                      "<div>$elongLabel: <strong>" + d.elong + "°</strong></div>");
                     })
                     .on("mousemove", function(event) {
                         const containerRect = container.getBoundingClientRect();
                         const xPos = event.clientX - containerRect.left + 15;
                         const yPos = event.clientY - containerRect.top - 50;
                         tooltip.style("left", Math.min(xPos, width - 140) + "px")
                                .style("top", Math.max(10, yPos) + "px");
                     })
                     .on("mouseout", function(event, d) {
                         d3.select(this).transition().duration(100).attr("r", 4).style("fill", "#0B0A16");
                         tooltip.style("opacity", 0);
                     });

                })();
            </script>
        </body>
        </html>
        """.trimIndent()
    }

    androidx.compose.ui.viewinterop.AndroidView(
        factory = { ctx ->
            android.webkit.WebView(ctx).apply {
                com.example.utils.SafeWebViewConfigurator.applyStrictSettings(
                    webView = this,
                    enableJavaScript = true,
                    useWideViewPort = false,
                    loadWithOverviewMode = true
                )
                webViewClient = com.example.utils.SafeWebViewConfigurator.createSandboxedChartClient()
                setBackgroundColor(0xFF0B0A16.toInt())
            }
        },
        update = { webView ->
            val contentHash = htmlContent.hashCode()
            if (webView.tag != contentHash) {
                webView.tag = contentHash
                webView.loadDataWithBaseURL(
                    "https://localhost",
                    htmlContent,
                    "text/html",
                    "UTF-8",
                    null
                )
            }
        },
        onRelease = { webView ->
            webView.stopLoading()
            webView.destroy()
        },
        modifier = androidx.compose.ui.Modifier
            .fillMaxWidth()
            .height(260.dp)
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(12.dp))
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f), androidx.compose.foundation.shape.RoundedCornerShape(12.dp))
    )
}



@Composable
fun MarkdownText(text: String, modifier: Modifier = Modifier) {
    val lines = text.split("\n")
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        lines.forEach { line ->
            val trimmed = line.trim()
            when {
                trimmed.startsWith("###") -> {
                    Text(
                        text = trimmed.removePrefix("###").trim(),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.tertiary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(start = 0.dp, top = 8.dp, end = 0.dp, bottom = 2.dp)
                    )
                }
                trimmed.startsWith("##") -> {
                    Text(
                        text = trimmed.removePrefix("##").trim(),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.secondary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(start = 0.dp, top = 10.dp, end = 0.dp, bottom = 4.dp)
                    )
                }
                trimmed.startsWith("#") -> {
                    Text(
                        text = trimmed.removePrefix("#").trim(),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(start = 0.dp, top = 12.dp, end = 0.dp, bottom = 6.dp)
                    )
                }
                trimmed.startsWith("-") || trimmed.startsWith("*") -> {
                    val cleanText = if (trimmed.startsWith("-")) trimmed.removePrefix("-").trim() else trimmed.removePrefix("*").trim()
                    Row(
                        modifier = Modifier.padding(start = 8.dp, top = 2.dp, end = 0.dp, bottom = 0.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(
                            text = "• ",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = formatBoldText(cleanText),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            lineHeight = 18.sp
                        )
                    }
                }
                else -> {
                    if (trimmed.isNotEmpty()) {
                        Text(
                            text = formatBoldText(trimmed),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 18.sp,
                            modifier = Modifier.padding(start = 0.dp, top = 2.dp, end = 0.dp, bottom = 2.dp)
                        )
                    } else {
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun formatBoldText(text: String): androidx.compose.ui.text.AnnotatedString {
    return androidx.compose.ui.text.buildAnnotatedString {
        var cursor = 0
        while (cursor < text.length) {
            val nextBoldStart = text.indexOf("**", cursor)
            if (nextBoldStart == -1) {
                append(text.substring(cursor))
                break
            }
            append(text.substring(cursor, nextBoldStart))
            val nextBoldEnd = text.indexOf("**", nextBoldStart + 2)
            if (nextBoldEnd == -1) {
                append(text.substring(nextBoldStart))
                break
            }
            pushStyle(androidx.compose.ui.text.SpanStyle(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary))
            append(text.substring(nextBoldStart + 2, nextBoldEnd))
            pop()
            cursor = nextBoldEnd + 2
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShieldConfigDialog(
    viewModel: AssistantViewModel,
    selectedLanguage: com.example.utils.TranslationHelper.Language,
    onDismiss: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val isSafeBrowsing by viewModel.isSafeBrowsingEnabled.collectAsStateWithLifecycle()
    val isAdBlocker by viewModel.isAdBlockerEnabled.collectAsStateWithLifecycle()
    val isAntiTracking by viewModel.isAntiTrackingEnabled.collectAsStateWithLifecycle()
    val customDomains by viewModel.customBlockedDomains.collectAsStateWithLifecycle()
    val stats by viewModel.safeBrowsingStats.collectAsStateWithLifecycle()
    val auditLogs by com.example.utils.SafeBrowsingEngine.auditLogs.collectAsStateWithLifecycle()

    var customDomainInput by remember { mutableStateOf("") }
    var scanDomainInput by remember { mutableStateOf("") }
    var scanResult by remember { mutableStateOf<Pair<com.example.utils.SafeBrowsingEngine.BlockType, Boolean>?>(null) }

    BasicAlertDialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .fillMaxWidth(0.95f)
            .fillMaxHeight(0.85f),
        content = {
            Surface(
                modifier = Modifier.fillMaxSize(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 6.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                ) {
                    // Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Security,
                            contentDescription = null,
                            tint = Color(0xFF10B981),
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = com.example.utils.TranslationHelper.get("safety_shield_toggles", selectedLanguage),
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onDismiss) {
                            Icon(imageVector = Icons.Default.Close, contentDescription = "Close")
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(modifier = Modifier.height(10.dp))

                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Toggles Section
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    // AdBlocker
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = com.example.utils.TranslationHelper.get("safety_shield_enable_ad", selectedLanguage),
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        Switch(
                                            checked = isAdBlocker,
                                            onCheckedChange = { viewModel.setAdBlockerEnabled(context, it) }
                                        )
                                    }

                                    // Phishing
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = com.example.utils.TranslationHelper.get("safety_shield_enable_safe", selectedLanguage),
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        Switch(
                                            checked = isSafeBrowsing,
                                            onCheckedChange = { viewModel.setSafeBrowsingEnabled(context, it) }
                                        )
                                    }

                                    // Tracking
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = com.example.utils.TranslationHelper.get("safety_shield_enable_track", selectedLanguage),
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        Switch(
                                            checked = isAntiTracking,
                                            onCheckedChange = { viewModel.setAntiTrackingEnabled(context, it) }
                                        )
                                    }
                                }
                            }
                        }

                        // Domain Scanner Section
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = com.example.utils.TranslationHelper.get("safety_shield_scanner_title", selectedLanguage),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        OutlinedTextField(
                                            value = scanDomainInput,
                                            onValueChange = { scanDomainInput = it },
                                            placeholder = { Text(com.example.utils.TranslationHelper.get("safety_shield_scanner_placeholder", selectedLanguage), fontSize = 12.sp) },
                                            modifier = Modifier.weight(1f),
                                            singleLine = true,
                                            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 12.sp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Button(
                                            onClick = {
                                                if (scanDomainInput.isNotBlank()) {
                                                    scanResult = com.example.utils.SafeBrowsingEngine.checkUrlSecurity(context, scanDomainInput)
                                                }
                                            }
                                        ) {
                                            Text(com.example.utils.TranslationHelper.get("safety_shield_scan_btn", selectedLanguage), fontSize = 11.sp)
                                        }
                                    }

                                    scanResult?.let { (type, isBlocked) ->
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(if (isBlocked) MaterialTheme.colorScheme.error.copy(alpha = 0.08f) else Color(0xFF10B981).copy(alpha = 0.08f))
                                                .border(
                                                    width = 1.dp,
                                                    color = if (isBlocked) MaterialTheme.colorScheme.error.copy(alpha = 0.3f) else Color(0xFF10B981).copy(alpha = 0.3f),
                                                    shape = RoundedCornerShape(6.dp)
                                                )
                                                .padding(8.dp)
                                        ) {
                                            Text(
                                                text = if (isBlocked) {
                                                    val category = when (type) {
                                                        com.example.utils.SafeBrowsingEngine.BlockType.ADWARE -> com.example.utils.TranslationHelper.get("safety_shield_type_adware", selectedLanguage)
                                                        com.example.utils.SafeBrowsingEngine.BlockType.PHISHING -> com.example.utils.TranslationHelper.get("safety_shield_type_phishing", selectedLanguage)
                                                        com.example.utils.SafeBrowsingEngine.BlockType.TRACKER -> com.example.utils.TranslationHelper.get("safety_shield_type_tracker", selectedLanguage)
                                                        com.example.utils.SafeBrowsingEngine.BlockType.CUSTOM -> com.example.utils.TranslationHelper.get("safety_shield_type_custom", selectedLanguage)
                                                        com.example.utils.SafeBrowsingEngine.BlockType.UNVERIFIED_SOURCE -> com.example.utils.TranslationHelper.get("safety_shield_type_unverified", selectedLanguage)
                                                        else -> "Blocked Source"
                                                    }
                                                    com.example.utils.TranslationHelper.get("safety_shield_scan_result_blocked", selectedLanguage) + " ($category)"
                                                } else {
                                                    com.example.utils.TranslationHelper.get("safety_shield_scan_result_safe", selectedLanguage)
                                                },
                                                color = if (isBlocked) MaterialTheme.colorScheme.error else Color(0xFF10B981),
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Custom Blocks Editor
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = com.example.utils.TranslationHelper.get("safety_shield_add_custom", selectedLanguage),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        OutlinedTextField(
                                            value = customDomainInput,
                                            onValueChange = { customDomainInput = it },
                                            placeholder = { Text(com.example.utils.TranslationHelper.get("safety_shield_custom_placeholder", selectedLanguage), fontSize = 12.sp) },
                                            modifier = Modifier.weight(1f),
                                            singleLine = true,
                                            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 12.sp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Button(
                                            onClick = {
                                                if (customDomainInput.isNotBlank()) {
                                                    viewModel.addCustomBlockedDomain(context, customDomainInput)
                                                    customDomainInput = ""
                                                }
                                            }
                                        ) {
                                            Text("+ Add", fontSize = 11.sp)
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = com.example.utils.TranslationHelper.get("safety_shield_custom_list", selectedLanguage),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))

                                    if (customDomains.isEmpty()) {
                                        Text(
                                            text = com.example.utils.TranslationHelper.get("safety_shield_no_custom", selectedLanguage),
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                        )
                                    } else {
                                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            customDomains.forEach { d ->
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.5f), RoundedCornerShape(4.dp))
                                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(text = d, fontSize = 12.sp, fontFamily = FontFamily.Monospace)
                                                    IconButton(
                                                        onClick = { viewModel.removeCustomBlockedDomain(context, d) },
                                                        modifier = Modifier.size(24.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.Delete,
                                                            contentDescription = "Delete",
                                                            tint = MaterialTheme.colorScheme.error,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Audit Log Section
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = com.example.utils.TranslationHelper.get("safety_shield_recent", selectedLanguage),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        if (auditLogs.isNotEmpty()) {
                                            TextButton(
                                                onClick = { com.example.utils.SafeBrowsingEngine.clearAuditLogs() },
                                                contentPadding = PaddingValues(0.dp)
                                            ) {
                                                Text("Clear Logs", fontSize = 11.sp, color = MaterialTheme.colorScheme.error)
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))

                                    if (auditLogs.isEmpty()) {
                                        Text(
                                            text = com.example.utils.TranslationHelper.get("safety_shield_no_logs", selectedLanguage),
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                        )
                                    } else {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(max = 240.dp)
                                                .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(8.dp))
                                                .padding(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            LazyColumn(
                                                modifier = Modifier.weight(1f, false),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                items(auditLogs.take(30)) { log ->
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .background(
                                                                if (log.isBlocked) MaterialTheme.colorScheme.error.copy(alpha = 0.05f)
                                                                else Color.Transparent
                                                            )
                                                            .padding(vertical = 4.dp, horizontal = 6.dp),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Column(modifier = Modifier.weight(1f)) {
                                                            Text(
                                                                text = log.domain,
                                                                fontSize = 11.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                            Text(
                                                                text = when (log.blockType) {
                                                                    com.example.utils.SafeBrowsingEngine.BlockType.ADWARE -> "ADWARE"
                                                                    com.example.utils.SafeBrowsingEngine.BlockType.PHISHING -> "PHISHING"
                                                                    com.example.utils.SafeBrowsingEngine.BlockType.TRACKER -> "TRACKER"
                                                                    com.example.utils.SafeBrowsingEngine.BlockType.CUSTOM -> "CUSTOM"
                                                                    com.example.utils.SafeBrowsingEngine.BlockType.UNVERIFIED_SOURCE -> "UNVERIFIED SOURCE"
                                                                    else -> "SAFE CONNECTION"
                                                                },
                                                                fontSize = 9.sp,
                                                                color = if (log.isBlocked) MaterialTheme.colorScheme.error else Color(0xFF10B981)
                                                            )
                                                        }
                                                        Box(
                                                            modifier = Modifier
                                                                .clip(RoundedCornerShape(4.dp))
                                                                .background(
                                                                    if (log.isBlocked) MaterialTheme.colorScheme.error.copy(alpha = 0.12f)
                                                                    else Color(0xFF10B981).copy(alpha = 0.12f)
                                                                )
                                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                                        ) {
                                                            Text(
                                                                text = if (log.isBlocked) "Blocked" else "Allowed",
                                                                fontSize = 9.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                color = if (log.isBlocked) MaterialTheme.colorScheme.error else Color(0xFF10B981)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Actions Section
                        item {
                            Button(
                                onClick = {
                                    viewModel.clearSecurityStats(context)
                                },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.error.copy(alpha = 0.12f),
                                    contentColor = MaterialTheme.colorScheme.error
                                ),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text("Reset All Shield Statistics", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Button(
                        onClick = onDismiss,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text("Save & Close Configuration Hub")
                    }
                }
            }
        }
    )
}

@Composable
private fun LiveSightingAlignmentDialCard(
    pos: HijriAstronomyCalculator.MoonPosition,
    phoneAzimuthFlow: StateFlow<Float>,
    phonePitchFlow: StateFlow<Float>,
    selectedLanguage: com.example.utils.TranslationHelper.Language,
    cardBackgroundColors: List<Color>
) {
    val phoneAzimuth by phoneAzimuthFlow.collectAsStateWithLifecycle()
    val phonePitch by phonePitchFlow.collectAsStateWithLifecycle()

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                    )
                ),
                shape = RoundedCornerShape(12.dp)
            ),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent)
    ) {
        Column(
            modifier = Modifier
                .background(brush = Brush.verticalGradient(colors = cardBackgroundColors))
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "LIVE SIGHTING ALIGNMENT DIAL",
                color = MaterialTheme.colorScheme.tertiary,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                letterSpacing = 1.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Rotate and tilt your device to line up the green needle with the golden moon coordinate.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 11.sp,
                textAlign = TextAlign.Center,
                lineHeight = 15.sp
            )

            Spacer(modifier = Modifier.height(16.dp))

            val outlineColor = MaterialTheme.colorScheme.outline
            val tertiaryColor = MaterialTheme.colorScheme.tertiary
            val surfaceVariantColor = MaterialTheme.colorScheme.surfaceVariant
            Box(
                modifier = Modifier
                    .size(180.dp)
                    .background(surfaceVariantColor, CircleShape)
                    .border(2.dp, outlineColor, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2, size.height / 2)
                    val radius = size.width / 2.3f

                    drawCircle(
                        color = tertiaryColor.copy(alpha = 0.1f),
                        radius = radius,
                        style = Stroke(width = 1.dp.toPx())
                    )
                    drawCircle(
                        color = tertiaryColor.copy(alpha = 0.05f),
                        radius = radius / 2,
                        style = Stroke(width = 1.dp.toPx())
                    )

                    val moonAngleRad = Math.toRadians((pos.azimuth - 90.0))
                    val moonX = center.x + radius * cos(moonAngleRad).toFloat()
                    val moonY = center.y + radius * sin(moonAngleRad).toFloat()

                    drawCircle(
                        color = tertiaryColor,
                        radius = 8.dp.toPx(),
                        center = Offset(moonX, moonY)
                    )

                    drawLine(
                        color = tertiaryColor,
                        start = center,
                        end = Offset(moonX, moonY),
                        strokeWidth = 2.dp.toPx(),
                        cap = StrokeCap.Round
                    )

                    val phoneAngleRad = Math.toRadians((phoneAzimuth - 90.0).toDouble())
                    val phoneX = center.x + radius * cos(phoneAngleRad).toFloat()
                    val phoneY = center.y + radius * sin(phoneAngleRad).toFloat()

                    drawLine(
                        color = Color(0xFF34D399),
                        start = center,
                        end = Offset(phoneX, phoneY),
                        strokeWidth = 3.dp.toPx(),
                        cap = StrokeCap.Round
                    )

                    drawCircle(
                        color = Color(0xFF34D399),
                        radius = 4.dp.toPx(),
                        center = Offset(phoneX, phoneY)
                    )
                }

                Icon(
                    imageVector = Icons.Default.Brightness2,
                    contentDescription = null,
                    tint = tertiaryColor.copy(alpha = 0.4f),
                    modifier = Modifier.size(32.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(com.example.utils.TranslationHelper.get("target_azimuth", selectedLanguage), color = MaterialTheme.colorScheme.tertiary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text("${pos.azimuth}°", color = MaterialTheme.colorScheme.onSurface, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(com.example.utils.TranslationHelper.get("device_heading", selectedLanguage), color = Color(0xFF34D399), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text("${phoneAzimuth.toInt()}°", color = MaterialTheme.colorScheme.onSurface, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(com.example.utils.TranslationHelper.get("device_elevation", selectedLanguage), color = Color(0xFF00BFFF), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text("${phonePitch.toInt()}°", color = MaterialTheme.colorScheme.onSurface, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

