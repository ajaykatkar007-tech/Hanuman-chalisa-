package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.util.Log
import com.example.model.AudioMode
import com.example.model.DevotionalTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

interface AudioEngineCallbacks {
    fun onVerseCompleted(trackId: String, verseIndex: Int)
    fun onAudioProgress(positionMs: Long, durationMs: Long)
    fun onAudioCompleted()
    fun onPlaybackError(message: String)
}

/**
 * Pure real-audio MediaPlayer engine (zero robotic TTS/AI voice):
 * 1) Plays bundled audio files placed in res/raw/<track_id>.mp3 (or .m4a/.wav/.ogg) automatically
 * 2) Plays user-selected local MP3/audio files chosen inside the app
 * 3) Supports quiet reading mode with auto-scrolling lyrics & optional Tanpura drone / temple bell
 */
class DevotionalAudioEngine(
    private val context: Context,
    private val callbacks: AudioEngineCallbacks
) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val synthesizer = TanpuraSynthesizer()

    private var mediaPlayer: MediaPlayer? = null
    private var mediaProgressJob: Job? = null
    private var readingTimerJob: Job? = null

    private var currentSourceKey: String? = null
    private var activeTrackId: String? = null
    private var activeVerseIndex: Int = 0

    fun resolveBundledRawResId(trackId: String): Int {
        return context.resources.getIdentifier(trackId, "raw", context.packageName)
    }

    fun playBell(enabled: Boolean) {
        if (enabled) synthesizer.playTempleBell(0.55f)
    }

    fun updateTanpura(
        enabled: Boolean,
        volume: Float,
        isCurrentlyPlaying: Boolean,
        audioMode: AudioMode
    ) {
        synthesizer.setVolume(volume)
        val shouldRunDrone = enabled && isCurrentlyPlaying && audioMode == AudioMode.AMBIENT_READING
        if (shouldRunDrone) {
            synthesizer.startDrone(volume)
        } else {
            synthesizer.stopDrone()
        }
    }

    fun startPlayback(
        track: DevotionalTrack,
        verseIndex: Int,
        audioMode: AudioMode,
        playbackSpeed: Float,
        tanpuraEnabled: Boolean,
        tanpuraVolume: Float,
        customAudioUri: String?
    ) {
        stopReadingTimer()
        activeTrackId = track.id
        activeVerseIndex = verseIndex

        if (audioMode == AudioMode.AMBIENT_READING) {
            pauseMediaPlayer()
            if (tanpuraEnabled) synthesizer.startDrone(tanpuraVolume) else synthesizer.stopDrone()
            startReadingTimer(track, verseIndex, playbackSpeed)
            return
        }

        // Real Audio Mode: prefer user-attached custom file, else bundled res/raw/<track.id>
        synthesizer.stopDrone()
        val rawResId = resolveBundledRawResId(track.id)

        when {
            !customAudioUri.isNullOrBlank() -> {
                startOrResumeUriAudio(customAudioUri, playbackSpeed)
            }
            rawResId != 0 -> {
                startOrResumeRawAudio(track.id, rawResId, playbackSpeed)
            }
            else -> {
                pauseMediaPlayer()
                callbacks.onPlaybackError(
                    "${track.title} साठी ऑडिओ फाइल अद्याप जोडलेली नाही. कृपया 'MP3 जोडा' वर टॅप करून मूळ ऑडिओ निवडा."
                )
            }
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        val player = mediaPlayer ?: return
        applyPlaybackSpeed(player, speed)
    }

    private fun startReadingTimer(track: DevotionalTrack, verseIndex: Int, speed: Float) {
        val verse = track.verses.getOrNull(verseIndex) ?: return
        val durationMs = ((verse.estimatedSeconds * 1000f) / speed.coerceIn(0.6f, 1.6f)).toLong()
        readingTimerJob = scope.launch {
            delay(durationMs)
            if (isActive && activeTrackId == track.id && activeVerseIndex == verseIndex) {
                callbacks.onVerseCompleted(track.id, verseIndex)
            }
        }
    }

    private fun startOrResumeRawAudio(trackId: String, rawResId: Int, speed: Float) {
        val sourceKey = "raw:$trackId"
        try {
            val existing = mediaPlayer
            if (existing != null && currentSourceKey == sourceKey) {
                if (!existing.isPlaying) existing.start()
                applyPlaybackSpeed(existing, speed)
                startMediaProgressLoop()
                return
            }

            releaseMediaPlayer()
            val player = MediaPlayer.create(context.applicationContext, rawResId)
                ?: throw IllegalStateException("Could not create MediaPlayer for raw resource")
            player.apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                setOnCompletionListener { callbacks.onAudioCompleted() }
                setOnErrorListener { _, _, _ ->
                    callbacks.onPlaybackError("ऑडिओ फाइल प्ले होऊ शकली नाही.")
                    true
                }
                applyPlaybackSpeed(this, speed)
                start()
            }
            mediaPlayer = player
            currentSourceKey = sourceKey
            startMediaProgressLoop()
        } catch (e: Exception) {
            Log.e("BhaktiAudio", "Bundled raw audio error", e)
            callbacks.onPlaybackError("अँपमधील ऑडिओ फाइल सुरू करता आली नाही.")
        }
    }

    private fun startOrResumeUriAudio(uriString: String, speed: Float) {
        val sourceKey = "uri:$uriString"
        try {
            val existing = mediaPlayer
            if (existing != null && currentSourceKey == sourceKey) {
                if (!existing.isPlaying) existing.start()
                applyPlaybackSpeed(existing, speed)
                startMediaProgressLoop()
                return
            }

            releaseMediaPlayer()
            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                setDataSource(context.applicationContext, Uri.parse(uriString))
                setOnPreparedListener { mp ->
                    applyPlaybackSpeed(mp, speed)
                    mp.start()
                    startMediaProgressLoop()
                }
                setOnCompletionListener {
                    callbacks.onAudioCompleted()
                }
                setOnErrorListener { _, _, _ ->
                    callbacks.onPlaybackError("निवडलेली ऑडिओ फाइल प्ले होऊ शकली नाही.")
                    true
                }
                prepareAsync()
            }
            mediaPlayer = player
            currentSourceKey = sourceKey
        } catch (e: Exception) {
            Log.e("BhaktiAudio", "Custom audio error", e)
            callbacks.onPlaybackError("ऑडिओ फाइल उघडता आली नाही. कृपया दुसरी फाइल निवडा.")
        }
    }

    private fun applyPlaybackSpeed(player: MediaPlayer, speed: Float) {
        try {
            player.playbackParams = player.playbackParams.setSpeed(speed.coerceIn(0.5f, 1.8f))
        } catch (_: Exception) {
        }
    }

    private fun startMediaProgressLoop() {
        mediaProgressJob?.cancel()
        mediaProgressJob = scope.launch {
            while (isActive) {
                val mp = mediaPlayer
                if (mp != null) {
                    try {
                        val pos = mp.currentPosition.toLong().coerceAtLeast(0L)
                        val dur = mp.duration.toLong().coerceAtLeast(0L)
                        callbacks.onAudioProgress(pos, dur)
                    } catch (_: Exception) {
                    }
                }
                delay(350L)
            }
        }
    }

    fun seekToMs(positionMs: Long) {
        try {
            mediaPlayer?.seekTo(positionMs.toInt().coerceAtLeast(0))
        } catch (_: Exception) {
        }
    }

    private fun pauseMediaPlayer() {
        mediaProgressJob?.cancel()
        mediaProgressJob = null
        try {
            if (mediaPlayer?.isPlaying == true) mediaPlayer?.pause()
        } catch (_: Exception) {
        }
    }

    private fun releaseMediaPlayer() {
        mediaProgressJob?.cancel()
        mediaProgressJob = null
        currentSourceKey = null
        try {
            mediaPlayer?.stop()
        } catch (_: Exception) {
        }
        try {
            mediaPlayer?.release()
        } catch (_: Exception) {
        }
        mediaPlayer = null
    }

    private fun stopReadingTimer() {
        readingTimerJob?.cancel()
        readingTimerJob = null
    }

    fun pause() {
        stopReadingTimer()
        pauseMediaPlayer()
        synthesizer.stopDrone()
    }

    fun resetAudioSource() {
        releaseMediaPlayer()
    }

    fun release() {
        stopReadingTimer()
        releaseMediaPlayer()
        synthesizer.release()
    }
}
