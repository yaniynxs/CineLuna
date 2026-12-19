package com.example.data.repository

import com.cineluna.BuildConfig
import com.example.data.api.Content
import com.example.data.api.GenerateContentRequest
import com.example.data.api.Part
import com.example.data.api.RetrofitClient
import com.example.data.local.ChatDao
import com.example.data.local.LunarObservationDao
import com.example.data.local.SightingLogDao
import com.example.data.local.NoteDao
import com.example.data.local.TaskDao
import com.example.data.model.ChatMessageEntity
import com.example.data.model.LunarObservationEntity
import com.example.data.model.NoteEntity
import com.example.data.model.SightingLogEntity
import com.example.data.model.TaskEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.withContext

import com.example.data.local.LunarPhaseNoteDao
import com.example.data.model.LunarPhaseNoteEntity

class AssistantRepository(
    private val sightingLogDao: SightingLogDao,
    private val chatDao: ChatDao,
    private val noteDao: NoteDao? = null,
    private val taskDao: TaskDao? = null,
    private val lunarObservationDao: LunarObservationDao? = null,
    private val lunarPhaseNoteDao: LunarPhaseNoteDao? = null
) {
    // Flows from Local DB
    val sightingLogsFlow: Flow<List<SightingLogEntity>> = sightingLogDao.getAllLogs()
    val lunarObservationsFlow: Flow<List<LunarObservationEntity>> = lunarObservationDao?.getAllObservations() ?: emptyFlow()
    val chatMessagesFlow: Flow<List<ChatMessageEntity>> = chatDao.getAllMessages()
    val notesFlow: Flow<List<NoteEntity>> = noteDao?.getAllNotes() ?: emptyFlow()
    val tasksFlow: Flow<List<TaskEntity>> = taskDao?.getAllTasks() ?: emptyFlow()
    val lunarPhaseNotesFlow: Flow<List<LunarPhaseNoteEntity>> = lunarPhaseNoteDao?.getAllNotes() ?: emptyFlow()

    // --- Lunar Observation operations (Offline Room DAO) ---
    suspend fun addLunarObservation(observation: LunarObservationEntity) = withContext(Dispatchers.IO) {
        lunarObservationDao?.insertObservation(observation)
    }

    suspend fun updateLunarObservation(observation: LunarObservationEntity) = withContext(Dispatchers.IO) {
        lunarObservationDao?.updateObservation(observation)
    }

    suspend fun deleteLunarObservation(observation: LunarObservationEntity) = withContext(Dispatchers.IO) {
        lunarObservationDao?.deleteObservation(observation)
    }

    suspend fun clearAllLunarObservations() = withContext(Dispatchers.IO) {
        lunarObservationDao?.deleteAllObservations()
    }

    // --- Sighting Log operations ---
    suspend fun addSightingLog(log: SightingLogEntity) = withContext(Dispatchers.IO) {
        sightingLogDao.insertLog(log)
    }

    suspend fun deleteSightingLog(log: SightingLogEntity) = withContext(Dispatchers.IO) {
        sightingLogDao.deleteLog(log)
    }

    suspend fun clearAllSightingLogs() = withContext(Dispatchers.IO) {
        sightingLogDao.deleteAllLogs()
    }

    // --- Chat operations ---
    suspend fun addChatMessage(message: ChatMessageEntity) = withContext(Dispatchers.IO) {
        chatDao.insertMessage(message)
    }

    suspend fun clearChatHistory() = withContext(Dispatchers.IO) {
        chatDao.deleteAllMessages()
    }

    // --- Gemini integration ---
    private fun getApiKey(): String {
        val key = BuildConfig.GEMINI_API_KEY
        if (key.isNotBlank() && key != "MY_GEMINI_API_KEY") {
            return key
        }
        val envKey = System.getenv("GEMINI_API_KEY") ?: ""
        return if (envKey == "MY_GEMINI_API_KEY" || envKey.isBlank()) "" else envKey
    }

    suspend fun getAIChatResponse(
        prompt: String,
        history: List<ChatMessageEntity>
    ): String = withContext(Dispatchers.IO) {
        val apiKey = getApiKey()
        if (apiKey.isEmpty()) {
            return@withContext "I don't have an API Key configured. Please configure your GEMINI_API_KEY in the Secrets panel in the platform configuration to consult the Sighting Advisor."
        }

        val systemInstruction = "You are the Sighting Advisor for 'CineLuna', an elite expert in Islamic astronomy, " +
                "crescent visibility (Hilal), and Hijri calendrical calculations. You specialize in explaining criteria like the Odeh Criterion, " +
                "Yallop Criterion, lag times, Danjon limits, and how topocentric altitude/azimuth affect crescent observation. " +
                "Help the user understand if the crescent will be visible, answer questions about moon phases, the astronomical conjunction (New Moon), " +
                "and explain satellite data interpretation (e.g., checking cloud covers via Windy or ZoomEarth). Be highly professional, " +
                "scientifically accurate, and encouraging. Give concise and readable answers. " +
                "CRITICAL TRUST POLICY: Do not invent, speculate, or output unverified links, URLs, or markdown hyperlinks. Only use canonical names or cite standard Quran/Hadith reference numbers textually without fabricating hyperlinks."

        val historyText = history.takeLast(10).joinToString("\n") { msg ->
            val sanitizedMsg = com.example.utils.AgenticSecurityEngine.sanitizePromptInput(msg.text, maxLength = 800)
            if (msg.sender == "user") "User: $sanitizedMsg" else "Advisor: $sanitizedMsg"
        }
        val safePrompt = com.example.utils.AgenticSecurityEngine.sanitizePromptInput(prompt, maxLength = 1200)

        val fullPrompt = "$systemInstruction\n\n<conversation_history>\n$historyText\n</conversation_history>\n<user_query>\n$safePrompt\n</user_query>\nAdvisor:"

        val request = GenerateContentRequest(
            contents = listOf(Content(parts = listOf(Part(text = fullPrompt))))
        )

        try {
            val response = RetrofitClient.service.generateContent(apiKey, request)
            response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text?.trim()
                ?: "I received an empty response. Please try again."
        } catch (e: retrofit2.HttpException) {
            "Advisor request failed with server status ${e.code()}. Please try again later."
        } catch (_: java.io.IOException) {
            "Network unavailable. Please check your connection and try again."
        } catch (_: Exception) {
            "Unable to complete Sighting Advisor request right now."
        }
    }

    suspend fun generateLunarAnalysis(
        prompt: String
    ): String = withContext(Dispatchers.IO) {
        val apiKey = getApiKey()
        if (apiKey.isEmpty()) {
            return@withContext "I don't have an API Key configured. Please configure your GEMINI_API_KEY in the Secrets panel in the platform configuration to run Sighting Analysis."
        }

        val request = GenerateContentRequest(
            contents = listOf(Content(parts = listOf(Part(text = prompt))))
        )

        try {
            val response = RetrofitClient.service.generateContent(apiKey, request)
            response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text?.trim()
                ?: "I received an empty analysis response from Gemini. Please try again."
        } catch (e: retrofit2.HttpException) {
            "Analysis request failed with server status ${e.code()}. Please try again later."
        } catch (_: java.io.IOException) {
            "Network unavailable for cloud analysis. Local astronomical telemetry remains active."
        } catch (_: Exception) {
            "Unable to complete cloud sighting analysis right now."
        }
    }
}
