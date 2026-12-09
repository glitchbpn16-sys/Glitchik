package com.glitchik.app.ui

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.onSizeChanged
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.consume
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.glitchik.FloatingPanelPosition
import com.glitchik.normalizeFloatingPanelPosition
import com.glitchik.resolveFloatingPanelOffset
import kotlin.math.roundToInt

@Composable
internal fun FloatingPlaybackPanel(
    title: String,
    artist: String,
    artworkUri: Uri?,
    isPlaying: Boolean,
    progressFraction: Float,
    initialPosition: FloatingPanelPosition,
    onPositionChanged: (FloatingPanelPosition) -> Unit,
    onOpenPlayer: () -> Unit,
    onPrevious: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val containerWidthPx = constraints.maxWidth
        val containerHeightPx = constraints.maxHeight
        var measuredSize by remember { mutableStateOf(IntSize.Zero) }
        var position by remember(initialPosition) {
            val normalized = normalizeFloatingPanelPosition(
                initialPosition.xFraction,
                initialPosition.yFraction
            )
            mutableFloatStateOf(normalized.xFraction) to mutableFloatStateOf(normalized.yFraction)
        }.let { pair ->
            val x by pair.first
            val y by pair.second
            remember { mutableStateOf(FloatingPanelPosition(x, y)) }
        }

        val offset = resolveFloatingPanelOffset(
            containerWidthPx = containerWidthPx,
            containerHeightPx = containerHeightPx,
            panelWidthPx = measuredSize.width,
            panelHeightPx = measuredSize.height,
            position = position
        )

        Surface(
            modifier = Modifier
                .offset { IntOffset(offset.xPx, offset.yPx) }
                .widthIn(max = 290.dp)
                .onSizeChanged { measuredSize = it }
                .pointerInput(containerWidthPx, containerHeightPx, measuredSize) {
                    detectDragGestures(
                        onDragEnd = { onPositionChanged(position) },
                        onDragCancel = { onPositionChanged(position) },
                        onDrag = { change: PointerInputChange, dragAmount ->
                            change.consume()
                            val freeWidth = (containerWidthPx - measuredSize.width).coerceAtLeast(0)
                            val freeHeight = (containerHeightPx - measuredSize.height).coerceAtLeast(0)
                            val currentOffset = resolveFloatingPanelOffset(
                                containerWidthPx,
                                containerHeightPx,
                                measuredSize.width,
                                measuredSize.height,
                                position
                            )
                            position = normalizeFloatingPanelPosition(
                                xFraction = if (freeWidth == 0) position.xFraction
                                    else (currentOffset.xPx + dragAmount.x).coerceIn(0f, freeWidth.toFloat()) / freeWidth,
                                yFraction = if (freeHeight == 0) position.yFraction
                                    else (currentOffset.yPx + dragAmount.y).coerceIn(0f, freeHeight.toFloat()) / freeHeight,
                                fallbackX = position.xFraction,
                                fallbackY = position.yFraction
                            )
                        }
                    )
                },
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shadowElevation = 7.dp,
            tonalElevation = 3.dp
        ) {
            Column(
                modifier = Modifier.padding(start = 9.dp, end = 7.dp, top = 7.dp, bottom = 6.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(13.dp)),
                        contentAlignment = Alignment.Center
                    ) {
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
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = title,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = artist,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Открыть плеер",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 1.dp)
                        )
                    }
                    IconButton(onClick = onPrevious, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Filled.SkipPrevious, contentDescription = "Предыдущий трек")
                    }
                    IconButton(onClick = onTogglePlay, modifier = Modifier.size(38.dp)) {
                        Icon(
                            if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (isPlaying) "Пауза" else "Продолжить",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = onNext, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Filled.SkipNext, contentDescription = "Следующий трек")
                    }
                }
                LinearProgressIndicator(
                    progress = { progressFraction.coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxSize().height(2.dp),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
            }
        }
        // The title/artwork area remains a clear tap target for opening the full player.
        Box(
            modifier = Modifier
                .offset { IntOffset(offset.xPx, offset.yPx) }
                .widthIn(max = 290.dp)
                .height(1.dp)
        )
    }
}
