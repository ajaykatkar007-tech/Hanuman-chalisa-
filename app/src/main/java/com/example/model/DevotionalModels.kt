package com.example.model

import androidx.annotation.DrawableRes

enum class DevotionalCategory(val titleMarathi: String) {
    ALL("सर्व"),
    CHALISA("चालीसा"),
    SUNDARKAND("सुंदरकांड व स्तोत्र"),
    AARTI("आरती")
}

enum class VerseType(val labelMarathi: String) {
    MANGAL("मंगलाचरण"),
    DOHA("दोहा"),
    CHAUPAI("चौपाई"),
    SHLOKA("श्लोक"),
    STANZA("कडवे"),
    AARTI("आरती"),
    PHALASHRUTI("फलश्रुति")
}

enum class RepeatMode(val labelMarathi: String, val targetRepeats: Int) {
    ONCE("एकदा", 1),
    LOOP("पुन्हा पुन्हा", Int.MAX_VALUE),
    COUNT_11("११ वेळा", 11),
    COUNT_21("२१ वेळा", 21),
    COUNT_108("१०८ वेळा", 108)
}

enum class AudioMode(val labelMarathi: String) {
    REAL_AUDIO("मूळ ऑडिओ"),
    AMBIENT_READING("फक्त वाचन")
}

enum class AppTab(val route: String) {
    HOME("home"),
    LIBRARY("library"),
    FAVORITES("favorites"),
    SETTINGS("settings")
}

data class DevotionalVerse(
    val index: Int,
    val type: VerseType,
    val sectionTitle: String? = null,
    val text: String,
    val marathiMeaning: String,
    val numberLabel: String? = null,
    val estimatedSeconds: Int = 8
)

data class DevotionalTrack(
    val id: String,
    val title: String,
    val subtitle: String,
    val deity: String,
    val author: String,
    val category: DevotionalCategory,
    @DrawableRes val artworkRes: Int,
    val ttsLanguageTag: String, // "hi-IN" or "mr-IN"
    val estimatedDurationLabel: String,
    val verses: List<DevotionalVerse>,
    val description: String,
    val bestTime: String
)

data class PlaybackState(
    val activeTrack: DevotionalTrack? = null,
    val currentVerseIndex: Int = 0,
    val isPlaying: Boolean = false,
    val isBufferingOrPreparing: Boolean = false,
    val audioMode: AudioMode = AudioMode.REAL_AUDIO,
    val repeatMode: RepeatMode = RepeatMode.ONCE,
    val completedRepetitions: Int = 0,
    val speechRate: Float = 1.0f,
    val tanpuraEnabled: Boolean = false,
    val tanpuraVolume: Float = 0.30f,
    val bellEnabled: Boolean = true,
    val sleepTimerMinutes: Int? = null,
    val sleepTimerRemainingSeconds: Int? = null,
    val hasBundledRawAudio: Boolean = false,
    val customAudioUri: String? = null,
    val customAudioDisplayName: String? = null,
    val customAudioPositionMs: Long = 0L,
    val customAudioDurationMs: Long = 0L
) {
    val hasRealAudioSource: Boolean
        get() = hasBundledRawAudio || !customAudioUri.isNullOrBlank()
}
