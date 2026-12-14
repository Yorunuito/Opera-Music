package com.yorunuito.operamusic.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode as AnimRepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
    val interaction = remember { MutableInteractionSource() }
    val bg by animateColorAsState(
        targetValue = if (isCurrent) OperaGreen.copy(alpha = 0.13f) else MaterialTheme.colorScheme.surface.copy(alpha = 0f),
        animationSpec = tween(if (gamingMode) 0 else 220),
        label = "songRowBg",
    )
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
            .pressScale(interaction, gamingMode, pressedScale = 0.985f)
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .clickable(
                interactionSource = interaction,
                indication = ripple(),
                onClick = onClick,
            )
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (isCurrent) {
            Box(
                modifier = Modifier
                    .width(3.5.dp)
                    .height(34.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(OperaGreen),
            )
            Spacer(Modifier.width(8.dp))
        }
        Box(
            modifier = Modifier
                .size(50.dp)
                .then(
                    if (isCurrent) Modifier.border(1.5.dp, OperaGreen, RoundedCornerShape(10.dp))
                    else Modifier,
                ),
        ) {
            OperaCoverArt(
                coverFile = coverFile,
                isVideo = song.coverVideo == 1,
                gamingMode = gamingMode,
                contentDescription = song.displayTitle,
                modifier = Modifier.size(50.dp),
                cornerRadius = 10.dp,
            )
        }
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
        AnimatedFavoriteButton(
            isFavorite = song.favorite == 1,
            gamingMode = gamingMode,
            onClick = onToggleFavorite,
        )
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
            Box(Modifier.width(2.5.dp).height(6.dp).clip(RoundedCornerShape(2.dp)).background(OperaGreen))
            Box(Modifier.width(2.5.dp).height(12.dp).clip(RoundedCornerShape(2.dp)).background(OperaGreen))
            Box(Modifier.width(2.5.dp).height(8.dp).clip(RoundedCornerShape(2.dp)).background(OperaGreen))
            Box(Modifier.width(2.5.dp).height(10.dp).clip(RoundedCornerShape(2.dp)).background(OperaGreen))
        }
        return
    }

    val inf = rememberInfiniteTransition(label = "eq")
    val h1 by inf.animateFloat(
        initialValue = 0.30f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(420), AnimRepeatMode.Reverse),
        label = "eq1",
    )
    val h2 by inf.animateFloat(
        initialValue = 0.92f,
        targetValue = 0.28f,
        animationSpec = infiniteRepeatable(tween(520), AnimRepeatMode.Reverse),
        label = "eq2",
    )
    val h3 by inf.animateFloat(
        initialValue = 0.42f,
        targetValue = 0.96f,
        animationSpec = infiniteRepeatable(tween(370), AnimRepeatMode.Reverse),
        label = "eq3",
    )
    val h4 by inf.animateFloat(
        initialValue = 0.85f,
        targetValue = 0.35f,
        animationSpec = infiniteRepeatable(tween(460), AnimRepeatMode.Reverse),
        label = "eq4",
    )
    Row(
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.Bottom,
        modifier = Modifier.height(14.dp),
    ) {
        Box(Modifier.width(2.5.dp).height((14 * h1).dp).clip(RoundedCornerShape(2.dp)).background(OperaGreen))
        Box(Modifier.width(2.5.dp).height((14 * h2).dp).clip(RoundedCornerShape(2.dp)).background(OperaGreen))
        Box(Modifier.width(2.5.dp).height((14 * h3).dp).clip(RoundedCornerShape(2.dp)).background(OperaGreen))
        Box(Modifier.width(2.5.dp).height((14 * h4).dp).clip(RoundedCornerShape(2.dp)).background(OperaGreen))
    }
}
