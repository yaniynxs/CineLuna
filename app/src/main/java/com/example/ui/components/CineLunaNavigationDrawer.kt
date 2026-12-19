package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.layout.ContentScale
import com.cineluna.R
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AppColors
import com.example.ui.theme.AppThemeMode
import com.example.utils.TranslationHelper

/**
 * Material Design 3 Navigation Drawer Content for CineLuna.
 * Organizes:
 * - Primary Observatory tabs (Dashboard, Prayer Times, Sighting Logs, Reports, Methodology)
 * - Observation Tasks & Field Notes (filtered tasks, notes composer, badges)
 * - Astronomical & Observatory Tools (Sighting Advisor, Qibla Compass, Glossary, Quantum Shield, Phase Alerts)
 * - Quick Theme & System Settings
 */
@Composable
fun CineLunaNavigationDrawerContent(
    activeTab: String,
    onSelectTab: (String) -> Unit,
    onSelectNotesAndTasks: (initialFilter: Int) -> Unit,
    onOpenTasksNotesDialog: () -> Unit,
    onOpenQiblaCompass: () -> Unit,
    onOpenGlossary: () -> Unit,
    onOpenQuantumShield: () -> Unit,
    onOpenLunarNotifications: () -> Unit,
    pendingTasksCount: Int,
    notesCount: Int,
    sightingLogsCount: Int,
    selectedLanguage: TranslationHelper.Language,
    themeMode: AppThemeMode,
    onThemeModeChange: (AppThemeMode) -> Unit,
    onCloseDrawer: () -> Unit,
    onManualSync: () -> Unit = {},
    onPrintReport: () -> Unit = {},
    isSyncing: Boolean = false,
    modifier: Modifier = Modifier
) {
    ModalDrawerSheet(
        modifier = modifier
            .widthIn(max = 330.dp)
            .fillMaxHeight(),
        drawerContainerColor = MaterialTheme.colorScheme.surface,
        drawerTonalElevation = 4.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // DRAWER HEADER: Celestial Branding & Status
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                                MaterialTheme.colorScheme.surface
                            )
                        )
                    )
                    .padding(horizontal = 20.dp, vertical = 20.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // App Logo & Title
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.5.dp, AppColors.MoonGold),
                                shadowElevation = 4.dp,
                                modifier = Modifier.size(46.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_cineluna_logo_1791707639754),
                                    contentDescription = "CineLuna Logo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }

                            Column {
                                Text(
                                    text = "CINELUNA",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.5.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Celestial Observatory",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }

                        // Close button
                        IconButton(
                            onClick = onCloseDrawer,
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("close_nav_drawer_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close Drawer",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Status pill
                    Surface(
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(AppColors.GlowEmerald)
                            )
                            Text(
                                text = "Autonomous Sentinel • Hilal 1447 AH",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            HorizontalDivider(
                modifier = Modifier.fillMaxWidth(),
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            )

            // SCROLLABLE DRAWER ITEMS
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // -------------------------------------------------------------
                // SECTION 0: QUICK ACTIONS (FREQUENTLY USED)
                // -------------------------------------------------------------
                DrawerSectionHeader(
                    title = "QUICK ACTIONS",
                    icon = Icons.Default.Bolt,
                    badge = "Instant"
                )

                // Row 1: Manual Sync & Print Report (Requested primary quick actions)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickActionTile(
                        title = "Manual Sync",
                        subtitle = if (isSyncing) "Syncing..." else "Ephemeris & GPS",
                        icon = Icons.Default.Sync,
                        tintColor = MaterialTheme.colorScheme.primary,
                        isSpinning = isSyncing,
                        badgeText = "Live",
                        onClick = onManualSync,
                        modifier = Modifier.weight(1f),
                        testTag = "drawer_quick_action_sync"
                    )

                    QuickActionTile(
                        title = "Print Report",
                        subtitle = "Direct PDF Spool",
                        icon = Icons.Default.Print,
                        tintColor = MaterialTheme.colorScheme.secondary,
                        badgeText = "PDF",
                        onClick = onPrintReport,
                        modifier = Modifier.weight(1f),
                        testTag = "drawer_quick_action_print"
                    )
                }

                // Row 2: Instant Sighting Log & Live Qibla Sensor
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickActionTile(
                        title = "Log Sighting",
                        subtitle = "Record Crescent",
                        icon = Icons.Default.AddCircleOutline,
                        tintColor = AppColors.MoonGold,
                        onClick = { onSelectTab("logs") },
                        modifier = Modifier.weight(1f),
                        testTag = "drawer_quick_action_log"
                    )

                    QuickActionTile(
                        title = "Live Qibla",
                        subtitle = "Azimuth Dial",
                        icon = Icons.Default.Explore,
                        tintColor = MaterialTheme.colorScheme.tertiary,
                        onClick = onOpenQiblaCompass,
                        modifier = Modifier.weight(1f),
                        testTag = "drawer_quick_action_compass"
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                Spacer(modifier = Modifier.height(4.dp))

                // -------------------------------------------------------------
                // SECTION 1: OBSERVATION & EPHEMERIS
                // -------------------------------------------------------------
                DrawerSectionHeader(title = "OBSERVATORY & EPHEMERIS")

                DrawerItem(
                    label = TranslationHelper.get("mizan_dial", selectedLanguage),
                    icon = Icons.Outlined.Explore,
                    selected = activeTab == "dashboard",
                    onClick = { onSelectTab("dashboard") },
                    testTag = "drawer_item_dashboard"
                )

                DrawerItem(
                    label = TranslationHelper.get("prayer", selectedLanguage),
                    icon = Icons.Default.AccessTime,
                    selected = activeTab == "prayer",
                    onClick = { onSelectTab("prayer") },
                    testTag = "drawer_item_prayer"
                )

                DrawerItem(
                    label = TranslationHelper.get("kabah_direction_full", selectedLanguage),
                    icon = Icons.Default.CompassCalibration,
                    selected = activeTab == "kabah",
                    onClick = { onSelectTab("kabah") },
                    testTag = "drawer_item_kabah"
                )

                DrawerItem(
                    label = TranslationHelper.get("observations", selectedLanguage),
                    icon = Icons.Outlined.History,
                    selected = activeTab == "logs",
                    badgeText = if (sightingLogsCount > 0) "$sightingLogsCount" else null,
                    onClick = { onSelectTab("logs") },
                    testTag = "drawer_item_logs"
                )

                DrawerItem(
                    label = TranslationHelper.get("monthly_report", selectedLanguage),
                    icon = Icons.Default.BarChart,
                    selected = activeTab == "report",
                    onClick = { onSelectTab("report") },
                    testTag = "drawer_item_report"
                )

                DrawerItem(
                    label = TranslationHelper.get("methodology", selectedLanguage),
                    icon = Icons.AutoMirrored.Filled.MenuBook,
                    selected = activeTab == "methodology",
                    onClick = { onSelectTab("methodology") },
                    testTag = "drawer_item_methodology"
                )

                // -------------------------------------------------------------
                // SECTION 2: NOTES & TASKS
                // -------------------------------------------------------------
                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                DrawerSectionHeader(title = "OBSERVATION NOTES & TASKS")

                DrawerItem(
                    label = "Observation Tasks",
                    icon = Icons.Default.TaskAlt,
                    selected = activeTab == "notes_tasks",
                    badgeText = if (pendingTasksCount > 0) "$pendingTasksCount due" else null,
                    badgeColor = MaterialTheme.colorScheme.primaryContainer,
                    badgeTextColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    onClick = { onSelectNotesAndTasks(0) },
                    testTag = "drawer_item_observation_tasks"
                )

                DrawerItem(
                    label = "Field Notes Journal",
                    icon = Icons.Default.Description,
                    selected = false,
                    badgeText = if (notesCount > 0) "$notesCount notes" else null,
                    onClick = { onSelectNotesAndTasks(3) },
                    testTag = "drawer_item_field_notes"
                )

                DrawerItem(
                    label = "Full Workspace Dialog",
                    icon = Icons.AutoMirrored.Filled.OpenInNew,
                    selected = false,
                    onClick = onOpenTasksNotesDialog,
                    testTag = "drawer_item_tasks_notes_dialog"
                )

                // -------------------------------------------------------------
                // SECTION 3: ASTRONOMICAL & OBSERVATORY TOOLS
                // -------------------------------------------------------------
                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                DrawerSectionHeader(title = "ASTRONOMICAL TOOLS")

                DrawerItem(
                    label = TranslationHelper.get("ai_advisor", selectedLanguage),
                    icon = Icons.Default.AutoAwesome,
                    selected = activeTab == "advisor",
                    badgeText = "Gemini",
                    badgeColor = MaterialTheme.colorScheme.tertiaryContainer,
                    badgeTextColor = MaterialTheme.colorScheme.onTertiaryContainer,
                    onClick = { onSelectTab("advisor") },
                    testTag = "drawer_item_ai_advisor"
                )

                DrawerItem(
                    label = "Live Qibla Compass",
                    icon = Icons.Default.Explore,
                    selected = false,
                    badgeText = "Sensors",
                    onClick = onOpenQiblaCompass,
                    testTag = "drawer_item_qibla_compass"
                )

                DrawerItem(
                    label = "Astronomical Glossary",
                    icon = Icons.AutoMirrored.Filled.MenuBook,
                    selected = false,
                    badgeText = "A-Z",
                    onClick = onOpenGlossary,
                    testTag = "drawer_item_glossary"
                )

                DrawerItem(
                    label = "Post-Quantum Shield",
                    icon = Icons.Default.Shield,
                    selected = false,
                    badgeText = "Security",
                    badgeColor = Color(0xFF1E1B4B),
                    badgeTextColor = Color(0xFFA5B4FC),
                    onClick = onOpenQuantumShield,
                    testTag = "drawer_item_quantum_shield"
                )

                DrawerItem(
                    label = "Phase Alerts & Notifs",
                    icon = Icons.Default.NotificationsActive,
                    selected = false,
                    onClick = onOpenLunarNotifications,
                    testTag = "drawer_item_lunar_notifications"
                )

                // -------------------------------------------------------------
                // SECTION 4: THEME & DISPLAY PREFERENCES
                // -------------------------------------------------------------
                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                DrawerSectionHeader(title = "THEME & DISPLAY")

                val isDrawerNightMode = themeMode == AppThemeMode.NIGHT
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isDrawerNightMode) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (isDrawerNightMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.NightsStay,
                                contentDescription = "Astronomical Night Mode",
                                tint = if (isDrawerNightMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Column {
                                Text(
                                    text = "Night Mode",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isDrawerNightMode) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Deep blue • Preserves night vision",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 10.sp,
                                    color = if (isDrawerNightMode) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = isDrawerNightMode,
                            onCheckedChange = { enabled ->
                                onThemeModeChange(if (enabled) AppThemeMode.NIGHT else AppThemeMode.DARK)
                            },
                            modifier = Modifier.testTag("drawer_night_mode_switch")
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AppThemeMode.entries.chunked(2).forEach { rowModes ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            rowModes.forEach { mode ->
                                val isSelected = themeMode == mode
                                val icon = when (mode) {
                                    AppThemeMode.SYSTEM -> Icons.Default.BrightnessAuto
                                    AppThemeMode.LIGHT -> Icons.Default.WbSunny
                                    AppThemeMode.DARK -> Icons.Default.DarkMode
                                    AppThemeMode.NIGHT -> Icons.Default.NightsStay
                                }

                                OutlinedButton(
                                    onClick = { onThemeModeChange(mode) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 44.dp)
                                        .testTag("drawer_theme_btn_${mode.name.lowercase()}"),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                        contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                    ),
                                    border = BorderStroke(
                                        width = if (isSelected) 1.5.dp else 1.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = mode.displayName,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = when (mode) {
                                                AppThemeMode.SYSTEM -> "Auto"
                                                AppThemeMode.LIGHT -> "Light"
                                                AppThemeMode.DARK -> "Dark"
                                                AppThemeMode.NIGHT -> "Night"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // DRAWER FOOTER
            HorizontalDivider(
                modifier = Modifier.fillMaxWidth(),
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "CineLuna Observatory",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "v2.5 • Offline Sentinel Ready",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Text(
                        text = selectedLanguage.code,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun DrawerSectionHeader(
    title: String,
    icon: ImageVector? = null,
    badge: String? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(13.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                color = MaterialTheme.colorScheme.primary
            )
        }
        if (badge != null) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
            ) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
    }
}

@Composable
private fun QuickActionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    tintColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isSpinning: Boolean = false,
    badgeText: String? = null,
    testTag: String = ""
) {
    val infiniteTransition = rememberInfiniteTransition(label = "spinTransition")
    val spinningRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "spinningRotation"
    )

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, tintColor.copy(alpha = 0.35f)),
        tonalElevation = 2.dp,
        modifier = modifier
            .testTag(testTag)
            .heightIn(min = 68.dp)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(tintColor.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = tintColor,
                        modifier = Modifier
                            .size(18.dp)
                            .rotate(if (isSpinning) spinningRotation else 0f)
                    )
                }

                badgeText?.let {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = tintColor.copy(alpha = 0.18f)
                    ) {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = tintColor,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun DrawerItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badgeText: String? = null,
    badgeColor: Color = MaterialTheme.colorScheme.secondaryContainer,
    badgeTextColor: Color = MaterialTheme.colorScheme.onSecondaryContainer,
    testTag: String
) {
    NavigationDrawerItem(
        label = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (badgeText != null) {
                    Surface(
                        color = badgeColor,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall,
                            color = badgeTextColor,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 10.sp,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        },
        icon = {
            Icon(
                imageVector = icon,
                contentDescription = label,
                modifier = Modifier.size(20.dp)
            )
        },
        selected = selected,
        onClick = onClick,
        colors = NavigationDrawerItemDefaults.colors(
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
            selectedTextColor = MaterialTheme.colorScheme.onPrimaryContainer,
            unselectedContainerColor = Color.Transparent,
            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
            unselectedTextColor = MaterialTheme.colorScheme.onSurface
        ),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag(testTag)
    )
}
