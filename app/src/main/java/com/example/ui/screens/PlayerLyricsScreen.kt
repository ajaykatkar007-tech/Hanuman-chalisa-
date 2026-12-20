package com.example.ui.screens

import android.content.Intent
import android.provider.OpenableColumns
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.TextDecrease
import androidx.compose.material.icons.rounded.TextIncrease
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AudioMode
import com.example.model.DevotionalVerse
import com.example.model.RepeatMode
import com.example.ui.components.LiveWaveformIndicator
import com.example.ui.components.formatTimeMs
import com.example.ui.theme.DevanagariDisplayFont
import com.example.ui.theme.GlowGold
import com.example.viewmodel.BhaktiUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerLyricsScreen(
    uiState: BhaktiUiState,
    onClose: () -> Unit,
    onTogglePlay: () -> Unit,
    onNextVerse: () -> Unit,
    onPrevVerse: () -> Unit,
    onSeekVerse: (Int) -> Unit,
    onSeekCustomAudio: (Long) -> Unit,
    onCycleRepeat: () -> Unit,
    onAudioModeSelected: (AudioMode) -> Unit,
    onAttachCustomAudio: (String, String) -> Unit,
    onClearCustomAudio: () -> Unit,
    onToggleFavorite: (String) -> Unit,
    onFontScaleChange: (Float) -> Unit,
    onToggleMeaning: () -> Unit,
    onRingBell: () -> Unit,
    onTanpuraEnabledChange: (Boolean) -> Unit,
    onTanpuraVolumeChange: (Float) -> Unit,
    onBellEnabledChange: (Boolean) -> Unit,
    onSpeechRateChange: (Float) -> Unit,
    onSetSleepTimer: (Int?) -> Unit
) {
    BackHandler(onBack = onClose)

    val context = LocalContext.current
    val playback = uiState.playback
    val track = playback.activeTrack ?: return
    val prefs = uiState.preferences
    val isFavorite = track.id in prefs.favoriteIds

    var showAudioSheet by remember { mutableStateOf(false) }
    var showSleepSheet by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()

    // Smooth auto-scroll to keep active verse comfortably centered
    LaunchedEffect(playback.currentVerseIndex, track.id) {
        if (track.verses.isNotEmpty()) {
            val targetItem = (playback.currentVerseIndex + 1).coerceIn(0, track.verses.size)
            listState.animateScrollToItem(
                index = targetItem,
                scrollOffset = -120
            )
        }
    }

    // Zero-permission Android document picker for user's own MP3/audio recording
    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {
            }
            var fileName = "निज ऑडिओ"
            try {
                context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (cursor.moveToFirst() && nameIdx >= 0) {
                        fileName = cursor.getString(nameIdx) ?: fileName
                    }
                }
            } catch (_: Exception) {
            }
            onAttachCustomAudio(uri.toString(), fileName)
        }
    }

    fun shareCurrentTrackOrVerse() {
        val verse = track.verses.getOrNull(playback.currentVerseIndex)
        val shareText = buildString {
            append("🙏 ${track.title} 🙏\n\n")
            if (verse != null) {
                append(verse.text)
                append("\n\nअर्थ: ${verse.marathiMeaning}\n\n")
            }
            append("— भक्तिनाद अँपमधून शेअर केले")
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        context.startActivity(Intent.createChooser(intent, "लिरिक्स शेअर करा"))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.surfaceContainerLow
                    )
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
        ) {
            // Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("player_close_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "मागे जा",
                        modifier = Modifier.size(30.dp)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = DevanagariDisplayFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 19.sp
                        ),
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = track.author,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = { onToggleFavorite(track.id) },
                    modifier = Modifier.testTag("player_favorite_btn")
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = "आवडत्यांत जोडा",
                        tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                IconButton(
                    onClick = { shareCurrentTrackOrVerse() },
                    modifier = Modifier.testTag("player_share_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = "शेअर करा",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Reader & Mode Quick Toolbar
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                item {
                    FilterChip(
                        selected = playback.audioMode == AudioMode.REAL_AUDIO,
                        onClick = {
                            if (!playback.hasRealAudioSource) {
                                audioPickerLauncher.launch(arrayOf("audio/*"))
                            } else {
                                onAudioModeSelected(AudioMode.REAL_AUDIO)
                            }
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.MusicNote,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = {
                            Text(if (playback.hasRealAudioSource) "मूळ ऑडिओ" else "MP3 जोडा")
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier.testTag("mode_real_audio_chip")
                    )
                }
                item {
                    FilterChip(
                        selected = playback.audioMode == AudioMode.AMBIENT_READING,
                        onClick = { onAudioModeSelected(AudioMode.AMBIENT_READING) },
                        label = { Text("फक्त वाचन") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier.testTag("mode_ambient_chip")
                    )
                }
                item {
                    FilterChip(
                        selected = prefs.showMarathiMeaning,
                        onClick = onToggleMeaning,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Translate,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text("अर्थ") },
                        modifier = Modifier.testTag("toggle_meaning_chip")
                    )
                }
            }

            // Friendly banner when no real MP3 audio file is attached yet for this track
            AnimatedVisibility(visible = !playback.hasRealAudioSource) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .clickable { audioPickerLauncher.launch(arrayOf("audio/*")) }
                        .testTag("attach_real_audio_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AudioFile,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "मूळ ऑडिओ फाइल अद्याप जोडलेली नाही",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = "येथे टॅप करून तुमची MP3 फाइल निवडा",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                )
                            }
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.primary,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = "निवडा",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            // Synchronized Lyrics List
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header artwork card inside scrolling lyrics
                item(key = "header_art") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(148.dp)
                            .clip(RoundedCornerShape(24.dp))
                    ) {
                        Image(
                            painter = painterResource(id = track.artworkRes),
                            contentDescription = track.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(Color(0xD9300E00), Color(0x885C1E00), Color(0x33000000))
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    color = Color.Black.copy(alpha = 0.42f),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text(
                                        text = "${track.deity} • ${track.verses.size} पदे",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = GlowGold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                LiveWaveformIndicator(
                                    isPlaying = playback.isPlaying,
                                    tint = GlowGold
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Bottom
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = track.bestTime,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFFFFDEC2),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (playback.repeatMode != RepeatMode.ONCE) {
                                        val countText = if (playback.repeatMode == RepeatMode.LOOP) {
                                            "पुनरावृत्ती सुरू (${playback.completedRepetitions})"
                                        } else {
                                            "जप: ${playback.completedRepetitions} / ${playback.repeatMode.targetRepeats}"
                                        }
                                        Text(
                                            text = countText,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = GlowGold,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                // Quick font decrease/increase & bell controls
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Surface(
                                        color = Color.Black.copy(alpha = 0.38f),
                                        shape = CircleShape
                                    ) {
                                        IconButton(
                                            onClick = { onFontScaleChange(prefs.lyricsFontScale - 0.1f) },
                                            modifier = Modifier.testTag("player_font_minus")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.TextDecrease,
                                                contentDescription = "अक्षरे लहान करा",
                                                tint = Color.White,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    Surface(
                                        color = Color.Black.copy(alpha = 0.38f),
                                        shape = CircleShape
                                    ) {
                                        IconButton(
                                            onClick = { onFontScaleChange(prefs.lyricsFontScale + 0.1f) },
                                            modifier = Modifier.testTag("player_font_plus")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.TextIncrease,
                                                contentDescription = "अक्षरे मोठी करा",
                                                tint = Color.White,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    Surface(
                                        color = Color.Black.copy(alpha = 0.38f),
                                        shape = CircleShape
                                    ) {
                                        IconButton(
                                            onClick = onRingBell,
                                            modifier = Modifier.testTag("player_bell_btn")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.NotificationsActive,
                                                contentDescription = "घंटा वाजवा",
                                                tint = GlowGold,
                                                modifier = Modifier.size(19.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Verses
                itemsIndexed(
                    items = track.verses,
                    key = { idx, _ -> "${track.id}_$idx" }
                ) { idx, verse ->
                    val isActive = idx == playback.currentVerseIndex
                    VerseCardItem(
                        verse = verse,
                        isActive = isActive,
                        isPlaying = isActive && playback.isPlaying,
                        fontScale = prefs.lyricsFontScale,
                        showMeaning = prefs.showMarathiMeaning,
                        onClick = { onSeekVerse(idx) }
                    )
                }

                item { Spacer(modifier = Modifier.height(12.dp)) }
            }

            // Bottom Transport Console
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                tonalElevation = 8.dp,
                shadowElevation = 10.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp)
                ) {
                    // Progress slider (handles real MP3 duration OR verse-by-verse scrubbing)
                    if (playback.audioMode == AudioMode.REAL_AUDIO && playback.customAudioDurationMs > 0L) {
                        Slider(
                            value = playback.customAudioPositionMs.toFloat()
                                .coerceIn(0f, playback.customAudioDurationMs.toFloat()),
                            onValueChange = { onSeekCustomAudio(it.toLong()) },
                            valueRange = 0f..playback.customAudioDurationMs.toFloat(),
                            colors = SliderDefaults.colors(
                                thumbColor = MaterialTheme.colorScheme.primary,
                                activeTrackColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier.testTag("player_progress_slider")
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = formatTimeMs(playback.customAudioPositionMs),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = playback.customAudioDisplayName ?: "मूळ ऑडिओ",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 8.dp)
                            )
                            Text(
                                text = formatTimeMs(playback.customAudioDurationMs),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        val maxIdx = (track.verses.size - 1).coerceAtLeast(1)
                        Slider(
                            value = playback.currentVerseIndex.toFloat().coerceIn(0f, maxIdx.toFloat()),
                            onValueChange = { onSeekVerse(it.toInt()) },
                            valueRange = 0f..maxIdx.toFloat(),
                            colors = SliderDefaults.colors(
                                thumbColor = MaterialTheme.colorScheme.primary,
                                activeTrackColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier.testTag("player_progress_slider")
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "पद ${playback.currentVerseIndex + 1} / ${track.verses.size}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = playback.repeatMode.labelMarathi,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = playback.sleepTimerRemainingSeconds?.let {
                                    "टायमर ${formatTimeMs(it * 1000L)}"
                                } ?: "${(playback.speechRate * 100).toInt()}% गती",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Main transport buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onCycleRepeat,
                            modifier = Modifier.testTag("player_repeat_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Repeat,
                                contentDescription = "पुनरावृत्ती बदला",
                                tint = if (playback.repeatMode != RepeatMode.ONCE) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }

                        IconButton(
                            onClick = onPrevVerse,
                            enabled = playback.currentVerseIndex > 0,
                            modifier = Modifier.testTag("player_prev_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SkipPrevious,
                                contentDescription = "मागील पद",
                                modifier = Modifier.size(34.dp)
                            )
                        }

                        // Large glowing Play/Pause button
                        Surface(
                            onClick = onTogglePlay,
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            shadowElevation = 6.dp,
                            modifier = Modifier
                                .size(66.dp)
                                .testTag("player_play_pause_btn")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (playback.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                    contentDescription = if (playback.isPlaying) "थांबवा" else "सुरू करा",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(36.dp)
                                )
                            }
                        }

                        IconButton(
                            onClick = onNextVerse,
                            enabled = playback.currentVerseIndex < track.verses.lastIndex,
                            modifier = Modifier.testTag("player_next_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SkipNext,
                                contentDescription = "पुढील पद",
                                modifier = Modifier.size(34.dp)
                            )
                        }

                        IconButton(
                            onClick = { showSleepSheet = true },
                            modifier = Modifier.testTag("player_sleep_timer_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bedtime,
                                contentDescription = "स्लीप टायमर",
                                tint = if (playback.sleepTimerMinutes != null) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }

                    // Bottom utility row: Tanpura mixer & Custom MP3
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = { showAudioSheet = true },
                            modifier = Modifier.testTag("player_audio_mixer_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("तंबोरा व गती")
                        }

                        TextButton(
                            onClick = { audioPickerLauncher.launch(arrayOf("audio/*")) },
                            modifier = Modifier.testTag("player_attach_mp3_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AudioFile,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (playback.customAudioUri == null) "निज MP3 जोडा" else "MP3 बदला")
                        }
                    }
                }
            }
        }
    }

    // Audio Mixer Bottom Sheet
    if (showAudioSheet) {
        ModalBottomSheet(
            onDismissRequest = { showAudioSheet = false },
            sheetState = rememberModalBottomSheetState()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 22.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "नाद व पठण सेटिंग्ज",
                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = DevanagariDisplayFont)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("तंबोरा नाद", style = MaterialTheme.typography.bodyLarge)
                    }
                    Switch(checked = prefs.tanpuraEnabled, onCheckedChange = onTanpuraEnabledChange)
                }

                if (prefs.tanpuraEnabled) {
                    Slider(
                        value = prefs.tanpuraVolume,
                        onValueChange = onTanpuraVolumeChange,
                        valueRange = 0.05f..1.0f
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("मंदिर घंटा नाद", style = MaterialTheme.typography.bodyLarge)
                    }
                    Switch(checked = prefs.bellEnabled, onCheckedChange = onBellEnabledChange)
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("पठणाची गती", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(0.75f to "संथ", 0.90f to "मध्यम", 1.05f to "सामान्य", 1.25f to "जलद").forEach { (r, label) ->
                            FilterChip(
                                selected = kotlin.math.abs(prefs.speechRate - r) < 0.05f,
                                onClick = { onSpeechRateChange(r) },
                                label = { Text(label) }
                            )
                        }
                    }
                }

                if (!playback.customAudioUri.isNullOrBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = playback.customAudioDisplayName ?: "जोडलेला ऑडिओ",
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = {
                                onClearCustomAudio()
                                showAudioSheet = false
                            }) {
                                Icon(Icons.Rounded.Close, contentDescription = "ऑडिओ काढा")
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }

    // Sleep Timer Sheet
    if (showSleepSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSleepSheet = false },
            sheetState = rememberModalBottomSheetState()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 22.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "स्लीप टायमर",
                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = DevanagariDisplayFont)
                )
                Text(
                    text = "निवडलेल्या वेळेनंतर पठण व तंबोरा शांतपणे बंद होईल.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    listOf(null to "बंद", 10 to "१० मि.", 20 to "२० मि.", 30 to "३० मि.").forEach { (min, label) ->
                        FilterChip(
                            selected = playback.sleepTimerMinutes == min,
                            onClick = {
                                onSetSleepTimer(min)
                                showSleepSheet = false
                            },
                            label = { Text(label) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }
        }
    }
}

@Composable
private fun VerseCardItem(
    verse: DevotionalVerse,
    isActive: Boolean,
    isPlaying: Boolean,
    fontScale: Float,
    showMeaning: Boolean,
    onClick: () -> Unit
) {
    val bgColor by animateColorAsState(
        targetValue = if (isActive) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLowest
        },
        animationSpec = tween(260),
        label = "verseBg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
        animationSpec = tween(260),
        label = "verseBorder"
    )

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (!verse.sectionTitle.isNullOrBlank()) {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.padding(top = 6.dp)
            ) {
                Text(
                    text = verse.sectionTitle,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                )
            }
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .clickable(onClick = onClick)
                .testTag("verse_card_${verse.index}"),
            shape = RoundedCornerShape(20.dp),
            color = bgColor,
            border = BorderStroke(if (isActive) 1.6.dp else 0.8.dp, borderColor),
            tonalElevation = if (isActive) 4.dp else 0.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 15.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = buildString {
                            append(verse.type.labelMarathi)
                            if (!verse.numberLabel.isNullOrBlank()) append(" • ${verse.numberLabel}")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (isActive) {
                        LiveWaveformIndicator(
                            isPlaying = isPlaying,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = verse.text,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = DevanagariDisplayFont,
                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
                        fontSize = (20.5f * fontScale).sp,
                        lineHeight = (33f * fontScale).sp
                    ),
                    color = if (isActive) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    textAlign = TextAlign.Center
                )

                AnimatedVisibility(visible = showMeaning) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(borderColor.copy(alpha = 0.4f))
                        )
                        Spacer(modifier = Modifier.height(9.dp))
                        Text(
                            text = "अर्थ: ${verse.marathiMeaning}",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = (13.8f * fontScale.coerceAtMost(1.25f)).sp,
                                lineHeight = (21.5f * fontScale.coerceAtMost(1.25f)).sp
                            ),
                            color = if (isActive) {
                                MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.88f)
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}
