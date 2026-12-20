package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DevotionalRepository
import com.example.model.DevotionalTrack
import com.example.ui.components.DevotionalTrackCard
import com.example.ui.components.SubtleMandalaDecoration
import com.example.ui.components.greetingForCurrentHour
import com.example.ui.theme.DeepVermilion
import com.example.ui.theme.DevanagariDisplayFont
import com.example.ui.theme.GlowGold
import com.example.viewmodel.BhaktiUiState

@Composable
fun HomeScreen(
    uiState: BhaktiUiState,
    onOpenTrack: (DevotionalTrack, Boolean) -> Unit,
    onPlayPauseTrack: (DevotionalTrack) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onRingBell: () -> Unit,
    onGoToJaap: () -> Unit,
    onGoToLibrary: () -> Unit,
    contentPadding: PaddingValues
) {
    val heroTrack = DevotionalRepository.allTracks.first() // श्री हनुमान चालीसा
    val featuredShowcase = listOfNotNull(
        DevotionalRepository.getTrackById("sundarkand"),
        DevotionalRepository.getTrackById("maruti_stotra"),
        DevotionalRepository.getTrackById("hanuman_aarti"),
        DevotionalRepository.getTrackById("hanuman_ashtak")
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.24f),
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.background
                    )
                )
            ),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = contentPadding.calculateTopPadding() + 12.dp,
                bottom = contentPadding.calculateBottomPadding() + 92.dp
            ),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Top Greeting & Temple Bell Button
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = greetingForCurrentHour(),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "भक्तिनाद",
                            style = MaterialTheme.typography.displaySmall.copy(
                                fontFamily = DevanagariDisplayFont,
                                fontSize = 32.sp
                            ),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = CircleShape,
                        modifier = Modifier.testTag("home_temple_bell_btn")
                    ) {
                        IconButton(onClick = onRingBell) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = "मंदिर घंटा वाजवा",
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }

            // Hero Featured Banner: श्री हनुमान चालीसा
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(228.dp)
                        .clip(RoundedCornerShape(28.dp))
                        .clickable { onOpenTrack(heroTrack, false) }
                        .testTag("hero_hanuman_chalisa_card")
                ) {
                    Image(
                        painter = painterResource(id = heroTrack.artworkRes),
                        contentDescription = heroTrack.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    // Rich warm dark-ember gradient scrim on left/bottom for crystal-clear Marathi text
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        Color(0xE63D1200),
                                        Color(0xB8591C00),
                                        Color(0x28000000)
                                    )
                                )
                            )
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color(0xB81E0900)
                                    )
                                )
                            )
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Surface(
                            color = GlowGold.copy(alpha = 0.24f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = "दैनिक प्रमुख पठण • संपूर्ण ४० चौपाई",
                                style = MaterialTheme.typography.labelSmall,
                                color = GlowGold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }

                        Column {
                            Text(
                                text = heroTrack.title,
                                style = MaterialTheme.typography.headlineLarge.copy(
                                    fontFamily = DevanagariDisplayFont,
                                    fontSize = 27.sp
                                ),
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = "तुमच्या मूळ ऑडिओ फाइल्स व मराठी अर्थासह",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFFDE8D4),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = { onOpenTrack(heroTrack, true) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = GlowGold,
                                        contentColor = Color(0xFF3E1400)
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("hero_play_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PlayArrow,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "आता ऐका",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }

                                FilledTonalButton(
                                    onClick = { onOpenTrack(heroTrack, false) },
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = Color.White.copy(alpha = 0.22f),
                                        contentColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("hero_read_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoStories,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "लिरिक्स वाचा",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Continue Listening Card (if user has played something before)
            val continueTrack = uiState.continueTrack
            if (continueTrack != null && uiState.preferences.lastVerseIndex > 0) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .clickable { onOpenTrack(continueTrack, false) }
                            .testTag("continue_reading_card"),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.History,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "पुढे सुरू ठेवा",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                Text(
                                    text = continueTrack.title,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = DevanagariDisplayFont,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "पद ${uiState.preferences.lastVerseIndex + 1} / ${continueTrack.verses.size}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            FilledTonalButton(
                                onClick = { onOpenTrack(continueTrack, true) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("ऐका")
                            }
                        }
                    }
                }
            }

            // Horizontal Showcase: विशेष संकलन (Sundarkand, Maruti Stotra, Aarti...)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "विशेष संकलन",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = DevanagariDisplayFont
                            ),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "सर्व पहा →",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(onClick = onGoToLibrary)
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        )
                    }

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(end = 4.dp)
                    ) {
                        items(featuredShowcase, key = { it.id }) { track ->
                            FeaturedPosterCard(
                                track = track,
                                onClick = { onOpenTrack(track, false) }
                            )
                        }
                    }
                }
            }

            // Compact Today's Jaap Quick Card
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .clickable(onClick = onGoToJaap)
                        .testTag("home_jaap_card"),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = DeepVermilion
                    )
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        SubtleMandalaDecoration(
                            modifier = Modifier.matchParentSize(),
                            color = GlowGold.copy(alpha = 0.16f)
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(50.dp)
                                    .clip(CircleShape)
                                    .background(GlowGold.copy(alpha = 0.22f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SelfImprovement,
                                    contentDescription = null,
                                    tint = GlowGold,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "डिजिटल जप माळ",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = DevanagariDisplayFont,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 18.sp
                                    ),
                                    color = Color.White
                                )
                                Text(
                                    text = "आजचा जप: ${uiState.preferences.todayJaapCount} • एकूण: ${uiState.preferences.totalJaapCount}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFFFE5CC)
                                )
                            }
                            Surface(
                                color = GlowGold,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    text = "जप सुरू",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color(0xFF3E1400),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }

            // All Stotras quick list
            item {
                Text(
                    text = "सर्व स्तोत्र व आरत्या",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = DevanagariDisplayFont
                    ),
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            items(uiState.allTracks, key = { it.id }) { track ->
                val isCurrent = uiState.playback.activeTrack?.id == track.id
                DevotionalTrackCard(
                    track = track,
                    isFavorite = track.id in uiState.preferences.favoriteIds,
                    isCurrentTrack = isCurrent,
                    isPlaying = isCurrent && uiState.playback.isPlaying,
                    onOpen = { onOpenTrack(track, false) },
                    onPlayClick = { onPlayPauseTrack(track) },
                    onToggleFavorite = { onToggleFavorite(track.id) }
                )
            }
        }
    }
}

@Composable
private fun FeaturedPosterCard(
    track: DevotionalTrack,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .width(172.dp)
            .height(142.dp)
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .testTag("featured_card_${track.id}")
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
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.08f),
                            Color(0xD9240B00)
                        )
                    )
                )
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                color = Color.Black.copy(alpha = 0.45f),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = track.estimatedDurationLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = GlowGold,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                )
            }
            Column {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = DevanagariDisplayFont,
                        fontWeight = FontWeight.Bold
                    ),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${track.verses.size} पदे • ${track.category.titleMarathi}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFF6DEC8),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
