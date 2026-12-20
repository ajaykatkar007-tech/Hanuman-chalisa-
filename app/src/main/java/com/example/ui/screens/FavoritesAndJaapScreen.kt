package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.DevotionalTrack
import com.example.ui.components.DevotionalTrackCard
import com.example.ui.theme.DevanagariDisplayFont
import com.example.ui.theme.GlowGold
import com.example.viewmodel.BhaktiUiState
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun FavoritesAndJaapScreen(
    uiState: BhaktiUiState,
    onIncrementJaap: () -> Unit,
    onResetJaap: () -> Unit,
    onTargetSelected: (Int) -> Unit,
    onRingBell: () -> Unit,
    onOpenTrack: (DevotionalTrack, Boolean) -> Unit,
    onPlayPauseTrack: (DevotionalTrack) -> Unit,
    onToggleFavorite: (String) -> Unit,
    contentPadding: PaddingValues
) {
    val haptic = LocalHapticFeedback.current
    val target = uiState.preferences.jaapTarget.coerceAtLeast(1)
    val currentBead = uiState.currentMalaBead.coerceIn(0, target)
    val animatedProgress by animateFloatAsState(
        targetValue = currentBead.toFloat() / target.toFloat(),
        animationSpec = spring(stiffness = 280f),
        label = "malaProgress"
    )
    val favorites = uiState.favoriteTracks

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = contentPadding.calculateTopPadding() + 14.dp,
                bottom = contentPadding.calculateBottomPadding() + 92.dp
            ),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item {
                Text(
                    text = "आवडते व जप माळ",
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontFamily = DevanagariDisplayFont
                    ),
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            // Digital Jaap Mala Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(28.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "डिजिटल जप माळ",
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontFamily = DevanagariDisplayFont
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "श्रीराम जय राम जय जय राम",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Row {
                                IconButton(
                                    onClick = onRingBell,
                                    modifier = Modifier.testTag("jaap_bell_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.NotificationsActive,
                                        contentDescription = "मंदिर घंटा",
                                        tint = MaterialTheme.colorScheme.secondary
                                    )
                                }
                                IconButton(
                                    onClick = onResetJaap,
                                    modifier = Modifier.testTag("jaap_reset_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = "पुन्हा सुरू करा",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Circular Rudraksha/Mala bead progress tap area
                        val primaryColor = MaterialTheme.colorScheme.primary
                        val trackColor = MaterialTheme.colorScheme.outlineVariant
                        val beadActiveColor = MaterialTheme.colorScheme.secondary

                        Box(
                            modifier = Modifier
                                .size(214.dp)
                                .clip(CircleShape)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = ripple(bounded = true, color = primaryColor)
                                ) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onIncrementJaap()
                                }
                                .testTag("jaap_mala_tap_circle"),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val strokePx = 14.dp.toPx()
                                val inset = strokePx / 2f + 12.dp.toPx()
                                val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
                                val topLeft = Offset(inset, inset)
                                val center = Offset(size.width / 2f, size.height / 2f)
                                val ringRadius = (size.minDimension / 2f) - 8.dp.toPx()

                                // Outer bead dots (visual 27 marker beads around the ring)
                                val visualBeads = 27
                                for (i in 0 until visualBeads) {
                                    val angle = (-PI / 2.0) + (2.0 * PI * i / visualBeads)
                                    val bx = center.x + (cos(angle) * ringRadius).toFloat()
                                    val by = center.y + (sin(angle) * ringRadius).toFloat()
                                    val threshold = i.toFloat() / visualBeads.toFloat()
                                    drawCircle(
                                        color = if (animatedProgress > threshold) beadActiveColor else trackColor,
                                        radius = 3.8.dp.toPx(),
                                        center = Offset(bx, by)
                                    )
                                }

                                drawArc(
                                    color = trackColor.copy(alpha = 0.55f),
                                    startAngle = -90f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                                )

                                drawArc(
                                    brush = Brush.sweepGradient(
                                        listOf(primaryColor, GlowGold, primaryColor)
                                    ),
                                    startAngle = -90f,
                                    sweepAngle = (animatedProgress * 360f).coerceIn(0f, 360f),
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                                )
                            }

                            Column(
                                modifier = Modifier
                                    .size(144.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.radialGradient(
                                            listOf(
                                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                                                MaterialTheme.colorScheme.surfaceContainerHigh
                                            )
                                        )
                                    ),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = "$currentBead",
                                    style = MaterialTheme.typography.displaySmall.copy(
                                        fontSize = 42.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "/ $target मणी",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "मणी मोजण्यासाठी वर्तुळावर टॅप करा",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            listOf(11, 21, 51, 108).forEach { value ->
                                FilterChip(
                                    selected = target == value,
                                    onClick = { onTargetSelected(value) },
                                    label = { Text("$value") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    modifier = Modifier.testTag("jaap_target_$value")
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            StatPill(
                                label = "आजचा जप",
                                value = "${uiState.preferences.todayJaapCount}",
                                modifier = Modifier.weight(1f)
                            )
                            StatPill(
                                label = "एकूण जप",
                                value = "${uiState.preferences.totalJaapCount}",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Favorites Section Header
            item {
                Text(
                    text = "आवडती स्तोत्रे व आरत्या (${favorites.size})",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = DevanagariDisplayFont
                    ),
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            if (favorites.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FavoriteBorder,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                                modifier = Modifier.size(46.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "अद्याप कोणतेही आवडते स्तोत्र नाही",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "कोणत्याही चालीसा, स्तोत्र किंवा आरतीवरील हृदय चिन्हावर टॅप करून ती येथे जतन करा.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                items(favorites, key = { it.id }) { track ->
                    val isCurrent = uiState.playback.activeTrack?.id == track.id
                    DevotionalTrackCard(
                        track = track,
                        isFavorite = true,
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
}

@Composable
private fun StatPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.7f),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
