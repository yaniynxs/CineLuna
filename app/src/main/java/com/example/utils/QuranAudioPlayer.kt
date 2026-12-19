package com.example.utils

import android.media.AudioAttributes
import android.media.MediaPlayer
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

object QuranAudioPlayer {
    private const val TAG = "QuranAudioPlayer"
    private var mediaPlayer: MediaPlayer? = null
    
    private val _currentPlayingUrl = MutableStateFlow<String?>(null)
    val currentPlayingUrl: StateFlow<String?> = _currentPlayingUrl.asStateFlow()

    private val _playbackState = MutableStateFlow<PlaybackState>(PlaybackState.Idle)
    val playbackState: StateFlow<PlaybackState> = _playbackState.asStateFlow()

    sealed class PlaybackState {
        data object Idle : PlaybackState()
        data object Loading : PlaybackState()
        data object Playing : PlaybackState()
        data class Error(val message: String) : PlaybackState()
    }

    fun getAudioUrlForRef(ref: String): String? {
        try {
            val cleanRef = ref.trim()
            val lastSpaceIndex = cleanRef.lastIndexOf(' ')
            if (lastSpaceIndex == -1) return null
            val numbersPart = cleanRef.substring(lastSpaceIndex + 1) // e.g. "9:36" or "2:185"
            val parts = numbersPart.split(':')
            if (parts.size != 2) return null
            val surahNum = parts[0].toIntOrNull()?.takeIf { it in 1..114 } ?: return null
            val ayahNum = parts[1].toIntOrNull()?.takeIf { it in 1..286 } ?: return null
            
            val surahPadded = String.format(Locale.US, "%03d", surahNum)
            val ayahPadded = String.format(Locale.US, "%03d", ayahNum)
            return "https://everyayah.com/data/Saood_ash-Shuraym_128kbps/$surahPadded$ayahPadded.mp3"
        } catch (_: Exception) {
            return null
        }
    }

    @Synchronized
    fun play(url: String) {
        if (!SafeBrowsingEngine.isApprovedTrustedSource(url)) {
            Log.w(TAG, "Blocked playback from untrusted or non-HTTPS audio URL")
            _playbackState.value = PlaybackState.Error("Blocked untrusted audio source")
            return
        }
        try {
            // If already playing this url, toggle stop
            if (_currentPlayingUrl.value == url && _playbackState.value == PlaybackState.Playing) {
                stop()
                return
            }

            stop()
            _currentPlayingUrl.value = url
            _playbackState.value = PlaybackState.Loading

            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )
                setDataSource(url)
                setOnPreparedListener {
                    _playbackState.value = PlaybackState.Playing
                    it.start()
                }
                setOnCompletionListener {
                    _playbackState.value = PlaybackState.Idle
                    _currentPlayingUrl.value = null
                    stop()
                }
                setOnErrorListener { _, what, extra ->
                    Log.e(TAG, "MediaPlayer error what=$what extra=$extra")
                    _playbackState.value = PlaybackState.Error("Failed to play audio")
                    _currentPlayingUrl.value = null
                    stop()
                    true
                }
            }
            mediaPlayer = player
            player.prepareAsync()
        } catch (e: Exception) {
            Log.e(TAG, "Error playing audio", e)
            _playbackState.value = PlaybackState.Error(e.localizedMessage ?: "Unknown error")
            _currentPlayingUrl.value = null
            stop()
        }
    }

    fun stop() {
        try {
            mediaPlayer?.let {
                if (it.isPlaying) {
                    it.stop()
                }
                it.reset()
                it.release()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error stopping player", e)
        } finally {
            mediaPlayer = null
            _playbackState.value = PlaybackState.Idle
            _currentPlayingUrl.value = null
        }
    }
}
