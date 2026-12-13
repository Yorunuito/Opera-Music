package com.yorunuito.operamusic.ui.components

import androidx.compose.animation.core.RepeatMode as AnimRepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yorunuito.operamusic.data.Song
import com.yorunuito.operamusic.ui.theme.OperaGreen
import java.io.File

@Composable
fun SongRow(
    song: Song,
    coverFile: File?,
    isCurrent: Boolean,
    isPlaying: Boolean,
    gamingMode: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onMore: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bg = if (isCurrent) OperaGreen.copy(alpha = 0.11f) else MaterialTheme.colorScheme.surface.copy(alpha = 0f)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OperaCoverArt(
            coverFile = coverFile,
            isVideo = song.coverVideo == 1,
            gamingMode = gamingMode,
            contentDescription = song.displayTitle,
            modifier = Modifier.size(48.dp),
            cornerRadius = 6.dp,
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isCurrent) {
                    EqualizerBars(isPlaying = isPlaying, gamingMode = gamingMode)
                    Spacer(Modifier.width(6.dp))
                }
                Text(
                    text = song.displayTitle,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.SemiBold,
                    color = if (isCurrent) OperaGreen else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = buildString {
                    append(song.artist.ifBlank { "Unknown artist" })
                    if (song.duration != null) {
                        append(" · ")
                        append(formatTimeSeconds(song.duration))
                    }
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        IconButton(onClick = onToggleFavorite) {
            Icon(
                imageVector = if (song.favorite == 1) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                contentDescription = "Favorite",
                tint = if (song.favorite == 1) OperaGreen else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        IconButton(onClick = onMore) {
            Icon(
                imageVector = Icons.Rounded.MoreVert,
                contentDescription = "Options",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun EqualizerBars(
    isPlaying: Boolean,
    gamingMode: Boolean,
) {
    if (!isPlaying || gamingMode) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.Bottom,
            modifier = Modifier.height(14.dp),
        ) {
            Box(Modifier.width(3.dp).height(6.dp).clip(RoundedCornerShape(2.dp)).background(OperaGreen))
            Box(Modifier.width(3.dp).height(12.dp).clip(RoundedCornerShape(2.dp)).background(OperaGreen))
            Box(Modifier.width(3.dp).height(8.dp).clip(RoundedCornerShape(2.dp)).background(OperaGreen))
        }
        return
    }

    val inf = rememberInfiniteTransition(label = "eq")
    val h1 by inf.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(420), AnimRepeatMode.Reverse),
        label = "eq1",
    )
    val h2 by inf.animateFloat(
        initialValue = 0.9f,
        targetValue = 0.3f,
        animationSpec = infiniteRepeatable(tween(520), AnimRepeatMode.Reverse),
        label = "eq2",
    )
    val h3 by inf.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(tween(380), AnimRepeatMode.Reverse),
        label = "eq3",
    )
    Row(
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.Bottom,
        modifier = Modifier.height(14.dp),
    ) {
        Box(Modifier.width(3.dp).height((14 * h1).dp).clip(RoundedCornerShape(2.dp)).background(OperaGreen))
        Box(Modifier.width(3.dp).height((14 * h2).dp).clip(RoundedCornerShape(2.dp)).background(OperaGreen))
        Box(Modifier.width(3.dp).height((14 * h3).dp).clip(RoundedCornerShape(2.dp)).background(OperaGreen))
    }
}
