package com.rockzz.music.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.rockzz.music.domain.model.CollectionType
import com.rockzz.music.domain.model.DownloadState
import com.rockzz.music.domain.model.MediaCollection
import com.rockzz.music.domain.model.SearchFilter
import com.rockzz.music.domain.model.Track
import com.rockzz.music.ui.components.ArtistRow
import com.rockzz.music.ui.components.CollectionCard
import com.rockzz.music.ui.components.TrackRow
import com.rockzz.music.ui.theme.LiquidFilterPill
import com.rockzz.music.ui.theme.LiquidGlassCard
import com.rockzz.music.ui.theme.LiquidPrismPalette
import com.rockzz.music.ui.theme.RockzzTertiary
import com.rockzz.music.ui.theme.liquidGlass
import com.rockzz.music.ui.viewmodel.SearchUiState

private val QUICK_SEARCH_MOODS = listOf(
    "Lo-Fi Beats",
    "Top Hits",
    "Workout",
    "Chill Vibes",
    "Rock Classics",
    "Electronic",
    "Acoustic",
    "Late Night Drive"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    uiState: SearchUiState,
    currentTrackId: String?,
    likedTrackIds: Set<String>,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    onSelectFilter: (SearchFilter) -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onToggleLike: (Track) -> Unit,
    onPlayNext: (Track) -> Unit,
    onAddToQueue: (Track) -> Unit,
    onOpenCollection: (MediaCollection) -> Unit,
    modifier: Modifier = Modifier,
    downloadStateFor: (String) -> DownloadState = { DownloadState.NotDownloaded },
    onDownloadTrack: (Track) -> Unit = {},
    onRemoveDownload: (String) -> Unit = {}
) {
    val keyboard = LocalSoftwareKeyboardController.current

    Column(modifier = modifier.fillMaxSize()) {
        Text(
            text = "Search",
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 6.dp)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .liquidGlass(
                    shape = CircleShape,
                    accent = RockzzTertiary,
                    secondaryAccent = MaterialTheme.colorScheme.secondary,
                    fillAlpha = 0.70f
                )
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = RockzzTertiary
            )
            Spacer(Modifier.width(10.dp))
            Box(modifier = Modifier.weight(1f)) {
                if (uiState.query.isEmpty()) {
                    Text(
                        text = "Songs, artists, albums, playlists...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                BasicTextField(
                    value = uiState.query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = Color.White),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            keyboard?.hide()
                            onSearch()
                        }
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (uiState.query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(
                        Icons.Rounded.Clear,
                        contentDescription = "Clear query",
                        tint = Color.White
                    )
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(SearchFilter.entries) { filter ->
                LiquidFilterPill(
                    label = filter.label,
                    selected = uiState.filter == filter,
                    onClick = { onSelectFilter(filter) }
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        when {
            uiState.isLoading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            }

            uiState.error != null -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    LiquidGlassCard {
                        Text(
                            text = uiState.error,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(20.dp)
                        )
                    }
                }
            }

            !uiState.hasSearched -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = "Explore Vibes",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(12.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        QUICK_SEARCH_MOODS.forEachIndexed { idx, mood ->
                            LiquidFilterPill(
                                label = mood,
                                selected = false,
                                accentColor = LiquidPrismPalette[idx % LiquidPrismPalette.size],
                                onClick = {
                                    onQueryChange(mood)
                                    keyboard?.hide()
                                    onSearch()
                                }
                            )
                        }
                    }
                }
            }

            uiState.results.tracks.isEmpty() && uiState.results.collections.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No results found for \"${uiState.query}\"",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            else -> {
                val artists = uiState.results.collections.filter { it.type == CollectionType.ARTIST }
                val albumsAndPlaylists = uiState.results.collections.filter { it.type != CollectionType.ARTIST }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 190.dp)
                ) {
                    if (artists.isNotEmpty()) {
                        item(key = "artists_title") {
                            Text(
                                text = "Artists",
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                            )
                        }
                        if (uiState.filter == SearchFilter.ARTISTS) {
                            items(artists, key = { "artist_row_${it.id}" }) { artist ->
                                ArtistRow(
                                    artist = artist,
                                    onClick = { onOpenCollection(artist) }
                                )
                            }
                        } else {
                            item(key = "artists_row") {
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    items(artists, key = { "artist_card_${it.id}" }) { artist ->
                                        CollectionCard(
                                            collection = artist,
                                            onClick = { onOpenCollection(artist) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (albumsAndPlaylists.isNotEmpty()) {
                        item(key = "collections_title") {
                            Text(
                                text = "Albums & Playlists",
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                            )
                        }
                        item(key = "collections_row") {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(albumsAndPlaylists, key = { it.id }) { collection ->
                                    CollectionCard(
                                        collection = collection,
                                        onClick = { onOpenCollection(collection) }
                                    )
                                }
                            }
                        }
                    }

                    if (uiState.results.tracks.isNotEmpty()) {
                        item(key = "songs_title") {
                            Text(
                                text = "Songs",
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                            )
                        }
                        items(uiState.results.tracks, key = { it.id }) { track ->
                            TrackRow(
                                track = track,
                                isPlaying = track.id == currentTrackId,
                                isLiked = track.id in likedTrackIds,
                                downloadState = downloadStateFor(track.id),
                                onClick = { onPlayTrack(track, uiState.results.tracks) },
                                onToggleLike = { onToggleLike(track) },
                                onPlayNext = { onPlayNext(track) },
                                onAddToQueue = { onAddToQueue(track) },
                                onDownloadClick = { onDownloadTrack(track) },
                                onRemoveDownload = { onRemoveDownload(track.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}
