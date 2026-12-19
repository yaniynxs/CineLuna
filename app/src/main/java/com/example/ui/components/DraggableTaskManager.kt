package com.example.ui.components

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.data.model.TaskEntity
import com.example.data.model.TaskPriority

/**
 * Highly responsive, accessible task management component featuring:
 * - Real-time vertical drag-and-drop item reordering with haptic feedback & elevated drag graphics
 * - Instant toggleable checkboxes for task completion status with strike-through styling
 * - Summary progress card with visual completion percentage
 * - Built-in quick task creation bar and filter tabs (All, Pending, Completed)
 */
@Composable
fun DraggableTaskManager(
    tasks: List<TaskEntity>,
    onToggleComplete: (id: Long, isCompleted: Boolean) -> Unit,
    onReorder: (List<TaskEntity>) -> Unit,
    onDeleteTask: (TaskEntity) -> Unit,
    onAddTask: (title: String, description: String, priority: Int) -> Unit,
    modifier: Modifier = Modifier,
    initialFilter: Int = 0 // 0 = All, 1 = Pending, 2 = Completed
) {
    var filterMode by remember(initialFilter) { mutableIntStateOf(initialFilter) }
    var selectedPriorityFilter by remember { mutableStateOf<TaskPriority?>(null) }
    var showQuickAddBar by remember { mutableStateOf(false) }
    var newTitle by remember { mutableStateOf("") }
    var newDesc by remember { mutableStateOf("") }
    var newPriority by remember { mutableIntStateOf(1) } // 0=Low, 1=Medium, 2=High

    // Local copy of list for real-time drag interaction before committing to Room
    var localTasks by remember { mutableStateOf(tasks) }
    LaunchedEffect(tasks) {
        localTasks = tasks
    }

    val totalCount = localTasks.size
    val completedCount = localTasks.count { it.isCompleted }
    val pendingCount = totalCount - completedCount
    val completionProgress = if (totalCount > 0) completedCount.toFloat() / totalCount.toFloat() else 0f

    val displayedTasks = remember(localTasks, filterMode, selectedPriorityFilter) {
        val baseList = when (filterMode) {
            1 -> localTasks.filter { !it.isCompleted }
            2 -> localTasks.filter { it.isCompleted }
            else -> localTasks
        }
        if (selectedPriorityFilter != null) {
            baseList.filter { it.taskPriority == selectedPriorityFilter }
        } else {
            baseList
        }
    }

    // Drag-and-drop state
    var draggedIndex by remember { mutableStateOf<Int?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    var itemHeightPx by remember { mutableFloatStateOf(0f) }
    val haptic = LocalHapticFeedback.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("draggable_task_manager")
    ) {
        // --- 1. Progress & Summary Header ---
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp)
                .testTag("task_manager_summary_card"),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            ),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Observation Checklist",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "$completedCount of $totalCount completed (${(completionProgress * 100).toInt()}%)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    FilledTonalButton(
                        onClick = { showQuickAddBar = !showQuickAddBar },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("toggle_quick_add_task_btn")
                    ) {
                        Icon(
                            imageVector = if (showQuickAddBar) Icons.Default.Close else Icons.Default.Add,
                            contentDescription = if (showQuickAddBar) "Close" else "Quick Add",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (showQuickAddBar) "Cancel" else "New Task",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                LinearProgressIndicator(
                    progress = { completionProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Filter Chips Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = filterMode == 0,
                        onClick = { filterMode = 0 },
                        label = { Text("All ($totalCount)") },
                        leadingIcon = if (filterMode == 0) {
                            { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp)) }
                        } else null,
                        modifier = Modifier.testTag("filter_chip_all")
                    )
                    FilterChip(
                        selected = filterMode == 1,
                        onClick = { filterMode = 1 },
                        label = { Text("Pending ($pendingCount)") },
                        leadingIcon = if (filterMode == 1) {
                            { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp)) }
                        } else null,
                        modifier = Modifier.testTag("filter_chip_pending")
                    )
                    FilterChip(
                        selected = filterMode == 2,
                        onClick = { filterMode = 2 },
                        label = { Text("Done ($completedCount)") },
                        leadingIcon = if (filterMode == 2) {
                            { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp)) }
                        } else null,
                        modifier = Modifier.testTag("filter_chip_completed")
                    )
                }

                // Sub-filter: Priority Badges Filter Row
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Priority:",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FilterChip(
                        selected = selectedPriorityFilter == null,
                        onClick = { selectedPriorityFilter = null },
                        label = { Text("All", fontSize = 11.sp) },
                        modifier = Modifier.testTag("priority_filter_all")
                    )
                    listOf(
                        TaskPriority.HIGH to "High",
                        TaskPriority.MEDIUM to "Medium",
                        TaskPriority.LOW to "Low"
                    ).forEach { (prio, label) ->
                        val isSelected = selectedPriorityFilter == prio
                        val count = localTasks.count {
                            it.taskPriority == prio && when (filterMode) {
                                1 -> !it.isCompleted
                                2 -> it.isCompleted
                                else -> true
                            }
                        }
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                selectedPriorityFilter = if (isSelected) null else prio
                            },
                            label = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    TaskPriorityBadge(priority = prio)
                                    Text("($count)", fontSize = 11.sp)
                                }
                            },
                            modifier = Modifier.testTag("priority_filter_${label.lowercase()}")
                        )
                    }
                }
            }
        }

        // --- 2. Inline Quick Add Task Panel (Collapsible) ---
        AnimatedVisibility(
            visible = showQuickAddBar,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
                    .testTag("quick_add_task_panel"),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                ),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "Add Observation Task",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = newTitle,
                        onValueChange = { newTitle = it },
                        label = { Text("Task title") },
                        placeholder = { Text("e.g. Calibrate optical finderscope") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("quick_task_title_input")
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = newDesc,
                        onValueChange = { newDesc = it },
                        label = { Text("Notes / instructions (optional)") },
                        placeholder = { Text("e.g. Check leveling bubble against sunset marker") },
                        maxLines = 2,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("quick_task_desc_input")
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Priority Picker (Low, Medium, High)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Priority:",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            listOf(
                                Triple(0, TaskPriority.LOW, "Low"),
                                Triple(1, TaskPriority.MEDIUM, "Medium"),
                                Triple(2, TaskPriority.HIGH, "High")
                            ).forEach { (level, prioEnum, label) ->
                                val isSelected = newPriority == level
                                val badgeColors = getPriorityBadgeColors(prioEnum)
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isSelected) badgeColors.containerColor else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    border = BorderStroke(
                                        1.dp,
                                        if (isSelected) badgeColors.borderColor else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                    ),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .testTag("quick_add_priority_$level")
                                ) {
                                    TextButton(
                                        onClick = { newPriority = level },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Icon(
                                                imageVector = badgeColors.icon,
                                                contentDescription = null,
                                                tint = if (isSelected) badgeColors.contentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(11.dp)
                                            )
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                color = if (isSelected) badgeColors.contentColor else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Button(
                            onClick = {
                                if (newTitle.isNotBlank()) {
                                    onAddTask(newTitle.trim(), newDesc.trim(), newPriority)
                                    newTitle = ""
                                    newDesc = ""
                                    newPriority = 1
                                    showQuickAddBar = false
                                }
                            },
                            enabled = newTitle.isNotBlank(),
                            modifier = Modifier.testTag("quick_add_submit_btn")
                        ) {
                            Text("Add")
                        }
                    }
                }
            }
        }

        // --- 3. Draggable Task Items List ---
        if (displayedTasks.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(24.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = when (filterMode) {
                            1 -> "No pending tasks! All caught up."
                            2 -> "No completed tasks yet."
                            else -> "No tasks found. Tap + to add an observation checklist task."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            val tasksListState = androidx.compose.foundation.lazy.rememberLazyListState()
            TabScrollSliderContainer(
                listState = tasksListState,
                tagPrefix = "tasks_slider",
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f)
            ) {
                LazyColumn(
                    state = tasksListState,
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("draggable_tasks_lazy_column"),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 80.dp)
                ) {
                itemsIndexed(
                    items = displayedTasks,
                    key = { _, task -> task.id }
                ) { index, task ->
                    val isDraggingThis = draggedIndex == index

                    DraggableTaskItem(
                        task = task,
                        isDragging = isDraggingThis,
                        dragOffsetY = if (isDraggingThis) dragOffsetY else 0f,
                        onToggleComplete = { isChecked ->
                            onToggleComplete(task.id, isChecked)
                        },
                        onDelete = {
                            onDeleteTask(task)
                        },
                        onDragHandle = Modifier
                            .onGloballyPositioned { coordinates ->
                                if (itemHeightPx <= 0f) {
                                    itemHeightPx = coordinates.size.height.toFloat()
                                }
                            }
                            .pointerInput(displayedTasks, index) {
                                detectVerticalDragGestures(
                                    onDragStart = {
                                        draggedIndex = index
                                        dragOffsetY = 0f
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    },
                                    onDragEnd = {
                                        val currentIndex = draggedIndex
                                        if (currentIndex != null) {
                                            onReorder(displayedTasks)
                                        }
                                        draggedIndex = null
                                        dragOffsetY = 0f
                                    },
                                    onDragCancel = {
                                        draggedIndex = null
                                        dragOffsetY = 0f
                                    },
                                    onVerticalDrag = { change, dragAmount ->
                                        change.consume()
                                        dragOffsetY += dragAmount

                                        val currentIdx = draggedIndex ?: return@detectVerticalDragGestures
                                        val effectiveHeight = if (itemHeightPx > 0f) itemHeightPx else 150f

                                        // Threshold to trigger swap
                                        if (dragOffsetY > effectiveHeight * 0.55f && currentIdx < displayedTasks.lastIndex) {
                                            val targetIdx = currentIdx + 1
                                            val reordered = localTasks.toMutableList()
                                            val fromItem = displayedTasks[currentIdx]
                                            val toItem = displayedTasks[targetIdx]
                                            val actualFrom = reordered.indexOfFirst { it.id == fromItem.id }
                                            val actualTo = reordered.indexOfFirst { it.id == toItem.id }
                                            if (actualFrom != -1 && actualTo != -1) {
                                                val removed = reordered.removeAt(actualFrom)
                                                reordered.add(actualTo, removed)
                                                localTasks = reordered
                                                draggedIndex = targetIdx
                                                dragOffsetY -= effectiveHeight
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                        } else if (dragOffsetY < -effectiveHeight * 0.55f && currentIdx > 0) {
                                            val targetIdx = currentIdx - 1
                                            val reordered = localTasks.toMutableList()
                                            val fromItem = displayedTasks[currentIdx]
                                            val toItem = displayedTasks[targetIdx]
                                            val actualFrom = reordered.indexOfFirst { it.id == fromItem.id }
                                            val actualTo = reordered.indexOfFirst { it.id == toItem.id }
                                            if (actualFrom != -1 && actualTo != -1) {
                                                val removed = reordered.removeAt(actualFrom)
                                                reordered.add(actualTo, removed)
                                                localTasks = reordered
                                                draggedIndex = targetIdx
                                                dragOffsetY += effectiveHeight
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                        }
                                    }
                                )
                            }
                    )
                }
            }
        }
        }
    }
}

/**
 * Single task card item supporting:
 * - Dedicated drag handle for smooth vertical drag-and-drop reordering
 * - Toggleable checkbox for completion status with strike-through styling
 * - Visual priority badge / completed badge
 * - Elevation & shadow elevation during active drag
 */
@Composable
fun DraggableTaskItem(
    task: TaskEntity,
    isDragging: Boolean,
    dragOffsetY: Float,
    onToggleComplete: (Boolean) -> Unit,
    onDelete: () -> Unit,
    onDragHandle: Modifier = Modifier,
    modifier: Modifier = Modifier
) {
    val isDone = task.isCompleted

    Card(
        modifier = modifier
            .fillMaxWidth()
            .zIndex(if (isDragging) 10f else 1f)
            .graphicsLayer {
                translationY = dragOffsetY
                scaleX = if (isDragging) 1.03f else 1f
                scaleY = if (isDragging) 1.03f else 1f
                shadowElevation = if (isDragging) 12.dp.toPx() else 0f
            }
            .shadow(
                elevation = if (isDragging) 8.dp else 1.dp,
                shape = RoundedCornerShape(12.dp)
            )
            .testTag("draggable_task_card_${task.id}"),
        colors = CardDefaults.cardColors(
            containerColor = when {
                isDragging -> MaterialTheme.colorScheme.surfaceContainerHighest
                isDone -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                else -> MaterialTheme.colorScheme.surfaceContainer
            }
        ),
        border = when {
            isDragging -> BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
            isDone -> BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
            else -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
        },
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Drag Handle
            Box(
                modifier = onDragHandle
                    .padding(end = 4.dp)
                    .size(40.dp)
                    .testTag("task_drag_handle_${task.id}"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.DragHandle,
                    contentDescription = "Drag to reorder task",
                    tint = if (isDragging) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier.size(22.dp)
                )
            }

            // Toggleable Checkbox for completion status
            Checkbox(
                checked = isDone,
                onCheckedChange = { onToggleComplete(it) },
                colors = CheckboxDefaults.colors(
                    checkedColor = MaterialTheme.colorScheme.primary,
                    uncheckedColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    checkmarkColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier.testTag("task_checkbox_${task.id}")
            )

            Spacer(modifier = Modifier.width(6.dp))

            // Task Content
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = task.title,
                        style = MaterialTheme.typography.titleSmall.copy(
                            textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None
                        ),
                        fontWeight = if (isDone) FontWeight.Normal else FontWeight.SemiBold,
                        color = if (isDone) {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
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
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (isDone) 0.5f else 0.85f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Delete action button
            IconButton(
                onClick = onDelete,
                modifier = Modifier
                    .size(36.dp)
                    .testTag("delete_task_btn_${task.id}")
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Delete Task",
                    tint = MaterialTheme.colorScheme.error.copy(alpha = 0.7f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
