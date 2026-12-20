package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.AudioEngineCallbacks
import com.example.audio.DevotionalAudioEngine
import com.example.data.DevotionalRepository
import com.example.data.UserPreferences
import com.example.data.UserPreferencesStore
import com.example.model.AppTab
import com.example.model.AudioMode
import com.example.model.DevotionalCategory
import com.example.model.DevotionalTrack
import com.example.model.PlaybackState
import com.example.model.RepeatMode
import com.example.ui.theme.AppThemeMode
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class BhaktiUiState(
    val currentTab: AppTab = AppTab.HOME,
    val isPlayerExpanded: Boolean = false,
    val selectedCategory: DevotionalCategory = DevotionalCategory.ALL,
    val searchQuery: String = "",
    val allTracks: List<DevotionalTrack> = DevotionalRepository.allTracks,
    val preferences: UserPreferences = UserPreferences(),
    val playback: PlaybackState = PlaybackState(
        activeTrack = DevotionalRepository.allTracks.first()
    ),
    val currentMalaBead: Int = 0,
    val snackbarMessage: String? = null
) {
    val filteredLibraryTracks: List<DevotionalTrack>
        get() = DevotionalRepository.filterTracks(selectedCategory, searchQuery)

    val favoriteTracks: List<DevotionalTrack>
        get() = allTracks.filter { it.id in preferences.favoriteIds }

    val continueTrack: DevotionalTrack?
        get() = preferences.lastTrackId?.let { DevotionalRepository.getTrackById(it) }
}

class BhaktiViewModel(application: Application) : AndroidViewModel(application), AudioEngineCallbacks {

    private val prefsStore = UserPreferencesStore(application.applicationContext)
    private val audioEngine = DevotionalAudioEngine(application.applicationContext, this)

    private val _uiState = MutableStateFlow(
        BhaktiUiState(
            playback = PlaybackState(
                activeTrack = DevotionalRepository.allTracks.first(),
                hasBundledRawAudio = false
            )
        )
    )
    val uiState: StateFlow<BhaktiUiState> = _uiState.asStateFlow()

    private var sleepTimerJob: Job? = null

    init {
        val initialTrack = DevotionalRepository.allTracks.first()
        val hasRaw = audioEngine.resolveBundledRawResId(initialTrack.id) != 0
        _uiState.update { state ->
            state.copy(
                playback = state.playback.copy(
                    hasBundledRawAudio = hasRaw,
                    audioMode = if (hasRaw) AudioMode.REAL_AUDIO else AudioMode.AMBIENT_READING
                )
            )
        }

        viewModelScope.launch {
            prefsStore.preferencesFlow.collect { prefs ->
                _uiState.update { state ->
                    val activeTrack = state.playback.activeTrack
                    val customPair = activeTrack?.let { prefs.customAudioByTrack[it.id] }
                    val bundledExists = activeTrack?.let { audioEngine.resolveBundledRawResId(it.id) != 0 } ?: false
                    state.copy(
                        preferences = prefs,
                        playback = state.playback.copy(
                            speechRate = prefs.speechRate,
                            tanpuraEnabled = prefs.tanpuraEnabled,
                            tanpuraVolume = prefs.tanpuraVolume,
                            bellEnabled = prefs.bellEnabled,
                            hasBundledRawAudio = bundledExists,
                            customAudioUri = customPair?.first ?: state.playback.customAudioUri,
                            customAudioDisplayName = customPair?.second ?: state.playback.customAudioDisplayName
                        )
                    )
                }
            }
        }
    }

    fun selectTab(tab: AppTab) {
        _uiState.update { it.copy(currentTab = tab) }
    }

    fun setCategory(category: DevotionalCategory) {
        _uiState.update { it.copy(selectedCategory = category) }
    }

    fun setSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun openPlayer(track: DevotionalTrack? = null, autoPlay: Boolean = false) {
        val target = track ?: _uiState.value.playback.activeTrack ?: DevotionalRepository.allTracks.first()
        val isSameTrack = _uiState.value.playback.activeTrack?.id == target.id
        val customPair = _uiState.value.preferences.customAudioByTrack[target.id]
        val hasRaw = audioEngine.resolveBundledRawResId(target.id) != 0
        val hasAnyRealAudio = hasRaw || customPair != null

        val startVerse = if (isSameTrack) {
            _uiState.value.playback.currentVerseIndex
        } else if (_uiState.value.preferences.lastTrackId == target.id) {
            _uiState.value.preferences.lastVerseIndex.coerceIn(0, target.verses.lastIndex)
        } else {
            0
        }

        if (!isSameTrack) {
            audioEngine.pause()
            audioEngine.resetAudioSource()
        }

        val nextMode = if (hasAnyRealAudio) AudioMode.REAL_AUDIO else AudioMode.AMBIENT_READING

        _uiState.update { state ->
            state.copy(
                isPlayerExpanded = true,
                playback = state.playback.copy(
                    activeTrack = target,
                    currentVerseIndex = startVerse,
                    isPlaying = if (isSameTrack) state.playback.isPlaying else false,
                    audioMode = nextMode,
                    hasBundledRawAudio = hasRaw,
                    completedRepetitions = if (isSameTrack) state.playback.completedRepetitions else 0,
                    customAudioUri = customPair?.first,
                    customAudioDisplayName = customPair?.second,
                    customAudioPositionMs = if (isSameTrack) state.playback.customAudioPositionMs else 0L,
                    customAudioDurationMs = if (isSameTrack) state.playback.customAudioDurationMs else 0L
                )
            )
        }

        viewModelScope.launch {
            prefsStore.saveLastPlayed(target.id, startVerse)
        }

        if (autoPlay) {
            playVerse(startVerse, ringBell = true)
        }
    }

    fun closePlayer() {
        _uiState.update { it.copy(isPlayerExpanded = false) }
    }

    fun togglePlayPause() {
        val playback = _uiState.value.playback
        val track = playback.activeTrack ?: return
        if (playback.isPlaying) {
            audioEngine.pause()
            _uiState.update { it.copy(playback = it.playback.copy(isPlaying = false)) }
        } else {
            playVerse(playback.currentVerseIndex, ringBell = playback.currentVerseIndex == 0 && playback.audioMode == AudioMode.AMBIENT_READING)
            viewModelScope.launch {
                prefsStore.saveLastPlayed(track.id, playback.currentVerseIndex)
            }
        }
    }

    fun playVerse(index: Int, ringBell: Boolean = false) {
        val playback = _uiState.value.playback
        val track = playback.activeTrack ?: return
        val clamped = index.coerceIn(0, track.verses.lastIndex)

        if (playback.audioMode == AudioMode.REAL_AUDIO && !playback.hasRealAudioSource) {
            _uiState.update {
                it.copy(
                    snackbarMessage = "${track.title} साठी अद्याप मूळ ऑडिओ फाइल जोडलेली नाही. 'MP3 जोडा' वर टॅप करा किंवा 'फक्त वाचन' निवडा."
                )
            }
            return
        }

        _uiState.update {
            it.copy(
                playback = it.playback.copy(
                    currentVerseIndex = clamped,
                    isPlaying = true
                )
            )
        }

        if (ringBell && playback.bellEnabled) {
            audioEngine.playBell(true)
        }

        audioEngine.startPlayback(
            track = track,
            verseIndex = clamped,
            audioMode = playback.audioMode,
            playbackSpeed = playback.speechRate,
            tanpuraEnabled = playback.tanpuraEnabled,
            tanpuraVolume = playback.tanpuraVolume,
            customAudioUri = playback.customAudioUri
        )

        viewModelScope.launch {
            prefsStore.saveLastPlayed(track.id, clamped)
        }
    }

    fun nextVerse() {
        val playback = _uiState.value.playback
        val track = playback.activeTrack ?: return
        if (playback.currentVerseIndex < track.verses.lastIndex) {
            seekToVerse(playback.currentVerseIndex + 1)
        }
    }

    fun previousVerse() {
        val playback = _uiState.value.playback
        if (playback.currentVerseIndex > 0) {
            seekToVerse(playback.currentVerseIndex - 1)
        }
    }

    fun seekToVerse(index: Int) {
        val playback = _uiState.value.playback
        val track = playback.activeTrack ?: return
        val clamped = index.coerceIn(0, track.verses.lastIndex)

        if (playback.audioMode == AudioMode.REAL_AUDIO && playback.customAudioDurationMs > 0L) {
            val ratio = clamped.toFloat() / track.verses.size.coerceAtLeast(1).toFloat()
            val targetMs = (ratio * playback.customAudioDurationMs).toLong()
            audioEngine.seekToMs(targetMs)
            _uiState.update {
                it.copy(
                    playback = it.playback.copy(
                        currentVerseIndex = clamped,
                        customAudioPositionMs = targetMs
                    )
                )
            }
            return
        }

        if (playback.isPlaying && playback.audioMode == AudioMode.AMBIENT_READING) {
            playVerse(clamped)
        } else {
            _uiState.update { it.copy(playback = it.playback.copy(currentVerseIndex = clamped)) }
        }
    }

    fun seekAudioMs(positionMs: Long) {
        val playback = _uiState.value.playback
        audioEngine.seekToMs(positionMs)
        val track = playback.activeTrack
        if (track != null && playback.customAudioDurationMs > 0L) {
            val ratio = (positionMs.toFloat() / playback.customAudioDurationMs.toFloat()).coerceIn(0f, 0.999f)
            val mappedVerse = (ratio * track.verses.size).toInt().coerceIn(0, track.verses.lastIndex)
            _uiState.update {
                it.copy(
                    playback = it.playback.copy(
                        customAudioPositionMs = positionMs,
                        currentVerseIndex = mappedVerse
                    )
                )
            }
        }
    }

    fun cycleRepeatMode() {
        val modes = RepeatMode.entries
        val current = _uiState.value.playback.repeatMode
        val next = modes[(modes.indexOf(current) + 1) % modes.size]
        _uiState.update {
            it.copy(
                playback = it.playback.copy(
                    repeatMode = next,
                    completedRepetitions = 0
                ),
                snackbarMessage = "पुनरावृत्ती: ${next.labelMarathi}"
            )
        }
    }

    fun setAudioMode(mode: AudioMode) {
        val playback = _uiState.value.playback
        if (mode == AudioMode.REAL_AUDIO && !playback.hasRealAudioSource) {
            _uiState.update {
                it.copy(snackbarMessage = "कृपया आधी 'MP3 जोडा' बटनावरून या स्तोत्राची मूळ ऑडिओ फाइल निवडा.")
            }
            return
        }
        audioEngine.pause()
        _uiState.update { it.copy(playback = it.playback.copy(audioMode = mode, isPlaying = false)) }
        if (playback.isPlaying) {
            playVerse(playback.currentVerseIndex)
        } else {
            audioEngine.updateTanpura(playback.tanpuraEnabled, playback.tanpuraVolume, false, mode)
        }
    }

    fun attachCustomAudio(uriString: String, displayName: String) {
        val track = _uiState.value.playback.activeTrack ?: return
        audioEngine.resetAudioSource()
        viewModelScope.launch {
            prefsStore.saveCustomAudioForTrack(track.id, uriString, displayName)
        }
        _uiState.update {
            it.copy(
                playback = it.playback.copy(
                    customAudioUri = uriString,
                    customAudioDisplayName = displayName,
                    audioMode = AudioMode.REAL_AUDIO,
                    customAudioPositionMs = 0L,
                    customAudioDurationMs = 0L
                ),
                snackbarMessage = "मूळ ऑडिओ जोडला गेला: $displayName"
            )
        }
        playVerse(0, ringBell = false)
    }

    fun clearCustomAudio() {
        val track = _uiState.value.playback.activeTrack ?: return
        audioEngine.pause()
        audioEngine.resetAudioSource()
        val hasRaw = audioEngine.resolveBundledRawResId(track.id) != 0
        viewModelScope.launch {
            prefsStore.removeCustomAudioForTrack(track.id)
        }
        _uiState.update {
            it.copy(
                playback = it.playback.copy(
                    isPlaying = false,
                    customAudioUri = null,
                    customAudioDisplayName = null,
                    hasBundledRawAudio = hasRaw,
                    audioMode = if (hasRaw) AudioMode.REAL_AUDIO else AudioMode.AMBIENT_READING,
                    customAudioPositionMs = 0L,
                    customAudioDurationMs = 0L
                ),
                snackbarMessage = "जोडलेला ऑडिओ काढला गेला."
            )
        }
    }

    fun ringTempleBellNow() {
        audioEngine.playBell(true)
    }

    fun toggleFavorite(trackId: String) {
        viewModelScope.launch {
            prefsStore.toggleFavorite(trackId)
        }
    }

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch {
            prefsStore.setThemeMode(mode)
        }
    }

    fun setFontScale(scale: Float) {
        viewModelScope.launch {
            prefsStore.setFontScale(scale)
        }
    }

    fun toggleShowMeaning() {
        val next = !_uiState.value.preferences.showMarathiMeaning
        viewModelScope.launch {
            prefsStore.setShowMeaning(next)
        }
    }

    fun setTanpuraEnabled(enabled: Boolean) {
        val vol = _uiState.value.preferences.tanpuraVolume
        viewModelScope.launch {
            prefsStore.setTanpura(enabled, vol)
        }
        val playback = _uiState.value.playback
        audioEngine.updateTanpura(enabled, vol, playback.isPlaying, playback.audioMode)
    }

    fun setTanpuraVolume(volume: Float) {
        val enabled = _uiState.value.preferences.tanpuraEnabled
        viewModelScope.launch {
            prefsStore.setTanpura(enabled, volume)
        }
        val playback = _uiState.value.playback
        audioEngine.updateTanpura(enabled, volume, playback.isPlaying, playback.audioMode)
    }

    fun setBellEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsStore.setBellEnabled(enabled)
        }
    }

    fun setSpeechRate(rate: Float) {
        viewModelScope.launch {
            prefsStore.setSpeechRate(rate)
        }
        audioEngine.setPlaybackSpeed(rate)
        _uiState.update { it.copy(playback = it.playback.copy(speechRate = rate)) }
    }

    fun setSleepTimer(minutes: Int?) {
        sleepTimerJob?.cancel()
        if (minutes == null) {
            _uiState.update {
                it.copy(
                    playback = it.playback.copy(sleepTimerMinutes = null, sleepTimerRemainingSeconds = null),
                    snackbarMessage = "स्लीप टायमर बंद केला."
                )
            }
            return
        }
        val totalSeconds = minutes * 60
        _uiState.update {
            it.copy(
                playback = it.playback.copy(
                    sleepTimerMinutes = minutes,
                    sleepTimerRemainingSeconds = totalSeconds
                ),
                snackbarMessage = "$minutes मिनिटांचा स्लीप टायमर सुरू."
            )
        }
        sleepTimerJob = viewModelScope.launch {
            var remaining = totalSeconds
            while (isActive && remaining > 0) {
                delay(1000L)
                remaining--
                _uiState.update {
                    it.copy(playback = it.playback.copy(sleepTimerRemainingSeconds = remaining))
                }
            }
            if (remaining <= 0) {
                audioEngine.pause()
                _uiState.update {
                    it.copy(
                        playback = it.playback.copy(
                            isPlaying = false,
                            sleepTimerMinutes = null,
                            sleepTimerRemainingSeconds = null
                        ),
                        snackbarMessage = "स्लीप टायमर पूर्ण झाल्यामुळे पठण शांतपणे थांबवले."
                    )
                }
            }
        }
    }

    fun incrementJaapBead() {
        val target = _uiState.value.preferences.jaapTarget.coerceAtLeast(1)
        val nextBead = (_uiState.value.currentMalaBead + 1) % target
        val completedMala = nextBead == 0
        _uiState.update {
            it.copy(
                currentMalaBead = if (completedMala) target else nextBead,
                snackbarMessage = if (completedMala) "एक जप माळ पूर्ण झाली! जय श्रीराम 🙏" else it.snackbarMessage
            )
        }
        if (completedMala && _uiState.value.preferences.bellEnabled) {
            audioEngine.playBell(true)
        }
        viewModelScope.launch {
            prefsStore.incrementJaap(1)
            if (completedMala) {
                delay(1100L)
                _uiState.update { state ->
                    if (state.currentMalaBead >= target) state.copy(currentMalaBead = 0) else state
                }
            }
        }
    }

    fun resetCurrentMala() {
        _uiState.update { it.copy(currentMalaBead = 0) }
    }

    fun setJaapTarget(target: Int) {
        _uiState.update { it.copy(currentMalaBead = 0) }
        viewModelScope.launch {
            prefsStore.setJaapTarget(target)
        }
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    // AudioEngineCallbacks
    override fun onVerseCompleted(trackId: String, verseIndex: Int) {
        val playback = _uiState.value.playback
        val track = playback.activeTrack ?: return
        if (track.id != trackId || !playback.isPlaying) return

        if (verseIndex < track.verses.lastIndex) {
            playVerse(verseIndex + 1, ringBell = false)
        } else {
            val completed = playback.completedRepetitions + 1
            val target = playback.repeatMode.targetRepeats
            if (playback.bellEnabled) audioEngine.playBell(true)
            viewModelScope.launch { prefsStore.incrementJaap(1) }

            if (completed < target) {
                _uiState.update {
                    it.copy(playback = it.playback.copy(completedRepetitions = completed))
                }
                playVerse(0, ringBell = false)
            } else {
                audioEngine.pause()
                _uiState.update {
                    it.copy(
                        playback = it.playback.copy(
                            isPlaying = false,
                            completedRepetitions = completed,
                            currentVerseIndex = 0
                        ),
                        snackbarMessage = "${track.title} पूर्ण झाले! जय श्रीराम"
                    )
                }
            }
        }
    }

    override fun onAudioProgress(positionMs: Long, durationMs: Long) {
        val playback = _uiState.value.playback
        val track = playback.activeTrack
        val mappedVerse = if (track != null && durationMs > 0L) {
            val ratio = (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 0.999f)
            (ratio * track.verses.size).toInt().coerceIn(0, track.verses.lastIndex)
        } else {
            playback.currentVerseIndex
        }
        _uiState.update {
            it.copy(
                playback = it.playback.copy(
                    customAudioPositionMs = positionMs,
                    customAudioDurationMs = durationMs,
                    currentVerseIndex = mappedVerse
                )
            )
        }
    }

    override fun onAudioCompleted() {
        val playback = _uiState.value.playback
        val track = playback.activeTrack ?: return
        onVerseCompleted(track.id, track.verses.lastIndex)
    }

    override fun onPlaybackError(message: String) {
        audioEngine.pause()
        _uiState.update {
            it.copy(
                playback = it.playback.copy(isPlaying = false),
                snackbarMessage = message
            )
        }
    }

    override fun onCleared() {
        sleepTimerJob?.cancel()
        audioEngine.release()
        super.onCleared()
    }
}
