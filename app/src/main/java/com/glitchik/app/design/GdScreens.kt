package com.glitchik.app.design

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtMost
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

/*
 * Подключение к приложению:
 *   GdApp(player, library, settings, onSettings, actions)
 * player: что играет сейчас; library: твои списки; actions: колбэки (play, next, seek, search, download).
 * Настройки вида (стиль, акцент, скругление, плотность, мини-плеер, обложки, стекло) лежат в GdSettings и меняются на вкладке Настройки.
 * Классы TrackEntry и GlitchPalette в MainActivity.kt закрыты (private), поэтому преобразование
 * TrackEntry -> GdTrack пишется внутри MainActivity.kt.
 */

@Composable
fun GdShelf(title: String, list: List<GdTrack>, spec: GdSpec, onClick: (GdTrack) -> Unit) {
    if (list.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(title, style = spec.t.section, color = spec.c.text, modifier = Modifier.padding(horizontal = 16.dp))
        LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(list) { t -> GdCard(t, spec, 150.dp) { onClick(t) } }
        }
    }
}

@Composable
fun GdHome(lib: GdLibrary, p: GdPlayer, spec: GdSpec, a: GdActions, bottomPad: Dp, modifier: Modifier = Modifier) {
    val c = spec.c
    var chip by remember { mutableIntStateOf(0) }
    val hello = remember {
        val h = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
        when {
            h < 5 -> "Доброй ночи"
            h < 12 -> "Доброе утро"
            h < 18 -> "Добрый день"
            else -> "Добрый вечер"
        }
    }
    val pls = remember(lib.playlists) {
        lib.playlists.map { pl ->
            val first = pl.tracks.firstOrNull()
            GdTrack(pl.id, pl.name, "${pl.tracks.size} треков", artwork = first?.artwork, tint = first?.tint)
        }
    }
    val homeItems = when (chip) {
        1 -> lib.tracks.filter { it.source == GdSource.LOCAL }
        2 -> lib.downloads
        3 -> lib.online
        else -> lib.recent
    }
    LazyColumn(
        modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = bottomPad + 12.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp),
    ) {
        item {
            Column(
                Modifier.statusBarsPadding().padding(horizontal = 16.dp).padding(top = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(hello, style = spec.t.hero, color = c.text)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    itemsIndexed(listOf("Всё", "Музыка", "Загружено", "Онлайн")) { i, s ->
                        GdChip(s, chip == i, spec, { chip = i })
                    }
                }
            }
        }
        item {
            when (spec.home) {
                GdHomeKind.TILES -> Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    homeItems.take(6).chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            pair.forEach { t -> GdTile(t, spec, Modifier.weight(1f)) { a.play(t, homeItems) } }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
                GdHomeKind.PICKS -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Быстрый выбор", style = spec.t.section, color = c.text, modifier = Modifier.padding(horizontal = 16.dp))
                    LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(homeItems.chunked(4)) { col ->
                            Column(Modifier.width(300.dp)) {
                                col.forEach { t ->
                                    GdTrackRow(t, spec, p.track?.id == t.id, p.playing, compact = true) { a.play(t, homeItems) }
                                }
                            }
                        }
                    }
                }
                GdHomeKind.HERO -> LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(homeItems) { t ->
                        if (spec.style == GdStyle.EXPRESSIVE) {
                            GdHero(t, spec) { a.play(t, homeItems) }
                        } else {
                            GdCard(t, spec, 190.dp) { a.play(t, homeItems) }
                        }
                    }
                }
            }
        }
        item { GdShelf("Загружено", lib.downloads, spec) { a.play(it, lib.downloads) } }
        item {
            GdShelf("Плейлисты", pls, spec) { card ->
                lib.playlists.firstOrNull { it.id == card.id }?.let { pl ->
                    pl.tracks.firstOrNull()?.let { first -> a.play(first, pl.tracks) }
                }
            }
        }
        item { GdShelf("Онлайн", lib.online, spec) { a.play(it, lib.online) } }
    }
}

@Composable
private fun GdSearchField(value: String, onChange: (String) -> Unit, spec: GdSpec, backdrop: GdBackdrop? = null) {
    val c = spec.c
    val spot = spec.style == GdStyle.SPOTIFY
    val fg = if (spot) Color.Black else c.text
    val look = if (spec.glass) {
        Modifier.gdGlass(backdrop, 25.dp, spec.dark, spec.glassQuality)
    } else {
        Modifier
            .clip(RoundedCornerShape(if (spot) 8.dp else spec.rChip.coerceAtMost(26.dp)))
            .background(if (spot) Color.White else c.surfaceHigh)
    }
    Row(
        Modifier.fillMaxWidth().height(50.dp).then(look).padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.Search, null, tint = if (spot) Color.Black else c.muted)
        Spacer(Modifier.width(10.dp))
        BasicTextField(
            value,
            onChange,
            Modifier.weight(1f),
            singleLine = true,
            textStyle = spec.t.body.copy(color = fg),
            cursorBrush = SolidColor(c.accent),
            decorationBox = { inner ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty()) Text("Что хочешь послушать?", style = spec.t.body, color = fg.copy(alpha = 0.55f))
                    inner()
                }
            },
        )
        if (value.isNotEmpty()) GdIconButton(Icons.Rounded.Close, fg, { onChange("") }, size = 32.dp, iconSize = 18.dp)
    }
}

@Composable
fun GdSearch(
    lib: GdLibrary,
    p: GdPlayer,
    spec: GdSpec,
    a: GdActions,
    bottomPad: Dp,
    modifier: Modifier = Modifier,
    backdrop: GdBackdrop? = null,
) {
    val c = spec.c
    var q by remember { mutableStateOf("") }
    var src by remember { mutableIntStateOf(-1) }
    val pool = remember(lib) { (lib.tracks + lib.online).distinctBy { it.id } }
    val res = pool.filter {
        (src < 0 || it.source.ordinal == src) &&
            (q.isBlank() || it.title.contains(q, true) || it.artist.contains(q, true))
    }
    val genres = listOf("Рок", "Электроника", "Лоу-фай", "Инди", "Джаз", "Фонк", "Классика", "Эмбиент")
    LazyColumn(
        modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = bottomPad + 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            Column(Modifier.statusBarsPadding().padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Поиск", style = spec.t.hero, color = c.text)
                GdSearchField(q, { q = it }, spec, backdrop)
                LaunchedEffect(q, src) {
                    val query = q.trim()
                    if (query.length >= 2) {
                        delay(400)
                        a.search(query, GdSource.entries.getOrNull(src))
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item { GdChip("Все", src < 0, spec, {
                        src = -1
                    }) }
                    items(GdSource.entries.toList()) { s -> GdChip(s.title, src == s.ordinal, spec, {
                        src = s.ordinal
                    }) }
                }
            }
        }
        if (q.isBlank() && src < 0) {
            item { Text("Обзор", style = spec.t.section, color = c.text, modifier = Modifier.padding(top = 8.dp)) }
            items(genres.chunked(2)) { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    pair.forEach { g ->
                        Box(
                            Modifier.weight(1f).height(84.dp).gdClick {
                                q = g
                            }
                                .clip(RoundedCornerShape(spec.rCard)).background(gdSeedColor(g.hashCode(), 0.62f)),
                        ) {
                            Text(g, style = spec.t.body, color = Color.White, modifier = Modifier.padding(12.dp))
                            Box(
                                Modifier.align(Alignment.BottomEnd).offset(x = 10.dp, y = 8.dp).size(54.dp)
                                    .rotate(24f).clip(RoundedCornerShape(8.dp)).background(Color.Black.copy(alpha = 0.22f)),
                            )
                        }
                    }
                }
            }
        } else if (res.isEmpty()) {
            item {
                Text(
                    if (q.isBlank()) "Ничего не найдено в этой категории" else "Пока нет совпадений — проверь запрос или источник",
                    style = spec.t.body, color = c.muted, modifier = Modifier.padding(vertical = 24.dp),
                )
            }
        } else {
            items(res) { t -> GdTrackRow(t, spec, p.track?.id == t.id, p.playing) { a.play(t, res) } }
        }
    }
}

@Composable
fun GdLibraryScreen(lib: GdLibrary, p: GdPlayer, spec: GdSpec, a: GdActions, bottomPad: Dp, modifier: Modifier = Modifier) {
    val c = spec.c
    var sec by remember { mutableIntStateOf(0) }
    val names = listOf("Плейлисты", "Треки", "История", "Загрузки")
    val list = when (sec) {
        1 -> lib.tracks
        2 -> lib.history
        else -> lib.downloads
    }
    LazyColumn(
        modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = bottomPad + 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        item {
            Column(
                Modifier.statusBarsPadding().padding(horizontal = 4.dp).padding(top = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("Библиотека", style = spec.t.hero, color = c.text)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    itemsIndexed(names) { i, n -> GdChip(n, sec == i, spec, { sec = i }) }
                }
            }
        }
        if (sec == 0) {
            items(lib.playlists) { pl ->
                val first = pl.tracks.firstOrNull()
                Row(
                    Modifier.fillMaxWidth().gdClick { first?.let { a.play(it, pl.tracks) } }
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    GdArtwork(first, spec, Modifier.size(60.dp), RoundedCornerShape(spec.rArt * 0.7f))
                    Column(Modifier.padding(start = 14.dp)) {
                        Text(pl.name, style = spec.t.body, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("Плейлист, ${pl.tracks.size} треков", style = spec.t.caption, color = c.muted)
                    }
                }
            }
        } else {
            itemsIndexed(list) { _, t -> GdTrackRow(t, spec, p.track?.id == t.id, p.playing) { a.play(t, list) } }
        }
    }
}

@Composable
private fun GdBlock(title: String, spec: GdSpec, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(title, style = spec.t.label, color = spec.c.muted)
        content()
    }
}

@Composable
private fun GdOptions(options: List<String>, selected: Int, spec: GdSpec, onSelect: (Int) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEachIndexed { i, o -> GdChip(o, i == selected, spec, { onSelect(i) }) }
    }
}

@Composable
private fun GdSwatch(color: Color?, selected: Boolean, spec: GdSpec, onClick: () -> Unit) {
    val ring = if (selected) Modifier.border(2.dp, spec.c.text, CircleShape) else Modifier
    Box(
        Modifier.size(40.dp).gdClick(onClick = onClick).clip(CircleShape).background(color ?: spec.c.surfaceHigh).then(ring),
        contentAlignment = Alignment.Center,
    ) {
        if (color == null) Text("авто", style = spec.t.label.copy(fontSize = 10.sp), color = spec.c.text)
    }
}

@Composable
private fun GdStyleCard(st: GdStyle, selected: Boolean, base: GdSettings, onClick: () -> Unit) {
    val sp = remember(st, base.dark, base.accent, base.m3Version) { buildGdSpec(base.copy(style = st)) }
    val shape = RoundedCornerShape(18.dp)
    val ring = if (selected) Modifier.border(2.dp, sp.c.accent, shape) else Modifier.border(1.dp, Color.White.copy(alpha = 0.18f), shape)
    Column(
        Modifier.width(120.dp).gdClick(onClick = onClick).clip(shape)
            .background(Brush.verticalGradient(listOf(sp.c.bg, lerp(sp.c.bg, sp.c.accent, 0.35f))))
            .then(ring).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(Modifier.size(34.dp).clip(RoundedCornerShape(if (st == GdStyle.EXPRESSIVE) 10.dp else 17.dp)).background(sp.c.accent))
        Box(Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(sp.c.text.copy(alpha = 0.35f)))
        Box(Modifier.fillMaxWidth(0.6f).height(6.dp).clip(CircleShape).background(sp.c.muted.copy(alpha = 0.35f)))
        Text(st.title, style = sp.t.label, color = sp.c.text, maxLines = 1)
    }
}

/** Конструктор вида: стиль, тема, акцент, скругление, плотность, стекло, мини-плеер, обложки. */
@Composable
fun GdStudio(s: GdSettings, onChange: (GdSettings) -> Unit, spec: GdSpec, bottomPad: Dp, modifier: Modifier = Modifier) {
    val c = spec.c
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = bottomPad + 12.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Text("Настройки вида", style = spec.t.hero, color = c.text)
        GdBlock("Стиль", spec) {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GdStyle.entries.forEach { st -> GdStyleCard(st, st == s.style, s) { onChange(s.copy(style = st)) } }
            }
        }
        if (s.style == GdStyle.SPOTIFY || s.style == GdStyle.YOUTUBE_MUSIC) {
            Text("У выбранного стиля фиксированная тёмная тема", style = spec.t.caption, color = c.muted)
        } else {
            GdBlock("Тема", spec) {
                GdOptions(listOf("Тёмная", "Светлая"), if (spec.dark) 0 else 1, spec) { onChange(s.copy(dark = it == 0)) }
            }
        }
        if (s.style == GdStyle.EXPRESSIVE || s.style == GdStyle.MATERIAL_YOU) {
            GdBlock("Вариант Material 3", spec) {
                GdOptions(GdM3Version.entries.map { it.title }, s.m3Version.ordinal, spec) {
                    onChange(s.copy(m3Version = GdM3Version.entries[it]))
                }
            }
        }
        GdBlock("Акцент", spec) {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                GdSwatch(null, s.accent == null, spec) { onChange(s.copy(accent = null)) }
                GdAccents.forEach { (_, col) -> GdSwatch(col, s.accent == col, spec) { onChange(s.copy(accent = col)) } }
            }
        }
        GdBlock("Скругление", spec) {
            Slider(value = s.corners, onValueChange = { onChange(s.copy(corners = it)) }, valueRange = 0.4f..1.6f)
        }
        GdBlock("Плотность", spec) {
            Slider(value = s.density, onValueChange = { onChange(s.copy(density = it)) }, valueRange = 0.85f..1.2f)
        }
        if (s.style == GdStyle.LIQUID_GLASS || s.style == GdStyle.MYSPOTI) {
            GdBlock("Стекло", spec) {
                GdOptions(listOf("Выкл", "Размытие", "Полное"), s.glass.ordinal, spec) {
                    onChange(s.copy(glass = GdGlassQuality.entries[it]))
                }
            }
        }
        GdBlock("Мини-плеер", spec) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                GdOptions(listOf("Снизу", "Сверху"), s.mini.ordinal, spec) { onChange(s.copy(mini = GdMiniPos.entries[it])) }
                GdOptions(listOf("Широкий", "Компактный"), if (s.compactMini) 1 else 0, spec) {
                    onChange(s.copy(compactMini = it == 1))
                }
            }
        }
        GdBlock("Обложки", spec) {
            GdOptions(listOf("Квадрат", "Скруглённая", "Круг", "Cookie"), s.cover.ordinal, spec) {
                onChange(s.copy(cover = GdCover.entries[it]))
            }
        }
    }
}

@Composable
fun GdQueueList(p: GdPlayer, spec: GdSpec, a: GdActions, modifier: Modifier = Modifier) {
    LazyColumn(modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        item { Text("Сейчас играет", style = spec.t.section, color = spec.c.text, modifier = Modifier.padding(vertical = 8.dp)) }
        p.track?.let { current -> item { GdTrackRow(current, spec, true, p.playing, compact = true) { a.play(current, listOf(current) + p.queue) } } }
        item { Text("Далее", style = spec.t.section, color = spec.c.text, modifier = Modifier.padding(top = 12.dp, bottom = 6.dp)) }
        if (p.queue.isEmpty()) {
            item { Text("Очередь пока пуста", style = spec.t.caption, color = spec.c.muted, modifier = Modifier.padding(vertical = 10.dp)) }
        } else {
            itemsIndexed(p.queue) { _, t -> GdTrackRow(t, spec, false, false, compact = true) { a.play(t, p.queue) } }
        }
    }
}

@Composable
fun GdLyricsCard(t: GdTrack, spec: GdSpec, modifier: Modifier = Modifier) {
    Box(
        modifier.fillMaxWidth().clip(RoundedCornerShape(spec.rCard))
            .background(lerp(t.tintColor(), Color.Black, 0.35f)).padding(20.dp),
    ) {
        Text("Текст появится здесь, когда у трека будет синхронный текст (LRC).", style = spec.t.title, color = Color.White)
    }
}

@Composable
private fun GdTitleRow(p: GdPlayer, spec: GdSpec, a: GdActions, modifier: Modifier = Modifier) {
    val t = p.track ?: return
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(t.title, style = spec.t.hero, color = spec.c.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(t.artist, style = spec.t.body, color = spec.c.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        GdIconButton(
            if (p.liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
            if (p.liked) spec.c.accent else spec.c.text, a.like,
        )
    }
}

@Composable
private fun GdPlayerControls(
    p: GdPlayer,
    spec: GdSpec,
    a: GdActions,
    bd: GdBackdrop?,
    mode: Int,
    onMode: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = spec.c
    val t = p.track ?: return
    val prog = if (p.durationMs > 0L) (p.positionMs.toFloat() / p.durationMs).coerceIn(0f, 1f) else 0f
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        GdSeek(prog, spec, t.id.hashCode(), p.playing, { a.seekTo((it * p.durationMs).toLong()) })
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(gdTime(p.positionMs), style = spec.t.caption, color = c.muted)
            Text(gdTime(p.durationMs), style = spec.t.caption, color = c.muted)
        }
        if (spec.style == GdStyle.EXPRESSIVE) {
            val rr by animateDpAsState(if (p.playing) 20.dp else 38.dp, spec.spatial(), label = "playR")
            Row(Modifier.fillMaxWidth().height(76.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(
                    Modifier.weight(1f).fillMaxHeight().gdClick(onClick = a.previous)
                        .clip(RoundedCornerShape(topStart = 38.dp, bottomStart = 38.dp, topEnd = 10.dp, bottomEnd = 10.dp))
                        .background(c.container),
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Rounded.SkipPrevious, null, tint = c.onContainer, modifier = Modifier.size(30.dp)) }
                Box(
                    Modifier.weight(1.5f).fillMaxHeight().gdClick(onClick = a.playPause)
                        .clip(RoundedCornerShape(rr)).background(c.accent),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        if (p.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        null, tint = c.onAccent, modifier = Modifier.size(38.dp),
                    )
                }
                Box(
                    Modifier.weight(1f).fillMaxHeight().gdClick(onClick = a.next)
                        .clip(RoundedCornerShape(topStart = 10.dp, bottomStart = 10.dp, topEnd = 38.dp, bottomEnd = 38.dp))
                        .background(c.container),
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Rounded.SkipNext, null, tint = c.onContainer, modifier = Modifier.size(30.dp)) }
            }
        } else {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GdIconButton(Icons.Rounded.Shuffle, if (p.shuffle) c.accent else c.muted, a.shuffle)
                GdIconButton(Icons.Rounded.SkipPrevious, c.text, a.previous, iconSize = 34.dp)
                GdPlayButton(p.playing, spec, bd, 68.dp, a.playPause)
                GdIconButton(Icons.Rounded.SkipNext, c.text, a.next, iconSize = 34.dp)
                GdIconButton(
                    if (p.repeat == GdRepeat.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                    if (p.repeat == GdRepeat.OFF) c.muted else c.accent, a.repeat,
                )
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(top = 2.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(44.dp).gdClick { a.download(t) }, contentAlignment = Alignment.Center) {
                when (t.download) {
                    GdDownload.NONE -> Icon(Icons.Rounded.Download, null, tint = c.muted)
                    GdDownload.QUEUED -> Icon(Icons.Rounded.Download, null, tint = c.accent)
                    GdDownload.ACTIVE -> GdDownloadBadge(t, spec, 24.dp)
                    GdDownload.DONE -> Icon(Icons.Rounded.DownloadDone, null, tint = c.accent)
                }
            }
            GdIconButton(Icons.Rounded.QueueMusic, if (mode == 1) c.accent else c.muted, { onMode(1) })
            GdIconButton(Icons.Rounded.Lyrics, if (mode == 2) c.accent else c.muted, { onMode(2) })
        }
    }
}

/** Экран плеера. wide = true: ландшафт или планшет, обложка слева, управление и очередь справа. */
@Composable
fun GdNowPlaying(
    p: GdPlayer,
    spec: GdSpec,
    a: GdActions,
    wide: Boolean,
    onClose: (() -> Unit)?,
    modifier: Modifier = Modifier,
    mascot: (@Composable () -> Unit)? = null,
) {
    val t = p.track ?: return
    val c = spec.c
    val bd = rememberGdBackdrop()
    var mode by remember { mutableIntStateOf(0) }
    val breathe by animateFloatAsState(if (p.playing || !spec.springy) 1f else 0.9f, spec.spatial(), label = "breathe")
    val toggle: (Int) -> Unit = { m -> mode = if (mode == m) 0 else m }
    Box(modifier.fillMaxSize().background(c.bg)) {
        Box(Modifier.fillMaxSize().gdBackdropSource(bd)) {
            GdBackground(spec, t, p.playing)
            if (wide) {
                Box(
                    Modifier.align(Alignment.CenterStart).fillMaxHeight().fillMaxWidth(0.46f).padding(22.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    GdArtwork(
                        t, spec,
                        Modifier.fillMaxHeight().aspectRatio(1f).graphicsLayer { scaleX = breathe; scaleY = breathe },
                    )
                }
            } else {
                Column(
                    Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 22.dp).padding(bottom = 224.dp),
                ) {
                    Row(Modifier.fillMaxWidth().height(52.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (onClose != null) GdIconButton(Icons.Rounded.KeyboardArrowDown, c.text, onClose, iconSize = 30.dp)
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Сейчас играет", style = spec.t.caption, color = c.muted)
                            Text(t.source.title, style = spec.t.label, color = c.text)
                        }
                        GdIconButton(Icons.Rounded.MoreVert, c.text, {})
                    }
                    Crossfade(mode, Modifier.weight(1f).fillMaxWidth(), label = "mode") { m ->
                        when (m) {
                            1 -> GdQueueList(p, spec, a)
                            2 -> GdLyricsCard(t, spec, Modifier.padding(vertical = 8.dp))
                            else -> BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                val s = min(maxWidth, maxHeight)
                                Box(Modifier.size(s)) {
                                    GdArtwork(
                                        t, spec,
                                        Modifier.fillMaxSize().graphicsLayer { scaleX = breathe; scaleY = breathe },
                                    )
                                    if (mascot != null) Box(Modifier.align(Alignment.BottomEnd)) { mascot() }
                                }
                            }
                        }
                    }
                    GdTitleRow(p, spec, a, Modifier.padding(top = 12.dp))
                }
            }
        }
        val panel = if (wide) {
            Modifier.align(Alignment.CenterEnd).fillMaxHeight().fillMaxWidth(0.54f)
                .statusBarsPadding().navigationBarsPadding().padding(16.dp)
        } else {
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 12.dp)
        }
        Column(
            panel.gdPanel(spec, bd, 32.dp, solid = wide).padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (wide) {
                GdTitleRow(p, spec, a)
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    if (mode == 2) GdLyricsCard(t, spec) else GdQueueList(p, spec, a)
                }
            }
            GdPlayerControls(p, spec, a, bd, mode, toggle)
        }
    }
}

@Composable
fun GdApp(
    player: GdPlayer,
    library: GdLibrary,
    settings: GdSettings,
    onSettings: (GdSettings) -> Unit,
    actions: GdActions,
    modifier: Modifier = Modifier,
    mascot: (@Composable () -> Unit)? = null,
    onExit: (() -> Unit)? = null,
) {
    val appContext = androidx.compose.ui.platform.LocalContext.current.applicationContext
    val persistSettings: (GdSettings) -> Unit = remember(appContext, onSettings) {
        { next ->
            GdSettingsStore.save(appContext, next)
            onSettings(next)
        }
    }
    GdTheme(settings) { spec ->
        BoxWithConstraints(modifier.fillMaxSize().background(spec.c.bg)) {
            val wide = maxWidth > maxHeight || maxWidth >= 840.dp
            val bd = rememberGdBackdrop()
            var tabIdx by rememberSaveable { mutableIntStateOf(0) }
            var open by rememberSaveable { mutableStateOf(false) }
            val tab = GdTab.entries[tabIdx.coerceIn(0, GdTab.entries.size - 1)]
            val has = player.track != null
            val top = has && !wide && settings.mini == GdMiniPos.TOP
            val bubble = has && !wide && spec.mini == GdMiniKind.GLASS && spec.compactMini
            val inset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            val chrome = if (wide) 0.dp else inset + 90.dp + (if (has && !top && !bubble) 78.dp else 0.dp)
            val paneW = (maxWidth * 0.42f).coerceIn(300.dp, 520.dp)
            BackHandler(enabled = open) { open = false }

            Box(Modifier.fillMaxSize().gdBackdropSource(bd)) {
                GdBackground(spec, player.track, player.playing)
                Row(Modifier.fillMaxSize()) {
                    if (wide) Spacer(Modifier.width(84.dp))
                    Box(Modifier.weight(1f).fillMaxHeight().padding(top = if (top) 72.dp else 0.dp)) {
                        when (tab) {
                            GdTab.HOME -> GdHome(library, player, spec, actions, chrome)
                            GdTab.SEARCH -> GdSearch(library, player, spec, actions, chrome, backdrop = bd)
                            GdTab.LIBRARY -> GdLibraryScreen(library, player, spec, actions, chrome)
                            GdTab.SETTINGS -> GdStudio(settings, persistSettings, spec, chrome)
                        }
                    }
                    if (wide && has) Spacer(Modifier.width(paneW))
                }
            }

            if (wide) {
                GdRail(tab, { tabIdx = it.ordinal }, spec, bd, Modifier.align(Alignment.CenterStart))
                if (has) {
                    Box(
                        Modifier.align(Alignment.CenterEnd).width(paneW).fillMaxHeight().padding(8.dp)
                            .clip(RoundedCornerShape(spec.rCard + 10.dp)),
                    ) {
                        GdNowPlaying(player, spec, actions, true, null, Modifier, mascot)
                    }
                }
            } else {
                if (top) {
                    GdMini(
                        player, spec, actions, bd, { open = true },
                        Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 6.dp),
                    )
                }
                Column(Modifier.align(Alignment.BottomCenter)) {
                    if (has && !top && !bubble) {
                        GdMini(player, spec, actions, bd, { open = true }, Modifier.padding(bottom = 6.dp))
                    }
                    if (bubble) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            GdNav(tab, { tabIdx = it.ordinal }, spec, bd, Modifier.weight(1f))
                            GdMini(player, spec, actions, bd, { open = true })
                        }
                    } else {
                        GdNav(tab, { tabIdx = it.ordinal }, spec, bd)
                    }
                }
            }

            if (onExit != null) {
                Box(
                    Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(top = 8.dp, end = 12.dp)
                ) {
                    GdIconButton(Icons.Rounded.Close, spec.c.text, onExit, size = 42.dp)
                }
            }

            AnimatedVisibility(
                visible = open && has && !wide,
                modifier = Modifier.fillMaxSize(),
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut(),
            ) {
                GdNowPlaying(player, spec, actions, false, { open = false }, Modifier, mascot)
            }
        }
    }
}

/** Демо без подключения данных: setContent { GdDemoApp() } */
@Composable
fun GdDemoApp() {
    val tracks = GdDemoData.tracks
    val (settings, onSettings) = rememberGdSettings()
    var idx by remember { mutableIntStateOf(0) }
    var playing by remember { mutableStateOf(true) }
    var pos by remember { mutableLongStateOf(0L) }
    var liked by remember { mutableStateOf(false) }
    var shuffle by remember { mutableStateOf(false) }
    var repeat by remember { mutableStateOf(GdRepeat.OFF) }
    val cur = tracks[idx]
    LaunchedEffect(playing, idx, repeat, shuffle) {
        while (playing) {
            delay(250)
            val nextPosition = pos + 250L
            if (nextPosition >= cur.durationMs) {
                when {
                    repeat == GdRepeat.ONE -> pos = 0L
                    idx < tracks.lastIndex -> {
                        idx = if (shuffle) tracks.indices.filter { it != idx }.random() else idx + 1
                        pos = 0L
                    }
                    repeat == GdRepeat.ALL -> {
                        idx = if (shuffle && tracks.size > 1) tracks.indices.filter { it != idx }.random() else 0
                        pos = 0L
                    }
                    else -> {
                        pos = cur.durationMs
                        playing = false
                    }
                }
            } else {
                pos = nextPosition
            }
        }
    }
    val player = GdPlayer(
        cur, playing, pos, cur.durationMs, shuffle, repeat, liked,
        tracks.drop(idx + 1) + tracks.take(idx),
    )
    val actions = remember {
        GdActions(
            playPause = { playing = !playing },
            next = {
                idx = if (shuffle && tracks.size > 1) tracks.indices.filter { it != idx }.random() else (idx + 1) % tracks.size
                pos = 0L
                playing = true
            },
            previous = {
                idx = (idx + tracks.size - 1) % tracks.size
                pos = 0L
                playing = true
            },
            seekTo = { pos = it.coerceIn(0L, cur.durationMs) },
            shuffle = { shuffle = !shuffle },
            repeat = { repeat = GdRepeat.entries[(repeat.ordinal + 1) % 3] },
            like = { liked = !liked },
            play = { t, _ ->
                idx = tracks.indexOfFirst { it.id == t.id }.coerceAtLeast(0)
                pos = 0
                playing = true
            },
        )
    }
    GdApp(player, GdDemoData.library, settings, onSettings, actions)
}