package com.example.ui.components

import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.utils.MadinahAthanPlayer
import com.example.utils.PrayerNotificationPreferences
import com.example.utils.PrayerSoundMode
import com.example.utils.PrayerTimeCalculator
import com.example.utils.PrayerType
import com.example.utils.ScheduledPrayerItem

/**
 * Comprehensive Configuration Dialog for Prayer Start Notifications
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrayerNotificationSettingsDialog(
    preferences: PrayerNotificationPreferences,
    scheduledItems: List<ScheduledPrayerItem>,
    prayerTimes: PrayerTimeCalculator.PrayerTimes?,
    onDismissRequest: () -> Unit,
    onSavePreferences: (PrayerNotificationPreferences) -> Unit,
    onTestNotification: (PrayerType) -> Unit
) {
    val context = LocalContext.current
    val isMadinahAthanPlaying by MadinahAthanPlayer.isPlaying.collectAsStateWithLifecycle()

    DisposableEffect(Unit) {
        onDispose {
            MadinahAthanPlayer.stop()
        }
    }

    var masterEnabled by remember { mutableStateOf(preferences.masterEnabled) }
    var fajrEnabled by remember { mutableStateOf(preferences.fajrEnabled) }
    var dhuhrEnabled by remember { mutableStateOf(preferences.dhuhrEnabled) }
    var asrEnabled by remember { mutableStateOf(preferences.asrEnabled) }
    var maghribEnabled by remember { mutableStateOf(preferences.maghribEnabled) }
    var ishaEnabled by remember { mutableStateOf(preferences.ishaEnabled) }
    var imsakEnabled by remember { mutableStateOf(preferences.imsakEnabled) }
    var sunriseEnabled by remember { mutableStateOf(preferences.sunriseEnabled) }
    var advanceMinutes by remember { mutableStateOf(preferences.advanceMinutes) }
    var selectedSoundMode by remember { mutableStateOf(preferences.soundMode) }

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.92f)
                .testTag("dialog_prayer_notification_settings"),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Dialog Header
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
                            Icon(
                                imageVector = Icons.Default.NotificationsActive,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "PRAYER NOTIFICATIONS",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                letterSpacing = 1.sp
                            )
                            Text(
                                text = "Start Time Alert Settings",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismissRequest,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Close")
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                // Scrollable Content
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // 1. Master Switch Card
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (masterEnabled) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            border = BorderStroke(
                                1.dp,
                                if (masterEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                    Text(
                                        text = "Enable Prayer Start Alerts",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (masterEnabled) "Alarms will sound automatically when prayer time begins"
                                        else "Prayer notifications and background alarms are disabled",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = masterEnabled,
                                    onCheckedChange = { masterEnabled = it },
                                    modifier = Modifier.testTag("switch_master_prayer_notifications")
                                )
                            }
                        }
                    }

                    // 2. Per-Prayer Alert Configuration List
                    item {
                        Text(
                            text = "INDIVIDUAL PRAYER ALERTS",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            // Fajr
                            PrayerToggleCard(
                                prayerType = PrayerType.FAJR,
                                isChecked = fajrEnabled,
                                enabled = masterEnabled,
                                timeStr = prayerTimes?.fajr ?: "--:--",
                                onCheckedChange = { fajrEnabled = it },
                                onTest = { onTestNotification(PrayerType.FAJR) }
                            )

                            // Dhuhr
                            PrayerToggleCard(
                                prayerType = PrayerType.DHUHR,
                                isChecked = dhuhrEnabled,
                                enabled = masterEnabled,
                                timeStr = prayerTimes?.dhuhr ?: "--:--",
                                onCheckedChange = { dhuhrEnabled = it },
                                onTest = { onTestNotification(PrayerType.DHUHR) }
                            )

                            // Asr
                            PrayerToggleCard(
                                prayerType = PrayerType.ASR,
                                isChecked = asrEnabled,
                                enabled = masterEnabled,
                                timeStr = prayerTimes?.asr ?: "--:--",
                                onCheckedChange = { asrEnabled = it },
                                onTest = { onTestNotification(PrayerType.ASR) }
                            )

                            // Maghrib
                            PrayerToggleCard(
                                prayerType = PrayerType.MAGHRIB,
                                isChecked = maghribEnabled,
                                enabled = masterEnabled,
                                timeStr = prayerTimes?.maghrib ?: "--:--",
                                onCheckedChange = { maghribEnabled = it },
                                onTest = { onTestNotification(PrayerType.MAGHRIB) }
                            )

                            // Isha
                            PrayerToggleCard(
                                prayerType = PrayerType.ISHA,
                                isChecked = ishaEnabled,
                                enabled = masterEnabled,
                                timeStr = prayerTimes?.isha ?: "--:--",
                                onCheckedChange = { ishaEnabled = it },
                                onTest = { onTestNotification(PrayerType.ISHA) }
                            )

                            // Imsak (Optional)
                            PrayerToggleCard(
                                prayerType = PrayerType.IMSAK,
                                isChecked = imsakEnabled,
                                enabled = masterEnabled,
                                timeStr = prayerTimes?.imsak ?: "--:--",
                                onCheckedChange = { imsakEnabled = it },
                                onTest = { onTestNotification(PrayerType.IMSAK) }
                            )

                            // Sunrise (Optional)
                            PrayerToggleCard(
                                prayerType = PrayerType.SUNRISE,
                                isChecked = sunriseEnabled,
                                enabled = masterEnabled,
                                timeStr = prayerTimes?.sunrise ?: "--:--",
                                onCheckedChange = { sunriseEnabled = it },
                                onTest = { onTestNotification(PrayerType.SUNRISE) }
                            )
                        }
                    }

                    // 3. Notification Timing / Advance Reminder
                    item {
                        Text(
                            text = "NOTIFICATION TIMING",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            val timingOptions = listOf(
                                0 to "At Exact Prayer Start Time (0 min)",
                                5 to "5 Minutes in Advance (Preparation)",
                                10 to "10 Minutes in Advance (Wudu reminder)",
                                15 to "15 Minutes in Advance"
                            )

                            timingOptions.forEach { (mins, label) ->
                                FilterChip(
                                    selected = advanceMinutes == mins,
                                    onClick = { if (masterEnabled) advanceMinutes = mins },
                                    enabled = masterEnabled,
                                    label = { Text(label, fontSize = 13.sp) },
                                    leadingIcon = if (advanceMinutes == mins) {
                                        { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                    } else null,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }

                    // 4. Alert Sound Mode
                    item {
                        Text(
                            text = "SOUND & ALERT STYLE",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            PrayerSoundMode.values().forEach { mode ->
                                val isSelected = selectedSoundMode == mode
                                val isMadinah = mode == PrayerSoundMode.MADINAH_ATHAN

                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isSelected && masterEnabled) {
                                        if (isMadinah) Color(0xFF065F46).copy(alpha = 0.22f)
                                        else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                                    } else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                                    border = BorderStroke(
                                        if (isSelected && masterEnabled) 1.5.dp else 1.dp,
                                        if (isSelected && masterEnabled) {
                                            if (isMadinah) Color(0xFF10B981)
                                            else MaterialTheme.colorScheme.primary
                                        } else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                    ),
                                    onClick = { if (masterEnabled) selectedSoundMode = mode },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 12.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    if (isMadinah) {
                                                        Text("🕌", fontSize = 16.sp)
                                                    }
                                                    Text(
                                                        text = mode.title,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (isMadinah && isSelected) Color(0xFF34D399) else MaterialTheme.colorScheme.onSurface
                                                    )
                                                }

                                                Text(
                                                    text = mode.subtitle,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }

                                            RadioButton(
                                                selected = isSelected,
                                                onClick = { if (masterEnabled) selectedSoundMode = mode },
                                                enabled = masterEnabled
                                            )
                                        }

                                        // Specialized Authentic Madinah Mosque badge & direct audio preview
                                        if (isMadinah) {
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = Color(0xFF10B981).copy(alpha = 0.15f),
                                                border = BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.35f)),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Column(modifier = Modifier.weight(1f).padding(end = 6.dp)) {
                                                        Text(
                                                            text = "✓ Valid Official Audio Source",
                                                            fontSize = 11.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = Color(0xFF10B981)
                                                        )
                                                        Text(
                                                            text = "Al-Masjid an-Nabawi • Madinah Al-Munawwarah",
                                                            fontSize = 10.sp,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }

                                                    FilledTonalButton(
                                                        onClick = {
                                                            MadinahAthanPlayer.togglePlayPreview(context)
                                                        },
                                                        enabled = masterEnabled,
                                                        shape = RoundedCornerShape(8.dp),
                                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                        colors = ButtonDefaults.filledTonalButtonColors(
                                                            containerColor = if (isMadinahAthanPlaying) MaterialTheme.colorScheme.errorContainer else Color(0xFF10B981).copy(alpha = 0.25f),
                                                            contentColor = if (isMadinahAthanPlaying) MaterialTheme.colorScheme.onErrorContainer else Color(0xFF10B981)
                                                        )
                                                    ) {
                                                        Icon(
                                                            imageVector = if (isMadinahAthanPlaying) Icons.Default.Stop else Icons.Default.PlayArrow,
                                                            contentDescription = null,
                                                            modifier = Modifier.size(14.dp)
                                                        )
                                                        Spacer(modifier = Modifier.width(4.dp))
                                                        Text(
                                                            text = if (isMadinahAthanPlaying) "Stop" else "Audition",
                                                            fontSize = 11.sp,
                                                            fontWeight = FontWeight.SemiBold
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

                    // 5. Active Scheduled Alarms Summary
                    if (masterEnabled && scheduledItems.isNotEmpty()) {
                        item {
                            Text(
                                text = "UPCOMING SCHEDULED ALARMS",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }

                        items(scheduledItems.filter { it.isEnabled }) { alert ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f),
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
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(text = alert.prayerType.iconEmoji, fontSize = 16.sp)
                                        Column {
                                            Text(
                                                text = alert.prayerType.displayName,
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "${alert.formattedTriggerDate} at ${alert.timeFormatted}",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = MaterialTheme.colorScheme.secondaryContainer
                                    ) {
                                        Text(
                                            text = "in ${alert.timeRemainingFormatted}",
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = FontFamily.Monospace,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Action Buttons Footer
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismissRequest,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Cancel")
                    }

                    Button(
                        onClick = {
                            val newPrefs = PrayerNotificationPreferences(
                                masterEnabled = masterEnabled,
                                fajrEnabled = fajrEnabled,
                                dhuhrEnabled = dhuhrEnabled,
                                asrEnabled = asrEnabled,
                                maghribEnabled = maghribEnabled,
                                ishaEnabled = ishaEnabled,
                                imsakEnabled = imsakEnabled,
                                sunriseEnabled = sunriseEnabled,
                                advanceMinutes = advanceMinutes,
                                soundMode = selectedSoundMode
                            )
                            onSavePreferences(newPrefs)
                            onDismissRequest()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("btn_save_prayer_notification_settings"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Done, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Apply & Sync")
                    }
                }
            }
        }
    }
}

@Composable
private fun PrayerToggleCard(
    prayerType: PrayerType,
    isChecked: Boolean,
    enabled: Boolean,
    timeStr: String,
    onCheckedChange: (Boolean) -> Unit,
    onTest: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (isChecked && enabled) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f),
        border = BorderStroke(
            1.dp,
            if (isChecked && enabled) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
        ),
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
                Text(text = prayerType.iconEmoji, fontSize = 20.sp)
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = prayerType.displayName,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (isChecked && enabled) FontWeight.Bold else FontWeight.Normal
                        )
                        Text(
                            text = prayerType.arabicName,
                            style = MaterialTheme.typography.bodySmall,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Text(
                        text = "Calculated Time: $timeStr",
                        style = MaterialTheme.typography.bodySmall,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onTest,
                    enabled = enabled,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = "Test Notification for ${prayerType.displayName}",
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.secondary
                    )
                }

                Checkbox(
                    checked = isChecked,
                    onCheckedChange = onCheckedChange,
                    enabled = enabled,
                    modifier = Modifier.testTag("checkbox_${prayerType.key.lowercase()}")
                )
            }
        }
    }
}
