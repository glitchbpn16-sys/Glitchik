package com.glitchik.app.design

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import kotlin.math.abs
import kotlin.math.sin

/** Click helper used by all Glitchik controls. */
fun Modifier.gdClick(enabled: Boolean = true, onClick: () -> Unit): Modifier =
    clickable(enabled = enabled, onClick = onClick)

@Composable
fun GdArtwork(
    track: GdTrack?,
    spec: GdSpec,
    modifier: Modifier = Modifier,
    shape: androidx.compose.ui.graphics.Shape = when (spec.cover) {
        GdCover.SQUARE -> RoundedCornerShape(0.dp)
        GdCover.ROUNDED -> RoundedCornerShape(spec.rArt)
        GdCover.CIRCLE -> CircleShape
        GdCover.COOKIE -> RoundedCornerShape(35.dp)
    },
) {
    val tint = track?.tintColor() ?: spec.c.accent
    Box(modifier.clip(shape).background(Brush.linearGradient(listOf(tint, tint.copy(alpha = 0.52f), spec.c.surfaceHigh)))) {
        val art = track?.artwork
        if (art != null) {
            AsyncImage(
                model = art,
                contentDescription = track.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Canvas(Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                drawCircle(Color.White.copy(alpha = 0.12f), radius = w * 0.46f, center = androidx.compose.ui.geometry.Offset(w * 0.72f, h * 0.22f))
                drawCircle(Color.Black.copy(alpha = 0.12f), radius = w * 0.38f, center = androidx.compose.ui.geometry.Offset(w * 0.18f, h * 0.82f))
            }
            Icon(
                imageVector = Icons.Rounded.MusicNote,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.92f),
                modifier = Modifier.align(Alignment.Center).size(38.dp),
            )
        }
        if (track?.download == GdDownload.DONE) {
            Box(Modifier.align(Alignment.BottomEnd).padding(5.dp).size(7.dp).clip(CircleShape).background(Color(0xFF52D78A)))
        }
    }
}

@Composable
fun GdChip(text: String, selected: Boolean, spec: GdSpec, onClick: () -> Unit) {
    val bg = if (selected) spec.c.accent else spec.c.surfaceHigh
    val fg = if (selected) spec.c.onAccent else spec.c.text
    Box(
        Modifier.clip(RoundedCornerShape(spec.rChip)).background(bg)
            .then(if (!selected) Modifier.border(1.dp, spec.c.line.copy(alpha = 0.55f), RoundedCornerShape(spec.rChip)) else Modifier)
            .gdClick(onClick = onClick)
            .padding(horizontal = 15.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = spec.t.label, color = fg, maxLines = 1)
    }
}

@Composable
fun GdCard(track: GdTrack, spec: GdSpec, width: Dp, onClick: () -> Unit) {
    Column(
        Modifier.width(width).gdClick(onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        GdArtwork(track, spec, Modifier.fillMaxWidth().height(width))
        Text(track.title, style = spec.t.body, color = spec.c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(track.artist, style = spec.t.caption, color = spec.c.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun GdTile(track: GdTrack, spec: GdSpec, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Row(
        modifier.fillMaxWidth().height(76.dp).clip(RoundedCornerShape(spec.rCard))
            .background(spec.c.surfaceHigh).gdClick(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GdArtwork(track, spec, Modifier.size(76.dp))
        Column(Modifier.weight(1f).padding(horizontal = 10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(track.title, style = spec.t.body, color = spec.c.text, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(track.artist, style = spec.t.caption, color = spec.c.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun GdHero(track: GdTrack, spec: GdSpec, onClick: () -> Unit) {
    Box(
        Modifier.width(236.dp).height(276.dp).clip(RoundedCornerShape(spec.rCard + 8.dp))
            .background(spec.c.surfaceHigh).gdClick(onClick = onClick),
    ) {
        GdArtwork(track, spec, Modifier.fillMaxSize())
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.82f)))))
        Column(Modifier.align(Alignment.BottomStart).padding(16.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(track.title, style = spec.t.title, color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(track.artist, style = spec.t.caption, color = Color.White.copy(alpha = 0.78f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun GdTrackRow(
    track: GdTrack,
    spec: GdSpec,
    current: Boolean,
    playing: Boolean,
    compact: Boolean = false,
    onClick: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(if (compact) 12.dp else spec.rCard))
            .background(if (current) spec.c.container.copy(alpha = 0.72f) else Color.Transparent)
            .gdClick(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = if (compact) 5.dp else 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GdArtwork(track, spec, Modifier.size(if (compact) 42.dp else 52.dp))
        Column(Modifier.weight(1f).padding(horizontal = 11.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(track.title, style = spec.t.body, color = if (current) spec.c.accent else spec.c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                buildString {
                    append(track.artist)
                    if (track.source != GdSource.LOCAL) append(" · ${track.source.title}")
                },
                style = spec.t.caption, color = spec.c.muted, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        if (current && playing) {
            Icon(Icons.Rounded.Album, null, tint = spec.c.accent, modifier = Modifier.size(20.dp))
        } else if (track.durationMs > 0L) {
            Text(gdTime(track.durationMs), style = spec.t.caption, color = spec.c.muted)
        }
    }
}

@Composable
fun GdDownloadBadge(track: GdTrack, spec: GdSpec, size: Dp) {
    val progress = track.downloadProgress.coerceIn(0f, 1f)
    Canvas(Modifier.size(size)) {
        val stroke = this.size.minDimension * 0.12f
        drawArc(
            color = spec.c.muted.copy(alpha = 0.35f), startAngle = -90f, sweepAngle = 360f,
            useCenter = false, style = Stroke(stroke),
        )
        drawArc(
            color = spec.c.accent, startAngle = -90f, sweepAngle = 360f * progress,
            useCenter = false, style = Stroke(stroke, cap = StrokeCap.Round),
        )
    }
}

@Composable
fun GdIconButton(
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
    size: Dp = 44.dp,
    iconSize: Dp = 24.dp,
) {
    Box(Modifier.size(size).clip(CircleShape).gdClick(onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(iconSize))
    }
}

@Composable
fun GdPlayButton(
    playing: Boolean,
    spec: GdSpec,
    bd: GdBackdrop?,
    size: Dp,
    onClick: () -> Unit,
) {
    val shape = CircleShape
    val base = Modifier.size(size)
    val surface = if (spec.play == GdPlayKind.GLASS) {
        base.gdGlass(bd, size / 2f, spec.dark, spec.glassQuality)
    } else {
        base.clip(shape).background(
            if (spec.play == GdPlayKind.WHITE) Color.White else spec.c.accent,
        )
    }
    Box(surface.clip(shape).gdClick(onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(
            if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
            contentDescription = if (playing) "Пауза" else "Воспроизвести",
            tint = when (spec.play) {
                GdPlayKind.WHITE -> Color.Black
                GdPlayKind.GLASS -> spec.c.text
                else -> spec.c.onAccent
            },
            modifier = Modifier.size(size * 0.52f),
        )
    }
}

@Composable
fun GdSeek(progress: Float, spec: GdSpec, seed: Int, playing: Boolean, onSeek: (Float) -> Unit) {
    val p = progress.coerceIn(0f, 1f)
    val trackColor = spec.c.muted.copy(alpha = 0.28f)
    val activeColor = spec.c.accent
    Canvas(
        Modifier.fillMaxWidth().height(28.dp)
            .pointerInput(seed, onSeek) {
                detectTapGestures { point ->
                    onSeek((point.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f))
                }
            }
            .pointerInput(seed, onSeek) {
                detectDragGestures { change, _ ->
                    onSeek((change.position.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f))
                }
            },
    ) {
        val centerY = size.height / 2f
        val lineHeight = if (spec.seek == GdSeekKind.BOLD) 6.dp.toPx() else 3.dp.toPx()
        if (spec.seek == GdSeekKind.WAVEFORM || spec.seek == GdSeekKind.WAVY) {
            val count = 54
            val gap = size.width / (count * 1.5f)
            val step = size.width / count
            repeat(count) { index ->
                val wave = abs(sin((index + seed.rem(17)) * 0.63f)).toFloat()
                val h = (5.dp.toPx() + wave * 15.dp.toPx()) * if (spec.seek == GdSeekKind.WAVY) 0.9f else 1f
                val x = index * step + gap / 2f
                val fraction = index.toFloat() / (count - 1)
                drawLine(
                    color = if (fraction <= p) activeColor else trackColor,
                    start = androidx.compose.ui.geometry.Offset(x, centerY - h / 2f),
                    end = androidx.compose.ui.geometry.Offset(x, centerY + h / 2f),
                    strokeWidth = 2.4.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }
        } else {
            drawRoundRect(
                color = trackColor,
                topLeft = androidx.compose.ui.geometry.Offset(0f, centerY - lineHeight / 2f),
                size = androidx.compose.ui.geometry.Size(size.width, lineHeight),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(lineHeight, lineHeight),
            )
            drawRoundRect(
                color = activeColor,
                topLeft = androidx.compose.ui.geometry.Offset(0f, centerY - lineHeight / 2f),
                size = androidx.compose.ui.geometry.Size(size.width * p, lineHeight),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(lineHeight, lineHeight),
            )
            drawCircle(activeColor, radius = 5.dp.toPx(), center = androidx.compose.ui.geometry.Offset(size.width * p, centerY))
        }
    }
}

@Composable
fun GdMini(
    player: GdPlayer,
    spec: GdSpec,
    actions: GdActions,
    bd: GdBackdrop?,
    onExpand: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val track = player.track ?: return
    val compact = spec.compactMini
    val shell = if (spec.glass) {
        Modifier.gdPanel(spec, bd, spec.rCard + 4.dp)
    } else {
        Modifier.clip(RoundedCornerShape(spec.rCard + 4.dp)).background(spec.c.surfaceHigh)
    }
    Row(
        modifier.then(if (compact) Modifier.width(76.dp).height(58.dp) else Modifier.fillMaxWidth().widthIn(max = 440.dp).height(68.dp))
            .clip(RoundedCornerShape(spec.rCard + 4.dp)).then(shell)
            .gdClick(onClick = onExpand)
            .padding(horizontal = if (compact) 6.dp else 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (compact) 3.dp else 9.dp),
    ) {
        GdArtwork(track, spec, Modifier.size(if (compact) 42.dp else 52.dp))
        if (!compact) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(track.title, style = spec.t.label, color = spec.c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(track.artist, style = spec.t.caption, color = spec.c.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        GdIconButton(
            if (player.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
            spec.c.text, actions.playPause, size = if (compact) 36.dp else 40.dp, iconSize = 23.dp,
        )
    }
}

@Composable
fun GdNav(
    selected: GdTab,
    onSelect: (GdTab) -> Unit,
    spec: GdSpec,
    bd: GdBackdrop?,
    modifier: Modifier = Modifier,
) {
    val navHeight = when (spec.nav) {
        GdNavKind.BAR -> 72.dp
        GdNavKind.PILL -> 64.dp
        GdNavKind.DOCK -> 62.dp
    }
    val navRadius = when (spec.nav) {
        GdNavKind.BAR -> spec.rBar + 8.dp
        GdNavKind.PILL -> 50.dp
        GdNavKind.DOCK -> 26.dp
    }
    val horizontalInset = when (spec.nav) {
        GdNavKind.BAR -> 0.dp
        GdNavKind.PILL -> 10.dp
        GdNavKind.DOCK -> 22.dp
    }
    val navMod = if (spec.glass) Modifier.gdPanel(spec, bd, navRadius) else
        Modifier.clip(RoundedCornerShape(navRadius)).background(spec.c.surface)
    Row(
        modifier.then(
            Modifier.padding(horizontal = horizontalInset)
                .fillMaxWidth()
                .height(navHeight)
                .then(navMod)
                .padding(horizontal = 5.dp, vertical = 5.dp)
        ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        val items = listOf(
            GdTab.HOME to Icons.Rounded.Home,
            GdTab.SEARCH to Icons.Rounded.Search,
            GdTab.LIBRARY to Icons.Rounded.LibraryMusic,
            GdTab.SETTINGS to Icons.Rounded.Settings,
        )
        items.forEach { (tab, icon) ->
            val active = selected == tab
            Column(
                Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(18.dp))
                    .background(if (active) spec.c.container else Color.Transparent)
                    .gdClick { onSelect(tab) },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(icon, contentDescription = tab.title, tint = if (active) spec.c.accent else spec.c.muted, modifier = Modifier.size(22.dp))
                Text(tab.title, style = spec.t.caption, color = if (active) spec.c.text else spec.c.muted, maxLines = 1)
            }
        }
    }
}

@Composable
fun GdRail(
    selected: GdTab,
    onSelect: (GdTab) -> Unit,
    spec: GdSpec,
    bd: GdBackdrop?,
    modifier: Modifier = Modifier,
) {
    val rail = if (spec.glass) Modifier.gdPanel(spec, bd, 26.dp) else
        Modifier.clip(RoundedCornerShape(26.dp)).background(spec.c.surface)
    Column(
        modifier.width(76.dp).fillMaxHeight().padding(vertical = 12.dp).then(rail)
            .padding(vertical = 12.dp, horizontal = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        listOf(
            GdTab.HOME to Icons.Rounded.Home,
            GdTab.SEARCH to Icons.Rounded.Search,
            GdTab.LIBRARY to Icons.Rounded.LibraryMusic,
            GdTab.SETTINGS to Icons.Rounded.Settings,
        ).forEach { (tab, icon) ->
            val active = tab == selected
            Column(
                Modifier.fillMaxWidth().height(60.dp).clip(RoundedCornerShape(16.dp))
                    .background(if (active) spec.c.container else Color.Transparent)
                    .gdClick { onSelect(tab) },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(icon, contentDescription = tab.title, tint = if (active) spec.c.accent else spec.c.muted)
                Text(tab.title, style = spec.t.caption, color = if (active) spec.c.text else spec.c.muted, maxLines = 1)
            }
        }
    }
}