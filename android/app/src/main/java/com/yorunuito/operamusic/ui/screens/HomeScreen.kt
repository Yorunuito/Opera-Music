package com.yorunuito.operamusic.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yorunuito.operamusic.data.FolderNode
import com.yorunuito.operamusic.data.Song
import com.yorunuito.operamusic.ui.HomeFeed
import com.yorunuito.operamusic.ui.NavTab
import com.yorunuito.operamusic.ui.components.OperaCoverArt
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

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item {
            Column {
                Text(greeting, style = MaterialTheme.typography.headlineMedium)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (feed.totalSongs == 0) {
                        "Local-first music player · ready for your library"
                    } else {
                        "${feed.totalSongs} songs in your local library"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                        selected = gamingMode,
                        onClick = onToggleGaming,
                        label = { Text(if (gamingMode) "Gaming Mode: ON" else "Gaming Mode") },
                        leadingIcon = { Icon(Icons.Rounded.SportsEsports, null, Modifier.size(18.dp)) },
                    )
                }
                item {
                    FilterChip(
                        selected = false,
                        onClick = { onNavigate(NavTab.DOWNLOAD) },
                        label = { Text("Download") },
                        leadingIcon = { Icon(Icons.Rounded.Download, null, Modifier.size(18.dp)) },
                    )
                }
            }
        }

        if (feed.totalSongs == 0 && feed.rootFolders.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = "Welcome to Opera Music",
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Text(
                            text = "Scan music already on your phone, import a backup .zip from Windows Opera Music, or download songs directly from Spotify, YouTube, SoundCloud & Deezer.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = onScanDevice,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = OperaGreen,
                                    contentColor = Color(0xFF0A0A0A),
                                ),
                            ) {
                                Text("Scan Music", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(onClick = onImportBackup) {
                                Text("Import .zip")
                            }
                        }
                    }
                }
            }
        }

        if (feed.rootFolders.isNotEmpty()) {
            item {
                ShelfHeader("Your Folders", onMore = { onNavigate(NavTab.FOLDERS) })
                Spacer(Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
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

        item { Spacer(Modifier.height(90.dp)) }
    }
}

@Composable
private fun ShelfHeader(
    title: String,
    onMore: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = MaterialTheme.typography.titleLarge)
        if (onMore != null) {
            Text(
                text = "See all",
                color = OperaGreen,
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable(onClick = onMore)
                    .padding(horizontal = 6.dp, vertical = 4.dp),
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
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .width(146.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(8.dp))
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
                        cornerRadius = 8.dp,
                    )
                } else {
                    Icon(Icons.Rounded.Folder, null, tint = OperaGreen, modifier = Modifier.size(38.dp))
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
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            if (leadingIcon != null) {
                Icon(leadingIcon, null, tint = OperaGreen, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(6.dp))
            }
            Box(modifier = Modifier.weight(1f)) {
                ShelfHeader(title, onMore)
            }
        }
        Spacer(Modifier.height(10.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(songs, key = { it.id }) { song ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier
                        .width(146.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onPlay(song, songs) },
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Box {
                            OperaCoverArt(
                                coverFile = resolveCover(song.coverPath),
                                isVideo = song.coverVideo == 1,
                                gamingMode = gamingMode,
                                contentDescription = song.displayTitle,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1f),
                                cornerRadius = 8.dp,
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
                                    tint = Color(0xFF0A0A0A),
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
