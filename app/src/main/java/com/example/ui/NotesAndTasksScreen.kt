package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.NoteEntity
import com.example.data.model.TaskEntity
import com.example.data.model.TaskPriority
import com.example.ui.components.DraggableTaskManager
import com.example.ui.components.MarkdownText
import com.example.ui.components.NoteDateRangeFilterBar
import com.example.ui.components.NoteDateRangePickerDialog
import com.example.ui.components.NoteDateRangeUtils
import com.example.ui.components.SearchBarComponent
import com.example.ui.components.SortDropdownComponent
import com.example.ui.components.TaskPriorityBadge
import com.example.ui.components.getPriorityBadgeColors
import com.example.ui.components.VoiceRecorderButton
import com.example.ui.components.TabScrollSliderContainer
import androidx.compose.foundation.lazy.rememberLazyListState
import com.example.ui.viewmodel.NotesAndTasksViewModel
import com.example.ui.viewmodel.SortOption

/**
 * Screen displaying filtered Notes and Tasks lists with top SearchBar component and Sort Dropdown.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotesAndTasksScreen(
    viewModel: NotesAndTasksViewModel,
    modifier: Modifier = Modifier,
    initialTab: Int = 0
) {
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val sortOption by viewModel.sortOption.collectAsStateWithLifecycle()
    val dateRangeFilter by viewModel.dateRangeFilter.collectAsStateWithLifecycle()
    val notes by viewModel.notes.collectAsStateWithLifecycle()
    val allTasks by viewModel.tasks.collectAsStateWithLifecycle()
    val pendingTasks by viewModel.pendingTasks.collectAsStateWithLifecycle()
    val completedTasks by viewModel.completedTasks.collectAsStateWithLifecycle()

    val geminiIdeaState by viewModel.geminiIdeaState.collectAsStateWithLifecycle()
    val isGeneratingIdeas by viewModel.isGeneratingIdeas.collectAsStateWithLifecycle()

    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab) } // 0 = All Tasks, 1 = Pending Tasks, 2 = Completed Tasks, 3 = Notes
    var showAddDialog by remember { mutableStateOf(false) }
    var showQuickVoiceDialog by remember { mutableStateOf(false) }
    var showGeminiIdeasDialog by remember { mutableStateOf(false) }
    var showComposerScreen by remember { mutableStateOf(false) }
    var showDateRangePickerDialog by remember { mutableStateOf(false) }
    var editingNote by remember { mutableStateOf<NoteEntity?>(null) }
    var noteToExportToCalendar by remember { mutableStateOf<NoteEntity?>(null) }
    var showBatchCalendarExportDialog by remember { mutableStateOf(false) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 1040.dp)
                .padding(16.dp)
        ) {
        // Search Bar & Sort Dropdown Component
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SearchBarComponent(
                query = searchQuery,
                onQueryChange = { viewModel.updateSearchQuery(it) },
                onClearQuery = { viewModel.clearSearchQuery() },
                placeholderText = if (selectedTab == 3) "Search notes..." else "Search tasks...",
                modifier = Modifier.weight(1f)
            )

            SortDropdownComponent(
                selectedOption = sortOption,
                onOptionSelected = { viewModel.updateSortOption(it) }
            )
        }

        // Filter Tabs (All Tasks, Pending, Completed, Notes)
        ScrollableTabRow(
            selectedTabIndex = selectedTab,
            edgePadding = 0.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp)
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("All Tasks (${allTasks.size})", fontWeight = if (selectedTab == 0) FontWeight.Bold else FontWeight.Normal) },
                modifier = Modifier.testTag("all_tasks_tab")
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Pending (${pendingTasks.size})", fontWeight = if (selectedTab == 1) FontWeight.Bold else FontWeight.Normal) },
                modifier = Modifier.testTag("pending_tasks_tab")
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                text = { Text("Completed (${completedTasks.size})", fontWeight = if (selectedTab == 2) FontWeight.Bold else FontWeight.Normal) },
                modifier = Modifier.testTag("completed_tasks_tab")
            )
            Tab(
                selected = selectedTab == 3,
                onClick = { selectedTab = 3 },
                text = { Text("Field Notes (${notes.size})", fontWeight = if (selectedTab == 3) FontWeight.Bold else FontWeight.Normal) },
                modifier = Modifier.testTag("notes_tab")
            )
        }

        // Active List Content
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when (selectedTab) {
                0, 1, 2 -> {
                    DraggableTaskManager(
                        tasks = when (selectedTab) {
                            1 -> pendingTasks
                            2 -> completedTasks
                            else -> allTasks
                        },
                        initialFilter = selectedTab,
                        onToggleComplete = { id, isCompleted ->
                            viewModel.toggleTaskCompletion(id, isCompleted)
                        },
                        onReorder = { reorderedList ->
                            viewModel.reorderTasks(reorderedList)
                        },
                        onDeleteTask = { task ->
                            viewModel.deleteTask(task)
                        },
                        onAddTask = { title, desc, prio ->
                            viewModel.addTask(title, desc, prio)
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }
                3 -> {
                    // FIELD NOTES
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Lunar Field Notes (${notes.size})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            FilledTonalButton(
                                onClick = { showBatchCalendarExportDialog = true },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                ),
                                modifier = Modifier.testTag("batch_export_calendar_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CalendarToday,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Export to Calendar", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }

                        NoteDateRangeFilterBar(
                            filter = dateRangeFilter,
                            onSelectPreset = { startMillis, endMillis, presetLabel ->
                                viewModel.updateNoteDateRange(startMillis, endMillis, presetLabel)
                            },
                            onOpenDateRangePicker = { showDateRangePickerDialog = true },
                            onClearFilter = { viewModel.clearNoteDateRange() },
                            modifier = Modifier.padding(bottom = 10.dp)
                        )

                        if (notes.isEmpty()) {
                            val activeRangeText = dateRangeFilter.presetLabel
                                ?: NoteDateRangeUtils.formatDateRangeLabel(
                                    dateRangeFilter.startDateMillis,
                                    dateRangeFilter.endDateMillis
                                )
                            val emptyMessage = when {
                                dateRangeFilter.isActive && searchQuery.isNotBlank() ->
                                    "No notes match '$searchQuery' within $activeRangeText."
                                dateRangeFilter.isActive ->
                                    "No notes recorded in $activeRangeText."
                                searchQuery.isNotBlank() ->
                                    "No notes match '$searchQuery'"
                                else ->
                                    "No notes created yet."
                            }
                            EmptyListPlaceholder(
                                message = emptyMessage,
                                actionLabel = if (dateRangeFilter.isActive) "Reset Date Filter" else null,
                                onAction = if (dateRangeFilter.isActive) {
                                    { viewModel.clearNoteDateRange() }
                                } else {
                                    null
                                }
                            )
                        } else {
                            val notesListState = rememberLazyListState()
                            TabScrollSliderContainer(
                                listState = notesListState,
                                tagPrefix = "notes_slider",
                                modifier = Modifier.fillMaxSize()
                            ) {
                                LazyColumn(
                                    state = notesListState,
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    contentPadding = PaddingValues(bottom = 80.dp),
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    items(notes, key = { it.id }) { note ->
                                        NoteCardItem(
                                            note = note,
                                            onClick = {
                                                editingNote = note
                                                showComposerScreen = true
                                            },
                                            onDelete = { viewModel.deleteNote(note) },
                                            onTogglePin = { viewModel.updateNote(note.copy(isPinned = !note.isPinned)) },
                                            onExportToCalendar = { noteToExportToCalendar = note }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Action Floating Buttons Row
        Row(
            modifier = Modifier
                .align(Alignment.End)
                .padding(top = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilledTonalButton(
                onClick = { showGeminiIdeasDialog = true },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                ),
                modifier = Modifier.testTag("gemini_ideas_fab")
            ) {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = "Gemini Creative Ideas",
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Creative Ideas", fontWeight = FontWeight.Bold)
            }

            ExtendedFloatingActionButton(
                onClick = { showQuickVoiceDialog = true },
                icon = { Icon(Icons.Default.Mic, contentDescription = "Record Voice Note") },
                text = { Text("Voice Note", fontWeight = FontWeight.Bold) },
                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                modifier = Modifier.testTag("record_voice_note_fab")
            )

            FloatingActionButton(
                onClick = {
                    if (selectedTab == 3) {
                        editingNote = null
                        showComposerScreen = true
                    } else {
                        showAddDialog = true
                    }
                },
                modifier = Modifier.testTag("add_item_fab"),
                containerColor = MaterialTheme.colorScheme.primary
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Add Item",
                    tint = MaterialTheme.colorScheme.onPrimary
                )
            }
        }
        }
    }

    if (showGeminiIdeasDialog) {
        com.example.ui.components.GeminiIdeasDialog(
            ideaState = geminiIdeaState,
            isGenerating = isGeneratingIdeas,
            onGenerate = { topic ->
                viewModel.generateCreativeIdeas(topic)
            },
            onAcceptIdeaAsTask = { idea ->
                viewModel.acceptIdeaAsTask(idea)
            },
            onAcceptIdeaAsNote = { idea ->
                viewModel.acceptIdeaAsNote(idea)
            },
            onDismiss = {
                showGeminiIdeasDialog = false
            }
        )
    }

    if (showComposerScreen) {
        com.example.ui.components.NoteComposerScreen(
            noteToEdit = editingNote,
            onSaveNoteWithLunarPhase = { title, content, category, isPinned, lunarTimestamp, phaseName, emoji, illum, eventTitle ->
                val currentEdit = editingNote
                if (currentEdit != null) {
                    viewModel.updateNote(
                        currentEdit.copy(
                            title = title,
                            content = content,
                            category = category,
                            isPinned = isPinned,
                            lunarPhaseTimestamp = lunarTimestamp,
                            lunarPhaseName = phaseName,
                            lunarPhaseEmoji = emoji,
                            lunarIllumination = illum,
                            lunarEventTitle = eventTitle,
                            creativeIdeaTheme = category
                        )
                    )
                } else {
                    viewModel.addNote(
                        title = title,
                        content = content,
                        category = category,
                        isPinned = isPinned,
                        lunarPhaseTimestamp = lunarTimestamp,
                        lunarPhaseName = phaseName,
                        lunarPhaseEmoji = emoji,
                        lunarIllumination = illum,
                        lunarEventTitle = eventTitle,
                        creativeIdeaTheme = category
                    )
                }
                editingNote = null
                showComposerScreen = false
            },
            onDismiss = {
                editingNote = null
                showComposerScreen = false
            }
        )
    }

    if (showQuickVoiceDialog) {
        com.example.ui.components.QuickVoiceNoteRecorderDialog(
            onDismissRequest = { showQuickVoiceDialog = false },
            onSaveVoiceNote = { title, content, audioPath, durationMs, category ->
                viewModel.addVoiceNote(title, content, audioPath, durationMs, null, category)
                showQuickVoiceDialog = false
            }
        )
    }

    if (showAddDialog) {
        CreateItemDialog(
            isNoteTab = selectedTab == 3,
            onDismiss = { showAddDialog = false },
            onAddNote = { title, content, category ->
                viewModel.addNote(title, content, category)
                showAddDialog = false
            },
            onAddTask = { title, desc, priority ->
                viewModel.addTask(title, desc, priority)
                showAddDialog = false
            }
        )
    }

    if (noteToExportToCalendar != null) {
        val note = noteToExportToCalendar!!
        val exportItem = remember(note) {
            com.example.utils.LunarCalendarExportManager.createExportItemFromNote(
                note = note,
                isAllDay = false,
                reminderMinutes = 60
            )
        }
        com.example.ui.components.LunarCalendarExportDialog(
            item = exportItem,
            onDismissRequest = { noteToExportToCalendar = null },
            onExportComplete = { noteToExportToCalendar = null }
        )
    }

    if (showBatchCalendarExportDialog) {
        com.example.ui.components.BatchLunarCalendarExportDialog(
            notes = notes,
            onDismissRequest = { showBatchCalendarExportDialog = false }
        )
    }

    if (showDateRangePickerDialog) {
        NoteDateRangePickerDialog(
            initialFilter = dateRangeFilter,
            onApplyDateRange = { startLocalMillis, endLocalMillis ->
                viewModel.updateNoteDateRange(startLocalMillis, endLocalMillis, presetLabel = null)
                showDateRangePickerDialog = false
            },
            onClearDateRange = {
                viewModel.clearNoteDateRange()
            },
            onDismiss = {
                showDateRangePickerDialog = false
            }
        )
    }
}

@Composable
fun NoteCardItem(
    note: NoteEntity,
    onClick: () -> Unit = {},
    onDelete: () -> Unit,
    onTogglePin: () -> Unit,
    onExportToCalendar: () -> Unit = {}
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val audioRecorder = remember { com.example.utils.AudioRecorderManager(context) }
    var isPlayingAudio by remember { mutableStateOf(false) }

    DisposableEffect(audioRecorder) {
        onDispose {
            audioRecorder.stopPlaying()
            isPlayingAudio = false
        }
    }

    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("note_card_${note.id}"),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = note.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = note.category,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        if (note.isVoiceNote) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.tertiaryContainer
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Mic,
                                        contentDescription = "Voice Note",
                                        tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(
                                        text = "Voice",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                }
                            }
                        }
                        if (note.lunarPhaseName != null || note.lunarPhaseTimestamp != null) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
                            ) {
                                Text(
                                    text = "${note.lunarPhaseEmoji ?: "🌕"} ${note.lunarPhaseName ?: "Lunar Event"}${if (note.lunarIllumination != null) " (%.0f%%)".format(note.lunarIllumination) else ""}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        if (!note.lunarEventTitle.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f)
                            ) {
                                Text(
                                    text = "✨ ${note.lunarEventTitle}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    if (note.content.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        MarkdownText(
                            markdown = note.content,
                            style = MaterialTheme.typography.bodyMedium,
                            textColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            primaryAccent = MaterialTheme.colorScheme.primary,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (note.lunarPhaseTimestamp != null) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.NightsStay,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Lunar Event: ${java.text.SimpleDateFormat("MMM dd, yyyy HH:mm", java.util.Locale.getDefault()).format(java.util.Date(note.lunarPhaseTimestamp))}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Schedule,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Recorded: ${java.text.SimpleDateFormat("MMM dd, yyyy", java.util.Locale.getDefault()).format(java.util.Date(note.timestamp))}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onExportToCalendar,
                        modifier = Modifier.testTag("note_calendar_export_btn_${note.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.CalendarToday,
                            contentDescription = "Export to Native Calendar",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(19.dp)
                        )
                    }

                    IconButton(onClick = onTogglePin) {
                        Icon(
                            imageVector = if (note.isPinned) Icons.Default.PushPin else Icons.Outlined.PushPin,
                            contentDescription = "Pin Note",
                            tint = if (note.isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Delete Note",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            if (!note.audioPath.isNullOrEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                ) {
                    Row(
                        modifier = Modifier
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    if (isPlayingAudio) {
                                        audioRecorder.stopPlaying()
                                        isPlayingAudio = false
                                    } else {
                                        audioRecorder.startPlayback(note.audioPath) {
                                            isPlayingAudio = false
                                        }
                                        isPlayingAudio = true
                                    }
                                },
                                modifier = Modifier
                                    .size(32.dp)
                                    .testTag("play_note_audio_btn_${note.id}")
                            ) {
                                Icon(
                                    imageVector = if (isPlayingAudio) Icons.Default.Stop else Icons.Default.PlayArrow,
                                    contentDescription = if (isPlayingAudio) "Stop Audio" else "Play Audio",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Audio Segment (${note.audioDurationMs / 1000}s)",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Icon(
                            imageVector = Icons.Default.GraphicEq,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TaskCardItem(
    task: TaskEntity,
    onToggleComplete: () -> Unit,
    onDelete: () -> Unit
) {
    val isDone = task.isCompleted

    Card(
        onClick = onToggleComplete,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("task_card_${task.id}"),
        colors = CardDefaults.cardColors(
            containerColor = if (isDone) {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.surfaceContainer
            }
        ),
        border = if (isDone) {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
        } else {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
        },
        elevation = CardDefaults.cardElevation(defaultElevation = if (isDone) 0.dp else 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Interactive Checkbox for instant toggle in local database
            Checkbox(
                checked = isDone,
                onCheckedChange = { onToggleComplete() },
                colors = CheckboxDefaults.colors(
                    checkedColor = MaterialTheme.colorScheme.primary,
                    uncheckedColor = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                modifier = Modifier.testTag("task_checkbox_${task.id}")
            )

            Spacer(modifier = Modifier.width(8.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = task.title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None
                        ),
                        fontWeight = if (isDone) FontWeight.Normal else FontWeight.SemiBold,
                        color = if (isDone) {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        modifier = Modifier.weight(1f, fill = false)
                    )

                    // Priority Color-Coded Badge
                    TaskPriorityBadge(
                        priority = task.taskPriority,
                        isCompleted = isDone
                    )

                    // Completed Status Tag
                    if (isDone) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Completed",
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(11.dp)
                                )
                                Spacer(modifier = Modifier.width(2.dp))
                                Text(
                                    text = "Done",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    fontSize = 10.sp
                                )
                            }
                        }
                    }
                }

                if (task.description.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = task.description,
                        style = MaterialTheme.typography.bodySmall.copy(
                            textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None
                        ),
                        color = if (isDone) {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("delete_task_btn_${task.id}")
            ) {
                Icon(
                    imageVector = Icons.Default.DeleteOutline,
                    contentDescription = "Delete Task",
                    tint = MaterialTheme.colorScheme.error.copy(alpha = 0.8f)
                )
            }
        }
    }
}

@Composable
fun EmptyListPlaceholder(
    message: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
            modifier = Modifier.padding(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.TaskAlt,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = message,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = if (actionLabel != null) {
                        "Adjust or reset the active filter to view your recorded notes."
                    } else {
                        "Tap the + button or Voice Note button to create your first item."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )

                if (actionLabel != null && onAction != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    FilledTonalButton(
                        onClick = onAction,
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("empty_state_reset_filter_btn")
                    ) {
                        Text(actionLabel)
                    }
                }
            }
        }
    }
}

@Composable
fun CreateItemDialog(
    isNoteTab: Boolean,
    onDismiss: () -> Unit,
    onAddNote: (String, String, String) -> Unit,
    onAddTask: (String, String, Int) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var detail by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("General") }
    var priority by remember { mutableIntStateOf(1) } // 0 = Low, 1 = Medium, 2 = High

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(if (isNoteTab) "Add Observation Note" else "Add Observation Task")
                VoiceRecorderButton(
                    onTextTranscribed = { spokenText ->
                        if (title.isBlank()) {
                            title = spokenText
                        } else {
                            detail = if (detail.isBlank()) spokenText else "$detail $spokenText"
                        }
                    },
                    buttonText = "Voice Input"
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") },
                    trailingIcon = {
                        VoiceRecorderButton(
                            onTextTranscribed = { spokenText ->
                                title = spokenText
                            }
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("item_title_input")
                )
                OutlinedTextField(
                    value = detail,
                    onValueChange = { detail = it },
                    label = { Text(if (isNoteTab) "Content" else "Description") },
                    trailingIcon = {
                        VoiceRecorderButton(
                            onTextTranscribed = { spokenText ->
                                detail = if (detail.isBlank()) spokenText else "$detail $spokenText"
                            }
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("item_detail_input")
                )
                if (isNoteTab) {
                    OutlinedTextField(
                        value = category,
                        onValueChange = { category = it },
                        label = { Text("Category") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("item_category_input")
                    )
                } else {
                    Text(
                        text = "Priority Level",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            Triple(0, TaskPriority.LOW, "Low"),
                            Triple(1, TaskPriority.MEDIUM, "Medium"),
                            Triple(2, TaskPriority.HIGH, "High")
                        ).forEach { (level, prioEnum, label) ->
                            val badgeStyle = getPriorityBadgeColors(prioEnum)
                            FilterChip(
                                selected = priority == level,
                                onClick = { priority = level },
                                label = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = badgeStyle.icon,
                                            contentDescription = null,
                                            tint = if (priority == level) badgeStyle.contentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Text(label)
                                    }
                                },
                                modifier = Modifier.testTag("priority_chip_$level")
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotBlank()) {
                        if (isNoteTab) {
                            onAddNote(title, detail, category)
                        } else {
                            onAddTask(title, detail, priority)
                        }
                    }
                },
                modifier = Modifier.testTag("confirm_add_button")
            ) {
                Text("Add")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
