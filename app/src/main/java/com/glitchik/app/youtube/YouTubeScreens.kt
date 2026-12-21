package com.glitchik.app.youtube

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Subscriptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.glitchik.app.GlitchPalette
import com.glitchik.app.VisualPreset
import kotlinx.coroutines.launch
import org.json.JSONArray
import java.util.Locale

private enum class YouTubeSection(val title: String) {
    HOME("Главная"),
    SHORTS("Shorts"),
    SUBS("Подписки"),
    MUSIC("Музыка"),
    HISTORY("История"),
    LIKED("Понравившиеся"),
    PLAYLISTS("Плейлисты"),
    SEARCH("Поиск"),
    SPONSOR("SponsorBlock")
}

/**
 * Standalone YouTube / YouTube Music client surface: home, shorts,
 * subscriptions, music mixes, history, liked, playlists, search, comments,
 * SponsorBlock settings and the official embed player launch (with PiP and
 * background audio handled by [YouTubePlayerActivity]).
 */
@Composable
internal fun YouTubeScreen(
    modifier: Modifier,
    colors: GlitchPalette,
    preset: VisualPreset
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val store = remember { YouTubeStore(context) }
    val prefs = remember {
        context.getSharedPreferences("glitchik_preferences", android.content.Context.MODE_PRIVATE)
    }
    val repository = remember {
        YouTubeRepository(
            dataApiKey = { prefs.getString("youtube_data_api_key", "").orEmpty() },
            preferredInstance = { store.invidiousInstance }
        )
    }

    var section by remember { mutableStateOf(YouTubeSection.HOME) }
    var videos by remember { mutableStateOf<List<YouTubeVideo>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var query by remember { mutableStateOf("") }
    var subscriptions by remember { mutableStateOf(store.subscriptions()) }
    var likedVersion by remember { mutableStateOf(0) }
    var historyVersion by remember { mutableStateOf(0) }
    var playlistsVersion by remember { mutableStateOf(0) }
    var commentsFor by remember { mutableStateOf<YouTubeVideo?>(null) }
    var comments by remember { mutableStateOf<List<YouTubeComment>>(emptyList()) }
    var commentsError by remember { mutableStateOf<String?>(null) }
    var commentsLoading by remember { mutableStateOf(false) }
    var sponsorVersion by remember { mutableStateOf(0) }

    val isExpressive = preset == VisualPreset.MATERIAL3_EXPRESSIVE
    val cardShape = when {
        preset == VisualPreset.LIQUID_GLASS -> RoundedCornerShape(24.dp)
        preset == VisualPreset.MATERIAL1 -> RoundedCornerShape(4.dp)
        preset == VisualPreset.MATERIAL2 -> RoundedCornerShape(12.dp)
        preset == VisualPreset.MATERIAL_YOU -> RoundedCornerShape(20.dp)
        isExpressive -> RoundedCornerShape(26.dp, 20.dp, 26.dp, 20.dp)
        else -> RoundedCornerShape(16.dp)
    }

    fun openPlayer(video: YouTubeVideo) {
        store.recordWatch(video)
        historyVersion += 1
        val intent = Intent(context, YouTubePlayerActivity::class.java).apply {
            putExtra(YouTubePlayerActivity.EXTRA_VIDEO_ID, video.id)
            putExtra(YouTubePlayerActivity.EXTRA_TITLE, video.title)
            putExtra(YouTubePlayerActivity.EXTRA_CHANNEL, video.channelName)
            putExtra(YouTubePlayerActivity.EXTRA_ARTWORK, video.artworkUrl)
            putExtra(YouTubePlayerActivity.EXTRA_SPEED, store.preferredSpeed)
            putExtra(YouTubePlayerActivity.EXTRA_CAPTIONS, store.captionsEnabled)
            putExtra(YouTubePlayerActivity.EXTRA_QUALITY, store.preferredQuality)
            putExtra(YouTubePlayerActivity.EXTRA_SB_ENABLED, store.sponsorEnabled)
            putExtra(YouTubePlayerActivity.EXTRA_SB_AUTOSKIP, store.sponsorAutoSkip)
            putExtra(YouTubePlayerActivity.EXTRA_SB_TIMELINE, store.sponsorShowOnTimeline)
            putExtra(
                YouTubePlayerActivity.EXTRA_SB_CATEGORIES,
                JSONArray(store.sponsorCategories().toList()).toString()
            )
        }
        context.startActivity(intent)
    }

    fun load(target: YouTubeSection, searchQuery: String = query) {
        loading = true
        errorMessage = null
        scope.launch {
            val result = when (target) {
                YouTubeSection.HOME -> repository.trending()
                YouTubeSection.SHORTS -> repository.shorts()
                YouTubeSection.MUSIC -> repository.search(
                    if (searchQuery.isBlank()) "official audio mix" else "$searchQuery mix"
                )
                YouTubeSection.SEARCH ->
                    if (searchQuery.isBlank()) Result.failure(Exception("Введи запрос для поиска"))
                    else repository.search(searchQuery)
                YouTubeSection.SUBS -> {
                    val subs = store.subscriptions()
                    if (subs.isEmpty()) {
                        Result.success(emptyList())
                    } else {
                        // Latest videos of the first subscribed channels.
                        val collected = mutableListOf<YouTubeVideo>()
                        for (ch in subs.take(5)) {
                            repository.channelVideos(ch.id).getOrDefault(emptyList())
                                .take(8)
                                .forEach { collected.add(it) }
                        }
                        Result.success(collected)
                    }
                }
                YouTubeSection.HISTORY -> Result.success(store.history())
                YouTubeSection.LIKED -> {
                    likedVersion // refresh marker
                    Result.success(store.liked())
                }
                YouTubeSection.PLAYLISTS -> {
                    playlistsVersion
                    Result.success(emptyList())
                }
                YouTubeSection.SPONSOR -> Result.success(emptyList())
            }
            result.fold(
                onSuccess = { list ->
                    videos = list
                    if (list.isEmpty() && target == YouTubeSection.SUBS) {
                        errorMessage = "Подписок пока нет — открой канал и нажми «Подписаться»"
                    } else if (list.isEmpty() && target == YouTubeSection.SEARCH) {
                        errorMessage = "Ничего не найдено"
                    }
                },
                onFailure = { error ->
                    videos = emptyList()
                    errorMessage = error.message ?: "Ошибка загрузки"
                }
            )
            loading = false
        }
    }

    LaunchedEffect(section) {
        if (section != YouTubeSection.SPONSOR && section != YouTubeSection.PLAYLISTS) {
            load(section)
        } else {
            loading = false
            errorMessage = null
            videos = emptyList()
        }
    }
    LaunchedEffect(historyVersion, likedVersion) {
        // Local sections refresh from the store.
        if (section == YouTubeSection.HISTORY) videos = store.history()
        if (section == YouTubeSection.LIKED) videos = store.liked()
    }

    Column(modifier = modifier.fillMaxSize()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text("YouTube", color = colors.text, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                Text(
                    "Клиент с официальным плеером · Shorts · подписки · SponsorBlock",
                    color = colors.muted,
                    fontSize = 11.sp
                )
            }
            IconButton(onClick = { section = YouTubeSection.SEARCH }) {
                Icon(Icons.Filled.Search, contentDescription = "Поиск", tint = colors.primary)
            }
        }
        Spacer(Modifier.height(8.dp))

        // Section chips
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(
                YouTubeSection.HOME, YouTubeSection.SHORTS, YouTubeSection.SUBS,
                YouTubeSection.MUSIC, YouTubeSection.SEARCH
            ).forEach { s ->
                FilterChip(
                    selected = section == s,
                    onClick = { section = s },
                    label = { Text(s.title, fontSize = 11.sp) }
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(
                YouTubeSection.HISTORY, YouTubeSection.LIKED,
                YouTubeSection.PLAYLISTS, YouTubeSection.SPONSOR
            ).forEach { s ->
                FilterChip(
                    selected = section == s,
                    onClick = { section = s },
                    label = { Text(s.title, fontSize = 11.sp) }
                )
            }
        }
        Spacer(Modifier.height(8.dp))

        if (section == YouTubeSection.SEARCH) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = { Text("Видео, исполнитель, трек") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = colors.text,
                    unfocusedTextColor = colors.text,
                    focusedBorderColor = colors.primary,
                    unfocusedBorderColor = colors.border,
                    cursorColor = colors.primary
                )
            )
            Spacer(Modifier.height(6.dp))
            Button(
                onClick = { load(YouTubeSection.SEARCH) },
                enabled = query.isNotBlank() && !loading,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(if (isExpressive) 18.dp else 14.dp)
            ) {
                Text(if (loading) "Ищу…" else "Искать в YouTube")
            }
            Spacer(Modifier.height(6.dp))
        }

        when (section) {
            YouTubeSection.SPONSOR -> SponsorSettingsSection(
                colors = colors,
                store = store,
                onChanged = { sponsorVersion += 1 }
            )
            YouTubeSection.PLAYLISTS -> PlaylistsSection(
                colors = colors,
                store = store,
                version = playlistsVersion,
                onOpen = ::openPlayer,
                onChanged = { playlistsVersion += 1 }
            )
            else -> {
                if (loading) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = colors.primary
                    )
                    Spacer(Modifier.height(8.dp))
                }
                errorMessage?.let { message ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = cardShape,
                        color = colors.surface,
                        border = BorderStroke(1.dp, colors.border)
                    ) {
                        Column(Modifier.padding(14.dp)) {
                            Text("Не удалось загрузить", color = colors.text, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(4.dp))
                            Text(message, color = colors.muted, fontSize = 12.sp, lineHeight = 16.sp)
                            Spacer(Modifier.height(8.dp))
                            OutlinedButton(onClick = { load(section) }) { Text("Повторить") }
                        }
                    }
                }
                if (videos.isEmpty() && errorMessage == null && !loading) {
                    Text(
                        "Пока пусто — попробуй другой раздел или повтори запрос.",
                        color = colors.muted,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(videos, key = { it.id }) { video ->
                        YouTubeVideoCard(
                            video = video,
                            colors = colors,
                            shape = cardShape,
                            liked = store.isLiked(video.id),
                            subscribed = video.channelId?.let { id ->
                                subscriptions.any { it.id == id.removePrefix("ytch:") }
                            } == true,
                            onOpen = { openPlayer(video) },
                            onLike = {
                                store.toggleLiked(video)
                                likedVersion += 1
                            },
                            onSubscribe = {
                                video.channelId?.let { id ->
                                    val subscribed = store.toggleSubscription(
                                        YouTubeChannel(
                                            id = id.removePrefix("ytch:"),
                                            name = video.channelName,
                                            imageUrl = null,
                                            subscriberCount = null
                                        )
                                    )
                                    subscriptions = store.subscriptions()
                                    if (subscribed) {
                                        errorMessage = null
                                    }
                                }
                            },
                            onComments = {
                                commentsFor = video
                                commentsLoading = true
                                commentsError = null
                                comments = emptyList()
                                scope.launch {
                                    repository.comments(video.id).fold(
                                        onSuccess = { list ->
                                            comments = list
                                            if (list.isEmpty()) commentsError = "Комментариев нет"
                                        },
                                        onFailure = { e -> commentsError = e.message }
                                    )
                                    commentsLoading = false
                                }
                            },
                            onOpenOfficial = {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(video.watchUrl))
                                runCatching { context.startActivity(intent) }
                            }
                        )
                    }
                }
            }
        }
    }

    commentsFor?.let { video ->
        AlertDialog(
            onDismissRequest = { commentsFor = null },
            title = { Text("Комментарии", fontSize = 17.sp) },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        video.title,
                        color = Color.Gray,
                        fontSize = 12.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(8.dp))
                    when {
                        commentsLoading -> Text("Загружаю комментарии…", fontSize = 13.sp)
                        commentsError != null -> Text(commentsError ?: "", fontSize = 13.sp, color = Color(0xFFB3261E))
                        else -> LazyColumn(modifier = Modifier.height(320.dp)) {
                            items(comments) { comment ->
                                Column(Modifier.padding(vertical = 6.dp)) {
                                    Text(
                                        comment.author,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                    Text(comment.text, fontSize = 13.sp, lineHeight = 17.sp)
                                    comment.publishedText?.let {
                                        Text(it, fontSize = 10.sp, color = Color.Gray)
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { commentsFor = null }) { Text("Закрыть") }
            }
        )
    }
}

@Composable
private fun YouTubeVideoCard(
    video: YouTubeVideo,
    colors: GlitchPalette,
    shape: RoundedCornerShape,
    liked: Boolean,
    subscribed: Boolean,
    onOpen: () -> Unit,
    onLike: () -> Unit,
    onSubscribe: () -> Unit,
    onComments: () -> Unit,
    onOpenOfficial: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        color = colors.surfaceStrong,
        border = BorderStroke(1.dp, colors.border)
    ) {
        Column(Modifier.padding(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(width = 108.dp, height = 62.dp)
                        .clip(RoundedCornerShape(if (shape == RoundedCornerShape(4.dp)) 3.dp else 12.dp))
                        .background(coverGradient(colors)),
                    contentAlignment = Alignment.Center
                ) {
                    if (video.artworkUrl != null) {
                        AsyncImage(
                            model = video.artworkUrl,
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            Icons.Filled.PlayArrow,
                            contentDescription = null,
                            tint = Color.White
                        )
                    }
                    if (video.durationSec > 0) {
                        Surface(
                            modifier = Modifier.align(Alignment.BottomEnd).padding(4.dp),
                            shape = RoundedCornerShape(4.dp),
                            color = Color.Black.copy(alpha = 0.75f)
                        ) {
                            Text(
                                formatDuration(video.durationSec),
                                color = Color.White,
                                fontSize = 9.sp,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
                    }
                    if (video.isShort) {
                        Surface(
                            modifier = Modifier.align(Alignment.TopStart).padding(4.dp),
                            shape = RoundedCornerShape(4.dp),
                            color = Color(0xFFE91E63)
                        ) {
                            Text(
                                "SHORTS",
                                color = Color.White,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        video.title,
                        color = colors.text,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        buildString {
                            append(video.channelName)
                            video.viewCount?.let { append(" · "); append(formatViews(it)) }
                        },
                        color = colors.muted,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButtonLike(liked = liked, onClick = onLike, colors = colors)
                SmallActionButton(
                    label = if (subscribed) "Вы подписаны" else "Подписаться",
                    icon = if (subscribed) Icons.Filled.Check else Icons.Filled.Subscriptions,
                    onClick = onSubscribe,
                    colors = colors
                )
                SmallActionButton(
                    label = "Комментарии",
                    icon = Icons.Filled.Menu,
                    onClick = onComments,
                    colors = colors
                )
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onOpenOfficial) {
                    Text("Официальное приложение", fontSize = 10.sp, color = colors.muted)
                }
            }
        }
    }
}

@Composable
private fun TextButtonLike(liked: Boolean, onClick: () -> Unit, colors: GlitchPalette) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            if (liked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
            contentDescription = "Понравилось",
            tint = if (liked) Color(0xFFFF5C8A) else colors.muted,
            modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.width(4.dp))
        Text("Нравится", color = colors.muted, fontSize = 11.sp)
    }
}

@Composable
private fun SmallActionButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    colors: GlitchPalette
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = label, tint = colors.muted, modifier = Modifier.size(15.dp))
        Spacer(Modifier.width(4.dp))
        Text(label, color = colors.muted, fontSize = 11.sp, maxLines = 1)
    }
}

@Composable
private fun SponsorSettingsSection(
    colors: GlitchPalette,
    store: YouTubeStore,
    onChanged: () -> Unit
) {
    var enabled by remember(sponsorKey(store)) { mutableStateOf(store.sponsorEnabled) }
    var autoSkip by remember(sponsorKey(store)) { mutableStateOf(store.sponsorAutoSkip) }
    var timeline by remember(sponsorKey(store)) { mutableStateOf(store.sponsorShowOnTimeline) }
    var categories by remember(sponsorKey(store)) {
        mutableStateOf(store.sponsorCategories())
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            "SponsorBlock — сообщество пропускает спонсорские сегменты",
            color = colors.text,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(4.dp))
        Text(
            "SponsorBlock — независимая база сегментов сообщества, не связанная с рекламой самого YouTube. " +
                "Сегменты применяются к официальному плееру через публичный seekTo: ничего не извлекается и не скачивается.",
            color = colors.muted,
            fontSize = 11.sp,
            lineHeight = 15.sp
        )
        Spacer(Modifier.height(10.dp))
        SponsorSwitch("Включить SponsorBlock", enabled, colors) {
            enabled = it; store.sponsorEnabled = it; onChanged()
        }
        SponsorSwitch("Автопропуск сегментов", autoSkip, colors) {
            autoSkip = it; store.sponsorAutoSkip = it; onChanged()
        }
        SponsorSwitch("Показывать на таймлайне", timeline, colors) {
            timeline = it; store.sponsorShowOnTimeline = it; onChanged()
        }
        Spacer(Modifier.height(8.dp))
        Text("Категории для пропуска", color = colors.text, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        SponsorBlockClient.ALL_CATEGORIES.chunked(2).forEach { rowCats ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                rowCats.forEach { (wire, label) ->
                    val checked = wire in categories
                    FilterChip(
                        selected = checked,
                        onClick = {
                            categories = if (checked) categories - wire else categories + wire
                            store.setSponsorCategories(categories)
                            onChanged()
                        },
                        label = { Text(label, fontSize = 11.sp) },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (rowCats.size == 1) Spacer(Modifier.weight(1f))
            }
            Spacer(Modifier.height(4.dp))
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "Настройки плеера: скорость и субтитры сохраняются и применяются к каждому видео; " +
                "качество YouTube согласовывает сам для embed-плеера (запрос ставится, но может быть переопределён). " +
                "Выбор аудиодорожки официальный embed-API не предоставляет — вместо фейковой кнопки это указано честно.",
            color = colors.muted,
            fontSize = 10.sp,
            lineHeight = 14.sp
        )
        Spacer(Modifier.height(6.dp))
        PlayerPrefsSection(colors = colors, store = store)
    }
}

@Composable
private fun sponsorKey(store: YouTubeStore): Int =
    listOf(
        store.sponsorEnabled,
        store.sponsorAutoSkip,
        store.sponsorShowOnTimeline,
        store.sponsorCategories().joinToString(",")
    ).hashCode()

@Composable
private fun SponsorSwitch(label: String, checked: Boolean, colors: GlitchPalette, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = colors.text, fontSize = 13.sp, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun PlayerPrefsSection(colors: GlitchPalette, store: YouTubeStore) {
    var speed by remember { mutableStateOf(store.preferredSpeed) }
    var captions by remember { mutableStateOf(store.captionsEnabled) }
    var quality by remember { mutableStateOf(store.preferredQuality) }

    Text("Настройки плеера", color = colors.text, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(6.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("Скорость", color = colors.muted, fontSize = 12.sp)
        listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { rate ->
            FilterChip(
                selected = speed == rate,
                onClick = {
                    speed = rate
                    store.preferredSpeed = rate
                },
                label = { Text(if (rate % 1f == 0f) "${rate.toInt()}x" else "${rate}x", fontSize = 10.sp) }
            )
        }
    }
    Spacer(Modifier.height(4.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("Качество", color = colors.muted, fontSize = 12.sp)
        listOf("auto" to "Авто", "hd1080" to "1080p", "hd720" to "720p", "small" to "480p").forEach { (value, label) ->
            FilterChip(
                selected = quality == value,
                onClick = {
                    quality = value
                    store.preferredQuality = value
                },
                label = { Text(label, fontSize = 10.sp) }
            )
        }
    }
    Spacer(Modifier.height(4.dp))
    SponsorSwitch("Субтитры", captions, colors) {
        captions = it
        store.captionsEnabled = it
    }
}

@Composable
private fun PlaylistsSection(
    colors: GlitchPalette,
    store: YouTubeStore,
    version: Int,
    onOpen: (YouTubeVideo) -> Unit,
    onChanged: () -> Unit
) {
    val playlists = remember(store, version) { store.playlists() }
    var selected by remember { mutableStateOf<String?>(null) }
    var showCreate by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Мои плейлисты",
                color = colors.text,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = { showCreate = true },
                enabled = selected != null,
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
                Text("Сохранить текущую", fontSize = 11.sp)
            }
        }
        Spacer(Modifier.height(8.dp))
        if (playlists.isEmpty()) {
            Text(
                "Плейлисты создаются из «Понравившихся»: открой раздел, нажми «Сохранить текущую» и назови подборку.",
                color = colors.muted,
                fontSize = 12.sp,
                lineHeight = 16.sp
            )
        } else {
            playlists.forEach { (name, list) ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp)
                        .clickable { selected = if (selected == name) null else name },
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected == name) colors.primary.copy(alpha = 0.16f) else colors.surfaceStrong,
                    border = BorderStroke(1.dp, colors.border)
                ) {
                    Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                        Column(Modifier.weight(1f)) {
                            Text(name, color = colors.text, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            Text("${list.size} видео", color = colors.muted, fontSize = 11.sp)
                        }
                        TextButton(onClick = {
                            store.deletePlaylist(name)
                            selected = null
                            onChanged()
                        }) { Text("Удалить", fontSize = 11.sp, color = colors.muted) }
                    }
                }
            }
        }
        selected?.let { name ->
            Spacer(Modifier.height(8.dp))
            Text(name, color = colors.text, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Spacer(Modifier.height(6.dp))
            LazyColumn {
                items(playlists[name].orEmpty(), key = { it.id }) { video ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpen(video) }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Filled.PlayArrow,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                video.title,
                                color = colors.text,
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(video.channelName, color = colors.muted, fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }

    if (showCreate) {
        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text("Новый плейлист") },
            text = {
                Column {
                    Text("Сохраним понравившиеся видео из текущей подборки.", fontSize = 12.sp)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it.take(60) },
                        singleLine = true,
                        label = { Text("Название") }
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val liked = store.liked()
                        if (newName.isNotBlank() && liked.isNotEmpty()) {
                            store.savePlaylist(newName.trim(), liked)
                            onChanged()
                        }
                        newName = ""
                        showCreate = false
                    },
                    enabled = newName.isNotBlank()
                ) { Text("Создать") }
            },
            dismissButton = {
                TextButton(onClick = { showCreate = false }) { Text("Отмена") }
            }
        )
    }
}

// ---- helpers ----

private fun formatDuration(seconds: Long): String {
    val h = seconds / 3600
    val m = (seconds % 3600) / 60
    val s = seconds % 60
    return if (h > 0) String.format(Locale.US, "%d:%02d:%02d", h, m, s)
    else String.format(Locale.US, "%d:%02d", m, s)
}

private fun formatViews(count: Long): String = when {
    count >= 1_000_000_000 -> String.format(Locale.US, "%.1f млрд", count / 1_000_000_000.0)
    count >= 1_000_000 -> String.format(Locale.US, "%.1f млн", count / 1_000_000.0)
    count >= 1_000 -> String.format(Locale.US, "%.1f тыс.", count / 1_000.0)
    else -> count.toString()
}

/** Gradient placeholder matching the music cover palette of the app. */
private fun coverGradient(colors: GlitchPalette): Brush =
    Brush.linearGradient(listOf(colors.coverStart, colors.coverMiddle, colors.coverEnd))
