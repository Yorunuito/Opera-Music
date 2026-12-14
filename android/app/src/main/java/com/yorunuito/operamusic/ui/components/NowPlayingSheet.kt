package com.yorunuito.operamusic.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.yorunuito.operamusic.data.AppFolder
import com.yorunuito.operamusic.data.RepeatMode
import com.yorunuito.operamusic.data.Song
import com.yorunuito.operamusic.player.PlaybackUiState
import com.yorunuito.operamusic.ui.theme.OperaGreen
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun NowPlayingContent(
    playback: PlaybackUiState,
    coverFile: File?,
    folders: List<AppFolder>,
    gamingMode: Boolean,
    isDockedSidePanel: Boolean,
    onClose: () -> Unit,
    onTogglePlay: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSeekBy: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleFavorite: () -> Unit,
    onOpenQueue: () -> Unit,
    onMoveToFolder: (Long?) -> Unit,
    onEditSong: (Song) -> Unit,
    modifier: Modifier = Modifier,
) {
    val song = playback.currentSong
    var folderPickerOpen by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val haptic = LocalHapticFeedback.current
    val dismissOffsetY = remember { Animatable(0f) }

    Surface(
        modifier = modifier
            .fillMaxSize()
            .offset { IntOffset(0, dismissOffsetY.value.roundToInt().coerceAtLeast(0)) },
        color = MaterialTheme.colorScheme.surface,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AmbientAuroraBackdrop(
                isPlaying = playback.isPlaying,
                gamingMode = gamingMode,
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (!isDockedSidePanel) {
                            Modifier.statusBarsPadding().navigationBarsPadding()
                        } else {
                            Modifier
                        },
                    )
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 10.dp),
            ) {
                if (!isDockedSidePanel) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .pointerInput(Unit) {
                                detectVerticalDragGestures(
                                    onVerticalDrag = { _, dragAmount ->
                                        scope.launch {
                                            dismissOffsetY.snapTo((dismissOffsetY.value + dragAmount).coerceAtLeast(0f))
                                        }
                                    },
                                    onDragEnd = {
                                        if (dismissOffsetY.value > 110f) {
                                            onClose()
                                        }
                                        scope.launch {
                                            if (gamingMode) dismissOffsetY.snapTo(0f)
                                            else dismissOffsetY.animateTo(0f, spring(dampingRatio = Spring.DampingRatioNoBouncy))
                                        }
                                    },
                                    onDragCancel = {
                                        scope.launch { dismissOffsetY.snapTo(0f) }
                                    },
                                )
                            }
                            .padding(vertical = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .width(42.dp)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)),
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onClose) {
                        Icon(
                            imageVector = if (isDockedSidePanel) Icons.Rounded.Close else Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "Close Now Playing",
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "NOW PLAYING",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (playback.queue.size > 1 && playback.currentIndex >= 0) {
                            Text(
                                text = "${playback.currentIndex + 1} of ${playback.queue.size}",
                                style = MaterialTheme.typography.labelMedium,
                                color = OperaGreen,
                            )
                        }
                    }
                    IconButton(onClick = onOpenQueue) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                            contentDescription = "Queue",
                        )
                    }
                }

                if (song == null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "Nothing playing yet",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    return@Column
                }

                Spacer(Modifier.height(10.dp))
                val coverOffsetX = remember(song.id) { Animatable(0f) }
                val artScale by animateFloatAsState(
                    targetValue = if (gamingMode || playback.isPlaying) 1f else 0.93f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessLow,
                    ),
                    label = "artBreathScale",
                )
                val artElevation by animateDpAsState(
                    targetValue = when {
                        gamingMode -> 0.dp
                        playback.isPlaying -> 18.dp
                        else -> 6.dp
                    },
                    animationSpec = tween(if (gamingMode) 0 else 280),
                    label = "artElevation",
                )

                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    val dragDeltaLogical = if (isRtl) -coverOffsetX.value else coverOffsetX.value
                    if (abs(dragDeltaLogical) > 22f) {
                        val isNextHint = dragDeltaLogical < 0f
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.92f),
                            border = BorderStroke(1.dp, OperaGreen.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .align(if (isNextHint) Alignment.CenterEnd else Alignment.CenterStart)
                                .padding(horizontal = 8.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (!isNextHint) {
                                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, null, tint = OperaGreen, modifier = Modifier.size(18.dp))
                                }
                                Text(
                                    text = if (isNextHint) "Next" else "Prev",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = OperaGreen,
                                    fontWeight = FontWeight.Bold,
                                )
                                if (isNextHint) {
                                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = OperaGreen, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .widthIn(max = 380.dp)
                            .fillMaxWidth()
                            .graphicsLayer {
                                translationX = coverOffsetX.value
                                scaleX = artScale
                                scaleY = artScale
                                rotationZ = if (gamingMode) 0f else (coverOffsetX.value / 28f).coerceIn(-6f, 6f)
                            }
                            .pointerInput(song.id, isRtl) {
                                detectHorizontalDragGestures(
                                    onDragEnd = {
                                        val delta = if (isRtl) -coverOffsetX.value else coverOffsetX.value
                                        if (delta < -90f) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onNext()
                                        } else if (delta > 90f) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onPrev()
                                        }
                                        scope.launch {
                                            if (gamingMode) coverOffsetX.snapTo(0f)
                                            else coverOffsetX.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
                                        }
                                    },
                                    onDragCancel = {
                                        scope.launch { coverOffsetX.snapTo(0f) }
                                    },
                                    onHorizontalDrag = { change, dragAmount ->
                                        change.consume()
                                        scope.launch {
                                            coverOffsetX.snapTo((coverOffsetX.value + dragAmount).coerceIn(-170f, 170f))
                                        }
                                    },
                                )
                            },
                    ) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            shadowElevation = artElevation,
                            border = BorderStroke(
                                1.dp,
                                if (playback.isPlaying && !gamingMode) OperaGreen.copy(alpha = 0.35f)
                                else MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                            ),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                        ) {
                            OperaCoverArt(
                                coverFile = coverFile,
                                isVideo = song.coverVideo == 1,
                                gamingMode = gamingMode,
                                contentDescription = song.displayTitle,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1f),
                                cornerRadius = 20.dp,
                            )
                        }
                    }
                }

                Spacer(Modifier.height(22.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = song.displayTitle,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = if (!gamingMode) Modifier.basicMarquee(iterations = Int.MAX_VALUE) else Modifier,
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = song.artist.ifBlank { "Unknown artist" },
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    AnimatedFavoriteButton(
                        isFavorite = song.favorite == 1,
                        gamingMode = gamingMode,
                        onClick = onToggleFavorite,
                    )
                    IconButton(onClick = { onEditSong(song) }) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Edit metadata",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))

                val durationMs = playback.durationMs.coerceAtLeast(1L)
                var dragging by remember(song.id) { mutableStateOf(false) }
                var dragFraction by remember(song.id) { mutableFloatStateOf(0f) }
                val currentFraction = if (dragging) {
                    dragFraction
                } else {
                    (playback.positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                }

                Slider(
                    value = currentFraction,
                    onValueChange = {
                        dragging = true
                        dragFraction = it
                    },
                    onValueChangeFinished = {
                        dragging = false
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSeekTo((dragFraction * durationMs).toLong())
                    },
                    colors = SliderDefaults.colors(
                        thumbColor = OperaGreen,
                        activeTrackColor = OperaGreen,
                        inactiveTrackColor = MaterialTheme.colorScheme.outline,
                    ),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val shownMs = if (dragging) (dragFraction * durationMs).toLong() else playback.positionMs
                    val timeBg by animateColorAsState(
                        targetValue = if (dragging) OperaGreen.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surface.copy(alpha = 0f),
                        animationSpec = tween(if (gamingMode) 0 else 150),
                        label = "timePillBg",
                    )
                    Text(
                        text = formatTimeMs(shownMs),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (dragging) FontWeight.Bold else FontWeight.SemiBold,
                        color = if (dragging) OperaGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(timeBg)
                            .padding(horizontal = if (dragging) 8.dp else 0.dp, vertical = 2.dp),
                    )
                    Text(
                        text = formatTimeMs(playback.durationMs),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (playback.shuffle) OperaGreen.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface.copy(alpha = 0f),
                    ) {
                        IconButton(onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onToggleShuffle()
                        }) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = Icons.Rounded.Shuffle,
                                    contentDescription = "Shuffle",
                                    tint = if (playback.shuffle) OperaGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                if (playback.shuffle) {
                                    Spacer(Modifier.height(2.dp))
                                    Box(Modifier.size(4.dp).clip(CircleShape).background(OperaGreen))
                                }
                            }
                        }
                    }
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onPrev()
                        },
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipPrevious,
                            contentDescription = "Previous",
                            modifier = Modifier.size(34.dp),
                        )
                    }
                    AnimatedPlayPauseOrb(
                        isPlaying = playback.isPlaying,
                        gamingMode = gamingMode,
                        size = 68.dp,
                        iconSize = 36.dp,
                        onClick = onTogglePlay,
                        showPulseRing = true,
                    )
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onNext()
                        },
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = "Next",
                            modifier = Modifier.size(34.dp),
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = if (playback.repeat != RepeatMode.OFF) OperaGreen.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface.copy(alpha = 0f),
                    ) {
                        IconButton(onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onCycleRepeat()
                        }) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = if (playback.repeat == RepeatMode.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                                    contentDescription = "Repeat",
                                    tint = if (playback.repeat != RepeatMode.OFF) OperaGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                if (playback.repeat != RepeatMode.OFF) {
                                    Spacer(Modifier.height(2.dp))
                                    Box(Modifier.size(4.dp).clip(CircleShape).background(OperaGreen))
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSeekBy(-10_000L)
                            },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.Replay10, contentDescription = "Back 10s", modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("10s", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onOpenQueue),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.QueueMusic, contentDescription = "Queue", tint = OperaGreen, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Queue (${playback.queue.size})", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSeekBy(10_000L)
                            },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("10s", style = MaterialTheme.typography.labelMedium)
                            Spacer(Modifier.width(4.dp))
                            Icon(Icons.Rounded.Forward10, contentDescription = "Forward 10s", modifier = Modifier.size(18.dp))
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))
                val folderName = folders.firstOrNull { it.id == song.appFolderId }?.name ?: "No folder"
                val formatBadge = remember(song.fileName, song.mime) {
                    val ext = song.fileName.substringAfterLast('.', "").uppercase()
                    when {
                        ext.isNotBlank() && ext.length <= 5 -> ext
                        song.mime?.contains("mpeg") == true -> "MP3"
                        song.mime?.contains("flac") == true -> "FLAC"
                        song.mime?.contains("ogg") == true -> "OGG"
                        else -> "AUDIO"
                    }
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Album", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                            Spacer(Modifier.width(12.dp))
                            Text(song.album.ifBlank { "—" }, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Plays & Format", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("${song.playCount} plays", fontWeight = FontWeight.SemiBold)
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = OperaGreen.copy(alpha = 0.14f),
                                ) {
                                    Text(
                                        text = formatBadge,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = OperaGreen,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                    )
                                }
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { folderPickerOpen = true }
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Folder, contentDescription = null, tint = OperaGreen, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Folder", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(folderName, fontWeight = FontWeight.Bold, color = OperaGreen, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = OperaGreen, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    if (folderPickerOpen) {
        FolderPickerSheet(
            title = "Move “${song?.displayTitle ?: "Song"}”",
            folders = folders,
            selectedFolderId = song?.appFolderId,
            onSelect = { onMoveToFolder(it) },
            onDismiss = { folderPickerOpen = false },
        )
    }
}
