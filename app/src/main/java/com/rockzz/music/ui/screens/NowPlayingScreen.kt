package com.rockzz.music.ui.screens

import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import coil3.compose.AsyncImage
import com.rockzz.music.data.lyrics.LyricsParser
import com.rockzz.music.domain.model.DownloadState
import com.rockzz.music.domain.model.Track
import com.rockzz.music.playback.PlaybackUiState
import com.rockzz.music.ui.components.ArtworkImage
import com.rockzz.music.ui.components.formatDuration
import com.rockzz.music.ui.theme.ArtworkAmbientColors
import com.rockzz.music.ui.theme.LiquidGlassCard
import com.rockzz.music.ui.theme.LiquidMeshBackground
import com.rockzz.music.ui.theme.RockzzAmber
import com.rockzz.music.ui.theme.RockzzMint
import com.rockzz.music.ui.theme.RockzzTertiary
import com.rockzz.music.ui.theme.liquidGlass
import com.rockzz.music.ui.viewmodel.LyricsUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NowPlayingScreen(
    playbackState: PlaybackUiState,
    lyricsState: LyricsUiState,
    ambientColors: ArtworkAmbientColors,
    likedTrackIds: Set<String>,
    downloadState: DownloadState,
    onClose: () -> Unit,
    onPlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleLike: (Track) -> Unit,
    onDownloadClick: (Track) -> Unit,
    onRemoveDownload: (Track) -> Unit,
    onRetryLyrics: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onSelectQueueIndex: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val track = playbackState.currentTrack
    var showQueueSheet by remember { mutableStateOf(false) }
    var showLyrics by remember { mutableStateOf(false) }

    var isScrubbing by remember { mutableStateOf(false) }
    var scrubPositionMs by remember { mutableFloatStateOf(0f) }

    val duration = playbackState.durationMs.coerceAtLeast(1L)
    val displayPos = if (isScrubbing) scrubPositionMs.toLong() else playbackState.positionMs

    val artScale by animateFloatAsState(
        targetValue = if (playbackState.isPlaying) 1f else 0.92f,
        animationSpec = tween(320),
        label = "artScale"
    )

    Box(modifier = modifier.fillMaxSize()) {
        LiquidMeshBackground(
            primaryGlow = ambientColors.primary,
            secondaryGlow = ambientColors.secondary
        )

        if (!track?.thumbnailUrl.isNullOrBlank() && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            AsyncImage(
                model = track?.thumbnailUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = if (showLyrics) 0.22f else 0.28f,
                modifier = Modifier
                    .fillMaxSize()
                    .blur(58.dp)
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Black.copy(alpha = 0.28f),
                            Color.Black.copy(alpha = if (showLyrics) 0.56f else 0.45f),
                            Color(0xFF06080E).copy(alpha = 0.88f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .liquidGlass(
                            shape = CircleShape,
                            accent = ambientColors.primary,
                            secondaryAccent = RockzzTertiary,
                            fillAlpha = 0.76f
                        )
                        .clickable(onClick = onClose),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Close Now Playing",
                        tint = Color.White
                    )
                }

                Text(
                    text = if (showLyrics) "SYNCED LYRICS" else "NOW PLAYING",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .liquidGlass(
                                shape = CircleShape,
                                accent = if (showLyrics) RockzzTertiary else ambientColors.primary,
                                secondaryAccent = RockzzMint,
                                fillAlpha = if (showLyrics) 0.86f else 0.76f
                            )
                            .clickable { showLyrics = !showLyrics },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lyrics,
                            contentDescription = "Toggle Lyrics",
                            tint = if (showLyrics) RockzzTertiary else Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .liquidGlass(
                                shape = CircleShape,
                                accent = ambientColors.secondary,
                                secondaryAccent = RockzzAmber,
                                fillAlpha = 0.76f
                            )
                            .clickable { showQueueSheet = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.QueueMusic,
                            contentDescription = "Open Queue",
                            tint = Color.White
                        )
                    }
                }
            }

            AnimatedContent(
                targetState = showLyrics,
                transitionSpec = { fadeIn(tween(260)) togetherWith fadeOut(tween(220)) },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                label = "nowPlayingBody"
            ) { lyricsVisible ->
                if (lyricsVisible) {
                    GlowySyncedLyricsSection(
                        track = track,
                        lyricsState = lyricsState,
                        positionMs = displayPos,
                        ambientColors = ambientColors,
                        onSeekTo = onSeekTo,
                        onRetry = onRetryLyrics
                    )
                } else {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Box(
                                modifier = Modifier
                                    .size(310.dp)
                                    .background(
                                        Brush.radialGradient(
                                            listOf(ambientColors.primary.copy(alpha = 0.42f), Color.Transparent)
                                        )
                                    )
                            )
                            ArtworkImage(
                                url = track?.thumbnailUrl.orEmpty(),
                                contentDescription = track?.title,
                                modifier = Modifier
                                    .size(284.dp)
                                    .scale(artScale),
                                cornerRadius = 28.dp
                            )
                        }
                    }
                }
            }

            LiquidGlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 28.dp,
                accent = ambientColors.primary,
                fillAlpha = 0.64f
            ) {
                Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
                    if (!showLyrics) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = track?.title ?: "Nothing playing",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = track?.artist ?: "Pick a song from Home or Search",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (track != null) {
                                val isLiked = track.id in likedTrackIds
                                IconButton(onClick = { onToggleLike(track) }) {
                                    Icon(
                                        imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                        contentDescription = "Favorite",
                                        tint = if (isLiked) ambientColors.primary else Color.White.copy(alpha = 0.88f)
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                    }

                    Slider(
                        value = displayPos.toFloat().coerceIn(0f, duration.toFloat()),
                        onValueChange = {
                            isScrubbing = true
                            scrubPositionMs = it
                        },
                        onValueChangeFinished = {
                            onSeekTo(scrubPositionMs.toLong())
                            isScrubbing = false
                        },
                        valueRange = 0f..duration.toFloat(),
                        colors = SliderDefaults.colors(
                            thumbColor = Color.White,
                            activeTrackColor = ambientColors.primary,
                            inactiveTrackColor = Color.White.copy(alpha = 0.16f)
                        )
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = formatDuration(displayPos),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = formatDuration(playbackState.durationMs),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onToggleShuffle) {
                            Icon(
                                imageVector = Icons.Rounded.Shuffle,
                                contentDescription = "Shuffle",
                                tint = if (playbackState.shuffleEnabled) {
                                    RockzzTertiary
                                } else {
                                    Color.White.copy(alpha = 0.84f)
                                }
                            )
                        }

                        IconButton(onClick = onSkipPrevious, modifier = Modifier.size(46.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.SkipPrevious,
                                contentDescription = "Previous",
                                tint = Color.White,
                                modifier = Modifier.size(32.dp)
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        listOf(ambientColors.primary, ambientColors.secondary, RockzzTertiary)
                                    )
                                )
                                .border(1.5.dp, Color.White.copy(alpha = 0.52f), CircleShape)
                                .clickable(onClick = onPlayPause),
                            contentAlignment = Alignment.Center
                        ) {
                            if (playbackState.isBuffering) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(26.dp),
                                    color = Color.White,
                                    strokeWidth = 3.dp
                                )
                            } else {
                                Icon(
                                    imageVector = if (playbackState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = "Play/Pause",
                                    tint = Color.White,
                                    modifier = Modifier.size(34.dp)
                                )
                            }
                        }

                        IconButton(onClick = onSkipNext, modifier = Modifier.size(46.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.SkipNext,
                                contentDescription = "Next",
                                tint = Color.White,
                                modifier = Modifier.size(32.dp)
                            )
                        }

                        IconButton(onClick = onCycleRepeat) {
                            val icon = if (playbackState.repeatMode == Player.REPEAT_MODE_ONE) {
                                Icons.Rounded.RepeatOne
                            } else {
                                Icons.Rounded.Repeat
                            }
                            Icon(
                                imageVector = icon,
                                contentDescription = "Repeat",
                                tint = if (playbackState.repeatMode != Player.REPEAT_MODE_OFF) {
                                    RockzzTertiary
                                } else {
                                    Color.White.copy(alpha = 0.84f)
                                }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .liquidGlass(
                            shape = CircleShape,
                            accent = RockzzTertiary,
                            secondaryAccent = ambientColors.primary,
                            fillAlpha = 0.72f
                        )
                        .clickable { showLyrics = !showLyrics }
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lyrics,
                        contentDescription = null,
                        tint = if (showLyrics) RockzzTertiary else Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (showLyrics) "Show Art" else "Lyrics",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                }

                Row(
                    modifier = Modifier
                        .liquidGlass(
                            shape = CircleShape,
                            accent = RockzzMint,
                            secondaryAccent = RockzzAmber,
                            fillAlpha = 0.72f
                        )
                        .clickable(onClick = onOpenEqualizer)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Equalizer,
                        contentDescription = null,
                        tint = RockzzMint,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "EQ",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                }

                if (track != null) {
                    val isDownloaded = downloadState is DownloadState.Downloaded
                    val isDownloading = downloadState is DownloadState.Downloading
                    Row(
                        modifier = Modifier
                            .liquidGlass(
                                shape = CircleShape,
                                accent = if (isDownloaded) RockzzMint else RockzzTertiary,
                                secondaryAccent = ambientColors.primary,
                                fillAlpha = 0.72f
                            )
                            .clickable(enabled = !isDownloading) {
                                if (isDownloaded) onRemoveDownload(track) else onDownloadClick(track)
                            }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        when (downloadState) {
                            is DownloadState.Downloading -> {
                                CircularProgressIndicator(
                                    progress = { downloadState.progress.coerceIn(0f, 1f) },
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = RockzzTertiary
                                )
                                Text(
                                    text = "${(downloadState.progress * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White
                                )
                            }
                            is DownloadState.Downloaded -> {
                                Icon(
                                    imageVector = Icons.Rounded.DownloadDone,
                                    contentDescription = "Remove offline download",
                                    tint = RockzzMint,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Saved",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White
                                )
                            }
                            else -> {
                                Icon(
                                    imageVector = Icons.Rounded.Download,
                                    contentDescription = "Download for offline",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Save",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
        }
    }

    if (showQueueSheet) {
        ModalBottomSheet(
            onDismissRequest = { showQueueSheet = false },
            containerColor = Color(0xFF101524)
        ) {
            Text(
                text = "Up Next (${playbackState.queue.size})",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp)
            ) {
                itemsIndexed(playbackState.queue) { index, item ->
                    val isCurrent = index == playbackState.currentIndex
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onSelectQueueIndex(index)
                                showQueueSheet = false
                            }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ArtworkImage(
                            url = item.thumbnailUrl,
                            contentDescription = item.title,
                            modifier = Modifier.size(44.dp),
                            cornerRadius = 11.dp
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 12.dp)
                        ) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (isCurrent) ambientColors.primary else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = item.artist,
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

@Composable
private fun GlowySyncedLyricsSection(
    track: Track?,
    lyricsState: LyricsUiState,
    positionMs: Long,
    ambientColors: ArtworkAmbientColors,
    onSeekTo: (Long) -> Unit,
    onRetry: () -> Unit
) {
    val lines = lyricsState.result.lines
    val activeIndex = remember(lines, positionMs, lyricsState.result.isSynced) {
        if (lyricsState.result.isSynced) {
            LyricsParser.findActiveLineIndex(lines, positionMs)
        } else {
            -1
        }
    }
    val listState = rememberLazyListState()

    LaunchedEffect(activeIndex) {
        if (activeIndex >= 0 && lines.isNotEmpty()) {
            val target = (activeIndex - 2).coerceAtLeast(0)
            listState.animateScrollToItem(target)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(vertical = 10.dp)
    ) {
        if (track != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlass(shape = RoundedCornerShape(18.dp), accent = ambientColors.primary, fillAlpha = 0.50f)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ArtworkImage(
                    url = track.thumbnailUrl,
                    contentDescription = track.title,
                    modifier = Modifier.size(40.dp),
                    cornerRadius = 10.dp
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = track.artist,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (lyricsState.result.lines.isNotEmpty()) {
                    val badgeText = if (lyricsState.result.isSynced) {
                        "Synced"
                    } else {
                        "Plain"
                    }
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.16f))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        when {
            track == null -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = "Play a song to view synced lyrics",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            lyricsState.isLoading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = ambientColors.primary)
                }
            }

            lyricsState.error != null -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(lyricsState.error, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(10.dp))
                        Button(onClick = onRetry) { Text("Retry") }
                    }
                }
            }

            lines.isEmpty() -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "No lyrics available for this track",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(10.dp))
                        Button(onClick = onRetry) { Text("Try Again") }
                    }
                }
            }

            else -> {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(vertical = 36.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                        .drawWithContent {
                            drawContent()
                            drawRect(
                                brush = Brush.verticalGradient(
                                    0f to Color.Transparent,
                                    0.08f to Color.Black,
                                    0.90f to Color.Black,
                                    1f to Color.Transparent
                                ),
                                blendMode = BlendMode.DstIn
                            )
                        }
                ) {
                    itemsIndexed(lines) { index, line ->
                        val isActive = index == activeIndex
                        val isPast = activeIndex >= 0 && index < activeIndex
                        val scale by animateFloatAsState(
                            targetValue = if (isActive) 1.04f else 0.96f,
                            animationSpec = tween(220),
                            label = "lyricScale_$index"
                        )
                        val textColor = when {
                            isActive -> Color.White
                            !lyricsState.result.isSynced -> Color.White.copy(alpha = 0.86f)
                            isPast -> Color.White.copy(alpha = 0.34f)
                            else -> Color.White.copy(alpha = 0.56f)
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .scale(scale)
                                .clip(RoundedCornerShape(16.dp))
                                .then(
                                    if (isActive) {
                                        Modifier
                                            .background(
                                                Brush.horizontalGradient(
                                                    listOf(
                                                        ambientColors.primary.copy(alpha = 0.28f),
                                                        ambientColors.secondary.copy(alpha = 0.18f)
                                                    )
                                                )
                                            )
                                            .border(
                                                1.dp,
                                                Color.White.copy(alpha = 0.25f),
                                                RoundedCornerShape(16.dp)
                                            )
                                    } else {
                                        Modifier
                                    }
                                )
                                .clickable(enabled = lyricsState.result.isSynced && line.timeMs >= 0L) {
                                    onSeekTo(line.timeMs)
                                }
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = line.text,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontSize = if (isActive) 22.sp else 18.sp,
                                    lineHeight = if (isActive) 29.sp else 25.sp,
                                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                                    shadow = if (isActive) {
                                        Shadow(
                                            color = ambientColors.primary.copy(alpha = 0.95f),
                                            offset = Offset.Zero,
                                            blurRadius = 28f
                                        )
                                    } else {
                                        Shadow.None
                                    }
                                ),
                                color = textColor
                            )
                        }
                    }
                }
            }
        }
    }
}
