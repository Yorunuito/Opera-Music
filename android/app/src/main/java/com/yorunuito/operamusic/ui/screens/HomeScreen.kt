package com.yorunuito.operamusic.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SportsEsports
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yorunuito.operamusic.data.FolderNode
import com.yorunuito.operamusic.data.Song
import com.yorunuito.operamusic.ui.HomeFeed
import com.yorunuito.operamusic.ui.NavTab
import com.yorunuito.operamusic.ui.components.AmbientAuroraBackdrop
import com.yorunuito.operamusic.ui.components.OperaCoverArt
import com.yorunuito.operamusic.ui.components.OperaEmptyState
import com.yorunuito.operamusic.ui.components.pressScale
import com.yorunuito.operamusic.ui.theme.OperaGreen
import java.io.File
import java.util.Calendar

@Composable
fun HomeScreen(
    feed: HomeFeed,
    gamingMode: Boolean,
    resolveCover: (String?) -> File?,
    onPlaySong: (Song, List<Song>) -> Unit,
    onOpenFolder: (Long) -> Unit,
    onNavigate: (NavTab) -> Unit,
    onScanDevice: () -> Unit,
    onImportBackup: () -> Unit,
    onToggleGaming: () -> Unit,
) {
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    val greeting = when {
        hour < 5 -> "Good night"
        hour < 12 -> "Good morning"
        hour < 18 -> "Good afternoon"
        else -> "Good evening"
    }
    val haptic = LocalHapticFeedback.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 12.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    AmbientAuroraBackdrop(
                        isPlaying = feed.totalSongs > 0,
                        gamingMode = gamingMode,
                        modifier = Modifier.matchParentSize(),
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(OperaGreen),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    Icons.Rounded.MusicNote,
                                    contentDescription = null,
                                    tint = Color(0xFF080808),
                                    modifier = Modifier.size(24.dp),
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = greeting,
                                    style = MaterialTheme.typography.headlineMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = if (feed.totalSongs == 0) {
                                        "100% local-first · ready for your music"
                                    } else {
                                        "${feed.totalSongs} songs · ${feed.rootFolders.size} root folders"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        val gamingOrbBg by animateColorAsState(
                            targetValue = if (gamingMode) OperaGreen else MaterialTheme.colorScheme.surfaceContainerHigh,
                            animationSpec = tween(if (gamingMode) 0 else 200),
                            label = "gamingOrbBg",
                        )
                        Surface(
                            shape = CircleShape,
                            color = gamingOrbBg,
                            border = BorderStroke(
                                1.dp,
                                if (gamingMode) OperaGreen else MaterialTheme.colorScheme.outline,
                            ),
                        ) {
                            IconButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onToggleGaming()
                                },
                                modifier = Modifier.size(40.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SportsEsports,
                                    contentDescription = "Toggle Gaming Mode",
                                    tint = if (gamingMode) Color(0xFF080808) else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    FilterChip(
                        selected = false,
                        onClick = onScanDevice,
                        label = { Text("Scan Device") },
                        leadingIcon = { Icon(Icons.Rounded.Search, null, Modifier.size(18.dp)) },
                    )
                }
                item {
                    FilterChip(
                        selected = false,
                        onClick = onImportBackup,
                        label = { Text("Import Windows Backup") },
                        leadingIcon = { Icon(Icons.Rounded.Restore, null, Modifier.size(18.dp)) },
                    )
                }
                item {
                    FilterChip(
                        selected = false,
                        onClick = { onNavigate(NavTab.DOWNLOAD) },
                        label = { Text("Downloader") },
                        leadingIcon = { Icon(Icons.Rounded.Download, null, Modifier.size(18.dp)) },
                    )
                }
                item {
                    FilterChip(
                        selected = gamingMode,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onToggleGaming()
                        },
                        label = { Text(if (gamingMode) "Gaming Mode ON" else "Gaming Mode") },
                        leadingIcon = { Icon(Icons.Rounded.SportsEsports, null, Modifier.size(18.dp)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = OperaGreen.copy(alpha = 0.2f),
                            selectedLabelColor = OperaGreen,
                            selectedLeadingIconColor = OperaGreen,
                        ),
                    )
                }
            }
        }

        if (feed.rootFolders.isNotEmpty() || feed.liked.isNotEmpty()) {
            item {
                val quickFolders = feed.rootFolders.take(if (feed.liked.isNotEmpty()) 5 else 6)
                val rows = buildList {
                    if (feed.liked.isNotEmpty()) {
                        add(QuickTileItem("Liked Songs", null, isLikedTile = true) {
                            onPlaySong(feed.liked.first(), feed.liked)
                        })
                    }
                    quickFolders.forEach { node ->
                        add(
                            QuickTileItem(
                                title = node.folder.name,
                                coverFile = resolveCover(node.folder.coverPath),
                                isLikedTile = false,
                            ) { onOpenFolder(node.folder.id) },
                        )
                    }
                }.chunked(2)

                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    rows.forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            pair.forEach { tile ->
                                QuickAccessTile(
                                    title = tile.title,
                                    coverFile = tile.coverFile,
                                    isLikedTile = tile.isLikedTile,
                                    gamingMode = gamingMode,
                                    onClick = tile.onClick,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            if (pair.size == 1) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        if (feed.totalSongs == 0 && feed.rootFolders.isEmpty()) {
            item {
                OperaEmptyState(
                    icon = Icons.Rounded.LibraryMusic,
                    title = "Welcome to Opera Music",
                    subtitle = "Scan audio files on your phone, import a Windows Opera Music .zip backup, or download music from Spotify, YouTube, SoundCloud & Deezer.",
                    primaryLabel = "Scan Music",
                    onPrimary = onScanDevice,
                    secondaryLabel = "Import .zip",
                    onSecondary = onImportBackup,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
        }

        if (feed.rootFolders.isNotEmpty()) {
            item {
                ShelfHeader(
                    title = "Your Folders",
                    onMore = { onNavigate(NavTab.FOLDERS) },
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                Spacer(Modifier.height(10.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(feed.rootFolders, key = { it.folder.id }) { node ->
                        FolderShelfCard(
                            node = node,
                            gamingMode = gamingMode,
                            resolveCover = resolveCover,
                            onClick = { onOpenFolder(node.folder.id) },
                        )
                    }
                }
            }
        }

        if (feed.played.isNotEmpty()) {
            item {
                SongShelf(
                    title = "Recently Played",
                    songs = feed.played,
                    gamingMode = gamingMode,
                    resolveCover = resolveCover,
                    onPlay = onPlaySong,
                )
            }
        }

        if (feed.recent.isNotEmpty()) {
            item {
                SongShelf(
                    title = "Recently Added",
                    songs = feed.recent,
                    gamingMode = gamingMode,
                    resolveCover = resolveCover,
                    onPlay = onPlaySong,
                    onMore = { onNavigate(NavTab.LIBRARY) },
                )
            }
        }

        if (feed.topPlayed.isNotEmpty()) {
            item {
                SongShelf(
                    title = "Most Played",
                    songs = feed.topPlayed,
                    gamingMode = gamingMode,
                    resolveCover = resolveCover,
                    onPlay = onPlaySong,
                )
            }
        }

        if (feed.liked.isNotEmpty()) {
            item {
                SongShelf(
                    title = "Liked Songs",
                    songs = feed.liked,
                    gamingMode = gamingMode,
                    resolveCover = resolveCover,
                    onPlay = onPlaySong,
                    leadingIcon = Icons.Rounded.Favorite,
                )
            }
        }
    }
}

private data class QuickTileItem(
    val title: String,
    val coverFile: File?,
    val isLikedTile: Boolean,
    val onClick: () -> Unit,
)

@Composable
private fun QuickAccessTile(
    title: String,
    coverFile: File?,
    isLikedTile: Boolean,
    gamingMode: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
        modifier = modifier
            .height(54.dp)
            .pressScale(interaction, gamingMode, pressedScale = 0.96f)
            .clip(RoundedCornerShape(12.dp))
            .clickable(interactionSource = interaction, indication = ripple(), onClick = onClick),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .background(
                        if (isLikedTile) {
                            Brush.linearGradient(listOf(OperaGreen, Color(0xFF0E6B30)))
                        } else {
                            Brush.linearGradient(
                                listOf(
                                    MaterialTheme.colorScheme.surfaceContainerHigh,
                                    MaterialTheme.colorScheme.surfaceContainer,
                                ),
                            )
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                when {
                    isLikedTile -> Icon(Icons.Rounded.Favorite, null, tint = Color.White, modifier = Modifier.size(22.dp))
                    coverFile != null -> OperaCoverArt(
                        coverFile = coverFile,
                        isVideo = false,
                        gamingMode = gamingMode,
                        contentDescription = title,
                        modifier = Modifier.fillMaxSize(),
                        cornerRadius = 0.dp,
                    )
                    else -> Icon(Icons.Rounded.Folder, null, tint = OperaGreen, modifier = Modifier.size(22.dp))
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 10.dp),
            )
        }
    }
}

@Composable
private fun ShelfHeader(
    title: String,
    onMore: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = MaterialTheme.typography.titleLarge)
        if (onMore != null) {
            Text(
                text = "See all",
                color = OperaGreen,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onMore)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }
    }
}

@Composable
private fun FolderShelfCard(
    node: FolderNode,
    gamingMode: Boolean,
    resolveCover: (String?) -> File?,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
        modifier = Modifier
            .width(154.dp)
            .pressScale(interaction, gamingMode)
            .clip(RoundedCornerShape(16.dp))
            .clickable(interactionSource = interaction, indication = ripple(), onClick = onClick),
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                contentAlignment = Alignment.Center,
            ) {
                val cf = resolveCover(node.folder.coverPath)
                if (cf != null) {
                    OperaCoverArt(
                        coverFile = cf,
                        isVideo = node.folder.coverVideo == 1,
                        gamingMode = gamingMode,
                        contentDescription = node.folder.name,
                        modifier = Modifier.fillMaxSize(),
                        cornerRadius = 10.dp,
                    )
                } else {
                    Icon(Icons.Rounded.Folder, null, tint = OperaGreen, modifier = Modifier.size(40.dp))
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = node.folder.name,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${node.folder.totalSongCount} songs",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SongShelf(
    title: String,
    songs: List<Song>,
    gamingMode: Boolean,
    resolveCover: (String?) -> File?,
    onPlay: (Song, List<Song>) -> Unit,
    onMore: (() -> Unit)? = null,
    leadingIcon: androidx.compose.ui.graphics.vector.ImageVector? = null,
) {
    Column {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
        ) {
            if (leadingIcon != null) {
                Icon(leadingIcon, null, tint = OperaGreen, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(6.dp))
            }
            Box(modifier = Modifier.weight(1f)) {
                ShelfHeader(title, onMore)
            }
        }
        Spacer(Modifier.height(10.dp))
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(songs, key = { it.id }) { song ->
                val interaction = remember { MutableInteractionSource() }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .width(154.dp)
                        .pressScale(interaction, gamingMode)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(interactionSource = interaction, indication = ripple()) { onPlay(song, songs) },
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Box(modifier = Modifier.clip(RoundedCornerShape(10.dp))) {
                            OperaCoverArt(
                                coverFile = resolveCover(song.coverPath),
                                isVideo = song.coverVideo == 1,
                                gamingMode = gamingMode,
                                contentDescription = song.displayTitle,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1f),
                                cornerRadius = 10.dp,
                            )
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .height(44.dp)
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.52f)),
                                        ),
                                    ),
                            )
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(6.dp)
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(OperaGreen),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    Icons.Rounded.PlayArrow,
                                    contentDescription = "Play",
                                    tint = Color(0xFF080808),
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = song.displayTitle,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = song.artist.ifBlank { "Unknown artist" },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}
