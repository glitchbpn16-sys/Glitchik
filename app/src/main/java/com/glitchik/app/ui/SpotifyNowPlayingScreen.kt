package com.glitchik.app.ui

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import androidx.media3.common.Player
import java.util.Locale

private val SpotifyBlack = Color(0xFF121212)
private val SpotifySurface = Color(0xFF181818)
private val SpotifyWhite = Color(0xFFFFFFFF)
private val SpotifyMuted = Color(0xFFB3B3B3)
private val SpotifyGreen = Color(0xFF1DB954)
private val SpotifyTrack = Color(0xFF5E5E5E)

@Composable
internal fun SpotifyNowPlayingScreen(
    modifier: Modifier = Modifier,
    title: String,
    artist: String,
    artworkUri: Uri?,
    isPlaying: Boolean,
    isShuffle: Boolean,
    repeatMode: Int,
    positionMs: Float,
    durationMs: Float,
    isScrubbing: Boolean,
    scrubPosition: Float,
    hasTrack: Boolean,
    queueCount: Int,
    sourceUrl: String?,
    onClosePlayer: () -> Unit,
    onOpenQueue: () -> Unit,
    onScrubStart: () -> Unit,
    onScrub: (Float) -> Unit,
    onScrubEnd: () -> Unit,
    onTogglePlay: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onToggleShuffle: () -> Unit,
    onToggleRepeat: () -> Unit,
    playbackSpeed: Float,
    onPlaybackSpeedChange: (Float) -> Unit,
    playbackPitch: Float,
    onPlaybackPitchChange: (Float) -> Unit,
    playbackToolsEnabled: Boolean,
    onStartSleepTimer: (Int) -> Unit,
    onCancelSleepTimer: () -> Unit,
    onPickAudio: () -> Unit,
    onOpenLyrics: () -> Unit,
    onOpenSourceLink: (String) -> Unit
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(SpotifyBlack)
    ) {
        val landscape = maxWidth > maxHeight
        val displayedPosition = if (isScrubbing) scrubPosition else positionMs
        val artworkSize = if (landscape) {
            minOf(maxWidth * 0.36f, maxHeight * 0.70f).coerceIn(180.dp, 360.dp)
        } else {
            minOf(maxWidth - 48.dp, maxHeight * 0.43f).coerceIn(200.dp, 420.dp)
        }

        if (landscape) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp, vertical = 8.dp)
            ) {
                SpotifyPlayerTopBar(onClosePlayer = onClosePlayer, onOpenQueue = onOpenQueue)
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(28.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.weight(0.95f).fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        SpotifyCover(artworkUri, artworkSize)
                    }
                    Column(
                        modifier = Modifier
                            .weight(1.05f)
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.Center
                    ) {
                        SpotifyTrackInfo(title = title, artist = artist)
                        Spacer(Modifier.height(12.dp))
                        SpotifyProgress(
                            positionMs = displayedPosition,
                            durationMs = durationMs,
                            enabled = hasTrack && durationMs > 0f,
                            isScrubbing = isScrubbing,
                            onScrubStart = onScrubStart,
                            onScrub = onScrub,
                            onScrubEnd = onScrubEnd
                        )
                        Spacer(Modifier.height(8.dp))
                        SpotifyTransport(
                            isPlaying = isPlaying,
                            isShuffle = isShuffle,
                            repeatMode = repeatMode,
                            hasTrack = hasTrack,
                            onTogglePlay = onTogglePlay,
                            onPrevious = onPrevious,
                            onNext = onNext,
                            onToggleShuffle = onToggleShuffle,
                            onToggleRepeat = onToggleRepeat
                        )
                        PlaybackToolsRow(
                            speed = playbackSpeed,
                            pitch = playbackPitch,
                            enabled = playbackToolsEnabled,
                            onSpeedChange = onPlaybackSpeedChange,
                            onPitchChange = onPlaybackPitchChange,
                            onStartSleepTimer = onStartSleepTimer,
                            onCancelSleepTimer = onCancelSleepTimer
                        )
                        SpotifySecondaryActions(
                            queueCount = queueCount,
                            hasTrack = hasTrack,
                            sourceUrl = sourceUrl,
                            onOpenQueue = onOpenQueue,
                            onPickAudio = onPickAudio,
                            onOpenLyrics = onOpenLyrics,
                            onOpenSourceLink = onOpenSourceLink
                        )
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                SpotifyPlayerTopBar(onClosePlayer = onClosePlayer, onOpenQueue = onOpenQueue)
                Spacer(Modifier.height(18.dp))
                SpotifyCover(artworkUri, artworkSize)
                Spacer(Modifier.height(25.dp))
                SpotifyTrackInfo(title = title, artist = artist)
                Spacer(Modifier.height(10.dp))
                SpotifyProgress(
                    positionMs = displayedPosition,
                    durationMs = durationMs,
                    enabled = hasTrack && durationMs > 0f,
                    isScrubbing = isScrubbing,
                    onScrubStart = onScrubStart,
                    onScrub = onScrub,
                    onScrubEnd = onScrubEnd
                )
                Spacer(Modifier.height(10.dp))
                SpotifyTransport(
                    isPlaying = isPlaying,
                    isShuffle = isShuffle,
                    repeatMode = repeatMode,
                    hasTrack = hasTrack,
                    onTogglePlay = onTogglePlay,
                    onPrevious = onPrevious,
                    onNext = onNext,
                    onToggleShuffle = onToggleShuffle,
                    onToggleRepeat = onToggleRepeat
                )
                Spacer(Modifier.height(16.dp))
                PlaybackToolsRow(
                    speed = playbackSpeed,
                    pitch = playbackPitch,
                    enabled = playbackToolsEnabled,
                    onSpeedChange = onPlaybackSpeedChange,
                    onPitchChange = onPlaybackPitchChange,
                    onStartSleepTimer = onStartSleepTimer,
                    onCancelSleepTimer = onCancelSleepTimer
                )
                SpotifySecondaryActions(
                    queueCount = queueCount,
                    hasTrack = hasTrack,
                    sourceUrl = sourceUrl,
                    onOpenQueue = onOpenQueue,
                    onPickAudio = onPickAudio,
                    onOpenLyrics = onOpenLyrics,
                    onOpenSourceLink = onOpenSourceLink
                )
            }
        }
    }
}

@Composable
private fun SpotifyPlayerTopBar(
    onClosePlayer: () -> Unit,
    onOpenQueue: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().height(48.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onClosePlayer) {
            Icon(
                Icons.Filled.ArrowBack,
                contentDescription = "Закрыть полноэкранный плеер",
                tint = SpotifyWhite
            )
        }
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
            Text(
                text = "СЕЙЧАС ИГРАЕТ",
                color = SpotifyWhite,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.4.sp
            )
        }
        IconButton(onClick = onOpenQueue) {
            Icon(
                Icons.Filled.QueueMusic,
                contentDescription = "Открыть очередь",
                tint = SpotifyWhite
            )
        }
    }
}

@Composable
private fun SpotifyCover(artworkUri: Uri?, size: androidx.compose.ui.unit.Dp) {
    Surface(
        modifier = Modifier.size(size),
        shape = RoundedCornerShape(4.dp),
        color = SpotifySurface,
        shadowElevation = 18.dp
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (artworkUri != null) {
                AsyncImage(
                    model = artworkUri,
                    contentDescription = "Обложка текущего трека",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(
                    Icons.Filled.MusicNote,
                    contentDescription = "Обложка отсутствует",
                    tint = SpotifyMuted,
                    modifier = Modifier.size(72.dp)
                )
            }
        }
    }
}

@Composable
private fun SpotifyTrackInfo(title: String, artist: String) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = title,
            color = SpotifyWhite,
            fontSize = 23.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = artist,
            color = SpotifyMuted,
            fontSize = 15.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SpotifyProgress(
    positionMs: Float,
    durationMs: Float,
    enabled: Boolean,
    isScrubbing: Boolean,
    onScrubStart: () -> Unit,
    onScrub: (Float) -> Unit,
    onScrubEnd: () -> Unit
) {
    val safeDuration = durationMs.coerceAtLeast(1f)
    Slider(
        value = positionMs.coerceIn(0f, safeDuration),
        onValueChange = { value ->
            if (!isScrubbing) onScrubStart()
            onScrub(value)
        },
        onValueChangeFinished = onScrubEnd,
        valueRange = 0f..safeDuration,
        enabled = enabled,
        colors = SliderDefaults.colors(
            thumbColor = SpotifyWhite,
            activeTrackColor = SpotifyGreen,
            inactiveTrackColor = SpotifyTrack,
            disabledThumbColor = SpotifyMuted,
            disabledActiveTrackColor = SpotifyTrack,
            disabledInactiveTrackColor = SpotifyTrack
        )
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = formatSpotifyTime(positionMs),
            color = SpotifyMuted,
            fontSize = 11.sp
        )
        Text(
            text = formatSpotifyTime(durationMs),
            color = SpotifyMuted,
            fontSize = 11.sp
        )
    }
}

@Composable
private fun SpotifyTransport(
    isPlaying: Boolean,
    isShuffle: Boolean,
    repeatMode: Int,
    hasTrack: Boolean,
    onTogglePlay: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onToggleShuffle: () -> Unit,
    onToggleRepeat: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onToggleShuffle, enabled = hasTrack) {
            Icon(
                Icons.Filled.Shuffle,
                contentDescription = "Перемешать",
                tint = if (isShuffle) SpotifyGreen else SpotifyMuted,
                modifier = Modifier.size(23.dp)
            )
        }
        IconButton(onClick = onPrevious, enabled = hasTrack) {
            Icon(
                Icons.Filled.SkipPrevious,
                contentDescription = "Предыдущий трек",
                tint = SpotifyWhite,
                modifier = Modifier.size(32.dp)
            )
        }
        Surface(
            modifier = Modifier
                .size(68.dp)
                .clip(CircleShape)
                .clickable(enabled = hasTrack, onClick = onTogglePlay),
            shape = CircleShape,
            color = SpotifyGreen,
            contentColor = Color.Black,
            shadowElevation = 3.dp
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = if (isPlaying) "Пауза" else "Воспроизвести",
                    tint = Color.Black,
                    modifier = Modifier.size(36.dp)
                )
            }
        }
        IconButton(onClick = onNext, enabled = hasTrack) {
            Icon(
                Icons.Filled.SkipNext,
                contentDescription = "Следующий трек",
                tint = SpotifyWhite,
                modifier = Modifier.size(32.dp)
            )
        }
        IconButton(onClick = onToggleRepeat, enabled = hasTrack) {
            Icon(
                Icons.Filled.Repeat,
                contentDescription = "Повторять очередь",
                tint = if (repeatMode == Player.REPEAT_MODE_ALL) SpotifyGreen else SpotifyMuted,
                modifier = Modifier.size(23.dp)
            )
        }
    }
}

@Composable
private fun SpotifySecondaryActions(
    queueCount: Int,
    hasTrack: Boolean,
    sourceUrl: String?,
    onOpenQueue: () -> Unit,
    onPickAudio: () -> Unit,
    onOpenLyrics: () -> Unit,
    onOpenSourceLink: (String) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onPickAudio) {
            Icon(
                Icons.Filled.FolderOpen,
                contentDescription = "Добавить аудиофайлы",
                tint = SpotifyMuted
            )
        }
        IconButton(onClick = onOpenLyrics, enabled = hasTrack) {
            Icon(
                Icons.Filled.LibraryMusic,
                contentDescription = "Открыть текст песни",
                tint = SpotifyMuted
            )
        }
        if (sourceUrl != null) {
            TextButton(onClick = { onOpenSourceLink(sourceUrl) }) {
                Text("Источник", color = SpotifyMuted, fontSize = 12.sp)
            }
        }
        Spacer(Modifier.weight(1f))
        TextButton(onClick = onOpenQueue) {
            Text("Очередь · $queueCount", color = SpotifyMuted, fontSize = 12.sp)
        }
    }
}

private fun formatSpotifyTime(milliseconds: Float): String {
    val totalSeconds = (milliseconds.coerceAtLeast(0f) / 1000f).toLong()
    return String.format(
        Locale.getDefault(),
        "%d:%02d",
        totalSeconds / 60,
        totalSeconds % 60
    )
}
