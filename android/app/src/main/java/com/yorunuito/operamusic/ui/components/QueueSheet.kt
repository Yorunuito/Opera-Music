package com.yorunuito.operamusic.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yorunuito.operamusic.player.PlaybackUiState
import com.yorunuito.operamusic.ui.theme.OperaGreen
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QueueBottomSheet(
    playback: PlaybackUiState,
    gamingMode: Boolean,
    resolveCover: (String?) -> File?,
    onJumpTo: (Int) -> Unit,
    onMove: (Int, Int) -> Unit,
    onRemove: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 20.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Up Next (${playback.queue.size})",
                    style = MaterialTheme.typography.titleLarge,
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close queue")
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
            if (playback.queue.isEmpty()) {
                Text(
                    text = "Queue is empty",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 28.dp),
                )
            } else {
                LazyColumn(modifier = Modifier.heightIn(max = 460.dp)) {
                    itemsIndexed(playback.queue, key = { idx, s -> "${s.id}_$idx" }) { idx, song ->
                        val isCurrent = idx == playback.currentIndex
                        val bg = if (isCurrent) OperaGreen.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surface.copy(alpha = 0f)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .then(
                                    if (isCurrent) Modifier.border(BorderStroke(1.dp, OperaGreen.copy(alpha = 0.4f)), RoundedCornerShape(12.dp))
                                    else Modifier,
                                )
                                .background(bg)
                                .clickable { onJumpTo(idx) }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            OperaCoverArt(
                                coverFile = resolveCover(song.coverPath),
                                isVideo = song.coverVideo == 1,
                                gamingMode = gamingMode,
                                contentDescription = song.displayTitle,
                                modifier = Modifier.size(44.dp),
                                cornerRadius = 8.dp,
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (isCurrent) {
                                        EqualizerBars(isPlaying = playback.isPlaying, gamingMode = gamingMode)
                                        Spacer(Modifier.width(6.dp))
                                    }
                                    Text(
                                        text = song.displayTitle,
                                        color = if (isCurrent) OperaGreen else MaterialTheme.colorScheme.onSurface,
                                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Text(
                                    text = song.artist.ifBlank { "Unknown artist" },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (!isCurrent) {
                                if (idx > 0 && idx - 1 != playback.currentIndex) {
                                    IconButton(onClick = { onMove(idx, idx - 1) }) {
                                        Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up")
                                    }
                                }
                                if (idx + 1 < playback.queue.size && idx + 1 != playback.currentIndex) {
                                    IconButton(onClick = { onMove(idx, idx + 1) }) {
                                        Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down")
                                    }
                                }
                                IconButton(onClick = { onRemove(idx) }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Remove")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
