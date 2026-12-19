package com.example.utils

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import java.io.File

/**
 * Helper class for recording audio segments directly to local storage
 * and playing back recorded voice notes.
 */
class AudioRecorderManager(private val context: Context) {

    private var mediaRecorder: MediaRecorder? = null
    private var mediaPlayer: MediaPlayer? = null
    private var currentOutputFile: File? = null
    private var startTimeMs: Long = 0L

    var isRecording: Boolean = false
        private set

    var isPlaying: Boolean = false
        private set

    fun isPathWithinAppStorage(filePath: String): Boolean {
        return try {
            val baseDir = context.filesDir.canonicalFile
            val target = File(filePath).canonicalFile
            val basePath = baseDir.path + File.separator
            target.path.startsWith(basePath)
        } catch (_: Exception) {
            false
        }
    }

    fun startRecording(): File? {
        stopRecording()
        stopPlaying()

        val hasRecordPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasRecordPerm) {
            Log.w("AudioRecorderManager", "Cannot start recording without RECORD_AUDIO permission")
            return null
        }

        var createdFile: File? = null
        try {
            val audioDir = File(context.filesDir, "audio_notes").apply {
                if (!exists()) mkdirs()
            }
            val fileName = "voice_note_${System.currentTimeMillis()}.m4a"
            val file = File(audioDir, fileName)
            createdFile = file
            currentOutputFile = file

            mediaRecorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setOutputFile(file.absolutePath)
                prepare()
                start()
            }

            isRecording = true
            startTimeMs = System.currentTimeMillis()
            return file
        } catch (e: Exception) {
            Log.e("AudioRecorderManager", "Error starting audio recorder", e)
            try {
                mediaRecorder?.release()
            } catch (_: Exception) {}
            mediaRecorder = null
            isRecording = false
            currentOutputFile = null
            try {
                createdFile?.takeIf { it.exists() && it.length() == 0L }?.delete()
            } catch (_: Exception) {}
            return null
        }
    }

    fun stopRecording(): RecordingResult? {
        if (!isRecording) return null
        val durationMs = System.currentTimeMillis() - startTimeMs
        val file = currentOutputFile

        try {
            mediaRecorder?.apply {
                stop()
                release()
            }
        } catch (e: Exception) {
            Log.e("AudioRecorderManager", "Error stopping audio recorder", e)
        } finally {
            mediaRecorder = null
            isRecording = false
        }

        return if (file != null && file.exists() && file.length() > 0L) {
            RecordingResult(
                file = file,
                filePath = file.absolutePath,
                durationMs = durationMs
            )
        } else {
            null
        }
    }

    fun startPlayback(filePath: String, onCompletion: () -> Unit = {}) {
        stopPlaying()
        if (!isPathWithinAppStorage(filePath)) {
            Log.w("AudioRecorderManager", "Blocked audio playback outside app private storage")
            return
        }
        val file = File(filePath)
        if (!file.exists() || !file.isFile) return

        try {
            mediaPlayer = MediaPlayer().apply {
                setDataSource(file.canonicalPath)
                prepare()
                setOnCompletionListener { mp ->
                    try {
                        mp.release()
                    } catch (_: Exception) {}
                    if (mediaPlayer === mp) {
                        mediaPlayer = null
                        this@AudioRecorderManager.isPlaying = false
                    }
                    onCompletion()
                }
                start()
            }
            this@AudioRecorderManager.isPlaying = true
        } catch (e: Exception) {
            Log.e("AudioRecorderManager", "Error playing audio file", e)
            stopPlaying()
        }
    }

    fun stopPlaying() {
        try {
            mediaPlayer?.apply {
                if (this@AudioRecorderManager.isPlaying) {
                    stop()
                }
                release()
            }
        } catch (e: Exception) {
            Log.e("AudioRecorderManager", "Error stopping player", e)
        } finally {
            mediaPlayer = null
            this@AudioRecorderManager.isPlaying = false
        }
    }

    data class RecordingResult(
        val file: File,
        val filePath: String,
        val durationMs: Long
    )
}
