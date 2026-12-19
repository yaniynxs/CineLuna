package com.example.ui.components

import android.Manifest
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.utils.DeviceCalendarInfo
import com.example.utils.LunarCalendarExportItem
import com.example.utils.LunarCalendarExportManager
import java.text.SimpleDateFormat
import java.util.*

/**
 * Interactive Material 3 Dialog for exporting lunar event data and associated notes
 * to the Android native calendar system using Calendar Provider APIs and Intent fallback.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LunarCalendarExportDialog(
    item: LunarCalendarExportItem,
    onDismissRequest: () -> Unit,
    onExportComplete: ((Boolean) -> Unit)? = null
) {
    val context = LocalContext.current

    // Permission state
    var hasPermissions by remember {
        mutableStateOf(LunarCalendarExportManager.hasCalendarPermissions(context))
    }

    var availableCalendars by remember {
        mutableStateOf<List<DeviceCalendarInfo>>(emptyList())
    }

    // Refresh calendars whenever permissions become available
    LaunchedEffect(hasPermissions) {
        if (hasPermissions) {
            availableCalendars = LunarCalendarExportManager.getAvailableCalendars(context)
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = (permissions[Manifest.permission.READ_CALENDAR] == true &&
                permissions[Manifest.permission.WRITE_CALENDAR] == true)
        hasPermissions = granted
        if (granted) {
            availableCalendars = LunarCalendarExportManager.getAvailableCalendars(context)
            Toast.makeText(context, "Calendar access granted!", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(context, "Calendar permission denied. You can still use the System Calendar App export.", Toast.LENGTH_LONG).show()
        }
    }

    // Selected target calendar ID
    var selectedCalendarId by remember(availableCalendars) {
        mutableStateOf(
            availableCalendars.firstOrNull { it.isPrimary }?.id
                ?: availableCalendars.firstOrNull()?.id
        )
    }

    var isCalendarDropdownExpanded by remember { mutableStateOf(false) }

    // Export options
    var isAllDay by remember { mutableStateOf(item.isAllDay) }
    var selectedReminderMinutes by remember { mutableStateOf<Int?>(item.reminderMinutes ?: 60) }
    var reminderDropdownExpanded by remember { mutableStateOf(false) }

    // Export status
    var isExporting by remember { mutableStateOf(false) }
    var exportSuccess by remember { mutableStateOf(false) }
    var exportedTimestamp by remember { mutableLongStateOf(item.startMillis) }

    val formattedDate = remember(item.startMillis) {
        SimpleDateFormat("EEEE, MMMM dd, yyyy", Locale.getDefault()).format(Date(item.startMillis))
    }
    val formattedTime = remember(item.startMillis) {
        SimpleDateFormat("HH:mm (z)", Locale.getDefault()).format(Date(item.startMillis))
    }

    val cyanAccent = Color(0xFF38BDF8)
    val amberAccent = Color(0xFFF59E0B)
    val emeraldAccent = Color(0xFF10B981)

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .padding(vertical = 16.dp)
                .testTag("calendar_export_dialog"),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(
                1.dp,
                Brush.linearGradient(
                    listOf(
                        cyanAccent.copy(alpha = 0.5f),
                        amberAccent.copy(alpha = 0.3f)
                    )
                )
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                // Header Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(cyanAccent.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.CalendarMonth,
                                contentDescription = null,
                                tint = cyanAccent,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Export to Calendar",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Android Calendar Provider Sync",
                                style = MaterialTheme.typography.labelSmall,
                                color = cyanAccent
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismissRequest,
                        modifier = Modifier.testTag("close_calendar_export_btn")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Event Preview Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = item.lunarPhaseEmoji ?: "🌕",
                                    fontSize = 24.sp
                                )
                                Column {
                                    Text(
                                        text = item.lunarPhaseName ?: "Lunar Event",
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (item.illumination != null) {
                                        Text(
                                            text = "Illumination: ${String.format(Locale.US, "%.1f%%", item.illumination)}",
                                            fontSize = 11.sp,
                                            color = cyanAccent
                                        )
                                    }
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = amberAccent.copy(alpha = 0.15f)
                            ) {
                                Text(
                                    text = "Native Sync",
                                    color = amberAccent,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
                        Spacer(modifier = Modifier.height(10.dp))

                        // Title & Note Snippet
                        Text(
                            text = item.title,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.Event,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "$formattedDate  •  $formattedTime",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (!item.location.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Outlined.Place,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = item.location,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Permissions & Native Calendar Selection Section
                if (!hasPermissions) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = amberAccent.copy(alpha = 0.12f)),
                        border = BorderStroke(1.dp, amberAccent.copy(alpha = 0.35f))
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Default.Security,
                                    contentDescription = null,
                                    tint = amberAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Direct Calendar Access",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = amberAccent
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Grant calendar permission to directly write events to your native accounts (Google Calendar, Outlook, etc.) without leaving CineLuna.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Button(
                                onClick = {
                                    permissionLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.READ_CALENDAR,
                                            Manifest.permission.WRITE_CALENDAR
                                        )
                                    )
                                },
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = amberAccent),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("grant_calendar_permission_btn")
                            ) {
                                Icon(Icons.Default.Check, contentDescription = null, tint = Color.Black, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Grant Calendar Permission", color = Color.Black, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                } else {
                    // Writable Calendar Selector
                    Text(
                        text = "Target Device Calendar",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    val selectedCalendar = availableCalendars.firstOrNull { it.id == selectedCalendarId }

                    ExposedDropdownMenuBox(
                        expanded = isCalendarDropdownExpanded,
                        onExpandedChange = { isCalendarDropdownExpanded = !isCalendarDropdownExpanded },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = selectedCalendar?.let { "${it.displayName} (${it.accountName})" }
                                ?: if (availableCalendars.isEmpty()) "Default Phone Calendar" else "Select Calendar",
                            onValueChange = {},
                            readOnly = true,
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = isCalendarDropdownExpanded) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.EventAvailable,
                                    contentDescription = null,
                                    tint = cyanAccent
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true)
                                .fillMaxWidth()
                                .testTag("calendar_selector_dropdown")
                        )

                        ExposedDropdownMenu(
                            expanded = isCalendarDropdownExpanded,
                            onDismissRequest = { isCalendarDropdownExpanded = false }
                        ) {
                            if (availableCalendars.isEmpty()) {
                                DropdownMenuItem(
                                    text = { Text("Default Primary Calendar (ID: 1)") },
                                    onClick = {
                                        selectedCalendarId = 1L
                                        isCalendarDropdownExpanded = false
                                    }
                                )
                            } else {
                                availableCalendars.forEach { cal ->
                                    DropdownMenuItem(
                                        text = {
                                            Column {
                                                Text(
                                                    text = cal.displayName,
                                                    fontWeight = if (cal.isPrimary) FontWeight.Bold else FontWeight.Normal
                                                )
                                                Text(
                                                    text = cal.accountName,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        },
                                        onClick = {
                                            selectedCalendarId = cal.id
                                            isCalendarDropdownExpanded = false
                                        },
                                        leadingIcon = {
                                            Box(
                                                modifier = Modifier
                                                    .size(12.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (cal.color != null) Color(cal.color) else cyanAccent
                                                    )
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                }

                // Options: All Day switch & Reminder
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "All-Day Event",
                            fontWeight = FontWeight.Medium,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = "Mark as whole day observation milestone",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = isAllDay,
                        onCheckedChange = { isAllDay = it },
                        modifier = Modifier.testTag("all_day_event_switch")
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Reminder selector
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Calendar Alert Reminder",
                            fontWeight = FontWeight.Medium,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = when (selectedReminderMinutes) {
                                null, 0 -> "No alert notification"
                                15 -> "15 minutes before"
                                60 -> "1 hour before"
                                1440 -> "1 day before (Moon Watch)"
                                else -> "$selectedReminderMinutes minutes before"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = cyanAccent
                        )
                    }

                    Box {
                        FilledTonalButton(
                            onClick = { reminderDropdownExpanded = true },
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("reminder_select_button")
                        ) {
                            Icon(Icons.Outlined.NotificationsActive, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = when (selectedReminderMinutes) {
                                    null, 0 -> "None"
                                    15 -> "15 min"
                                    60 -> "1 hr"
                                    1440 -> "1 day"
                                    else -> "${selectedReminderMinutes}m"
                                },
                                fontSize = 12.sp
                            )
                        }

                        DropdownMenu(
                            expanded = reminderDropdownExpanded,
                            onDismissRequest = { reminderDropdownExpanded = false }
                        ) {
                            listOf(
                                0 to "No reminder",
                                15 to "15 minutes before",
                                60 to "1 hour before",
                                1440 to "1 day before (Moon Watch)"
                            ).forEach { (minutes, label) ->
                                DropdownMenuItem(
                                    text = { Text(label) },
                                    onClick = {
                                        selectedReminderMinutes = if (minutes == 0) null else minutes
                                        reminderDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Success banner if exported
                AnimatedVisibility(visible = exportSuccess) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 14.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = emeraldAccent.copy(alpha = 0.15f)),
                        border = BorderStroke(1.dp, emeraldAccent)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = emeraldAccent,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = "Exported to Calendar!",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = emeraldAccent
                                    )
                                    Text(
                                        text = "Synced via Android Calendar Provider",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            TextButton(
                                onClick = {
                                    LunarCalendarExportManager.openCalendarAtDate(context, exportedTimestamp)
                                },
                                modifier = Modifier.testTag("view_in_native_calendar_btn")
                            ) {
                                Text("Open App", color = emeraldAccent, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Action Buttons
                // Button 1: Direct Export via Calendar Provider API
                Button(
                    onClick = {
                        isExporting = true
                        val targetCalId = selectedCalendarId ?: 1L
                        val adjustedItem = item.copy(
                            isAllDay = isAllDay,
                            reminderMinutes = selectedReminderMinutes
                        )

                        val eventUri = LunarCalendarExportManager.insertEventToCalendar(
                            context = context,
                            calendarId = targetCalId,
                            item = adjustedItem
                        )

                        isExporting = false
                        if (eventUri != null) {
                            exportSuccess = true
                            exportedTimestamp = adjustedItem.startMillis
                            Toast.makeText(context, "Successfully exported lunar event to calendar!", Toast.LENGTH_SHORT).show()
                            onExportComplete?.invoke(true)
                        } else {
                            // If direct insertion failed (e.g. on emulator without mock writable calendar), fallback to Intent
                            Toast.makeText(
                                context,
                                "Direct write failed. Opening in System Calendar App...",
                                Toast.LENGTH_SHORT
                            ).show()
                            val intent = LunarCalendarExportManager.createCalendarInsertIntent(adjustedItem)
                            try {
                                context.startActivity(intent)
                                onDismissRequest()
                            } catch (e: Exception) {
                                Toast.makeText(context, "No calendar app found on device.", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = cyanAccent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("export_to_native_calendar_btn")
                ) {
                    if (isExporting) {
                        CircularProgressIndicator(
                            color = Color.Black,
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    } else {
                        Icon(
                            imageVector = Icons.Default.EventAvailable,
                            contentDescription = null,
                            tint = Color.Black,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(
                        text = if (hasPermissions) "Export via Calendar Provider" else "Direct Export (Requires Permission)",
                        color = Color.Black,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Button 2: Interactive Intent Fallback (zero-permission)
                OutlinedButton(
                    onClick = {
                        val adjustedItem = item.copy(
                            isAllDay = isAllDay,
                            reminderMinutes = selectedReminderMinutes
                        )
                        val intent = LunarCalendarExportManager.createCalendarInsertIntent(adjustedItem)
                        try {
                            context.startActivity(intent)
                            Toast.makeText(context, "Opening device calendar...", Toast.LENGTH_SHORT).show()
                            onDismissRequest()
                        } catch (e: Exception) {
                            Toast.makeText(context, "No native calendar application found.", Toast.LENGTH_SHORT).show()
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("open_in_calendar_app_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Open in System Calendar App",
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}
