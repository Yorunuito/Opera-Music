package com.yorunuito.operamusic.ui.screens

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.yorunuito.operamusic.data.Song
import com.yorunuito.operamusic.ui.components.OperaEmptyState
import com.yorunuito.operamusic.ui.components.SongRow
import com.yorunuito.operamusic.ui.components.pressScale
import com.yorunuito.operamusic.ui.theme.OperaGreen
import java.io.File

private enum class LibraryFilterMode(val label: String) {
    ALL("All"),
    LIKED("Liked"),
    RECENT("Recent"),
    MOST_PLAYED("Most Played"),
    TITLE_AZ("A–Z"),
}

@Composable
fun LibraryScreen(
    songs: List<Song>,
    currentSongId: Long?,
    isPlaying: Boolean,
    gamingMode: Boolean,
    resolveCover: (String?) -> File?,
    onPlaySong: (Song, List<Song>) -> Unit,
    onPlayAll: (List<Song>, Boolean) -> Unit,
    onToggleFavorite: (Song) -> Unit,
    onSongMenu: (Song) -> Unit,
) {
    var search by remember { mutableStateOf("") }
    var filterMode by remember { mutableStateOf(LibraryFilterMode.ALL) }

    val filtered = remember(songs, search, filterMode) {
        val q = search.trim().lowercase()
        val base = songs.filter { s ->
            (filterMode != LibraryFilterMode.LIKED || s.favorite == 1) &&
                (q.isEmpty() ||
                    s.displayTitle.lowercase().contains(q) ||
                    s.artist.lowercase().contains(q) ||
                    s.album.lowercase().contains(q))
        }
        when (filterMode) {
            LibraryFilterMode.ALL, LibraryFilterMode.LIKED -> base
            LibraryFilterMode.RECENT -> base.sortedByDescending { it.createdAt }
            LibraryFilterMode.MOST_PLAYED -> base.sortedWith(compareByDescending<Song> { it.playCount }.thenByDescending { it.lastPlayedAt })
            LibraryFilterMode.TITLE_AZ -> base.sortedBy { it.displayTitle.lowercase() }
        }
    }

    val totalMinutes = remember(filtered) {
        (filtered.sumOf { it.duration ?: 0.0 } / 60.0).toInt()
    }
    val summaryText = remember(filtered.size, totalMinutes) {
        val durLabel = when {
            totalMinutes >= 60 -> "${totalMinutes / 60}h ${totalMinutes % 60}m"
            totalMinutes > 0 -> "${totalMinutes}m"
            else -> ""
        }
        if (durLabel.isNotEmpty()) "${filtered.size} songs · $durLabel" else "${filtered.size} songs"
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.padding(top = 12.dp, bottom = 6.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Library", style = MaterialTheme.typography.headlineMedium)
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                ) {
                    Text(
                        text = summaryText,
                        style = MaterialTheme.typography.labelMedium,
                        color = OperaGreen,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Search songs, artists, albums…") },
                leadingIcon = { Icon(Icons.Rounded.Search, null) },
                trailingIcon = {
                    if (search.isNotEmpty()) {
                        IconButton(onClick = { search = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            )
            Spacer(Modifier.height(10.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(LibraryFilterMode.entries) { mode ->
                    FilterChip(
                        selected = filterMode == mode,
                        onClick = { filterMode = mode },
                        label = { Text(mode.label) },
                        leadingIcon = if (mode == LibraryFilterMode.LIKED) {
                            { Icon(Icons.Rounded.Favorite, null, Modifier.size(16.dp)) }
                        } else {
                            null
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = OperaGreen.copy(alpha = 0.2f),
                            selectedLabelColor = OperaGreen,
                            selectedLeadingIconColor = OperaGreen,
                        ),
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            val playInteraction = remember { MutableInteractionSource() }
            val shuffleInteraction = remember { MutableInteractionSource() }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    onClick = { onPlayAll(filtered, false) },
                    enabled = filtered.isNotEmpty(),
                    interactionSource = playInteraction,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = OperaGreen,
                        contentColor = Color(0xFF080808),
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .pressScale(playInteraction, gamingMode, pressedScale = 0.97f),
                ) {
                    Icon(Icons.Rounded.PlayArrow, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Play", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = { onPlayAll(filtered, true) },
                    enabled = filtered.isNotEmpty(),
                    interactionSource = shuffleInteraction,
                    modifier = Modifier
                        .weight(1f)
                        .pressScale(shuffleInteraction, gamingMode, pressedScale = 0.97f),
                ) {
                    Icon(Icons.Rounded.Shuffle, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Shuffle")
                }
            }
        }

        if (filtered.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.Center,
            ) {
                if (songs.isEmpty()) {
                    OperaEmptyState(
                        icon = Icons.Rounded.LibraryMusic,
                        title = "Your library is empty",
                        subtitle = "Scan your phone, download a track, or import a Windows backup in Settings.",
                    )
                } else {
                    OperaEmptyState(
                        icon = Icons.Rounded.SearchOff,
                        title = "No matching songs",
                        subtitle = "Try a different keyword or reset your active filter.",
                        primaryLabel = "Reset filters",
                        onPrimary = {
                            search = ""
                            filterMode = LibraryFilterMode.ALL
                        },
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 10.dp, end = 10.dp, bottom = 110.dp),
            ) {
                items(filtered, key = { it.id }) { song ->
                    SongRow(
                        song = song,
                        coverFile = resolveCover(song.coverPath),
                        isCurrent = song.id == currentSongId,
                        isPlaying = isPlaying,
                        gamingMode = gamingMode,
                        onClick = { onPlaySong(song, filtered) },
                        onToggleFavorite = { onToggleFavorite(song) },
                        onMore = { onSongMenu(song) },
                    )
                }
            }
        }
    }
}
