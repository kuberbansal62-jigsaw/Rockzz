package com.rockzz.music.ui.screens

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.rockzz.music.domain.model.DownloadState
import com.rockzz.music.domain.model.MediaCollection
import com.rockzz.music.domain.model.Track
import com.rockzz.music.ui.components.ArtworkImage
import com.rockzz.music.ui.components.CollectionCard
import com.rockzz.music.ui.components.TrackRow
import com.rockzz.music.ui.theme.RockzzTertiary
import com.rockzz.music.ui.theme.liquidGlass
import com.rockzz.music.ui.viewmodel.CollectionUiState

@Composable
fun CollectionDetailScreen(
    uiState: CollectionUiState,
    currentTrackId: String?,
    likedTrackIds: Set<String>,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onOpenCollection: (MediaCollection) -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onToggleLike: (Track) -> Unit,
    onPlayNext: (Track) -> Unit,
    onAddToQueue: (Track) -> Unit,
    modifier: Modifier = Modifier,
    downloadStateFor: (String) -> DownloadState = { DownloadState.NotDownloaded },
    onDownloadTrack: (Track) -> Unit = {},
    onRemoveDownload: (String) -> Unit = {}
) {
    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .liquidGlass(shape = CircleShape, fillAlpha = 0.72f)
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = Color.White
                )
            }
            Spacer(Modifier.width(12.dp))
            Text(
                text = uiState.detail?.title ?: "Collection",
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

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
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(uiState.error, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(12.dp))
                        Button(onClick = onRetry) { Text("Retry") }
                    }
                }
            }

            uiState.detail != null -> {
                val detail = uiState.detail
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 190.dp)
                ) {
                    item(key = "detail_header") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp)
                        ) {
                            if (detail.thumbnailUrl.isNotBlank() && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                AsyncImage(
                                    model = detail.thumbnailUrl,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    alpha = 0.28f,
                                    modifier = Modifier
                                        .matchParentSize()
                                        .blur(28.dp)
                                )
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .liquidGlass(fillAlpha = 0.56f)
                                    .padding(18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                if (detail.isArtist) {
                                    Box(
                                        modifier = Modifier
                                            .size(164.dp)
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = 0.08f))
                                            .border(2.dp, RockzzTertiary.copy(alpha = 0.65f), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (detail.thumbnailUrl.isNotBlank()) {
                                            AsyncImage(
                                                model = detail.thumbnailUrl,
                                                contentDescription = detail.title,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.matchParentSize()
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Rounded.Person,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(56.dp)
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(10.dp))
                                    Text(
                                        text = "ARTIST",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = RockzzTertiary
                                    )
                                } else {
                                    ArtworkImage(
                                        url = detail.thumbnailUrl,
                                        contentDescription = detail.title,
                                        modifier = Modifier.size(184.dp),
                                        cornerRadius = 20.dp
                                    )
                                }
                                Spacer(Modifier.height(14.dp))
                                Text(
                                    text = detail.title,
                                    style = MaterialTheme.typography.titleLarge,
                                    textAlign = TextAlign.Center
                                )
                                if (detail.subtitle.isNotBlank()) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = detail.subtitle,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                }
                                if (detail.tracks.isNotEmpty()) {
                                    Spacer(Modifier.height(16.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(CircleShape)
                                                .background(
                                                    Brush.horizontalGradient(
                                                        listOf(
                                                            MaterialTheme.colorScheme.primary,
                                                            MaterialTheme.colorScheme.secondary
                                                        )
                                                    )
                                                )
                                                .border(1.dp, Color.White.copy(alpha = 0.28f), CircleShape)
                                                .clickable { onPlayTrack(detail.tracks.first(), detail.tracks) }
                                                .padding(vertical = 11.dp),
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White)
                                            Spacer(Modifier.width(6.dp))
                                            Text("Play All", fontWeight = FontWeight.SemiBold, color = Color.White)
                                        }
                                        Row(
                                            modifier = Modifier
                                                .weight(1f)
                                                .liquidGlass(shape = CircleShape, fillAlpha = 0.58f)
                                                .clickable {
                                                    val shuffled = detail.tracks.shuffled()
                                                    onPlayTrack(shuffled.first(), shuffled)
                                                }
                                                .padding(vertical = 11.dp),
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Rounded.Shuffle, contentDescription = null, tint = Color.White)
                                            Spacer(Modifier.width(6.dp))
                                            Text("Shuffle", fontWeight = FontWeight.SemiBold, color = Color.White)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (detail.isArtist && detail.tracks.isNotEmpty()) {
                        item(key = "top_songs_header") {
                            Text(
                                text = "Top Songs",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp)
                            )
                        }
                    }

                    items(detail.tracks, key = { it.id }) { track ->
                        TrackRow(
                            track = track,
                            isPlaying = track.id == currentTrackId,
                            isLiked = track.id in likedTrackIds,
                            downloadState = downloadStateFor(track.id),
                            onClick = { onPlayTrack(track, detail.tracks) },
                            onToggleLike = { onToggleLike(track) },
                            onPlayNext = { onPlayNext(track) },
                            onAddToQueue = { onAddToQueue(track) },
                            onDownloadClick = { onDownloadTrack(track) },
                            onRemoveDownload = { onRemoveDownload(track.id) }
                        )
                    }

                    detail.sections.forEachIndexed { idx, section ->
                        if (section.collections.isNotEmpty()) {
                            item(key = "artist_sec_hdr_${idx}_${section.title}") {
                                Text(
                                    text = section.title,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 10.dp)
                                )
                            }
                            item(key = "artist_sec_row_${idx}_${section.title}") {
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    items(
                                        items = section.collections,
                                        key = { "sec_${idx}_${it.id}" }
                                    ) { collection ->
                                        CollectionCard(
                                            collection = collection,
                                            onClick = { onOpenCollection(collection) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
