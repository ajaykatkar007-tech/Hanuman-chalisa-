package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.AppTab
import com.example.ui.components.MiniPlayerBar
import com.example.ui.screens.FavoritesAndJaapScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.PlayerLyricsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.BhaktiNaadTheme
import com.example.viewmodel.BhaktiViewModel

private data class NavDestination(
    val tab: AppTab,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val navDestinations = listOf(
    NavDestination(AppTab.HOME, "मुख्य", Icons.Filled.Home, Icons.Outlined.Home),
    NavDestination(AppTab.LIBRARY, "संग्रह", Icons.Filled.LibraryMusic, Icons.Outlined.LibraryMusic),
    NavDestination(AppTab.FAVORITES, "आवडते", Icons.Filled.Favorite, Icons.Outlined.FavoriteBorder),
    NavDestination(AppTab.SETTINGS, "सेटिंग्ज", Icons.Filled.Settings, Icons.Outlined.Settings)
)

@Composable
fun BhaktiNaadApp(viewModel: BhaktiViewModel = viewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.snackbarMessage) {
        val msg = uiState.snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    BhaktiNaadTheme(themeMode = uiState.preferences.themeMode) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavigationRail = maxWidth >= 600.dp

            // Handle back press on secondary tabs to return smoothly to Home
            if (!uiState.isPlayerExpanded && uiState.currentTab != AppTab.HOME) {
                BackHandler { viewModel.selectTab(AppTab.HOME) }
            }

            Box(modifier = Modifier.fillMaxSize()) {
                Scaffold(
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    bottomBar = {
                        if (!useNavigationRail) {
                            Column(
                                modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                            ) {
                                if (uiState.playback.activeTrack != null) {
                                    MiniPlayerBar(
                                        playback = uiState.playback,
                                        onOpenPlayer = { viewModel.openPlayer(autoPlay = false) },
                                        onTogglePlay = { viewModel.togglePlayPause() },
                                        onNextVerse = { viewModel.nextVerse() }
                                    )
                                }
                                NavigationBar(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                    tonalElevation = 4.dp,
                                    windowInsets = WindowInsets(0, 0, 0, 0)
                                ) {
                                    navDestinations.forEach { dest ->
                                        val selected = uiState.currentTab == dest.tab
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = { viewModel.selectTab(dest.tab) },
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                    contentDescription = dest.label
                                                )
                                            },
                                            label = {
                                                Text(
                                                    text = dest.label,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    maxLines = 1
                                                )
                                            },
                                            colors = NavigationBarItemDefaults.colors(
                                                selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                                indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                            ),
                                            modifier = Modifier.testTag("nav_tab_${dest.tab.route}")
                                        )
                                    }
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Row(modifier = Modifier.fillMaxSize()) {
                        if (useNavigationRail) {
                            NavigationRail(
                                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.fillMaxHeight()
                            ) {
                                navDestinations.forEach { dest ->
                                    val selected = uiState.currentTab == dest.tab
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { viewModel.selectTab(dest.tab) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = dest.label
                                            )
                                        },
                                        label = { Text(dest.label) },
                                        modifier = Modifier.testTag("rail_tab_${dest.tab.route}")
                                    )
                                }
                            }
                        }

                        Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                            Crossfade(
                                targetState = uiState.currentTab,
                                animationSpec = tween(220),
                                label = "tabCrossfade"
                            ) { tab ->
                                val screenPadding = if (useNavigationRail) {
                                    PaddingValues(
                                        top = innerPadding.calculateTopPadding(),
                                        bottom = innerPadding.calculateBottomPadding() + 72.dp
                                    )
                                } else {
                                    innerPadding
                                }

                                when (tab) {
                                    AppTab.HOME -> HomeScreen(
                                        uiState = uiState,
                                        onOpenTrack = { track, autoPlay -> viewModel.openPlayer(track, autoPlay) },
                                        onPlayPauseTrack = { track ->
                                            if (uiState.playback.activeTrack?.id == track.id) {
                                                viewModel.togglePlayPause()
                                            } else {
                                                viewModel.openPlayer(track, autoPlay = true)
                                            }
                                        },
                                        onToggleFavorite = viewModel::toggleFavorite,
                                        onRingBell = viewModel::ringTempleBellNow,
                                        onGoToJaap = { viewModel.selectTab(AppTab.FAVORITES) },
                                        onGoToLibrary = { viewModel.selectTab(AppTab.LIBRARY) },
                                        contentPadding = screenPadding
                                    )

                                    AppTab.LIBRARY -> LibraryScreen(
                                        uiState = uiState,
                                        onCategorySelected = viewModel::setCategory,
                                        onSearchQueryChange = viewModel::setSearchQuery,
                                        onOpenTrack = { track, autoPlay -> viewModel.openPlayer(track, autoPlay) },
                                        onPlayPauseTrack = { track ->
                                            if (uiState.playback.activeTrack?.id == track.id) {
                                                viewModel.togglePlayPause()
                                            } else {
                                                viewModel.openPlayer(track, autoPlay = true)
                                            }
                                        },
                                        onToggleFavorite = viewModel::toggleFavorite,
                                        contentPadding = screenPadding
                                    )

                                    AppTab.FAVORITES -> FavoritesAndJaapScreen(
                                        uiState = uiState,
                                        onIncrementJaap = viewModel::incrementJaapBead,
                                        onResetJaap = viewModel::resetCurrentMala,
                                        onTargetSelected = viewModel::setJaapTarget,
                                        onRingBell = viewModel::ringTempleBellNow,
                                        onOpenTrack = { track, autoPlay -> viewModel.openPlayer(track, autoPlay) },
                                        onPlayPauseTrack = { track ->
                                            if (uiState.playback.activeTrack?.id == track.id) {
                                                viewModel.togglePlayPause()
                                            } else {
                                                viewModel.openPlayer(track, autoPlay = true)
                                            }
                                        },
                                        onToggleFavorite = viewModel::toggleFavorite,
                                        contentPadding = screenPadding
                                    )

                                    AppTab.SETTINGS -> SettingsScreen(
                                        uiState = uiState,
                                        onThemeModeChange = viewModel::setThemeMode,
                                        onFontScaleChange = viewModel::setFontScale,
                                        onToggleShowMeaning = viewModel::toggleShowMeaning,
                                        onTanpuraEnabledChange = viewModel::setTanpuraEnabled,
                                        onTanpuraVolumeChange = viewModel::setTanpuraVolume,
                                        onBellEnabledChange = viewModel::setBellEnabled,
                                        onSpeechRateChange = viewModel::setSpeechRate,
                                        contentPadding = screenPadding
                                    )
                                }
                            }

                            if (useNavigationRail && uiState.playback.activeTrack != null) {
                                MiniPlayerBar(
                                    playback = uiState.playback,
                                    onOpenPlayer = { viewModel.openPlayer(autoPlay = false) },
                                    onTogglePlay = { viewModel.togglePlayPause() },
                                    onNextVerse = { viewModel.nextVerse() },
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .windowInsetsPadding(WindowInsets.navigationBars)
                                        .padding(bottom = 8.dp)
                                )
                            }
                        }
                    }
                }

                // Full-screen synchronized Player & Lyrics Sheet Overlay
                AnimatedVisibility(
                    visible = uiState.isPlayerExpanded,
                    enter = slideInVertically(
                        initialOffsetY = { it },
                        animationSpec = spring(dampingRatio = 0.88f, stiffness = 340f)
                    ),
                    exit = slideOutVertically(
                        targetOffsetY = { it },
                        animationSpec = tween(260)
                    )
                ) {
                    PlayerLyricsScreen(
                        uiState = uiState,
                        onClose = viewModel::closePlayer,
                        onTogglePlay = viewModel::togglePlayPause,
                        onNextVerse = viewModel::nextVerse,
                        onPrevVerse = viewModel::previousVerse,
                        onSeekVerse = viewModel::seekToVerse,
                        onSeekCustomAudio = viewModel::seekAudioMs,
                        onCycleRepeat = viewModel::cycleRepeatMode,
                        onAudioModeSelected = viewModel::setAudioMode,
                        onAttachCustomAudio = viewModel::attachCustomAudio,
                        onClearCustomAudio = viewModel::clearCustomAudio,
                        onToggleFavorite = viewModel::toggleFavorite,
                        onFontScaleChange = viewModel::setFontScale,
                        onToggleMeaning = viewModel::toggleShowMeaning,
                        onRingBell = viewModel::ringTempleBellNow,
                        onTanpuraEnabledChange = viewModel::setTanpuraEnabled,
                        onTanpuraVolumeChange = viewModel::setTanpuraVolume,
                        onBellEnabledChange = viewModel::setBellEnabled,
                        onSpeechRateChange = viewModel::setSpeechRate,
                        onSetSleepTimer = viewModel::setSleepTimer
                    )
                }
            }
        }
    }
}
