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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.EventNote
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
import com.example.data.model.NoteEntity
import com.example.data.service.UpcomingPhaseMilestone
import com.example.utils.CalendarExportOperationResult
import com.example.utils.DeviceCalendarInfo
import com.example.utils.LunarCalendarExportItem
import com.example.utils.LunarCalendarExportManager
import java.text.SimpleDateFormat
import java.util.*

/**
 * Interactive Dialog for batch exporting multiple notes with linked lunar phases
 * or upcoming celestial milestones to the native Android Calendar system.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BatchLunarCalendarExportDialog(
    notes: List<NoteEntity>,
    upcomingMilestones: List<UpcomingPhaseMilestone> = emptyList(),
    onDismissRequest: () -> Unit
) {
    val context = LocalContext.current

    var hasPermissions by remember {
        mutableStateOf(LunarCalendarExportManager.hasCalendarPermissions(context))
    }

    var availableCalendars by remember {
        mutableStateOf<List<DeviceCalendarInfo>>(emptyList())
    }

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
        }
    }

    var selectedCalendarId by remember(availableCalendars) {
        mutableStateOf(
            availableCalendars.firstOrNull { it.isPrimary }?.id
                ?: availableCalendars.firstOrNull()?.id
        )
    }

    var isCalendarDropdownExpanded by remember { mutableStateOf(false) }

    // Prepare selectable items
    // Filter notes with lunar timestamps or any note
    val lunarNotes = remember(notes) {
        notes.filter { it.lunarPhaseTimestamp != null || it.lunarPhaseName != null }
            .ifEmpty { notes }
    }

    val selectedNoteIds = remember {
        mutableStateMapOf<Long, Boolean>().apply {
            lunarNotes.forEach { put(it.id, true) }
        }
    }

    var includeMilestones by remember { mutableStateOf(upcomingMilestones.isNotEmpty()) }
    var selectedReminderMinutes by remember { mutableStateOf<Int?>(60) }
    var isAllDay by remember { mutableStateOf(false) }

    var isExporting by remember { mutableStateOf(false) }
    var exportResult by remember { mutableStateOf<CalendarExportOperationResult?>(null) }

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
                .fillMaxHeight(0.88f)
                .padding(vertical = 12.dp)
                .testTag("batch_calendar_export_dialog"),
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
                    .fillMaxSize()
                    .padding(20.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(cyanAccent.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.EventNote,
                                contentDescription = null,
                                tint = cyanAccent,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Batch Export to Calendar",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Sync all lunar events & notes to native calendar",
                                style = MaterialTheme.typography.labelSmall,
                                color = cyanAccent
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismissRequest,
                        modifier = Modifier.testTag("close_batch_calendar_export_btn")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Calendar Selector or Permission Banner
                if (!hasPermissions) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = amberAccent.copy(alpha = 0.12f)),
                        border = BorderStroke(1.dp, amberAccent.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Calendar Permission Required",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = amberAccent
                                )
                                Text(
                                    text = "Required for batch inserting events into Calendar Provider.",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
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
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("batch_grant_calendar_permission_btn")
                            ) {
                                Text("Grant", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                } else {
                    val selectedCalendar = availableCalendars.firstOrNull { it.id == selectedCalendarId }

                    ExposedDropdownMenuBox(
                        expanded = isCalendarDropdownExpanded,
                        onExpandedChange = { isCalendarDropdownExpanded = !isCalendarDropdownExpanded },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = selectedCalendar?.let { "${it.displayName} (${it.accountName})" }
                                ?: if (availableCalendars.isEmpty()) "Default Phone Calendar" else "Select Target Calendar",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Target Native Calendar") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = isCalendarDropdownExpanded) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = true)
                                .fillMaxWidth()
                                .testTag("batch_calendar_selector_dropdown")
                        )

                        ExposedDropdownMenu(
                            expanded = isCalendarDropdownExpanded,
                            onDismissRequest = { isCalendarDropdownExpanded = false }
                        ) {
                            availableCalendars.forEach { cal ->
                                DropdownMenuItem(
                                    text = {
                                        Text("${cal.displayName} (${cal.accountName})")
                                    },
                                    onClick = {
                                        selectedCalendarId = cal.id
                                        isCalendarDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }

                // Selection Summary & Select All / Deselect All
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val countSelected = selectedNoteIds.values.count { it }
                    Text(
                        text = "Notes to Export ($countSelected of ${lunarNotes.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )

                    Row {
                        TextButton(
                            onClick = { lunarNotes.forEach { selectedNoteIds[it.id] = true } },
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            Text("All", fontSize = 12.sp, color = cyanAccent)
                        }
                        TextButton(
                            onClick = { lunarNotes.forEach { selectedNoteIds[it.id] = false } },
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            Text("Clear", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                // Scrollable List of Notes to Export
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                ) {
                    if (lunarNotes.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                "No notes available to export.",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 13.sp
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(8.dp)
                        ) {
                            items(lunarNotes, key = { it.id }) { note ->
                                val isSelected = selectedNoteIds[note.id] == true
                                val noteDate = remember(note.lunarPhaseTimestamp, note.timestamp) {
                                    SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(
                                        Date(note.lunarPhaseTimestamp ?: note.timestamp)
                                    )
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            selectedNoteIds[note.id] = !isSelected
                                        }
                                        .padding(horizontal = 6.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = isSelected,
                                        onCheckedChange = { selectedNoteIds[note.id] = it },
                                        modifier = Modifier.size(32.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = note.lunarPhaseEmoji ?: "🌕",
                                        fontSize = 18.sp
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = note.title,
                                            fontWeight = FontWeight.Medium,
                                            fontSize = 13.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${note.lunarPhaseName ?: "Event"} • $noteDate • ${note.category}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f),
                                    modifier = Modifier.padding(vertical = 2.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Upcoming milestones toggle
                if (upcomingMilestones.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "Include ${upcomingMilestones.size} Upcoming Moon Milestones",
                                fontWeight = FontWeight.Medium,
                                fontSize = 13.sp
                            )
                            Text(
                                text = "Full Moons, New Moons, Quarters",
                                style = MaterialTheme.typography.labelSmall,
                                color = cyanAccent
                            )
                        }
                        Switch(
                            checked = includeMilestones,
                            onCheckedChange = { includeMilestones = it },
                            modifier = Modifier.testTag("include_milestones_switch")
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }

                // Result card if export complete
                exportResult?.let { result ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (result.success) emeraldAccent.copy(alpha = 0.15f) else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.4f)
                        ),
                        border = BorderStroke(1.dp, if (result.success) emeraldAccent else MaterialTheme.colorScheme.error)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = if (result.success) "Batch Export Successful!" else "Export Incomplete",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = if (result.success) emeraldAccent else MaterialTheme.colorScheme.error
                                )
                                Text(
                                    text = "${result.successCount} exported, ${result.failureCount} failed",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (result.success) {
                                TextButton(
                                    onClick = {
                                        LunarCalendarExportManager.openCalendarAtDate(context, System.currentTimeMillis())
                                    }
                                ) {
                                    Text("Open Calendar", color = emeraldAccent, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                // Batch Export Action Button
                Button(
                    onClick = {
                        val selectedNotes = lunarNotes.filter { selectedNoteIds[it.id] == true }
                        val exportItems = mutableListOf<LunarCalendarExportItem>()

                        // Add notes
                        selectedNotes.forEach { note ->
                            exportItems.add(
                                LunarCalendarExportManager.createExportItemFromNote(
                                    note = note,
                                    isAllDay = isAllDay,
                                    reminderMinutes = selectedReminderMinutes
                                )
                            )
                        }

                        // Add milestones if enabled
                        if (includeMilestones) {
                            upcomingMilestones.forEach { milestone ->
                                exportItems.add(
                                    LunarCalendarExportManager.createExportItemFromMilestone(
                                        milestone = milestone,
                                        associatedNote = "Observational lunar milestone from CineLuna",
                                        reminderMinutes = 1440
                                    )
                                )
                            }
                        }

                        if (exportItems.isEmpty()) {
                            Toast.makeText(context, "Please select at least one item to export.", Toast.LENGTH_SHORT).show()
                            return@Button
                        }

                        isExporting = true
                        val targetCalId = selectedCalendarId ?: 1L
                        val res = LunarCalendarExportManager.batchExportEvents(
                            context = context,
                            calendarId = targetCalId,
                            items = exportItems
                        )
                        isExporting = false
                        exportResult = res

                        if (res.success) {
                            Toast.makeText(
                                context,
                                "Exported ${res.successCount} events to native calendar!",
                                Toast.LENGTH_SHORT
                            ).show()
                        } else {
                            Toast.makeText(
                                context,
                                res.errorMessage ?: "Failed to batch export.",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = cyanAccent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("execute_batch_export_btn")
                ) {
                    if (isExporting) {
                        CircularProgressIndicator(color = Color.Black, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                    } else {
                        Icon(Icons.Default.CloudUpload, contentDescription = null, tint = Color.Black, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text("Export Selected to Native Calendar", color = Color.Black, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
