package com.example.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Priority levels for task items stored in the Room database offline.
 * Supports Low, Medium, High levels with numerical rankings and color-coded UI mapping.
 */
enum class TaskPriority(val level: Int, val label: String) {
    LOW(0, "Low"),
    MEDIUM(1, "Medium"),
    HIGH(2, "High");

    companion object {
        fun fromLevel(level: Int): TaskPriority = when (level) {
            0 -> LOW
            2 -> HIGH
            else -> MEDIUM
        }

        fun fromString(value: String?): TaskPriority = entries.firstOrNull {
            it.name.equals(value, ignoreCase = true) || it.label.equals(value, ignoreCase = true)
        } ?: MEDIUM
    }
}

/**
 * Room database entity representing a task item stored offline.
 * Includes priority field (numeric priority and string priorityLevel: Low, Medium, High).
 */
@Entity(
    tableName = "tasks",
    indices = [
        Index(value = ["isCompleted"]),
        Index(value = ["orderIndex"]),
        Index(value = ["priority"]),
        Index(value = ["priorityLevel"]),
        Index(value = ["timestamp"]),
        Index(value = ["dueDate"]),
        Index(value = ["category"])
    ]
)
data class TaskEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val description: String = "",
    val isCompleted: Boolean = false,
    val dueDate: Long? = null,
    val priority: Int = 1, // 0 = Low, 1 = Medium, 2 = High
    val priorityLevel: String = when (priority) {
        0 -> "Low"
        2 -> "High"
        else -> "Medium"
    },
    val timestamp: Long = System.currentTimeMillis(),
    val orderIndex: Int = 0,
    val category: String = "General",
    val tags: String = "",
    val completedAt: Long? = null
) {
    /**
     * Resolves the strongly-typed [TaskPriority] enum based on either
     * the [priorityLevel] string or fallback [priority] integer.
     */
    val taskPriority: TaskPriority
        get() = when {
            priorityLevel.equals("Low", ignoreCase = true) || priority == 0 -> TaskPriority.LOW
            priorityLevel.equals("High", ignoreCase = true) || priority == 2 -> TaskPriority.HIGH
            else -> TaskPriority.MEDIUM
        }

    /**
     * Convenience copy helper that keeps both [priority] and [priorityLevel] synchronized.
     */
    fun withPriority(newPriority: Int): TaskEntity {
        val level = when (newPriority) {
            0 -> "Low"
            2 -> "High"
            else -> "Medium"
        }
        return copy(priority = newPriority, priorityLevel = level)
    }

    /**
     * Convenience copy helper for strongly-typed [TaskPriority].
     */
    fun withPriority(priorityEnum: TaskPriority): TaskEntity {
        return copy(priority = priorityEnum.level, priorityLevel = priorityEnum.label)
    }
}

/**
 * Typealiases providing flexible class names for 'Tasks' / 'Task' Room entity.
 */
typealias Tasks = TaskEntity
typealias Task = TaskEntity
typealias TasksEntity = TaskEntity

