package com.rockzz.music.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.rockzz.music.data.offline.formatBytes
import com.rockzz.music.domain.model.DownloadState
import com.rockzz.music.domain.model.MediaCollection
import com.rockzz.music.domain.model.Track
import com.rockzz.music.domain.model.YouTubeAccount
import com.rockzz.music.domain.model.YouTubeProfileOption
import com.rockzz.music.ui.components.ArtworkImage
import com.rockzz.music.ui.components.TrackRow
import com.rockzz.music.ui.theme.LiquidFilterPill
import com.rockzz.music.ui.theme.LiquidGlassCard
import com.rockzz.music.ui.theme.RockzzAmber
import com.rockzz.music.ui.theme.RockzzMint
import com.rockzz.music.ui.theme.RockzzTertiary
import com.rockzz.music.ui.theme.liquidGlass
import kotlin.math.roundToInt

@Composable
fun LibraryScreen(
    account: YouTubeAccount,
    availableProfiles: List<YouTubeProfileOption>,
    ytPlaylists: List<MediaCollection>,
    isLoadingYtPlaylists: Boolean,
    likedTracks: List<Track>,
    recentTracks: List<Track>,
    offlineTracks: List<Track>,
    downloadsBytes: Long,
    smartCacheBytes: Long,
    maxStorageMb: Int,
    downloadStateFor: (String) -> DownloadState,
    currentTrackId: String?,
    onSignInClick: () -> Unit,
    onSwitchProfile: (YouTubeProfileOption) -> Unit,
    onSignOutClick: () -> Unit,
    onRefreshYtPlaylists: () -> Unit,
    onOpenCollection: (MediaCollection) -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onToggleLike: (Track) -> Unit,
    onPlayNext: (Track) -> Unit,
    onAddToQueue: (Track) -> Unit,
    onDownloadTrack: (Track) -> Unit,
    onDeleteDownload: (String) -> Unit,
    onClearAllDownloads: () -> Unit,
    onClearSmartCache: () -> Unit,
    onMaxStorageMbChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var showAccountDialog by remember { mutableStateOf(false) }
    val likedIds = remember(likedTracks) { likedTracks.map { it.id }.toSet() }

    val activeList = when (selectedTab) {
        0 -> likedTracks
        1 -> recentTracks
        3 -> offlineTracks
        else -> emptyList()
    }

    Column(modifier = modifier.fillMaxSize()) {
        Text(
            text = "Library",
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
        )

        LiquidGlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            cornerRadius = 20.dp,
            accent = RockzzMint,
            secondaryAccent = RockzzTertiary,
            fillAlpha = 0.66f
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (account.isSignedIn && account.avatarUrl.isNotBlank()) {
                    AsyncImage(
                        model = account.avatarUrl,
                        contentDescription = account.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.AccountCircle,
                        contentDescription = null,
                        modifier = Modifier.size(42.dp),
                        tint = if (account.isSignedIn) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            Color.White.copy(alpha = 0.85f)
                        }
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (account.isSignedIn) account.name else "YouTube Music Account",
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (account.isSignedIn) {
                            account.handle.ifBlank { "Synced with YouTube Music" }
                        } else {
                            "Sign in to sync your mixes & playlists"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (account.isSignedIn) {
                    TextButton(onClick = { showAccountDialog = true }) {
                        Text("Switch")
                    }
                } else {
                    Button(onClick = onSignInClick) {
                        Text("Sign in")
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                LiquidFilterPill(
                    label = "Liked (${likedTracks.size})",
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 }
                )
            }
            item {
                LiquidFilterPill(
                    label = "Recent (${recentTracks.size})",
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 }
                )
            }
            item {
                LiquidFilterPill(
                    label = "Downloads (${offlineTracks.size})",
                    selected = selectedTab == 3,
                    accentColor = RockzzMint,
                    onClick = { selectedTab = 3 }
                )
            }
            item {
                LiquidFilterPill(
                    label = "YT Music",
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 }
                )
            }
        }

        if (selectedTab == 3) {
            StorageAndCacheCard(
                downloadsBytes = downloadsBytes,
                smartCacheBytes = smartCacheBytes,
                maxStorageMb = maxStorageMb,
                hasDownloads = offlineTracks.isNotEmpty(),
                onMaxStorageMbChange = onMaxStorageMbChange,
                onClearSmartCache = onClearSmartCache,
                onClearAllDownloads = onClearAllDownloads
            )
        }

        if (selectedTab == 2) {
            when {
                !account.isSignedIn -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        LiquidGlassCard {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "Sign in with YouTube Music to load your playlists and Liked Music.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(12.dp))
                                Button(onClick = onSignInClick) {
                                    Text("Sign in with YouTube Music")
                                }
                            }
                        }
                    }
                }

                isLoadingYtPlaylists && ytPlaylists.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 190.dp)
                    ) {
                        item(key = "yt_header") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Your YouTube Music Library",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                IconButton(onClick = onRefreshYtPlaylists) {
                                    Icon(
                                        Icons.Rounded.Refresh,
                                        contentDescription = "Refresh playlists",
                                        tint = Color.White
                                    )
                                }
                            }
                        }
                        items(ytPlaylists, key = { it.id }) { collection ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 4.dp)
                                    .liquidGlass(shape = RoundedCornerShape(18.dp), fillAlpha = 0.45f)
                                    .clickable { onOpenCollection(collection) }
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (collection.thumbnailUrl.isNotBlank()) {
                                    ArtworkImage(
                                        url = collection.thumbnailUrl,
                                        contentDescription = collection.title,
                                        modifier = Modifier.size(52.dp),
                                        cornerRadius = 12.dp
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(52.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.PlaylistPlay,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(30.dp)
                                        )
                                    }
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = collection.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (collection.subtitle.isNotBlank()) {
                                        Text(
                                            text = collection.subtitle,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            if (activeList.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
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
                            .clickable { onPlayTrack(activeList.first(), activeList) }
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
                                val shuffled = activeList.shuffled()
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

            if (activeList.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = when (selectedTab) {
                            0 -> "Tap the heart icon on any song to save it here."
                            1 -> "Songs you play will appear here."
                            else -> "Tap Save on Now Playing (or a song's ⋮ menu) to listen offline with synced lyrics."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 190.dp)
                ) {
                    items(activeList, key = { "${selectedTab}_${it.id}" }) { track ->
                        TrackRow(
                            track = track,
                            isPlaying = track.id == currentTrackId,
                            isLiked = track.id in likedIds,
                            downloadState = downloadStateFor(track.id),
                            onClick = { onPlayTrack(track, activeList) },
                            onToggleLike = { onToggleLike(track) },
                            onPlayNext = { onPlayNext(track) },
                            onAddToQueue = { onAddToQueue(track) },
                            onDownloadClick = { onDownloadTrack(track) },
                            onRemoveDownload = { onDeleteDownload(track.id) }
                        )
                    }
                }
            }
        }
    }

    if (showAccountDialog) {
        AccountSwitcherDialog(
            account = account,
            availableProfiles = availableProfiles,
            onSelectProfile = { profile ->
                showAccountDialog = false
                onSwitchProfile(profile)
            },
            onSignOut = {
                showAccountDialog = false
                onSignOutClick()
            },
            onDismiss = { showAccountDialog = false }
        )
    }
}

@Composable
private fun StorageAndCacheCard(
    downloadsBytes: Long,
    smartCacheBytes: Long,
    maxStorageMb: Int,
    hasDownloads: Boolean,
    onMaxStorageMbChange: (Int) -> Unit,
    onClearSmartCache: () -> Unit,
    onClearAllDownloads: () -> Unit
) {
    LiquidGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        cornerRadius = 20.dp,
        accent = RockzzAmber,
        secondaryAccent = RockzzMint,
        fillAlpha = 0.64f
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Offline Storage & Smart Cache",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "${formatBytes(downloadsBytes)} / ${formatBytes(maxStorageMb * 1024L * 1024L)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = RockzzMint
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Smart Stream Cache: ${formatBytes(smartCacheBytes)} (auto-evicts oldest)",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(6.dp))
            Slider(
                value = maxStorageMb.toFloat(),
                onValueChange = { onMaxStorageMbChange((it / 50f).roundToInt() * 50) },
                valueRange = 250f..4096f,
                colors = SliderDefaults.colors(
                    thumbColor = Color.White,
                    activeTrackColor = RockzzMint,
                    inactiveTrackColor = Color.White.copy(alpha = 0.16f)
                )
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TextButton(
                    onClick = onClearSmartCache,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Clear Cache", color = RockzzTertiary)
                }
                TextButton(
                    onClick = onClearAllDownloads,
                    enabled = hasDownloads,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        Icons.Rounded.DeleteOutline,
                        contentDescription = null,
                        tint = if (hasDownloads) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        "Delete All",
                        color = if (hasDownloads) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
