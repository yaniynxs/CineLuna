package com.example.data.repository

import com.example.data.local.TaskDao
import com.example.data.model.TaskEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

/**
 * Dedicated Repository for managing offline-first Room persistence for Tasks.
 * Abstracts DAO interactions and dispatches database operations on Dispatchers.IO.
 */
class TaskRepository(
    private val taskDao: TaskDao
) {
    val allTasks: Flow<List<TaskEntity>> = taskDao.getAllTasks()
    val pendingTasks: Flow<List<TaskEntity>> = taskDao.getPendingTasks()
    val completedTasks: Flow<List<TaskEntity>> = taskDao.getCompletedTasks()
    val pendingTaskCount: Flow<Int> = taskDao.getPendingTaskCountFlow()

    fun getTaskById(id: Long): Flow<TaskEntity?> = taskDao.getTaskById(id)

    suspend fun getTaskByIdDirect(id: Long): TaskEntity? = withContext(Dispatchers.IO) {
        taskDao.getTaskByIdDirect(id)
    }

    fun getTasksByPriority(priority: Int): Flow<List<TaskEntity>> = taskDao.getTasksByPriority(priority)

    fun getTasksByPriorityLevel(priorityLevel: String): Flow<List<TaskEntity>> = taskDao.getTasksByPriorityLevel(priorityLevel)

    fun getTasksByCategory(category: String): Flow<List<TaskEntity>> = taskDao.getTasksByCategory(category)

    fun searchTasks(query: String): Flow<List<TaskEntity>> = taskDao.searchTasks(query)

    suspend fun insert(task: TaskEntity): Long = withContext(Dispatchers.IO) {
        taskDao.insert(task)
    }

    suspend fun insertTasks(tasks: List<TaskEntity>): List<Long> = withContext(Dispatchers.IO) {
        taskDao.insertTasks(tasks)
    }

    suspend fun insertAll(tasks: List<TaskEntity>): List<Long> = withContext(Dispatchers.IO) {
        taskDao.insertAll(tasks)
    }

    suspend fun update(task: TaskEntity) = withContext(Dispatchers.IO) {
        taskDao.update(task)
    }

    suspend fun updateTasks(tasks: List<TaskEntity>) = withContext(Dispatchers.IO) {
        taskDao.updateTasks(tasks)
    }

    suspend fun delete(task: TaskEntity) = withContext(Dispatchers.IO) {
        taskDao.delete(task)
    }

    suspend fun deleteById(id: Long) = withContext(Dispatchers.IO) {
        taskDao.deleteTaskById(id)
    }

    suspend fun toggleCompleted(id: Long, isCompleted: Boolean) = withContext(Dispatchers.IO) {
        val completedAt = if (isCompleted) System.currentTimeMillis() else null
        taskDao.updateTaskCompletionStatus(id, isCompleted, completedAt)
    }

    suspend fun updateOrder(id: Long, orderIndex: Int) = withContext(Dispatchers.IO) {
        taskDao.updateTaskOrder(id, orderIndex)
    }

    suspend fun deleteCompleted() = withContext(Dispatchers.IO) {
        taskDao.deleteCompletedTasks()
    }

    suspend fun deleteAll() = withContext(Dispatchers.IO) {
        taskDao.deleteAllTasks()
    }

    suspend fun getCount(): Int = withContext(Dispatchers.IO) {
        taskDao.getTaskCount()
    }
}

/**
 * Typealiases for flexible naming matching 'Tasks' entity.
 */
typealias TasksRepository = TaskRepository
