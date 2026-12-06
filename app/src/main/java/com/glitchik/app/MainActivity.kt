package com.glitchik.app

import com.glitchik.app.ai.AiProvidersPanel
import com.glitchik.app.mascot.bridge.PlayerMascotBridge
import com.glitchik.app.mascot.state.MascotEvent
import com.glitchik.app.mascot.state.MascotStateMachine
import com.glitchik.app.mascot.renderer.LocalBloobbyMascotMachine
import com.glitchik.app.mascot.renderer.LocalBloobbyVoiceEngine
import com.glitchik.app.mascot.renderer.CompactMascotView
import com.glitchik.app.mascot.renderer.FullscreenMascotView
import com.glitchik.app.mascot.renderer.MascotVoiceControl
import com.glitchik.app.mascot.voice.BloobbyVoiceEngine

import android.Manifest
import android.app.DownloadManager
import android.content.ContentUris
import android.content.pm.PackageManager
import android.content.ComponentName
import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Bundle
import android.media.MediaMetadataRetriever
import android.provider.OpenableColumns
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.IntentSenderRequest
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import org.json.JSONObject
import coil3.compose.AsyncImage
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Shapes
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.glitchik.app.player.PlaybackService
import com.glitchik.app.extractor.OpenCatalogExtractorPlugins
import com.glitchik.app.extractor.ExtractorTrack
import com.glitchik.app.playlists.LocalPlaylistStore
import com.glitchik.app.playlists.StoredPlaylist
import com.glitchik.app.playlists.StoredPlaylistTrack
import com.glitchik.app.history.ListeningHistoryStore
import com.glitchik.app.history.PlayedTrack
import com.glitchik.app.equalizer.EqualizerSettingsStore
import com.glitchik.app.equalizer.EqualizerUiState
import com.glitchik.app.design.GdSource
import com.glitchik.app.design.GdTrack
import com.glitchik.app.services.OAuthTokenVault
import com.glitchik.app.services.PeerTubeExtractor
import com.glitchik.app.services.PeerTubeVideo
import com.glitchik.app.services.SponsorBlockClient
import com.glitchik.app.services.SponsorSegment
import com.glitchik.app.services.SpotifyAccount
import com.glitchik.app.services.SpotifyPkceConnector
import com.glitchik.app.services.SpotifySavedTrack
import com.glitchik.app.services.SpotifyTrackResult
import com.glitchik.app.services.YouTubeDataApiClient
import com.glitchik.app.services.YouTubeSearchResult
import com.glitchik.app.services.AudiusTrackResult
import com.glitchik.app.services.RadioBrowserStation
import com.glitchik.app.services.OpenCatalogConnectors
import com.glitchik.app.services.parseYouTubeVideoId
import com.glitchik.app.settings.GlitchikSettingsStore
import com.glitchik.app.storage.GlitchikDatabase
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.flow.collect
import java.util.UUID
import java.util.concurrent.Executor
import kotlin.math.roundToInt

internal data class TrackEntry(
    val uri: Uri,
    val title: String,
    val artist: String = "Локальный файл",
    val album: String? = null,
    val artworkUri: Uri? = null,
    val isDownloaded: Boolean = false
) {
    fun toMediaItem(): MediaItem = MediaItem.Builder()
        .setMediaId(uri.toString())
        .setUri(uri)
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(title)
                .setArtist(artist)
                .setAlbumTitle(album)
                .setArtworkUri(artworkUri)
                .build()
        )
        .build()
}

private enum class VisualPreset(
    val title: String,
    val description: String,
    val category: String = "Signature"
) {
    MATERIAL3_EXPRESSIVE("Material 3 Expressive", "Выразительная геометрия, динамические цвета и пружинящая навигация"),
    LIQUID_GLASS("Liquid Glass", "Полупрозрачные слои и глубина; без обязательного тяжёлого blur"),
    ONE_UI_9("One UI concept", "Крупная типографика, спокойные поверхности и широкие зоны касания"),
    YOUTUBE_MUSIC("Music Bloom", "Тёмная музыкальная подача, крупные обложки и розовый акцент"),
    YOUTUBE("Cinema Red", "Контрастная видеоподача, строгая сетка и красный акцент"),
    SPOTIFY("Evergreen", "Глубокие тёмные оттенки и зелёный музыкальный акцент"),
    MYSPOTI("MySpoti", "Персональная фиолетово-розовая тема Bloobbyfy"),
    SOUNDCLOUD("Amber Wave", "Графитовая основа и тёплый оранжевый акцент"),
    WINDOWS_FLUENT("Windows Fluent", "Сдержанная акриловая многослойность и холодная синяя палитра"),
    LINUX_ADWAITA("Adwaita", "Нейтральная графитовая поверхность и ясные системные акценты"),
    OLED_MINT("Pure OLED · Mint", "Абсолютный чёрный фон и мятный акцент для AMOLED"),
    SOFT_BLUE("Soft Blue", "Спокойная синяя палитра и мягкие панели"),
    EDGE_CYAN("Edge Cyan", "Холодный графит и голубая подсветка"),
    RETRO_EMBER("Retro Ember", "Тёплая винтажная палитра с янтарно-коралловым акцентом"),
    SYMPHONY_VIOLET("Symphony Violet", "Ночной фиолетовый музыкальный зал"),
    CARBON_INDIGO("Carbon Indigo", "Угольная сцена и глубокий индиго"),
    PIXEL_LAVENDER("Pixel Lavender", "Пиксельная геометрия и лавандовый акцент"),
    MONO_TYPE("Mono Type", "Минималистичная чёрно-белая типографика"),
    TEAL_MINIMAL("Teal Minimal", "Компактная бирюзовая палитра"),
    NEON_CORAL("Neon Coral", "Тёмная сцена и коралловый акцент"),
    SQUARE_AMBER("Square Amber", "Геометричная графитовая палитра с янтарным акцентом"),
    MATRIX_GREEN("Matrix Green", "Терминальный зелёный и строгие монохромные поверхности"),

    PORCELAIN_DAY("Porcelain Day", "Светлая фарфоровая поверхность с лавандовым акцентом", "Light & Paper"),
    SAKURA_PAPER("Sakura Paper", "Бумажный розовый и мягкие винные акценты", "Light & Paper"),
    CREAM_PAPER("Cream Paper", "Тёплая бумага, угольный текст и медовый тон", "Light & Paper"),
    ARCTIC_LIGHT("Arctic Light", "Холодный дневной интерфейс с небесным синим", "Light & Paper"),
    MIST_BLUE("Mist Blue", "Туманно-голубая светлая тема без стеклянных слоёв", "Light & Paper"),
    CHALK_WHITE("Chalk White", "Чистая меловая поверхность и монохромные детали", "Light & Paper"),

    MATCHA_GARDEN("Matcha Garden", "Матча, светлый шалфей и спокойная ботаническая палитра", "Nature & Calm"),
    FOREST_CANOPY("Forest Canopy", "Глубокий лесной зелёный с тёплыми листовыми оттенками", "Nature & Calm"),
    DEEP_FOREST("Deep Forest", "Плотный хвойный фон и мягкий нефрит", "Nature & Calm"),
    SEA_GLASS("Sea Glass", "Морская пена и прохладные бирюзовые поверхности", "Nature & Calm"),
    OCEAN_DEPTH("Ocean Depth", "Глубокий синий, морская волна и светлый циан", "Nature & Calm"),
    DESERT_SAGE("Desert Sage", "Песчаник, шалфей и сухая охра", "Nature & Calm"),

    STUDIO_GRAPHITE("Studio Graphite", "Нейтральная студийная поверхность и точные контрасты", "Audio Studio"),
    HIFI_COPPER("Hi-Fi Copper", "Медная шкала, тёплый металл и чёрный фон", "Audio Studio"),
    WAVEFORM_AZURE("Waveform Azure", "Синий сигнал, графит и чистая сетка", "Audio Studio"),
    VINYL_WARM("Vinyl Warm", "Виниловый тёплый чёрный и кремовые надписи", "Audio Studio"),
    CASSETTE_CHROME("Cassette Chrome", "Холодный хром и кассетный индустриальный акцент", "Audio Studio"),
    MIXER_AMBER("Mixer Amber", "Тёмная микшерная панель с янтарными сигналами", "Audio Studio"),

    PHONO_BURGUNDY("Phono Burgundy", "Бордовый аналоговый зал и кремовые детали", "Retro & Terminal"),
    CRT_PHOSPHOR("CRT Phosphor", "Фосфорный зелёный и компактная терминальная графика", "Retro & Terminal"),
    DOS_AMBER("DOS Amber", "Старый янтарный терминал на угольно-чёрном фоне", "Retro & Terminal"),
    TERMINAL_VIOLET("Terminal Violet", "Фиолетовая моноширинная ночная тема", "Retro & Terminal"),
    PIXEL_ARCADE("Pixel Arcade", "Аркадный фиолетовый, синий и яркий лайм", "Retro & Terminal"),
    SYNTHWAVE("Synthwave", "Ночной синтвейв с розовым и электрическим синим", "Retro & Terminal"),

    VAPOR_DUSK("Vapor Dusk", "Пыльная сирень и приглушённый неон", "Color Stages"),
    ELECTRIC_LIME("Electric Lime", "Лаймовый сигнал на тёмной нейтральной сцене", "Color Stages"),
    RUBY_NIGHT("Ruby Night", "Рубиновый акцент и глубокие тёмные поверхности", "Color Stages"),
    LAVENDER_FOG("Lavender Fog", "Серо-лиловая туманная палитра", "Color Stages"),
    AURORA_POLAR("Aurora Polar", "Холодное северное сияние с зелёно-синими акцентами", "Color Stages"),
    SUNSET_PEACH("Sunset Peach", "Персиковый закат, коралл и тёплый сливовый", "Color Stages"),
    COBALT_NOIR("Cobalt Noir", "Почти чёрный фон и чистый кобальтовый синий", "Color Stages")
}

// These are independent Glitchik design tokens, not copies of third-party screens or assets.
private enum class AccentChoice(val title: String, val primary: Color, val secondary: Color) {
    ROSE("Розовый", Color(0xFFFF9BC5), Color(0xFF9CE9DC)),
    VIOLET("Фиолетовый", Color(0xFFC3A5FF), Color(0xFF8DD8E8)),
    MINT("Мятный", Color(0xFF80D9BC), Color(0xFFB9D9FF)),
    AMBER("Янтарный", Color(0xFFFFBD72), Color(0xFFFF8FB0)),
    BLUE("Синий", Color(0xFF8DBBFF), Color(0xFFB7A2FF))
}

private enum class SurfaceTreatment(val title: String) {
    GLASS("Стекло"),
    SOFT("Мягкая матовая"),
    SOLID("Плотная")
}

private enum class MiniPlayerPlacement(val title: String, val description: String) {
    TOP("Сверху", "Под шапкой приложения"),
    BOTTOM("Снизу", "Над нижней навигацией"),
    LEFT("Слева", "Узкая боковая панель"),
    RIGHT("Справа", "Узкая боковая панель")
}

private data class GlitchPalette(
    val backgroundTop: Color,
    val backgroundBottom: Color,
    val surface: Color,
    val surfaceStrong: Color,
    val primary: Color,
    val onPrimary: Color,
    val secondary: Color,
    val text: Color,
    val muted: Color,
    val border: Color,
    val coverStart: Color,
    val coverMiddle: Color,
    val coverEnd: Color,
    val nav: Color
)

private fun paletteFor(preset: VisualPreset): GlitchPalette {
    fun palette(
        backgroundTop: Long,
        backgroundBottom: Long,
        surface: Long,
        surfaceStrong: Long,
        primary: Long,
        onPrimary: Long,
        secondary: Long,
        text: Long,
        muted: Long,
        border: Long,
        coverStart: Long,
        coverMiddle: Long,
        coverEnd: Long,
        nav: Long
    ) = GlitchPalette(
        backgroundTop = Color(backgroundTop),
        backgroundBottom = Color(backgroundBottom),
        surface = Color(surface),
        surfaceStrong = Color(surfaceStrong),
        primary = Color(primary),
        onPrimary = Color(onPrimary),
        secondary = Color(secondary),
        text = Color(text),
        muted = Color(muted),
        border = Color(border),
        coverStart = Color(coverStart),
        coverMiddle = Color(coverMiddle),
        coverEnd = Color(coverEnd),
        nav = Color(nav)
    )

    return when (preset) {
        VisualPreset.LIQUID_GLASS -> palette(
            0xFF171A2A, 0xFF080A11, 0x18FFFFFF, 0x25FFFFFF,
            0xFFFF9BC5, 0xFF28131F, 0xFF9CE9DC, 0xFFF8F5FC,
            0xFFBEB9CB, 0x35FFFFFF, 0xFF794C79, 0xFF356C78,
            0xFF292D50, 0xD910121B
        )
        VisualPreset.MATERIAL3_EXPRESSIVE -> palette(
            0xFF211A34, 0xFF100F1B, 0xFF29243B, 0xFF342C4B,
            0xFFD0BCFF, 0xFF2D1B4B, 0xFFB5E7C8, 0xFFF7F1FF,
            0xFFC4B9D8, 0xFF514568, 0xFF8058B5, 0xFF486C9C,
            0xFF3E8D83, 0xFF241F34
        )
        VisualPreset.ONE_UI_9 -> palette(
            0xFF18212C, 0xFF0D1219, 0xFF26313E, 0xFF303D4B,
            0xFF8AB4F8, 0xFF10243E, 0xFF9ADBCB, 0xFFF0F4F9,
            0xFFB3C0CE, 0xFF465565, 0xFF456F9B, 0xFF4B8E8A,
            0xFF283C59, 0xFF141D28
        )
        VisualPreset.YOUTUBE_MUSIC -> palette(
            0xFF291725, 0xFF120D16, 0xFF352331, 0xFF432D3E,
            0xFFFF8FAE, 0xFF42182B, 0xFFFFC0D1, 0xFFFFF2F6,
            0xFFD0B8C2, 0xFF624151, 0xFF9B4767, 0xFF71466F,
            0xFF3F3154, 0xFF20151F
        )
        VisualPreset.YOUTUBE -> palette(
            0xFF202020, 0xFF101010, 0xFF292929, 0xFF353535,
            0xFFFF555F, 0xFF4A1016, 0xFFFFB9B9, 0xFFF7F7F7,
            0xFFBDBDBD, 0xFF505050, 0xFFB9434A, 0xFF75434A,
            0xFF34343A, 0xFF181818
        )
        VisualPreset.SPOTIFY -> palette(
            0xFF10251C, 0xFF07140F, 0xFF1C3328, 0xFF254536,
            0xFF1ED760, 0xFF062D16, 0xFFAFE8C2, 0xFFF1F8F3,
            0xFFB1C7B8, 0xFF3C5D49, 0xFF2B8651, 0xFF27634B,
            0xFF183B31, 0xFF0D1D15
        )
        VisualPreset.MYSPOTI -> palette(
            0xFF21132F, 0xFF0D0915, 0xFF30213F, 0xFF3E2A52,
            0xFFD7A8FF, 0xFF321348, 0xFFFFA8D6, 0xFFFAF2FF,
            0xFFCBB8D8, 0xFF5A426A, 0xFF8858B6, 0xFFB05A9A,
            0xFF3D3A70, 0xFF1A1025
        )
        VisualPreset.SOUNDCLOUD -> palette(
            0xFF271B14, 0xFF100D0A, 0xFF33251D, 0xFF443126,
            0xFFFF873D, 0xFF46200A, 0xFFFFC08E, 0xFFFFF5EC,
            0xFFD0BBAA, 0xFF654B39, 0xFFB75B28, 0xFF8B482A,
            0xFF49301F, 0xFF1D140F
        )
        VisualPreset.WINDOWS_FLUENT -> palette(
            0xFF182438, 0xFF0B1220, 0xFF223149, 0xFF2D405B,
            0xFF83B9FF, 0xFF102846, 0xFFB2D9FF, 0xFFF1F6FC,
            0xFFB6C5D8, 0xFF415773, 0xFF456EAB, 0xFF427D9E,
            0xFF293F68, 0xFF121D30
        )
        VisualPreset.LINUX_ADWAITA -> palette(
            0xFF242A32, 0xFF11151B, 0xFF303842, 0xFF3B4652,
            0xFF8AB4F8, 0xFF182C49, 0xFFB8D4FA, 0xFFF1F3F5,
            0xFFB9C1CA, 0xFF515D69, 0xFF547AA8, 0xFF557D8D,
            0xFF34465F, 0xFF1C222A
        )
        VisualPreset.OLED_MINT -> palette(0xFF000000, 0xFF000000, 0xFF0D0D0F, 0xFF16161A, 0xFF00FFA3, 0xFF00251A, 0xFF80FFD1, 0xFFF4F4F6, 0xFF8E8E93, 0xFF29292D, 0xFF004B38, 0xFF0A553F, 0xFF001E19, 0xFF080809)
        VisualPreset.SOFT_BLUE -> palette(0xFF101722, 0xFF0A1019, 0xFF192432, 0xFF253246, 0xFFA8C7FA, 0xFF172B49, 0xFFB5D8FF, 0xFFEAF2FC, 0xFF9EADC1, 0xFF394A60, 0xFF42658F, 0xFF3D7890, 0xFF273C5D, 0xFF111A27)
        VisualPreset.EDGE_CYAN -> palette(0xFF0E1116, 0xFF080C11, 0xFF151B23, 0xFF202A35, 0xFF7DD3FC, 0xFF103044, 0xFF9BE8F5, 0xFFF1F7FA, 0xFF94A3B8, 0xFF334554, 0xFF28617A, 0xFF24566D, 0xFF1D3548, 0xFF0E151D)
        VisualPreset.RETRO_EMBER -> palette(0xFF171014, 0xFF0C090D, 0xFF211820, 0xFF30212B, 0xFFFFB4AB, 0xFF4B211E, 0xFFFFD0A8, 0xFFF8EDEB, 0xFFD0B8B8, 0xFF59404A, 0xFF8A3F47, 0xFF8A593A, 0xFF3F2635, 0xFF171017)
        VisualPreset.SYMPHONY_VIOLET -> palette(0xFF0B0E14, 0xFF070910, 0xFF131822, 0xFF1D2433, 0xFFC084FC, 0xFF35175B, 0xFFB8A0F5, 0xFFF8FAFC, 0xFF94A3B8, 0xFF39314E, 0xFF65429A, 0xFF4A477D, 0xFF282D54, 0xFF101321)
        VisualPreset.CARBON_INDIGO -> palette(0xFF090A0F, 0xFF05060A, 0xFF12141D, 0xFF1B1F2E, 0xFF818CF8, 0xFF24245F, 0xFFA5B4FC, 0xFFFFFFFF, 0xFF9CA3AF, 0xFF34384D, 0xFF3E4195, 0xFF303C77, 0xFF1B244E, 0xFF0B0D16)
        VisualPreset.PIXEL_LAVENDER -> palette(0xFF111318, 0xFF090B10, 0xFF191C22, 0xFF242831, 0xFFD0BCFF, 0xFF30224C, 0xFFE1D4FF, 0xFFE6E1E5, 0xFFCAC4D0, 0xFF46414F, 0xFF62528D, 0xFF4B638A, 0xFF33364F, 0xFF171A20)
        VisualPreset.MONO_TYPE -> palette(0xFF080808, 0xFF000000, 0xFF111111, 0xFF1A1A1A, 0xFFE5E5E5, 0xFF202020, 0xFFBDBDBD, 0xFFFFFFFF, 0xFF858585, 0xFF393939, 0xFF454545, 0xFF292929, 0xFF161616, 0xFF090909)
        VisualPreset.TEAL_MINIMAL -> palette(0xFF0A0F12, 0xFF060A0D, 0xFF11191E, 0xFF18242B, 0xFF2DD4BF, 0xFF073B36, 0xFF8EE7DB, 0xFFF0FDFA, 0xFF88A3B0, 0xFF314A50, 0xFF236C67, 0xFF245A64, 0xFF173A44, 0xFF0C1418)
        VisualPreset.NEON_CORAL -> palette(0xFF0B090A, 0xFF050405, 0xFF161214, 0xFF241D20, 0xFFF43F5E, 0xFF4A1020, 0xFFFF9AAE, 0xFFFFF1F2, 0xFFA1888E, 0xFF53323B, 0xFF9F2948, 0xFF6D2849, 0xFF351D32, 0xFF100B0D)
        VisualPreset.SQUARE_AMBER -> palette(0xFF050505, 0xFF000000, 0xFF0F0F0F, 0xFF1A1A1A, 0xFFFACC15, 0xFF443400, 0xFFFFE082, 0xFFFFFFFF, 0xFF888888, 0xFF383838, 0xFF765D10, 0xFF4B421C, 0xFF262313, 0xFF080808)
        VisualPreset.MATRIX_GREEN -> palette(0xFF191923, 0xFF0D0D13, 0xFF252533, 0xFF323244, 0xFF00FF00, 0xFF003300, 0xFF80FF80, 0xFFDAFFDA, 0xFF9E9EB3, 0xFF3D3D50, 0xFF386B38, 0xFF254C36, 0xFF172B25, 0xFF15151D)
        VisualPreset.PORCELAIN_DAY -> palette(0xFFF6F3FA, 0xFFEDEAF3, 0xFFFFFFFF, 0xFFE5E1ED, 0xFF6750A4, 0xFFFFFFFF, 0xFF625B71, 0xFF1C1B20, 0xFF625D6B, 0xFFD3CEDB, 0xFFB6A8D8, 0xFF8E9BC7, 0xFFD8C3E8, 0xFFE9E5EF)
        VisualPreset.SAKURA_PAPER -> palette(0xFFFFF4F5, 0xFFF8E7EB, 0xFFFFFBFC, 0xFFF0DDE2, 0xFFB74F70, 0xFFFFFFFF, 0xFF88536A, 0xFF28181D, 0xFF785C63, 0xFFE4C8D0, 0xFFE7A9BC, 0xFFCA7894, 0xFFF2D1D7, 0xFFF6E7EB)
        VisualPreset.CREAM_PAPER -> palette(0xFFF6F0E5, 0xFFECE2D2, 0xFFFFFAF0, 0xFFE5D9C6, 0xFF805A2B, 0xFFFFFFFF, 0xFF76624B, 0xFF251F17, 0xFF756B5C, 0xFFD5C8B4, 0xFFD9A85B, 0xFFB77A42, 0xFFE8D6B6, 0xFFEDE3D4)
        VisualPreset.ARCTIC_LIGHT -> palette(0xFFF0F6FC, 0xFFE4EDF6, 0xFFFAFCFF, 0xFFDCE8F4, 0xFF356B9A, 0xFFFFFFFF, 0xFF547C9F, 0xFF172534, 0xFF5E7183, 0xFFC6D5E3, 0xFF8DB8DA, 0xFF6D9FC7, 0xFFBBD4E8, 0xFFE4EDF5)
        VisualPreset.MIST_BLUE -> palette(0xFFEAF1F5, 0xFFDDE8EF, 0xFFF7FAFC, 0xFFD7E3EB, 0xFF456F86, 0xFFFFFFFF, 0xFF6D93A7, 0xFF172B35, 0xFF617985, 0xFFC0D2DB, 0xFF9FC4D0, 0xFF789EB8, 0xFFC8DEE0, 0xFFE2EBF0)
        VisualPreset.CHALK_WHITE -> palette(0xFFF7F7F5, 0xFFECEDEA, 0xFFFFFFFF, 0xFFE4E5E1, 0xFF444A50, 0xFFFFFFFF, 0xFF747B80, 0xFF171A1D, 0xFF697176, 0xFFD1D4D2, 0xFF9DA6A7, 0xFF78858A, 0xFFD7DBD6, 0xFFE9EBE8)

        VisualPreset.MATCHA_GARDEN -> palette(0xFF18211A, 0xFF0C120E, 0xFF222D24, 0xFF2D3B30, 0xFFB6D69A, 0xFF23351B, 0xFFD5E9C5, 0xFFF1F6EC, 0xFFB1C0A9, 0xFF4A5D49, 0xFF668C55, 0xFF9BAF6E, 0xFF354E38, 0xFF131C15)
        VisualPreset.FOREST_CANOPY -> palette(0xFF14251D, 0xFF09140F, 0xFF1D3328, 0xFF294536, 0xFF9BCB8C, 0xFF1B351F, 0xFFC5E2B8, 0xFFEAF4E8, 0xFFA8BCA8, 0xFF405E4A, 0xFF4E805D, 0xFF9A9F5E, 0xFF263E32, 0xFF101D16)
        VisualPreset.DEEP_FOREST -> palette(0xFF0B1A16, 0xFF06100D, 0xFF12251F, 0xFF1B332A, 0xFF4FC49A, 0xFF062D21, 0xFFA4E2C8, 0xFFE5F4EC, 0xFF8CAFA1, 0xFF315348, 0xFF277A5F, 0xFF4F9274, 0xFF174B3C, 0xFF0B1713)
        VisualPreset.SEA_GLASS -> palette(0xFF10252A, 0xFF081518, 0xFF19343A, 0xFF24464D, 0xFF80D9D0, 0xFF103C3A, 0xFFB0ECE3, 0xFFE9FAF7, 0xFFA0C2C0, 0xFF3C6668, 0xFF3E8D91, 0xFF6BB5AF, 0xFF245A62, 0xFF0D2025)
        VisualPreset.OCEAN_DEPTH -> palette(0xFF071B31, 0xFF040E1B, 0xFF102A45, 0xFF193A59, 0xFF36B8D5, 0xFF063445, 0xFF9BE6F4, 0xFFE9F7FC, 0xFF91B6C9, 0xFF31576F, 0xFF176B91, 0xFF238DA2, 0xFF173B63, 0xFF09182A)
        VisualPreset.DESERT_SAGE -> palette(0xFF29251D, 0xFF15140F, 0xFF373126, 0xFF484033, 0xFFC5A66A, 0xFF42341C, 0xFFD9C49A, 0xFFF4EFE3, 0xFFC2B7A1, 0xFF655B48, 0xFF9B7950, 0xFF76836C, 0xFF4D5540, 0xFF201D17)

        VisualPreset.STUDIO_GRAPHITE -> palette(0xFF17191C, 0xFF0B0D10, 0xFF22262B, 0xFF2D3339, 0xFFCAD3DC, 0xFF252A30, 0xFF8FA6B5, 0xFFF2F4F6, 0xFFA4ADB5, 0xFF48515A, 0xFF4F6575, 0xFF697B88, 0xFF303A45, 0xFF111418)
        VisualPreset.HIFI_COPPER -> palette(0xFF1D1714, 0xFF0C0908, 0xFF2A211D, 0xFF3B2B24, 0xFFCF8E5E, 0xFF442515, 0xFFE2B18A, 0xFFF8EEE7, 0xFFC2AA9C, 0xFF62483C, 0xFF9F5F3E, 0xFFB9875A, 0xFF4E3226, 0xFF17110E)
        VisualPreset.WAVEFORM_AZURE -> palette(0xFF101B2A, 0xFF070E18, 0xFF18283A, 0xFF24374E, 0xFF4DB6FF, 0xFF082A46, 0xFF9DDCFF, 0xFFEAF6FF, 0xFF9BB9CF, 0xFF3C5D79, 0xFF2D77B5, 0xFF36A1C8, 0xFF214B71, 0xFF0C1725)
        VisualPreset.VINYL_WARM -> palette(0xFF221C18, 0xFF0E0B09, 0xFF302821, 0xFF40352B, 0xFFD9C6A0, 0xFF46351E, 0xFFE8DCC3, 0xFFF7F0E4, 0xFFC0B29A, 0xFF625746, 0xFF947148, 0xFF705C4D, 0xFF4A392B, 0xFF1A1410)
        VisualPreset.CASSETTE_CHROME -> palette(0xFF161B22, 0xFF080B10, 0xFF202832, 0xFF2C3844, 0xFF9BB7C8, 0xFF22343F, 0xFFD1E2E9, 0xFFF1F6F8, 0xFFA7BBC4, 0xFF4C626D, 0xFF647E8D, 0xFF9AAAB0, 0xFF334D5B, 0xFF10171F)
        VisualPreset.MIXER_AMBER -> palette(0xFF1F1A11, 0xFF0C0A06, 0xFF2D2719, 0xFF403622, 0xFFFFC45E, 0xFF4A310A, 0xFFFFE0A0, 0xFFFFF7E8, 0xFFC8B99C, 0xFF65563B, 0xFFB37A24, 0xFF937035, 0xFF574222, 0xFF19140C)

        VisualPreset.PHONO_BURGUNDY -> palette(0xFF24131C, 0xFF0D080D, 0xFF35202B, 0xFF472C38, 0xFFE7A5B7, 0xFF4A1D30, 0xFFF0C7C7, 0xFFF9EDF0, 0xFFC7AAB4, 0xFF674653, 0xFF9E4B68, 0xFFB77779, 0xFF4B3041, 0xFF1A1017)
        VisualPreset.CRT_PHOSPHOR -> palette(0xFF07170F, 0xFF020904, 0xFF102218, 0xFF193023, 0xFF69F49A, 0xFF073A1D, 0xFFA9FFC1, 0xFFE3FBEA, 0xFF88B797, 0xFF315841, 0xFF2C8C4A, 0xFF5A9C54, 0xFF174A2A, 0xFF06120B)
        VisualPreset.DOS_AMBER -> palette(0xFF1E1708, 0xFF080600, 0xFF2D220C, 0xFF40300D, 0xFFFFD166, 0xFF503300, 0xFFFFE6A3, 0xFFFFF5D6, 0xFFC2A96E, 0xFF66502A, 0xFFB47B18, 0xFF8D6A24, 0xFF4E390E, 0xFF171105)
        VisualPreset.TERMINAL_VIOLET -> palette(0xFF171020, 0xFF08060E, 0xFF251A31, 0xFF332342, 0xFFC59BFF, 0xFF351C52, 0xFFDCC1FF, 0xFFF6EEFF, 0xFFBCA8CF, 0xFF59486A, 0xFF8054A7, 0xFF674D91, 0xFF3B2D58, 0xFF120D19)
        VisualPreset.PIXEL_ARCADE -> palette(0xFF17102A, 0xFF080616, 0xFF241A3D, 0xFF332451, 0xFFFF5AC8, 0xFF4A1244, 0xFF8DEBFF, 0xFFF9F2FF, 0xFFBBAECD, 0xFF5A4775, 0xFF733FB9, 0xFF287CA8, 0xFF3A285D, 0xFF120D21)
        VisualPreset.SYNTHWAVE -> palette(0xFF1B1030, 0xFF080817, 0xFF29193F, 0xFF392353, 0xFFFF6AC8, 0xFF4A1241, 0xFF69D9FF, 0xFFF9F0FF, 0xFFC4A9D1, 0xFF5B3E6D, 0xFF9A3CB9, 0xFF2F6FAE, 0xFF4B2B72, 0xFF150D25)

        VisualPreset.VAPOR_DUSK -> palette(0xFF20182A, 0xFF0D0B16, 0xFF2D2339, 0xFF3A2E49, 0xFFC3A0D8, 0xFF3D2851, 0xFFE1C3E9, 0xFFF6F0F8, 0xFFBDAEC4, 0xFF5D4F69, 0xFF8B659B, 0xFF6D648C, 0xFF443653, 0xFF191323)
        VisualPreset.ELECTRIC_LIME -> palette(0xFF11170D, 0xFF060A04, 0xFF1B2414, 0xFF29351C, 0xFFB7F34A, 0xFF2A4106, 0xFFD8F7A0, 0xFFF4F9E9, 0xFFB1C095, 0xFF52633C, 0xFF719D27, 0xFF8C9B39, 0xFF3A5120, 0xFF0E1309)
        VisualPreset.RUBY_NIGHT -> palette(0xFF260F19, 0xFF0C060B, 0xFF351926, 0xFF472331, 0xFFFF6389, 0xFF4B1426, 0xFFFFB0C1, 0xFFFFF0F4, 0xFFC5A2AD, 0xFF68404E, 0xFF9D3155, 0xFFBC536D, 0xFF4B273C, 0xFF1A0B12)
        VisualPreset.LAVENDER_FOG -> palette(0xFF211E2A, 0xFF0E0D14, 0xFF2D2938, 0xFF3B3549, 0xFFB8A6D9, 0xFF382B50, 0xFFD7CBE8, 0xFFF4F0F7, 0xFFB8AFBE, 0xFF5A5367, 0xFF7E739C, 0xFF9587B6, 0xFF49415F, 0xFF191722)
        VisualPreset.AURORA_POLAR -> palette(0xFF0B1B28, 0xFF050C14, 0xFF142A39, 0xFF1E3A4A, 0xFF69E0C2, 0xFF0C3A38, 0xFF9EDDF0, 0xFFEAF8F8, 0xFF91B8C0, 0xFF315967, 0xFF2C8F82, 0xFF4E91B7, 0xFF214E63, 0xFF091722)
        VisualPreset.SUNSET_PEACH -> palette(0xFF291820, 0xFF100B12, 0xFF38232D, 0xFF4A3039, 0xFFFFA77D, 0xFF4A251C, 0xFFFFD0A8, 0xFFFFF3EA, 0xFFD1B1A5, 0xFF694A43, 0xFFCB684D, 0xFFAE5269, 0xFF503249, 0xFF20121A)
        VisualPreset.COBALT_NOIR -> palette(0xFF0B1222, 0xFF040812, 0xFF141F33, 0xFF1F2D45, 0xFF4D8CFF, 0xFF102E60, 0xFF9BBFFF, 0xFFEDF3FF, 0xFF9EABC3, 0xFF394D70, 0xFF2454A1, 0xFF376FA9, 0xFF1E3F75, 0xFF08101E)
    }
}

private fun applyDesignTokens(
    base: GlitchPalette,
    accent: AccentChoice,
    surfaceTreatment: SurfaceTreatment
): GlitchPalette {
    val surfaces = when (surfaceTreatment) {
        SurfaceTreatment.GLASS -> Triple(
            Color.White.copy(alpha = 0.075f),
            Color.White.copy(alpha = 0.15f),
            Color.White.copy(alpha = 0.23f)
        )
        SurfaceTreatment.SOFT -> Triple(
            base.surfaceStrong.copy(alpha = 0.62f),
            base.surfaceStrong.copy(alpha = 0.84f),
            base.border.copy(alpha = 0.65f)
        )
        SurfaceTreatment.SOLID -> Triple(
            base.surfaceStrong.copy(alpha = 0.96f),
            base.surfaceStrong,
            base.border.copy(alpha = 0.95f)
        )
    }
    return base.copy(
        primary = accent.primary,
        secondary = accent.secondary,
        surface = surfaces.first,
        surfaceStrong = surfaces.second,
        border = surfaces.third,
        coverStart = accent.primary.copy(alpha = 0.82f),
        coverMiddle = accent.secondary.copy(alpha = 0.72f)
    )
}

private enum class AppTab(val title: String) {
    HOME("Главная"),
    NOW_PLAYING("Сейчас играет"),
    SEARCH("Поиск"),
    LIBRARY("Медиатека"),
    QUEUE("Очередь"),
    YOUTUBE("YouTube"),
    SETTINGS("Настройки"),
    EQUALIZER("Эквалайзер")
}

private enum class LibrarySection {
    TRACKS, PLAYLISTS, HISTORY
}

internal data class ServiceUiState(
    val spotifyClientId: String = "",
    val spotifyConnected: Boolean = false,
    val spotifyStatus: String = "Spotify не подключён",
    val spotifyResults: List<SpotifyTrackResult> = emptyList(),
    val spotifySavedTracks: List<SpotifySavedTrack> = emptyList(),
    val spotifyLibraryStatus: String = "Сохранённые треки Spotify ещё не загружены",
    val spotifyLibraryLoading: Boolean = false,
    val youtubeApiKey: String = "",
    val youtubeAuthorized: Boolean = false,
    val youtubeStatus: String = "Google / YouTube не авторизованы",
    val youtubeResults: List<YouTubeSearchResult> = emptyList(),
    val peerTubeStatus: String = "Укажи адрес PeerTube-инстанса и запрос",
    val peerTubeResults: List<PeerTubeVideo> = emptyList(),
    val audiusStatus: String = "Audius: готов к поиску открытого каталога",
    val audiusResults: List<AudiusTrackResult> = emptyList(),
    val radioStatus: String = "Radio Browser: найди радиостанцию по названию или жанру",
    val radioResults: List<RadioBrowserStation> = emptyList(),
    val sponsorStatus: String = "Вставь ссылку на видео YouTube",
    val sponsorSegments: List<SponsorSegment> = emptyList()
)

class MainActivity : ComponentActivity() {
    private val controllerState = mutableStateOf<MediaController?>(null)
    private val queueState = mutableStateOf<List<TrackEntry>>(emptyList())
    private val libraryState = mutableStateOf<List<TrackEntry>>(emptyList())
    private val playlistsState = mutableStateOf<List<StoredPlaylist>>(emptyList())
    private val historyState = mutableStateOf<List<PlayedTrack>>(emptyList())
    private val persistenceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val storageReady = CompletableDeferred<Unit>()
    private lateinit var playlistStore: LocalPlaylistStore
    private lateinit var historyStore: ListeningHistoryStore
    private lateinit var settingsStore: GlitchikSettingsStore
    private lateinit var equalizerSettingsStore: EqualizerSettingsStore
    private lateinit var oauthTokenVault: OAuthTokenVault
    private lateinit var spotifyConnector: SpotifyPkceConnector
    private lateinit var sponsorBlockClient: SponsorBlockClient
    private val serviceApiExecutor = java.util.concurrent.Executors.newFixedThreadPool(2)
    private val audioImportExecutor = java.util.concurrent.Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "Glitchik-Audio-Import").apply { isDaemon = true }
    }
    private val openCatalogConnectors = OpenCatalogConnectors()
    private val extractorPluginRegistry = OpenCatalogExtractorPlugins.createRegistry(openCatalogConnectors)
    private val serviceUiState = mutableStateOf(ServiceUiState())
    private val equalizerUiState = mutableStateOf(EqualizerUiState())
    private val equalizerPreferenceListener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
        runOnUiThread { refreshEqualizerUiState() }
    }
    private val visualPresetState = mutableStateOf(VisualPreset.MATERIAL3_EXPRESSIVE)
    private val accentChoiceState = mutableStateOf(AccentChoice.ROSE)
    private val surfaceTreatmentState = mutableStateOf(SurfaceTreatment.SOFT)
    private val miniPlayerPlacementState = mutableStateOf(MiniPlayerPlacement.BOTTOM)
    private val uiBuilderState = mutableStateOf(UiBuilderConfig())
    private val useGdShellState = mutableStateOf(false)
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var pendingTracks: List<TrackEntry> = emptyList()
    private val mascotStateMachine = MascotStateMachine()
    private var mascotVoiceEngine: BloobbyVoiceEngine? = null
    private var libraryScanThread: Thread? = null

    private val requestAudioPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) scanLocalAudio()
        else Toast.makeText(this, "Разрешение на доступ к музыке не выдано", Toast.LENGTH_LONG).show()
    }

    private val openAudio = registerForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            audioImportExecutor.execute {
                val imported = uris.mapNotNull { uri ->
                    if (Thread.currentThread().isInterrupted) null
                    else runCatching { trackFromUri(uri) }.getOrNull()
                }
                runOnUiThread {
                    if (!isFinishing && !isDestroyed && imported.isNotEmpty()) {
                        addTracks(imported)
                    }
                }
            }
        }
    }

    private val youtubeAuthorizationLauncher = registerForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode != RESULT_OK || result.data == null) {
            serviceUiState.value = serviceUiState.value.copy(youtubeStatus = "Авторизация Google отменена")
        } else {
            runCatching {
                Identity.getAuthorizationClient(this).getAuthorizationResultFromIntent(result.data!!)
            }.onSuccess(::saveYouTubeAuthorizationResult)
                .onFailure { error ->
                    serviceUiState.value = serviceUiState.value.copy(
                        youtubeStatus = "Не удалось получить доступ: ${error.message ?: "ошибка авторизации"}"
                    )
                }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        playlistStore = LocalPlaylistStore(applicationContext)
        historyStore = ListeningHistoryStore(applicationContext)
        settingsStore = GlitchikSettingsStore(applicationContext)
        equalizerSettingsStore = EqualizerSettingsStore(applicationContext)
        equalizerUiState.value = equalizerSettingsStore.readUiState()
        oauthTokenVault = OAuthTokenVault(applicationContext)
        spotifyConnector = SpotifyPkceConnector(applicationContext, oauthTokenVault)
        sponsorBlockClient = SponsorBlockClient()

        serviceUiState.value = ServiceUiState(
            spotifyConnected = spotifyConnector.isConnected(),
            spotifyStatus = if (spotifyConnector.isConnected()) "Spotify подключён" else "Spotify не подключён",
            youtubeAuthorized = oauthTokenVault.read("youtube_readonly")
                ?.optString("access_token").orEmpty().isNotBlank(),
            youtubeStatus = if (oauthTokenVault.read("youtube_readonly")
                    ?.optString("access_token").orEmpty().isNotBlank()
            ) {
                "Google-аккаунт авторизован для YouTube Data API"
            } else {
                "Google / YouTube не авторизованы"
            }
        )

        // Import legacy data before exposing writable playlist/history state.
        // The old JSON preferences remain untouched as a recovery copy.
        persistenceScope.launch {
            runCatching {
                GlitchikDatabase.get(applicationContext).importLegacyData(applicationContext)
                playlistsState.value = playlistStore.loadAll()
                historyState.value = historyStore.loadRecent()
                settingsStore.migrateLegacyPreferences()
                val saved = settingsStore.readSnapshot()

                visualPresetState.value = VisualPreset.entries.firstOrNull { it.name == saved.visualPreset }
                    ?: VisualPreset.MATERIAL3_EXPRESSIVE
                accentChoiceState.value = AccentChoice.entries.firstOrNull { it.name == saved.accentChoice }
                    ?: AccentChoice.ROSE
                surfaceTreatmentState.value = SurfaceTreatment.entries.firstOrNull { it.name == saved.surfaceTreatment }
                    ?: SurfaceTreatment.SOFT
                miniPlayerPlacementState.value = MiniPlayerPlacement.entries.firstOrNull { it.name == saved.miniPlayerPlacement }
                    ?: MiniPlayerPlacement.BOTTOM
                uiBuilderState.value = UiBuilderConfig(
                    cornerRadiusDp = saved.uiCornerRadiusDp,
                    densityScale = saved.uiDensityScale,
                    navigationStyle = UiNavigationStyle.entries.firstOrNull { it.name == saved.uiNavigationStyle }
                        ?: UiNavigationStyle.FLOATING_DOCK,
                    artworkShape = UiArtworkShape.entries.firstOrNull { it.name == saved.uiArtworkShape }
                        ?: UiArtworkShape.ROUNDED,
                    compactMiniPlayer = saved.uiCompactMiniPlayer,
                    showMascot = saved.uiShowMascot
                )
                serviceUiState.value = serviceUiState.value.copy(
                    spotifyClientId = saved.spotifyClientId,
                    youtubeApiKey = saved.youtubeApiKey
                )
            }.onFailure { error ->
                Toast.makeText(
                    this@MainActivity,
                    "Не удалось загрузить локальные данные: ${error.message ?: "ошибка хранилища"}",
                    Toast.LENGTH_LONG
                ).show()
            }
            storageReady.complete(Unit)
        }

        equalizerSettingsStore.preferences.registerOnSharedPreferenceChangeListener(equalizerPreferenceListener)
        mascotVoiceEngine = BloobbyVoiceEngine()

        setContent {
            if (useGdShellState.value) {
                GlitchikGdShell(
                    player = controllerState.value,
                    queue = queueState.value,
                    library = libraryState.value,
                    playlists = playlistsState.value,
                    history = historyState.value,
                    services = serviceUiState.value,
                    onExit = { useGdShellState.value = false },
                    onPlay = ::playGdTrack,
                    onPlayPause = {
                        controllerState.value?.let { active ->
                            if (active.isPlaying) active.pause() else active.play()
                        }
                    },
                    onNext = { controllerState.value?.seekToNextMediaItem() },
                    onPrevious = { controllerState.value?.seekToPreviousMediaItem() },
                    onSeek = { position -> controllerState.value?.seekTo(position) },
                    onShuffle = {
                        controllerState.value?.let { active ->
                            active.shuffleModeEnabled = !active.shuffleModeEnabled
                        }
                    },
                    onRepeat = {
                        controllerState.value?.let { active ->
                            active.repeatMode = when (active.repeatMode) {
                                Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                                Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                                else -> Player.REPEAT_MODE_OFF
                            }
                        }
                    },
                    onSearch = ::searchGdProvider,
                    onDownload = ::downloadAuthorizedMedia
                )
            } else {
                CompositionLocalProvider(
                    LocalBloobbyMascotMachine provides mascotStateMachine,
                    LocalBloobbyVoiceEngine provides mascotVoiceEngine
                ) {
            GlitchikApp(
                player = controllerState.value,
                queue = queueState.value,
                library = libraryState.value,
                playlists = playlistsState.value,
                listeningHistory = historyState.value,
                mascotMachine = mascotStateMachine,
                mascotVoiceEngine = mascotVoiceEngine,
                visualPreset = visualPresetState.value,
                accentChoice = accentChoiceState.value,
                surfaceTreatment = surfaceTreatmentState.value,
                miniPlayerPlacement = miniPlayerPlacementState.value,
                uiBuilder = uiBuilderState.value,
                onUiBuilderChange = ::saveUiBuilder,
                onVisualPresetChange = ::saveVisualPreset,
                onAccentChoiceChange = ::saveAccentChoice,
                onSurfaceTreatmentChange = ::saveSurfaceTreatment,
                onMiniPlayerPlacementChange = ::saveMiniPlayerPlacement,
                onDownloadUrl = ::downloadAuthorizedMedia,
                serviceUiState = serviceUiState.value,
                onSpotifyConnect = ::connectSpotify,
                onSpotifyDisconnect = ::disconnectSpotify,
                onSpotifySearch = ::searchSpotify,
                onUnifiedSearch = ::searchUnified,
                onSpotifyLibraryLoad = ::loadSpotifySavedTracks,
                onYouTubeAuthorize = ::authorizeYouTube,
                onYouTubeSearch = ::searchYouTube,
                onPeerTubeSearch = ::searchPeerTube,
                onPeerTubePlay = ::playPeerTubeVideo,
                onSponsorBlockLookup = ::lookupSponsorBlock,
                onOpenExternalUrl = ::openExternalUrl,
                onAudiusTrackPlay = ::playAudiusTrack,
                onRadioStationPlay = ::playRadioStation,
                onPickAudio = { openAudio.launch(arrayOf("audio/*")) },
                onPlayQueueItem = ::playQueueItem,
                onPlayLibraryItem = ::playLibraryItem,
                onCreatePlaylist = ::createPlaylistFromQueue,
                onPlayPlaylist = ::playSavedPlaylist,
                onAddQueueToPlaylist = ::addQueueToPlaylist,
                onDeletePlaylist = ::deletePlaylist,
                onPlayHistoryItem = ::playHistoryItem,
                onClearHistory = ::clearListeningHistory,
                equalizerUiState = equalizerUiState.value,
                onEqualizerEnabledChange = ::setEqualizerEnabled,
                onEqualizerBandLevelChange = ::setEqualizerBandLevel,
                onRecordPlayback = ::recordPlaybackHistory,
                onScanLibrary = ::requestLibraryScan,
                onAddAudio = { openAudio.launch(arrayOf("audio/*")) },
                onClearQueue = ::clearQueue,
                onOpenYoutubeSearch = ::openYoutubeSearch,
                onMascotSpeak = ::speakMascot,
                onOpenGdDesign = { useGdShellState.value = true }
            )
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        refreshListeningHistory()
        connectController()
        if (hasAudioPermission()) scanLocalAudio()
    }

    override fun onDestroy() {
        libraryScanThread?.interrupt()
        libraryScanThread = null
        mascotVoiceEngine?.close()
        mascotVoiceEngine = null
        mascotStateMachine.close()
        equalizerSettingsStore.preferences.unregisterOnSharedPreferenceChangeListener(equalizerPreferenceListener)
        if (::spotifyConnector.isInitialized) spotifyConnector.close()
        if (::sponsorBlockClient.isInitialized) sponsorBlockClient.close()
        audioImportExecutor.shutdownNow()
        serviceApiExecutor.shutdownNow()
        super.onDestroy()
    }


    private fun connectSpotify(clientId: String) {
        val normalized = clientId.trim()
        if (normalized.isBlank()) {
            serviceUiState.value = serviceUiState.value.copy(spotifyStatus = "Нужен Spotify Client ID")
            return
        }
        persistenceScope.launch {
            storageReady.await()
            settingsStore.setString("spotify_client_id", normalized)
        }
        serviceUiState.value = serviceUiState.value.copy(
            spotifyClientId = normalized,
            spotifyStatus = "Ожидаю подтверждение в Spotify…",
            spotifyResults = emptyList()
        )
        spotifyConnector.connect(normalized) { result ->
            runOnUiThread {
                result.onSuccess { account ->
                    serviceUiState.value = serviceUiState.value.copy(
                        spotifyConnected = true,
                        spotifyStatus = "Подключено: ${account.displayName}"
                    )
                }.onFailure { error ->
                    serviceUiState.value = serviceUiState.value.copy(
                        spotifyConnected = false,
                        spotifyStatus = "Spotify: ${error.message ?: "не удалось подключиться"}"
                    )
                }
            }
        }
    }

    private fun disconnectSpotify() {
        spotifyConnector.disconnect()
        serviceUiState.value = serviceUiState.value.copy(
            spotifyConnected = false,
            spotifyResults = emptyList(),
            spotifySavedTracks = emptyList(),
            spotifyLibraryLoading = false,
            spotifyLibraryStatus = "Spotify отключён на этом устройстве",
            spotifyStatus = "Spotify отключён на этом устройстве"
        )
    }

    private fun searchSpotify(query: String) {
        val current = serviceUiState.value
        if (!current.spotifyConnected) {
            serviceUiState.value = current.copy(spotifyStatus = "Сначала подключи Spotify")
            return
        }
        serviceUiState.value = current.copy(spotifyStatus = "Ищу в Spotify…", spotifyResults = emptyList())
        spotifyConnector.searchTracks(current.spotifyClientId, query) { result ->
            runOnUiThread {
                result.onSuccess { tracks ->
                    serviceUiState.value = serviceUiState.value.copy(
                        spotifyStatus = if (tracks.isEmpty()) "Ничего не найдено" else "Найдено: ${tracks.size}",
                        spotifyResults = tracks
                    )
                }.onFailure { error ->
                    serviceUiState.value = serviceUiState.value.copy(
                        spotifyStatus = "Поиск Spotify: ${error.message ?: "ошибка"}"
                    )
                }
            }
        }
    }

    private fun searchUnified(query: String) {
        val normalized = query.trim()
        if (normalized.isBlank()) return

        val current = serviceUiState.value
        if (current.spotifyConnected) {
            searchSpotify(normalized)
        } else {
            serviceUiState.value = serviceUiState.value.copy(
                spotifyStatus = "Spotify не подключён · подключи его в настройках",
                spotifyResults = emptyList()
            )
        }

        val youtubeKey = current.youtubeApiKey.trim()
        if (youtubeKey.isNotBlank()) {
            searchYouTube(youtubeKey, normalized)
        } else {
            serviceUiState.value = serviceUiState.value.copy(
                youtubeStatus = "YouTube API key не задан · добавь его в настройках",
                youtubeResults = emptyList()
            )
        }

        searchPeerTube("https://peertube.tv", normalized)
        searchAudius(normalized)
        searchRadioBrowser(normalized)
    }

    private fun searchAudius(query: String) {
        val normalized = query.trim()
        if (normalized.isBlank()) return
        serviceUiState.value = serviceUiState.value.copy(
            audiusStatus = "Ищу открытый каталог Audius…",
            audiusResults = emptyList()
        )
        serviceApiExecutor.execute {
            val result = runCatching {
                runBlocking(Dispatchers.IO) {
                    extractorPluginRegistry.searchPlugin("audius", normalized, 25).map { item ->
                        AudiusTrackResult(
                            id = item.id,
                            title = item.title,
                            artist = item.artist.orEmpty(),
                            album = item.album,
                            artworkUrl = item.artworkUrl,
                            durationMs = item.durationMs,
                            permalink = item.canonicalUrl.orEmpty(),
                            streamUrl = item.directStreamUrl.orEmpty()
                        )
                    }
                }
            }
            runOnUiThread {
                result.onSuccess { tracks ->
                    serviceUiState.value = serviceUiState.value.copy(
                        audiusStatus = if (tracks.isEmpty()) "Audius: совпадений не найдено" else "Audius: найдено ${tracks.size}",
                        audiusResults = tracks
                    )
                }.onFailure { error ->
                    serviceUiState.value = serviceUiState.value.copy(
                        audiusStatus = "Audius: ${error.message ?: "ошибка API"}"
                    )
                }
            }
        }
    }

    private fun searchRadioBrowser(query: String) {
        val normalized = query.trim()
        if (normalized.isBlank()) return
        serviceUiState.value = serviceUiState.value.copy(
            radioStatus = "Ищу интернет-радиостанции…",
            radioResults = emptyList()
        )
        serviceApiExecutor.execute {
            val result = runCatching {
                runBlocking(Dispatchers.IO) {
                    extractorPluginRegistry.searchPlugin("radio-browser", normalized, 25).map { item ->
                        RadioBrowserStation(
                            id = item.id,
                            name = item.title,
                            country = item.artist.orEmpty(),
                            tags = item.album.orEmpty(),
                            codec = item.metadata["codec"].orEmpty(),
                            bitrateKbps = item.metadata["bitrate"]?.toIntOrNull() ?: 0,
                            faviconUrl = item.artworkUrl,
                            homepageUrl = item.canonicalUrl,
                            streamUrl = item.directStreamUrl.orEmpty()
                        )
                    }
                }
            }
            runOnUiThread {
                result.onSuccess { stations ->
                    serviceUiState.value = serviceUiState.value.copy(
                        radioStatus = if (stations.isEmpty()) "Radio Browser: станций не найдено" else "Radio Browser: найдено ${stations.size}",
                        radioResults = stations
                    )
                }.onFailure { error ->
                    serviceUiState.value = serviceUiState.value.copy(
                        radioStatus = "Radio Browser: ${error.message ?: "ошибка API"}"
                    )
                }
            }
        }
    }

    private fun playAudiusTrack(track: AudiusTrackResult) {
        playRemoteStream(
            streamUrl = track.streamUrl,
            title = track.title,
            artist = track.artist,
            album = track.album ?: "Audius",
            artworkUrl = track.artworkUrl
        )
    }

    private fun playRadioStation(station: RadioBrowserStation) {
        Toast.makeText(this, "Подключаю ${station.name}…", Toast.LENGTH_SHORT).show()
        serviceApiExecutor.execute {
            val extractorTrack = ExtractorTrack(
                id = station.id,
                pluginId = "radio-browser",
                title = station.name,
                artist = station.country,
                album = station.tags,
                artworkUrl = station.faviconUrl,
                durationMs = null,
                canonicalUrl = station.homepageUrl,
                directStreamUrl = station.streamUrl,
                metadata = mapOf(
                    "country" to station.country,
                    "tags" to station.tags,
                    "codec" to station.codec,
                    "bitrate" to station.bitrateKbps.toString()
                )
            )
            val result = runCatching {
                runBlocking(Dispatchers.IO) {
                    extractorPluginRegistry.resolve(extractorTrack).uri.toString()
                }
            }
            runOnUiThread {
                result.onSuccess { streamUrl ->
                    playRemoteStream(
                        streamUrl = streamUrl,
                        title = station.name,
                        artist = station.country.ifBlank { "Интернет-радио" },
                        album = listOf(station.codec, station.bitrateKbps.takeIf { it > 0 }?.let { "${it} kbps" })
                            .filterNotNull().filter { it.isNotBlank() }.joinToString(" · ").ifBlank { "Radio Browser" },
                        artworkUrl = station.faviconUrl
                    )
                }.onFailure { error ->
                    Toast.makeText(this, "Радио не запустилось: ${error.message ?: "ошибка потока"}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun playRemoteStream(
        streamUrl: String,
        title: String,
        artist: String,
        album: String?,
        artworkUrl: String?
    ) {
        val uri = runCatching { Uri.parse(streamUrl) }.getOrNull()
        if (uri == null || !uri.scheme.equals("https", ignoreCase = true) || uri.host.isNullOrBlank()) {
            Toast.makeText(this, "Источник не предоставил безопасный HTTPS-поток", Toast.LENGTH_LONG).show()
            return
        }
        val controller = controllerState.value
        if (controller == null) {
            Toast.makeText(this, "Плеер ещё подключается", Toast.LENGTH_SHORT).show()
            return
        }
        val entry = TrackEntry(
            uri = uri,
            title = title,
            artist = artist,
            album = album,
            artworkUri = artworkUrl?.let(Uri::parse)
        )
        queueState.value = listOf(entry)
        controller.setMediaItems(listOf(entry.toMediaItem()), 0, 0L)
        controller.prepare()
        controller.play()
    }

    private fun loadSpotifySavedTracks() {
        val current = serviceUiState.value
        if (!current.spotifyConnected) {
            serviceUiState.value = current.copy(
                spotifyLibraryStatus = "Сначала подключи Spotify"
            )
            return
        }
        if (current.spotifyLibraryLoading) return

        serviceUiState.value = current.copy(
            spotifyLibraryLoading = true,
            spotifyLibraryStatus = "Загружаю сохранённые треки Spotify…",
            spotifySavedTracks = emptyList()
        )
        spotifyConnector.loadSavedTracks(
            clientId = current.spotifyClientId,
            onProgress = { loaded, total ->
                runOnUiThread {
                    serviceUiState.value = serviceUiState.value.copy(
                        spotifyLibraryStatus = "Получено " + loaded + " из " + total + " треков…"
                    )
                }
            },
            callback = { result ->
                runOnUiThread {
                    result.onSuccess { tracks ->
                        serviceUiState.value = serviceUiState.value.copy(
                            spotifyLibraryLoading = false,
                            spotifyLibraryStatus = "Избранное загружено · " + tracks.size + " треков",
                            spotifySavedTracks = tracks
                        )
                    }.onFailure { error ->
                        serviceUiState.value = serviceUiState.value.copy(
                            spotifyLibraryLoading = false,
                            spotifyLibraryStatus = "Не удалось загрузить избранное: " +
                                (error.message ?: "ошибка Spotify API")
                        )
                    }
                }
            }
        )
    }

    private fun authorizeYouTube() {
        serviceUiState.value = serviceUiState.value.copy(youtubeStatus = "Запрашиваю разрешение Google…")
        val request = AuthorizationRequest.builder()
            .setRequestedScopes(listOf(Scope("https://www.googleapis.com/auth/youtube.readonly")))
            .build()
        Identity.getAuthorizationClient(this).authorize(request)
            .addOnSuccessListener { result ->
                if (result.hasResolution()) {
                    val pendingIntent = result.pendingIntent
                    if (pendingIntent == null) {
                        serviceUiState.value = serviceUiState.value.copy(youtubeStatus = "Google не вернул окно подтверждения")
                    } else {
                        youtubeAuthorizationLauncher.launch(
                            IntentSenderRequest.Builder(pendingIntent.intentSender).build()
                        )
                    }
                } else {
                    saveYouTubeAuthorizationResult(result)
                }
            }
            .addOnFailureListener { error ->
                serviceUiState.value = serviceUiState.value.copy(
                    youtubeStatus = "Google AuthorizationClient: ${error.message ?: "недоступен на устройстве"}"
                )
            }
    }

    private fun saveYouTubeAuthorizationResult(result: com.google.android.gms.auth.api.identity.AuthorizationResult) {
        val accessToken = result.accessToken
        if (accessToken.isNullOrBlank()) {
            serviceUiState.value = serviceUiState.value.copy(youtubeStatus = "Google не выдал токен доступа")
            return
        }
        oauthTokenVault.save(
            "youtube_readonly",
            JSONObject()
                .put("access_token", accessToken)
                .put("saved_at_ms", System.currentTimeMillis())
                .put("granted_scopes", result.grantedScopes.joinToString(" "))
        )
        serviceUiState.value = serviceUiState.value.copy(
            youtubeAuthorized = true,
            youtubeStatus = "Google-аккаунт авторизован · YouTube read-only"
        )
    }

    private fun searchYouTube(apiKey: String, query: String) {
        val normalizedKey = apiKey.trim()
        if (normalizedKey.isBlank()) {
            serviceUiState.value = serviceUiState.value.copy(youtubeStatus = "Нужен YouTube Data API key")
            return
        }
        persistenceScope.launch {
            storageReady.await()
            settingsStore.setString("youtube_api_key", normalizedKey)
        }
        serviceUiState.value = serviceUiState.value.copy(
            youtubeApiKey = normalizedKey,
            youtubeStatus = "Ищу публичные видео в YouTube…",
            youtubeResults = emptyList()
        )
        serviceApiExecutor.execute {
            val result = runCatching { YouTubeDataApiClient().search(normalizedKey, query) }
            runOnUiThread {
                result.onSuccess { videos ->
                    serviceUiState.value = serviceUiState.value.copy(
                        youtubeStatus = if (videos.isEmpty()) "Публичных результатов нет" else "Найдено: ${videos.size}",
                        youtubeResults = videos
                    )
                }.onFailure { error ->
                    serviceUiState.value = serviceUiState.value.copy(
                        youtubeStatus = "YouTube API: ${error.message ?: "ошибка запроса"}"
                    )
                }
            }
        }
    }

    private fun searchPeerTube(instance: String, query: String) {
        serviceUiState.value = serviceUiState.value.copy(
            peerTubeStatus = "Ищу на PeerTube…",
            peerTubeResults = emptyList()
        )
        serviceApiExecutor.execute {
            val result = runCatching { PeerTubeExtractor().search(instance, query) }
            runOnUiThread {
                result.onSuccess { videos ->
                    serviceUiState.value = serviceUiState.value.copy(
                        peerTubeStatus = if (videos.isEmpty()) "Ничего не найдено" else "Найдено: ${videos.size} видео",
                        peerTubeResults = videos
                    )
                }.onFailure { error ->
                    serviceUiState.value = serviceUiState.value.copy(
                        peerTubeStatus = "PeerTube: ${error.message ?: "ошибка запроса"}"
                    )
                }
            }
        }
    }

    private fun playPeerTubeVideo(video: PeerTubeVideo) {
        val streamUrl = video.streamUrl
        if (streamUrl.isNullOrBlank()) {
            Toast.makeText(this, "Инстанс не предоставил прямой HTTPS-файл. Открываю страницу PeerTube.", Toast.LENGTH_LONG).show()
            openExternalUrl(video.watchUrl)
            return
        }
        val uri = runCatching { Uri.parse(streamUrl) }.getOrNull()
        if (uri == null || !uri.scheme.equals("https", ignoreCase = true) || uri.host.isNullOrBlank()) {
            Toast.makeText(this, "PeerTube вернул недопустимый адрес потока", Toast.LENGTH_LONG).show()
            return
        }
        playRemoteStream(
            streamUrl = uri.toString(),
            title = video.title,
            artist = video.instanceUrl,
            album = video.licence.takeIf { it.isNotBlank() }?.let { "PeerTube · $it" } ?: "PeerTube",
            artworkUrl = null
        )
    }

    private fun lookupSponsorBlock(input: String) {
        val videoId = parseYouTubeVideoId(input)
        if (videoId == null) {
            serviceUiState.value = serviceUiState.value.copy(
                sponsorStatus = "Не распознал ссылку или ID YouTube-видео",
                sponsorSegments = emptyList()
            )
            return
        }
        serviceUiState.value = serviceUiState.value.copy(
            sponsorStatus = "Проверяю сегменты сообщества SponsorBlock…",
            sponsorSegments = emptyList()
        )
        sponsorBlockClient.fetch(videoId) { result ->
            runOnUiThread {
                result.onSuccess { segments ->
                    serviceUiState.value = serviceUiState.value.copy(
                        sponsorStatus = if (segments.isEmpty()) "Для этого ролика сегменты не найдены" else "Найдено сегментов: ${segments.size}",
                        sponsorSegments = segments
                    )
                }.onFailure { error ->
                    serviceUiState.value = serviceUiState.value.copy(
                        sponsorStatus = "SponsorBlock: ${error.message ?: "ошибка запроса"}"
                    )
                }
            }
        }
    }

    private fun openExternalUrl(rawUrl: String) {
        val uri = runCatching { Uri.parse(rawUrl) }.getOrNull()
        if (uri?.scheme != "https" || uri.host.isNullOrBlank()) {
            Toast.makeText(this, "Некорректная HTTPS-ссылка", Toast.LENGTH_LONG).show()
            return
        }
        runCatching {
            startActivity(Intent(Intent.ACTION_VIEW, uri).addCategory(Intent.CATEGORY_BROWSABLE))
        }.onFailure {
            Toast.makeText(this, "Не удалось открыть ссылку", Toast.LENGTH_LONG).show()
        }
    }

    private fun speakMascot() {
        // The renderer already dispatches the poke; this callback only refreshes idle activity.
        mascotStateMachine.dispatch(MascotEvent.UserActivity)
    }

    private fun openYoutubeSearch(query: String) {
        val target = if (query.isBlank()) {
            "https://www.youtube.com/"
        } else {
            "https://www.youtube.com/results?search_query=${Uri.encode(query.trim())}"
        }
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(target)).addCategory(Intent.CATEGORY_BROWSABLE)
        try {
            startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(this, "Не удалось открыть YouTube. Проверь браузер или приложение YouTube.", Toast.LENGTH_LONG).show()
        }
    }

    override fun onStop() {
        controllerFuture?.let(MediaController::releaseFuture)
        controllerFuture = null
        controllerState.value = null
        super.onStop()
    }

    private fun refreshEqualizerUiState() {
        if (::equalizerSettingsStore.isInitialized) {
            equalizerUiState.value = equalizerSettingsStore.readUiState()
        }
    }

    private fun setEqualizerEnabled(enabled: Boolean) {
        equalizerSettingsStore.setEnabled(enabled)
        refreshEqualizerUiState()
    }

    private fun setEqualizerBandLevel(index: Int, levelMb: Int) {
        equalizerSettingsStore.setBandLevel(index, levelMb)
        refreshEqualizerUiState()
    }

    private fun saveVisualPreset(preset: VisualPreset) {
        visualPresetState.value = preset
        persistenceScope.launch {
            storageReady.await()
            settingsStore.setString("visual_preset", preset.name)
        }
    }

    private fun saveAccentChoice(choice: AccentChoice) {
        accentChoiceState.value = choice
        persistenceScope.launch {
            storageReady.await()
            settingsStore.setString("accent_choice", choice.name)
        }
    }

    private fun saveSurfaceTreatment(treatment: SurfaceTreatment) {
        surfaceTreatmentState.value = treatment
        persistenceScope.launch {
            storageReady.await()
            settingsStore.setString("surface_treatment", treatment.name)
        }
    }

    private fun saveMiniPlayerPlacement(placement: MiniPlayerPlacement) {
        miniPlayerPlacementState.value = placement
        persistenceScope.launch {
            storageReady.await()
            settingsStore.setString("mini_player_placement", placement.name)
        }
    }

    private fun saveUiBuilder(config: UiBuilderConfig) {
        val safeConfig = config.copy(
            cornerRadiusDp = config.cornerRadiusDp.coerceIn(8f, 36f),
            densityScale = config.densityScale.coerceIn(0.82f, 1.22f)
        )
        uiBuilderState.value = safeConfig
        persistenceScope.launch {
            storageReady.await()
            settingsStore.saveUiBuilder(
                cornerRadiusDp = safeConfig.cornerRadiusDp,
                densityScale = safeConfig.densityScale,
                navigationStyle = safeConfig.navigationStyle.name,
                artworkShape = safeConfig.artworkShape.name,
                compactMiniPlayer = safeConfig.compactMiniPlayer,
                showMascot = safeConfig.showMascot
            )
        }
    }

    /**
     * Downloads a direct HTTPS audio/video file supplied by the user.
     * The app saves the original file bytes; it does not transcode, extract streams,
     * bypass DRM, or download content from streaming-service pages.
     */
    private fun downloadAuthorizedMedia(rawUrl: String, wifiOnly: Boolean) {
        val uri = runCatching { Uri.parse(rawUrl.trim()) }.getOrNull()
        if (uri == null || uri.scheme != "https" || uri.host.isNullOrBlank()) {
            Toast.makeText(this, "Нужна прямая HTTPS-ссылка на медиафайл", Toast.LENGTH_LONG).show()
            return
        }

        val host = uri.host!!.lowercase(Locale.ROOT)
        val streamingHosts = listOf(
            "spotify.com", "youtube.com", "youtu.be", "soundcloud.com",
            "music.yandex.ru", "yandex.ru", "vk.com", "vk.ru"
        )
        if (streamingHosts.any { host == it || host.endsWith(".$it") }) {
            Toast.makeText(
                this,
                "Ссылки на страницы стриминговых сервисов и их потоки не скачиваются",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        val pathName = uri.lastPathSegment.orEmpty()
        val extension = pathName.substringAfterLast('.', "").lowercase(Locale.ROOT)
        val audioMimeTypes = mapOf(
            "mp3" to "audio/mpeg",
            "m4a" to "audio/mp4",
            "aac" to "audio/aac",
            "wav" to "audio/wav",
            "flac" to "audio/flac",
            "ogg" to "audio/ogg",
            "opus" to "audio/opus"
        )
        val videoMimeTypes = mapOf(
            "mp4" to "video/mp4",
            "m4v" to "video/x-m4v",
            "mkv" to "video/x-matroska",
            "webm" to "video/webm",
            "mov" to "video/quicktime",
            "avi" to "video/x-msvideo",
            "3gp" to "video/3gpp",
            "mpeg" to "video/mpeg",
            "mpg" to "video/mpeg"
        )
        val isAudio = extension in audioMimeTypes
        val isVideo = extension in videoMimeTypes
        if (!isAudio && !isVideo) {
            Toast.makeText(
                this,
                "Формат не распознан. Аудио: MP3, M4A, AAC, WAV, FLAC, OGG, OPUS. Видео: MP4, M4V, MKV, WEBM, MOV, AVI, 3GP, MPEG.",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        val safeBase = pathName.substringBeforeLast('.')
            .replace(Regex("[^A-Za-zА-Яа-я0-9._ -]"), "_")
            .trim().take(70).ifBlank { if (isVideo) "video" else "audio" }
        val fileName = "${safeBase}_${UUID.randomUUID().toString().take(8)}.$extension"
        val mimeType = audioMimeTypes[extension] ?: videoMimeTypes[extension]!!
        val mediaTypeName = if (isVideo) "видеофайла" else "аудиофайла"
        val publicDirectory = if (isVideo) Environment.DIRECTORY_MOVIES else Environment.DIRECTORY_MUSIC

        try {
            val request = DownloadManager.Request(uri)
                .setTitle(fileName)
                .setDescription("Глитчик · загрузка исходного $mediaTypeName без перекодирования")
                .setMimeType(mimeType)
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                .setAllowedOverMetered(!wifiOnly)
                .setAllowedOverRoaming(false)

            // No app-imposed file-size cap or quality reduction. The file is saved
            // as provided by the direct download URL, subject to free storage/network.
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                request.setDestinationInExternalPublicDir(publicDirectory, "Glitchik/$fileName")
            } else {
                request.setDestinationInExternalFilesDir(this, publicDirectory, "Glitchik/$fileName")
            }

            val manager = getSystemService(DOWNLOAD_SERVICE) as DownloadManager
            val downloadId = manager.enqueue(request)
            if (downloadId == -1L) {
                Toast.makeText(this, "Android не принял загрузку. Проверь свободное место и ссылку.", Toast.LENGTH_LONG).show()
            } else {
                val location = if (isVideo) "Movies/Glitchik" else "Music/Glitchik"
                val networkMode = if (wifiOnly) "Только Wi-Fi" else "Wi-Fi и мобильная сеть"
                Toast.makeText(
                    this,
                    "Загрузка добавлена · $location · $networkMode",
                    Toast.LENGTH_LONG
                ).show()
            }
        } catch (_: Exception) {
            Toast.makeText(this, "Не удалось начать загрузку. Проверь ссылку, свободное место и доступ к файлу.", Toast.LENGTH_LONG).show()
        }
    }

    private fun connectController() {
        val token = SessionToken(this, ComponentName(this, PlaybackService::class.java))
        val future = MediaController.Builder(this, token).buildAsync()
        controllerFuture = future
        future.addListener(
            {
                try {
                    val controller = future.get()
                    controllerState.value = controller
                    syncQueueFromController(controller)
                    if (pendingTracks.isNotEmpty()) {
                        val waiting = pendingTracks
                        pendingTracks = emptyList()
                        addTracks(waiting)
                    }
                } catch (_: Exception) {
                    controllerState.value = null
                }
            },
            Executor { command -> this@MainActivity.runOnUiThread(command) }
        )
    }

    /**
     * Mirrors the service-owned queue into Compose after the MediaController connects.
     * This also repopulates the UI after an Activity/process recreation.
     */
    private fun syncQueueFromController(controller: MediaController) {
        val restored = (0 until controller.mediaItemCount).mapNotNull { index ->
            val item = controller.getMediaItemAt(index)
            val uri = item.localConfiguration?.uri ?: return@mapNotNull null
            val title = item.mediaMetadata.title?.toString()
                ?.takeIf { it.isNotBlank() }
                ?: uri.lastPathSegment?.substringAfterLast('/')?.substringBeforeLast('.')
                ?: "Аудиофайл"
            val artist = item.mediaMetadata.artist?.toString()
                ?.takeIf { it.isNotBlank() }
                ?: "Локальный файл"
            TrackEntry(
                uri = uri,
                title = title,
                artist = artist,
                album = item.mediaMetadata.albumTitle?.toString(),
                artworkUri = item.mediaMetadata.artworkUri
            )
        }
        queueState.value = restored
        if (libraryState.value.isEmpty()) libraryState.value = restored
    }

    private fun audioPermission(): String =
        if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO
        else Manifest.permission.READ_EXTERNAL_STORAGE

    private fun hasAudioPermission(): Boolean =
        checkSelfPermission(audioPermission()) == PackageManager.PERMISSION_GRANTED

    private fun requestLibraryScan() {
        if (hasAudioPermission()) scanLocalAudio()
        else requestAudioPermission.launch(audioPermission())
    }

    /**
     * Reads the shared Android audio catalogue off the main thread.
     * SAF imports remain available independently of this optional permission.
     */
    private fun scanLocalAudio() {
        libraryScanThread?.interrupt()
        libraryScanThread = Thread({
            val scanned = runCatching {
                val projection = mutableListOf(
                    MediaStore.Audio.Media._ID,
                    MediaStore.Audio.Media.TITLE,
                    MediaStore.Audio.Media.ARTIST,
                    MediaStore.Audio.Media.ALBUM,
                    MediaStore.Audio.Media.ALBUM_ID
                ).apply {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        add(MediaStore.Audio.Media.RELATIVE_PATH)
                    }
                }.toTypedArray()
                contentResolver.query(
                    MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                    projection,
                    "${MediaStore.Audio.Media.IS_MUSIC} != 0",
                    null,
                    "${MediaStore.Audio.Media.DATE_ADDED} DESC"
                )?.use { cursor ->
                    val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                    val titleColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                    val artistColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                    val albumColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                    val albumIdColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
                    val relativePathColumn = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        cursor.getColumnIndex(MediaStore.Audio.Media.RELATIVE_PATH)
                    } else -1
                    buildList {
                        while (!Thread.currentThread().isInterrupted && cursor.moveToNext()) {
                            val id = cursor.getLong(idColumn)
                            val uri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)
                            val albumId = cursor.getLong(albumIdColumn)
                            val art = if (albumId > 0L) {
                                Uri.parse("content://media/external/audio/albumart/$albumId")
                            } else null
                            add(
                                TrackEntry(
                                    uri = uri,
                                    title = cursor.getString(titleColumn)?.takeIf { it.isNotBlank() } ?: "Без названия",
                                    artist = cursor.getString(artistColumn)?.takeIf { it.isNotBlank() && it != "<unknown>" } ?: "Неизвестный исполнитель",
                                    album = cursor.getString(albumColumn)?.takeIf { it.isNotBlank() && it != "<unknown>" },
                                    artworkUri = art,
                                    isDownloaded = relativePathColumn >= 0 &&
                                        cursor.getString(relativePathColumn).orEmpty().startsWith(
                                            "${Environment.DIRECTORY_MUSIC}/Glitchik/",
                                            ignoreCase = true
                                        )
                                )
                            )
                        }
                    }
                }.orEmpty()
            }.getOrElse { emptyList() }

            if (!Thread.currentThread().isInterrupted) {
                runOnUiThread {
                    libraryState.value = (scanned + libraryState.value).distinctBy { it.uri.toString() }
                    Toast.makeText(
                        this,
                        if (scanned.isEmpty()) "Музыка на устройстве не найдена" else "Найдено композиций: ${scanned.size}",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }, "Glitchik-MediaStore-Scan").also {
            it.isDaemon = true
            it.start()
        }
    }

    private fun playLibraryItem(index: Int) {
        val controller = controllerState.value ?: return
        val tracks = libraryState.value
        if (index !in tracks.indices) return
        queueState.value = tracks
        controller.setMediaItems(tracks.map(TrackEntry::toMediaItem), index, 0L)
        controller.prepare()
        controller.play()
    }

    private fun trackFromUri(uri: Uri): TrackEntry {
        try {
            contentResolver.takePersistableUriPermission(
                uri,
                android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        } catch (_: SecurityException) {
            // Some document providers grant temporary access only.
        }

        val displayName = contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME),
            null,
            null,
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val column = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (column >= 0) cursor.getString(column) else null
            } else null
        }
        val fallback = uri.lastPathSegment?.substringAfterLast('/') ?: "Аудиофайл"
        val rawName = displayName?.takeIf { it.isNotBlank() } ?: fallback
        val fallbackTitle = rawName.substringBeforeLast('.', rawName).ifBlank { "Аудиофайл" }

        val metadata = runCatching {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(this, uri)
                Triple(
                    retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE),
                    retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST),
                    retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)
                )
            } finally {
                runCatching { retriever.release() }
            }
        }.getOrNull()

        return TrackEntry(
            uri = uri,
            title = metadata?.first?.takeIf { it.isNotBlank() } ?: fallbackTitle,
            artist = metadata?.second?.takeIf { it.isNotBlank() && it != "<unknown>" }
                ?: "Локальный файл",
            album = metadata?.third?.takeIf { it.isNotBlank() && it != "<unknown>" }
        )
    }

    private fun addTracks(tracks: List<TrackEntry>) {
        libraryState.value = (libraryState.value + tracks).distinctBy { it.uri.toString() }
        val controller = controllerState.value
        if (controller == null) {
            pendingTracks = pendingTracks + tracks
            return
        }

        val newItems = tracks.map(TrackEntry::toMediaItem)
        if (controller.mediaItemCount > 0) {
            controller.addMediaItems(newItems)
            queueState.value = queueState.value + tracks
        } else {
            controller.setMediaItems(newItems, 0, 0L)
            controller.prepare()
            controller.play()
            queueState.value = tracks
        }
    }

    private fun savePlaylists(updated: List<StoredPlaylist>, onSaved: (() -> Unit)? = null) {
        persistenceScope.launch {
            storageReady.await()
            runCatching { playlistStore.saveAll(updated) }
                .onSuccess {
                    playlistsState.value = updated
                    onSaved?.invoke()
                }
                .onFailure { error ->
                    Toast.makeText(
                        this@MainActivity,
                        "Не удалось сохранить плейлист: ${error.message ?: "ошибка Room"}",
                        Toast.LENGTH_LONG
                    ).show()
                }
        }
    }

    private fun createPlaylistFromQueue(rawName: String) {
        val name = rawName.trim().take(60)
        val tracks = queueState.value.distinctBy { it.uri.toString() }
        if (name.isBlank() || tracks.isEmpty()) {
            Toast.makeText(this, "Сначала добавь треки в очередь и укажи название", Toast.LENGTH_SHORT).show()
            return
        }
        val playlist = StoredPlaylist(
            id = UUID.randomUUID().toString(),
            name = name,
            tracks = tracks.map { track ->
                StoredPlaylistTrack(
                    uri = track.uri.toString(),
                    title = track.title,
                    artist = track.artist,
                    album = track.album,
                    artworkUri = track.artworkUri?.toString()
                )
            }
        )
        savePlaylists(playlistsState.value + playlist) {
            Toast.makeText(this, "Плейлист «$name» сохранён", Toast.LENGTH_SHORT).show()
        }
    }

    private fun playSavedPlaylist(id: String) {
        val playlist = playlistsState.value.firstOrNull { it.id == id } ?: return
        val tracks = playlist.tracks.mapNotNull { stored ->
            runCatching {
                TrackEntry(
                    uri = Uri.parse(stored.uri),
                    title = stored.title,
                    artist = stored.artist,
                    album = stored.album,
                    artworkUri = stored.artworkUri?.let { Uri.parse(it) }
                )
            }.getOrNull()
        }.distinctBy { it.uri.toString() }
        if (tracks.isEmpty()) {
            Toast.makeText(this, "В этом плейлисте нет доступных треков", Toast.LENGTH_SHORT).show()
            return
        }
        val controller = controllerState.value
        if (controller == null) {
            Toast.makeText(this, "Плеер ещё подключается", Toast.LENGTH_SHORT).show()
            return
        }
        queueState.value = tracks
        controller.setMediaItems(tracks.map(TrackEntry::toMediaItem), 0, 0L)
        controller.prepare()
        controller.play()
    }

    private fun addQueueToPlaylist(id: String) {
        val queue = queueState.value
        if (queue.isEmpty()) return
        val playlist = playlistsState.value.firstOrNull { it.id == id } ?: return
        val additions = queue.map { track ->
            StoredPlaylistTrack(
                uri = track.uri.toString(),
                title = track.title,
                artist = track.artist,
                album = track.album,
                artworkUri = track.artworkUri?.toString()
            )
        }
        val mergedTracks = (playlist.tracks + additions).distinctBy { it.uri }
        if (mergedTracks.size == playlist.tracks.size) {
            Toast.makeText(this, "В очереди нет новых треков для этого плейлиста", Toast.LENGTH_SHORT).show()
            return
        }
        savePlaylists(playlistsState.value.map {
            if (it.id == id) it.copy(tracks = mergedTracks) else it
        }) {
            Toast.makeText(this, "Плейлист обновлён", Toast.LENGTH_SHORT).show()
        }
    }

    private fun deletePlaylist(id: String) {
        val updated = playlistsState.value.filterNot { it.id == id }
        if (updated.size != playlistsState.value.size) {
            savePlaylists(updated) {
                Toast.makeText(this, "Плейлист удалён", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun recordPlaybackHistory(activePlayer: Player) {
        if (!::historyStore.isInitialized || !activePlayer.isPlaying) return
        val item = activePlayer.currentMediaItem ?: return
        val uri = item.localConfiguration?.uri ?: return
        val playedTrack = PlayedTrack(
            uri = uri.toString(),
            title = item.mediaMetadata.title?.toString()?.takeIf { it.isNotBlank() }
                ?: uri.lastPathSegment?.substringAfterLast('/') ?: "Аудиофайл",
            artist = item.mediaMetadata.artist?.toString()?.takeIf { it.isNotBlank() }
                ?: "Локальный файл",
            album = item.mediaMetadata.albumTitle?.toString(),
            artworkUri = item.mediaMetadata.artworkUri?.toString(),
            playedAt = System.currentTimeMillis()
        )
        persistenceScope.launch {
            storageReady.await()
            runCatching { historyStore.record(playedTrack) }
                .onSuccess { historyState.value = historyStore.loadRecent() }
        }
    }

    private fun refreshListeningHistory() {
        if (::historyStore.isInitialized) {
            persistenceScope.launch {
                storageReady.await()
                historyState.value = historyStore.loadRecent()
            }
        }
    }

    private fun clearListeningHistory() {
        if (!::historyStore.isInitialized) return
        persistenceScope.launch {
            storageReady.await()
            historyStore.clear()
            historyState.value = historyStore.loadRecent()
            Toast.makeText(this@MainActivity, "История прослушивания очищена", Toast.LENGTH_SHORT).show()
        }
    }

    private fun playHistoryItem(item: PlayedTrack) {
        val controller = controllerState.value ?: return
        val track = TrackEntry(
            uri = Uri.parse(item.uri),
            title = item.title,
            artist = item.artist,
            album = item.album,
            artworkUri = item.artworkUri?.let { Uri.parse(it) }
        )
        queueState.value = listOf(track)
        controller.setMediaItems(listOf(track.toMediaItem()), 0, 0L)
        controller.prepare()
        controller.play()
    }

    private fun playQueueItem(index: Int) {
        val controller = controllerState.value ?: return
        if (index in 0 until controller.mediaItemCount) {
            controller.seekToDefaultPosition(index)
            controller.play()
        }
    }

    private fun playGdTrack(track: GdTrack, candidates: List<GdTrack>) {
        if (track.source != GdSource.LOCAL) {
            val sourceUrl = track.permalink ?: when (track.source) {
                GdSource.SPOTIFY -> "https://open.spotify.com/track/" +
                    track.id.removePrefix("spotify-search-").removePrefix("spotify-saved-")
                GdSource.YOUTUBE -> "https://www.youtube.com/watch?v=" + track.id.removePrefix("youtube-")
                else -> null
            }
            if (sourceUrl.isNullOrBlank()) {
                Toast.makeText(this, "У этого результата нет ссылки на источник", Toast.LENGTH_SHORT).show()
            } else {
                openExternalUrl(sourceUrl)
            }
            return
        }

        val controller = controllerState.value
        if (controller == null) {
            Toast.makeText(this, "Плеер ещё подключается", Toast.LENGTH_SHORT).show()
            return
        }
        val localCandidates = (candidates.filter { it.source == GdSource.LOCAL } + track)
            .distinctBy { it.id }
            .map { item ->
                TrackEntry(
                    uri = Uri.parse(item.id),
                    title = item.title,
                    artist = item.artist,
                    album = item.album.takeIf { it.isNotBlank() },
                    artworkUri = item.artwork as? Uri
                )
            }
        val startIndex = localCandidates.indexOfFirst { it.uri.toString() == track.id }
        if (startIndex < 0) {
            Toast.makeText(this, "Локальный файл недоступен", Toast.LENGTH_SHORT).show()
            return
        }
        queueState.value = localCandidates
        controller.setMediaItems(localCandidates.map(TrackEntry::toMediaItem), startIndex, 0L)
        controller.prepare()
        controller.play()
    }

    private fun searchGdProvider(query: String, source: GdSource?) {
        val normalized = query.trim()
        if (normalized.length < 2) return
        when (source) {
            null -> searchUnified(normalized)
            GdSource.LOCAL -> Unit
            GdSource.SPOTIFY -> searchSpotify(normalized)
            GdSource.YOUTUBE -> {
                val key = serviceUiState.value.youtubeApiKey
                if (key.isBlank()) {
                    Toast.makeText(this, "Добавь YouTube API key в старых настройках интеграций", Toast.LENGTH_LONG).show()
                } else searchYouTube(key, normalized)
            }
            GdSource.PEERTUBE -> searchPeerTube("https://peertube.tv", normalized)
            GdSource.SOUNDCLOUD -> {
                serviceUiState.value = serviceUiState.value.copy(
                    spotifyStatus = "Для SoundCloud требуется официальный OAuth/backend; поиск пока не подключён"
                )
            }
        }
    }

    private fun clearQueue() {
        controllerState.value?.clearMediaItems()
        queueState.value = emptyList()
    }
}

@Composable
private fun GlitchikApp(
    player: Player?,
    queue: List<TrackEntry>,
    mascotMachine: MascotStateMachine,
    mascotVoiceEngine: BloobbyVoiceEngine?,
    library: List<TrackEntry>,
    playlists: List<StoredPlaylist>,
    listeningHistory: List<PlayedTrack>,
    equalizerUiState: EqualizerUiState,
    visualPreset: VisualPreset,
    accentChoice: AccentChoice,
    surfaceTreatment: SurfaceTreatment,
    miniPlayerPlacement: MiniPlayerPlacement,
    uiBuilder: UiBuilderConfig,
    onUiBuilderChange: (UiBuilderConfig) -> Unit,
    onVisualPresetChange: (VisualPreset) -> Unit,
    onAccentChoiceChange: (AccentChoice) -> Unit,
    onSurfaceTreatmentChange: (SurfaceTreatment) -> Unit,
    onMiniPlayerPlacementChange: (MiniPlayerPlacement) -> Unit,
    onDownloadUrl: (String, Boolean) -> Unit,
    serviceUiState: ServiceUiState,
    onSpotifyConnect: (String) -> Unit,
    onSpotifyDisconnect: () -> Unit,
    onSpotifySearch: (String) -> Unit,
    onUnifiedSearch: (String) -> Unit,
    onSpotifyLibraryLoad: () -> Unit,
    onYouTubeAuthorize: () -> Unit,
    onYouTubeSearch: (String, String) -> Unit,
    onPeerTubeSearch: (String, String) -> Unit,
    onPeerTubePlay: (PeerTubeVideo) -> Unit,
    onSponsorBlockLookup: (String) -> Unit,
    onOpenExternalUrl: (String) -> Unit,
    onAudiusTrackPlay: (AudiusTrackResult) -> Unit,
    onRadioStationPlay: (RadioBrowserStation) -> Unit,
    onPickAudio: () -> Unit,
    onPlayQueueItem: (Int) -> Unit,
    onPlayLibraryItem: (Int) -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onPlayPlaylist: (String) -> Unit,
    onAddQueueToPlaylist: (String) -> Unit,
    onDeletePlaylist: (String) -> Unit,
    onPlayHistoryItem: (PlayedTrack) -> Unit,
    onClearHistory: () -> Unit,
    onRecordPlayback: (Player) -> Unit,
    onEqualizerEnabledChange: (Boolean) -> Unit,
    onEqualizerBandLevelChange: (Int, Int) -> Unit,
    onScanLibrary: () -> Unit,
    onAddAudio: () -> Unit,
    onClearQueue: () -> Unit,
    onOpenYoutubeSearch: (String) -> Unit,
    onMascotSpeak: () -> Unit,
    onOpenGdDesign: () -> Unit
) {
    val context = LocalContext.current
    val mascotBridge = remember(player, mascotMachine, context) {
        PlayerMascotBridge(context, player, mascotMachine)
    }
    DisposableEffect(mascotBridge) {
        onDispose { mascotBridge.close() }
    }
    LaunchedEffect(mascotMachine, mascotVoiceEngine) {
        mascotMachine.voiceCues.collect { cue ->
            if (!mascotMachine.state.value.isMuted) mascotVoiceEngine?.play(cue)
        }
    }
    LaunchedEffect(mascotMachine, mascotVoiceEngine) {
        mascotMachine.state.collect { snapshot ->
            mascotVoiceEngine?.setMuted(snapshot.isMuted)
        }
    }
    val baseColors = remember(visualPreset, context) {
        val base = paletteFor(visualPreset)
        if (visualPreset == VisualPreset.MATERIAL3_EXPRESSIVE && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val wallpaper = dynamicDarkColorScheme(context)
            base.copy(
                backgroundTop = wallpaper.surface,
                backgroundBottom = wallpaper.surfaceVariant,
                surface = wallpaper.surfaceVariant.copy(alpha = 0.34f),
                surfaceStrong = wallpaper.surfaceVariant.copy(alpha = 0.78f),
                onPrimary = wallpaper.onPrimary,
                text = wallpaper.onSurface,
                muted = wallpaper.onSurfaceVariant,
                border = wallpaper.outlineVariant,
                coverEnd = wallpaper.tertiaryContainer,
                nav = wallpaper.surface.copy(alpha = 0.96f)
            )
        } else base
    }
    val colors = remember(baseColors, accentChoice, surfaceTreatment) {
        applyDesignTokens(baseColors, accentChoice, surfaceTreatment)
    }
    var selectedTab by remember { mutableStateOf(AppTab.HOME) }
    var searchQuery by remember { mutableStateOf("") }

    var isPlaying by remember(player) { mutableStateOf(player?.isPlaying == true) }
    var isShuffle by remember(player) { mutableStateOf(player?.shuffleModeEnabled == true) }
    var repeatMode by remember(player) { mutableIntStateOf(player?.repeatMode ?: Player.REPEAT_MODE_OFF) }
    var trackTitle by remember(player) {
        mutableStateOf(player?.currentMediaItem?.mediaMetadata?.title?.toString() ?: "Выбери музыку")
    }
    var trackArtist by remember(player) {
        mutableStateOf(player?.currentMediaItem?.mediaMetadata?.artist?.toString() ?: "Твоя музыка — без подписки")
    }
    var artworkUri by remember(player) { mutableStateOf(player?.mediaMetadata?.artworkUri) }
    var positionMs by remember(player) { mutableFloatStateOf(0f) }
    var durationMs by remember(player) { mutableFloatStateOf(0f) }
    var currentIndex by remember(player) { mutableIntStateOf(0) }
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubPosition by remember { mutableFloatStateOf(0f) }
    val hasTrack = (player?.mediaItemCount ?: 0) > 0
    val libraryCurrentIndex = library.indexOfFirst { it.uri == player?.currentMediaItem?.localConfiguration?.uri }

    fun syncPlayerDetails() {
        val activePlayer = player ?: return
        currentIndex = activePlayer.currentMediaItemIndex.coerceAtLeast(0)
        trackTitle = activePlayer.currentMediaItem?.mediaMetadata?.title?.toString()
            ?: queue.getOrNull(currentIndex)?.title
            ?: "Выбери музыку"
        trackArtist = activePlayer.currentMediaItem?.mediaMetadata?.artist?.toString()
            ?: queue.getOrNull(currentIndex)?.artist
            ?: "Твоя музыка — без подписки"
        artworkUri = activePlayer.mediaMetadata.artworkUri
        durationMs = activePlayer.duration.takeIf { it > 0L }?.toFloat() ?: 0f
        if (!isScrubbing) positionMs = activePlayer.currentPosition.coerceAtLeast(0L).toFloat()
        isPlaying = activePlayer.isPlaying
        isShuffle = activePlayer.shuffleModeEnabled
        repeatMode = activePlayer.repeatMode
    }

    DisposableEffect(player, queue) {
        val activePlayer = player
        if (activePlayer == null) {
            onDispose { }
        } else {
            val listener = object : Player.Listener {
                override fun onIsPlayingChanged(playing: Boolean) {
                    isPlaying = playing
                    if (playing) onRecordPlayback(activePlayer)
                }
                override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                    syncPlayerDetails()
                    if (activePlayer.isPlaying) onRecordPlayback(activePlayer)
                }
                override fun onMediaMetadataChanged(mediaMetadata: MediaMetadata) { artworkUri = mediaMetadata.artworkUri }
                override fun onPlaybackStateChanged(playbackState: Int) { syncPlayerDetails() }
                override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) { isShuffle = shuffleModeEnabled }
                override fun onRepeatModeChanged(newRepeatMode: Int) { repeatMode = newRepeatMode }
            }
            activePlayer.addListener(listener)
            syncPlayerDetails()
            onDispose { activePlayer.removeListener(listener) }
        }
    }

    // Poll position only while actively playing; the paused state does not wake the UI timer.
    LaunchedEffect(player, isPlaying, isScrubbing) {
        val activePlayer = player ?: return@LaunchedEffect
        syncPlayerDetails()
        while (isPlaying && !isScrubbing) {
            positionMs = activePlayer.currentPosition.coerceAtLeast(0L).toFloat()
            delay(1_000)
        }
    }

    LaunchedEffect(visualPreset, accentChoice, surfaceTreatment, colors.primary) {
        mascotBridge.onThemeApplied(
            themeName = visualPreset.name,
            accentColorArgb = colors.primary.toArgb(),
            presetId = visualPreset.name
        )
    }

    GlitchikTheme(colors = colors, expressive = visualPreset == VisualPreset.MATERIAL3_EXPRESSIVE, uiBuilder = uiBuilder) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(colors.backgroundTop, colors.backgroundBottom)))
        ) {
            if (visualPreset == VisualPreset.LIQUID_GLASS) {
                Box(
                    Modifier.align(Alignment.TopEnd).offset(x = 118.dp, y = (-85).dp).size(300.dp)
                        .background(Brush.radialGradient(listOf(Color(0x667D5B9B), Color(0x2275C8C4), Color.Transparent)), CircleShape)
                )
                Box(
                    Modifier.align(Alignment.BottomStart).offset(x = (-115).dp, y = 65.dp).size(280.dp)
                        .background(Brush.radialGradient(listOf(Color(0x4463458F), Color.Transparent)), CircleShape)
                )
            } else {
                Box(
                    Modifier.align(Alignment.TopEnd).offset(x = 105.dp, y = (-105).dp).size(260.dp)
                        .background(Brush.radialGradient(listOf(Color(0x557653B4), Color.Transparent)), CircleShape)
                )
            }

            Scaffold(
                containerColor = Color.Transparent,
                bottomBar = {
                    Column {
                        if (selectedTab != AppTab.NOW_PLAYING && miniPlayerPlacement == MiniPlayerPlacement.BOTTOM) MiniPlayerBar(
                            title = trackTitle,
                            artist = if (hasTrack) trackArtist else "Выбери музыку из медиатеки",
                            isPlaying = isPlaying,
                            hasTrack = hasTrack,
                            progressFraction = if (durationMs > 0f) (positionMs / durationMs).coerceIn(0f, 1f) else 0f,
                            colors = colors,
                            preset = visualPreset,
                            artworkUri = artworkUri,
                            onOpen = { selectedTab = AppTab.NOW_PLAYING },
                            onTogglePlay = { if (hasTrack) { if (isPlaying) player?.pause() else player?.play() } }
                        )
                        val navShape = when (uiBuilder.navigationStyle) {
                            UiNavigationStyle.MATERIAL_BAR -> RoundedCornerShape(0.dp)
                            UiNavigationStyle.FLOATING_DOCK -> RoundedCornerShape(26.dp)
                            UiNavigationStyle.MINIMAL -> RoundedCornerShape(18.dp)
                        }
                        NavigationBar(
                            modifier = Modifier
                                .padding(
                                    horizontal = if (uiBuilder.navigationStyle == UiNavigationStyle.FLOATING_DOCK) 10.dp else 0.dp,
                                    vertical = if (uiBuilder.navigationStyle == UiNavigationStyle.FLOATING_DOCK) 5.dp else 0.dp
                                )
                                .clip(navShape)
                                .then(
                                    if (uiBuilder.navigationStyle == UiNavigationStyle.FLOATING_DOCK) {
                                        Modifier.border(1.dp, colors.border, navShape)
                                    } else Modifier
                                ),
                            containerColor = when (uiBuilder.navigationStyle) {
                                UiNavigationStyle.MATERIAL_BAR -> colors.nav
                                UiNavigationStyle.FLOATING_DOCK -> colors.surfaceStrong
                                UiNavigationStyle.MINIMAL -> Color.Transparent
                            },
                            contentColor = colors.text,
                            tonalElevation = 0.dp
                        ) {
                            listOf(AppTab.HOME, AppTab.LIBRARY, AppTab.SEARCH, AppTab.YOUTUBE).forEach { tab ->
                                NavigationBarItem(
                                    selected = selectedTab == tab ||
                                        (selectedTab == AppTab.NOW_PLAYING && tab == AppTab.HOME) ||
                                        (selectedTab == AppTab.QUEUE && tab == AppTab.LIBRARY) ||
                                        (selectedTab == AppTab.EQUALIZER && tab == AppTab.HOME),
                                    onClick = { selectedTab = tab },
                                    icon = {
                                        Icon(
                                            when (tab) {
                                                AppTab.HOME -> Icons.Filled.MusicNote
                                                AppTab.NOW_PLAYING -> Icons.Filled.Album
                                                AppTab.SEARCH -> Icons.Filled.Search
                                                AppTab.LIBRARY -> Icons.Filled.LibraryMusic
                                                AppTab.QUEUE -> Icons.Filled.QueueMusic
                                                AppTab.SETTINGS -> Icons.Filled.Settings
                                                AppTab.EQUALIZER -> Icons.Filled.GraphicEq
                                                AppTab.YOUTUBE -> Icons.Filled.PlayCircle
                                            },
                                            contentDescription = tab.title
                                        )
                                    },
                                    label = { if (uiBuilder.navigationStyle != UiNavigationStyle.MINIMAL) Text(tab.title) },
                                    alwaysShowLabel = uiBuilder.navigationStyle == UiNavigationStyle.MATERIAL_BAR
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier.fillMaxSize().padding(innerPadding),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (selectedTab != AppTab.NOW_PLAYING && miniPlayerPlacement == MiniPlayerPlacement.LEFT) {
                        MiniPlayerRail(
                            title = trackTitle, artist = trackArtist, artworkUri = artworkUri,
                            isPlaying = isPlaying, hasTrack = hasTrack,
                            progressFraction = if (durationMs > 0f) (positionMs / durationMs).coerceIn(0f, 1f) else 0f,
                            colors = colors, onOpen = { selectedTab = AppTab.NOW_PLAYING },
                            onTogglePlay = { if (hasTrack) { if (isPlaying) player?.pause() else player?.play() } }
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f).fillMaxHeight().padding(horizontal = (18f * uiBuilder.densityScale).dp)
                    ) {
                    Header(
                        colors = colors,
                        preset = visualPreset,
                        queueCount = queue.size,
                        onQueueClick = { selectedTab = AppTab.QUEUE },
                        isSettings = selectedTab == AppTab.SETTINGS,
                        isEqualizer = selectedTab == AppTab.EQUALIZER,
                        onEqualizerClick = {
                            selectedTab = if (selectedTab == AppTab.EQUALIZER) AppTab.HOME else AppTab.EQUALIZER
                        },
                        onSettingsClick = {
                            selectedTab = if (selectedTab == AppTab.SETTINGS) AppTab.HOME else AppTab.SETTINGS
                        }
                    )
                    Spacer(Modifier.height((10f * uiBuilder.densityScale).dp))
                    if (selectedTab != AppTab.NOW_PLAYING && miniPlayerPlacement == MiniPlayerPlacement.TOP) {
                        MiniPlayerBar(
                            title = trackTitle,
                            artist = if (hasTrack) trackArtist else "Выбери музыку из медиатеки",
                            isPlaying = isPlaying,
                            hasTrack = hasTrack,
                            progressFraction = if (durationMs > 0f) (positionMs / durationMs).coerceIn(0f, 1f) else 0f,
                            artworkUri = artworkUri,
                            colors = colors,
                            preset = visualPreset,
                            onOpen = { selectedTab = AppTab.NOW_PLAYING },
                            onTogglePlay = { if (hasTrack) { if (isPlaying) player?.pause() else player?.play() } }
                        )
                        Spacer(Modifier.height(8.dp))
                    }
                    when (selectedTab) {
                        AppTab.HOME -> HomeScreen(
                            modifier = Modifier.weight(1f), queue = library,
                            currentIndex = libraryCurrentIndex, colors = colors, preset = visualPreset,
                            onPlay = onPlayLibraryItem, onAdd = onAddAudio, onScan = onScanLibrary,
                            onOpenPlayer = { selectedTab = AppTab.NOW_PLAYING },
                            onMascotSpeak = onMascotSpeak
                        )
                        AppTab.NOW_PLAYING -> PlayerScreen(
                            modifier = Modifier.weight(1f), player = player,
                            queue = queue, currentIndex = currentIndex,
                            title = trackTitle, artist = trackArtist, artworkUri = artworkUri, isPlaying = isPlaying,
                            isShuffle = isShuffle, repeatMode = repeatMode,
                            positionMs = positionMs, durationMs = durationMs,
                            isScrubbing = isScrubbing, scrubPosition = scrubPosition,
                            colors = colors, preset = visualPreset, hasTrack = hasTrack,
                            onScrubStart = { isScrubbing = true; scrubPosition = positionMs },
                            onScrub = { scrubPosition = it },
                            onScrubEnd = { player?.seekTo(scrubPosition.toLong()); positionMs = scrubPosition; isScrubbing = false },
                            onTogglePlay = { if (isPlaying) player?.pause() else player?.play() },
                            onPrevious = { player?.seekToPreviousMediaItem() },
                            onNext = { player?.seekToNextMediaItem() },
                            onToggleShuffle = { player?.let { it.shuffleModeEnabled = !it.shuffleModeEnabled } },
                            onToggleRepeat = { player?.let { it.repeatMode = if (it.repeatMode == Player.REPEAT_MODE_ALL) Player.REPEAT_MODE_OFF else Player.REPEAT_MODE_ALL } },
                            onPickAudio = onPickAudio,
                            onMascotSpeak = onMascotSpeak,
                            onOpenQueue = { selectedTab = AppTab.QUEUE },
                            onPlayQueueItem = onPlayQueueItem
                        )
                        AppTab.SEARCH -> SearchScreen(
                            modifier = Modifier.weight(1f),
                            queue = library,
                            query = searchQuery,
                            onQueryChange = { searchQuery = it },
                            serviceState = serviceUiState,
                            onUnifiedSearch = onUnifiedSearch,
                            onOpenExternalUrl = onOpenExternalUrl,
                            onAudiusTrackPlay = onAudiusTrackPlay,
                            onRadioStationPlay = onRadioStationPlay,
                            colors = colors,
                            preset = visualPreset,
                            onPlay = onPlayLibraryItem,
                            onAdd = onAddAudio
                        )
                        AppTab.YOUTUBE -> YoutubeScreen(
                            modifier = Modifier.weight(1f), colors = colors, preset = visualPreset,
                            onSearch = onOpenYoutubeSearch, onMascotSpeak = onMascotSpeak
                        )
                        AppTab.LIBRARY -> LibraryScreen(
                            modifier = Modifier.weight(1f), tracks = library,
                            currentUri = player?.currentMediaItem?.localConfiguration?.uri,
                            colors = colors, preset = visualPreset,
                            playlists = playlists, queueCount = queue.size,
                            listeningHistory = listeningHistory,
                            onPlay = onPlayLibraryItem, onAdd = onAddAudio, onScan = onScanLibrary,
                            onCreatePlaylist = onCreatePlaylist, onPlayPlaylist = onPlayPlaylist,
                            onAddQueueToPlaylist = onAddQueueToPlaylist, onDeletePlaylist = onDeletePlaylist,
                            onPlayHistoryItem = onPlayHistoryItem, onClearHistory = onClearHistory
                        )
                        AppTab.EQUALIZER -> EqualizerScreen(
                            modifier = Modifier.weight(1f),
                            colors = colors,
                            state = equalizerUiState,
                            preset = visualPreset,
                            onEnabledChange = onEqualizerEnabledChange,
                            onBandLevelChange = onEqualizerBandLevelChange
                        )
                        AppTab.QUEUE -> QueueScreen(
                            modifier = Modifier.weight(1f), queue = queue,
                            currentIndex = currentIndex, colors = colors, preset = visualPreset,
                            onPlay = onPlayQueueItem, onAdd = onAddAudio, onClear = onClearQueue,
                            title = "Очередь воспроизведения"
                        )
                        AppTab.SETTINGS -> SettingsScreen(
                            modifier = Modifier.weight(1f), colors = colors,
                            selectedPreset = visualPreset, onPresetSelected = onVisualPresetChange,
                            accentChoice = accentChoice, onAccentChoiceSelected = onAccentChoiceChange,
                            surfaceTreatment = surfaceTreatment, onSurfaceTreatmentSelected = onSurfaceTreatmentChange,
                            miniPlayerPlacement = miniPlayerPlacement,
                            onMiniPlayerPlacementSelected = onMiniPlayerPlacementChange,
                            uiBuilder = uiBuilder,
                            onUiBuilderChange = onUiBuilderChange,
                            onDownloadUrl = onDownloadUrl,
                            serviceUiState = serviceUiState,
                            onSpotifyConnect = onSpotifyConnect,
                            onSpotifyDisconnect = onSpotifyDisconnect,
                            onSpotifySearch = onSpotifySearch,
                            onSpotifyLibraryLoad = onSpotifyLibraryLoad,
                            onYouTubeAuthorize = onYouTubeAuthorize,
                            onYouTubeSearch = onYouTubeSearch,
                            onPeerTubeSearch = onPeerTubeSearch,
            onPeerTubePlay = onPeerTubePlay,
                            onPeerTubePlay = onPeerTubePlay,
                            onSponsorBlockLookup = onSponsorBlockLookup,
                            onOpenExternalUrl = onOpenExternalUrl,
                            onOpenGdDesign = onOpenGdDesign
                        )
                    }
                    }
                    if (selectedTab != AppTab.NOW_PLAYING && miniPlayerPlacement == MiniPlayerPlacement.RIGHT) {
                        MiniPlayerRail(
                            title = trackTitle, artist = trackArtist, artworkUri = artworkUri,
                            isPlaying = isPlaying, hasTrack = hasTrack,
                            progressFraction = if (durationMs > 0f) (positionMs / durationMs).coerceIn(0f, 1f) else 0f,
                            colors = colors, onOpen = { selectedTab = AppTab.NOW_PLAYING },
                            onTogglePlay = { if (hasTrack) { if (isPlaying) player?.pause() else player?.play() } }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GlitchikTheme(
    colors: GlitchPalette,
    expressive: Boolean,
    uiBuilder: UiBuilderConfig,
    content: @Composable () -> Unit
) {
    val radius = uiBuilder.cornerRadiusDp.dp
    val builderShapes = Shapes(
        extraSmall = RoundedCornerShape((uiBuilder.cornerRadiusDp * 0.36f).dp),
        small = RoundedCornerShape((uiBuilder.cornerRadiusDp * 0.58f).dp),
        medium = RoundedCornerShape(radius),
        large = RoundedCornerShape((uiBuilder.cornerRadiusDp * 1.18f).dp),
        extraLarge = RoundedCornerShape((uiBuilder.cornerRadiusDp * 1.42f).dp)
    )
    val scheme = darkColorScheme(
        primary = colors.primary,
        onPrimary = colors.onPrimary,
        secondary = colors.secondary,
        background = colors.backgroundBottom,
        surface = colors.surfaceStrong,
        onSurface = colors.text,
        onSurfaceVariant = colors.muted
    )
    CompositionLocalProvider(LocalUiBuilderConfig provides uiBuilder) {
        if (expressive) {
            MaterialExpressiveTheme(
                colorScheme = scheme,
                motionScheme = MotionScheme.expressive(),
                shapes = builderShapes,
                content = content
            )
        } else {
            MaterialTheme(
                colorScheme = scheme,
                shapes = builderShapes,
                content = content
            )
        }
    }
}

@Composable
private fun GlitchPanel(
    modifier: Modifier = Modifier,
    colors: GlitchPalette,
    preset: VisualPreset,
    shape: androidx.compose.ui.graphics.Shape,
    contentPadding: androidx.compose.foundation.layout.PaddingValues = androidx.compose.foundation.layout.PaddingValues(0.dp),
    content: @Composable () -> Unit
) {
    val isLiquid = preset == VisualPreset.LIQUID_GLASS || preset == VisualPreset.WINDOWS_FLUENT
    val radius = LocalUiBuilderConfig.current.cornerRadiusDp
    val themedShape = when (preset) {
        VisualPreset.ONE_UI_9 -> RoundedCornerShape(32.dp)
        VisualPreset.YOUTUBE, VisualPreset.SPOTIFY -> RoundedCornerShape(16.dp)
        VisualPreset.WINDOWS_FLUENT -> RoundedCornerShape(14.dp)
        VisualPreset.LINUX_ADWAITA -> RoundedCornerShape(18.dp)
        else -> shape
    }
    val effectiveShape = if (radius == 24f) themedShape else RoundedCornerShape(radius.dp)
    Box(
        modifier = modifier
            .clip(effectiveShape)
            .background(
                if (isLiquid) {
                    Brush.linearGradient(
                        listOf(
                            Color.White.copy(alpha = 0.15f),
                            colors.surface.copy(alpha = 0.78f),
                            Color(0xFF7C70A8).copy(alpha = 0.10f)
                        )
                    )
                } else {
                    Brush.verticalGradient(listOf(colors.surfaceStrong, colors.surface))
                }
            )
            .border(1.dp, colors.border, effectiveShape),
    ) {
        if (isLiquid) {
            // A restrained specular sheen creates a glass impression without an
            // always-on blur pass, keeping the player lighter on battery.
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Brush.horizontalGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.62f), Color.Transparent)))
                    .align(Alignment.TopCenter)
            )
            Box(
                Modifier
                    .fillMaxWidth(0.48f)
                    .height(72.dp)
                    .align(Alignment.TopEnd)
                    .background(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.10f), Color.Transparent)))
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding)
        ) { content() }
    }
}

@Composable
private fun Header(
    colors: GlitchPalette,
    preset: VisualPreset,
    queueCount: Int,
    onQueueClick: () -> Unit,
    isSettings: Boolean,
    isEqualizer: Boolean,
    onEqualizerClick: () -> Unit,
    onSettingsClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 5.dp, bottom = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            modifier = Modifier.size(42.dp),
            shape = RoundedCornerShape(15.dp),
            color = colors.surfaceStrong,
            border = BorderStroke(1.dp, colors.border)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = colors.primary, modifier = Modifier.size(24.dp))
            }
        }
        Spacer(Modifier.width(11.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
            Text("ГЛИТЧИК", color = colors.text, fontSize = 17.sp, fontWeight = FontWeight.Black, letterSpacing = 1.25.sp)
            Text(
                when {
                    isSettings -> "НАСТРОЙКИ ПРИЛОЖЕНИЯ"
                    isEqualizer -> "НАСТРОЙКА ЗВУКА"
                    else -> "ТВОЯ МУЗЫКА · ТВОИ ПРАВИЛА"
                },
                color = colors.muted,
                fontSize = 9.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.65.sp
            )
        }
        IconButton(onClick = onQueueClick, modifier = Modifier.size(44.dp)) {
            Box {
                Icon(Icons.Filled.QueueMusic, contentDescription = "Очередь воспроизведения", tint = colors.text)
                if (queueCount > 0) {
                    Surface(
                        modifier = Modifier.align(Alignment.TopEnd).offset(x = 3.dp, y = (-2).dp),
                        shape = CircleShape,
                        color = colors.primary
                    ) {
                        Text(
                            queueCount.coerceAtMost(99).toString(),
                            color = colors.onPrimary,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                    }
                }
            }
        }
        IconButton(onClick = onEqualizerClick, modifier = Modifier.size(44.dp)) {
            Icon(
                Icons.Filled.GraphicEq,
                contentDescription = "Эквалайзер",
                tint = if (isEqualizer) colors.primary else colors.text
            )
        }
        IconButton(onClick = onSettingsClick, modifier = Modifier.size(44.dp)) {
            Icon(
                if (isSettings) Icons.Filled.ArrowBack else Icons.Filled.Settings,
                contentDescription = if (isSettings) "Назад" else "Настройки",
                tint = colors.primary
            )
        }
    }
}

@Composable
private fun BlobbyMascot(
    size: androidx.compose.ui.unit.Dp,
    onTap: () -> Unit = {}
) {
    if (!LocalUiBuilderConfig.current.showMascot) return
    val machine = LocalBloobbyMascotMachine.current ?: return
    CompactMascotView(
        machine = machine,
        size = size,
        onOpenPlayer = onTap
    )
}
) {
    if (!LocalUiBuilderConfig.current.showMascot) return
    val motion = rememberInfiniteTransition(label = "blobby-idle")
    val bob by motion.animateFloat(
        initialValue = -1.5f,
        targetValue = 2.0f,
        animationSpec = infiniteRepeatable(animation = tween(1700), repeatMode = RepeatMode.Reverse),
        label = "blobby-bob"
    )
    val breathe by motion.animateFloat(
        initialValue = 0.985f,
        targetValue = 1.025f,
        animationSpec = infiniteRepeatable(animation = tween(2100), repeatMode = RepeatMode.Reverse),
        label = "blobby-breathe"
    )
    Box(
        modifier = Modifier
            .size(size)
            .graphicsLayer { translationY = bob; scaleX = breathe; scaleY = breathe }
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFFFFE6F3), Color(0xFFFFA7D0), Color(0xFFD96BA8), Color(0x887B477E)),
                    center = Offset(0.31f, 0.22f),
                    radius = size.value * 1.25f
                )
            )
            .border(1.dp, Color.White.copy(alpha = 0.58f), CircleShape)
            .clickable(onClick = onTap),
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier.align(Alignment.TopStart).padding(start = size * 0.19f, top = size * 0.14f)
                .size(size * 0.24f).background(Color.White.copy(alpha = 0.62f), CircleShape)
        )
        Row(            modifier = Modifier.offset(y = size * 0.035f),
            horizontalArrangement = Arrangement.spacedBy(size * 0.18f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.size(size * 0.075f).background(Color(0xFF4B284A), CircleShape))
            Box(Modifier.size(size * 0.075f).background(Color(0xFF4B284A), CircleShape))
        }
        Box(
            Modifier.offset(y = size * 0.17f).size(width = size * 0.16f, height = size * 0.075f)
                .background(Color(0xFF8B385D), RoundedCornerShape(50))
        )
        Box(
            Modifier.align(Alignment.BottomEnd).padding(end = size * 0.13f, bottom = size * 0.23f)
                .size(size * 0.12f).background(Color.White.copy(alpha = 0.28f), CircleShape)
        )
    }
}

@Composable
private fun TrackArtwork(track: TrackEntry, size: androidx.compose.ui.unit.Dp, colors: GlitchPalette) {
    val uiBuilder = LocalUiBuilderConfig.current
    val artworkShape = when (uiBuilder.artworkShape) {
        UiArtworkShape.ROUNDED -> RoundedCornerShape(uiBuilder.cornerRadiusDp.dp)
        UiArtworkShape.CIRCLE -> CircleShape
        UiArtworkShape.SQUARE -> RoundedCornerShape(4.dp)
    }
    Box(
        modifier = Modifier.size(size).clip(artworkShape)
            .background(Brush.linearGradient(listOf(colors.coverStart, colors.coverMiddle, colors.coverEnd))),
        contentAlignment = Alignment.Center
    ) {
        if (track.artworkUri != null) {
            AsyncImage(
                model = track.artworkUri,
                contentDescription = "Обложка альбома",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(Icons.Filled.MusicNote, contentDescription = null, tint = Color.White.copy(alpha = 0.92f), modifier = Modifier.size(size * 0.46f))
        }
    }
}

@Composable
private fun TrackRow(
    track: TrackEntry,
    index: Int,
    selected: Boolean,
    colors: GlitchPalette,
    onClick: () -> Unit,
    trailing: @Composable (() -> Unit)? = null
) {
    val densityScale = LocalUiBuilderConfig.current.densityScale
    Column {
        Row(
            modifier = Modifier.fillMaxWidth()
                .semantics {
                    role = Role.Button
                    contentDescription = "Воспроизвести ${track.title}, ${track.artist}"
                }
                .clickable(onClick = onClick)
                .padding(vertical = (9f * densityScale).dp, horizontal = (2f * densityScale).dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TrackArtwork(track, (48f * densityScale).dp, colors)
            Spacer(Modifier.width((12f * densityScale).dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                Text(
                    track.title,
                    color = if (selected) colors.primary else colors.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontSize = 14.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
                )
                Text(
                    listOfNotNull(track.artist, track.album).joinToString(" · "),
                    color = colors.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontSize = 11.sp
                )
            }
            if (trailing != null) trailing()
            else if (selected) Icon(Icons.Filled.GraphicEq, contentDescription = "Сейчас играет", tint = colors.primary)
            else Icon(Icons.Filled.PlayArrow, contentDescription = "Воспроизвести", tint = colors.muted)
        }
        DividerLine(colors = colors)
    }
}

@Composable
private fun DividerLine(colors: GlitchPalette) {
    Box(
        Modifier.fillMaxWidth().padding(start = 60.dp).height(1.dp)
            .background(colors.border.copy(alpha = 0.50f))
    )
}

@Composable
private fun HomeScreen(
    modifier: Modifier,
    queue: List<TrackEntry>,
    currentIndex: Int,
    colors: GlitchPalette,
    preset: VisualPreset,
    onPlay: (Int) -> Unit,
    onAdd: () -> Unit,
    onScan: () -> Unit,
    onOpenPlayer: () -> Unit,
    onMascotSpeak: () -> Unit
) {
    Column(modifier = modifier.fillMaxWidth()) {
        GlitchPanel(
            modifier = Modifier.fillMaxWidth(),
            colors = colors,
            preset = preset,
            shape = RoundedCornerShape(28.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(18.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BlobbyMascot(size = 62.dp, onTap = onMascotSpeak)
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Твоя музыка.", color = colors.text, fontSize = 21.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.4).sp)
                    Text("Без лишнего. Без подписки.", color = colors.muted, fontSize = 12.sp)
                    Text(
                        if (queue.isEmpty()) "Добавь файлы или найди музыку на устройстве" else "${queue.size} ${trackWord(queue.size)} в медиатеке",
                        color = colors.secondary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(top = 5.dp)
                    )
                }
            }
            Spacer(Modifier.height(15.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = onAdd,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Добавить файлы", maxLines = 1)
                }
                Button(
                    onClick = onScan,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.surfaceStrong,
                        contentColor = colors.text
                    ),
                    border = BorderStroke(1.dp, colors.border)
                ) {
                    Icon(Icons.Filled.FolderOpen, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Найти музыку", maxLines = 1)
                }
            }
        }
        Spacer(Modifier.height(22.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Недавно добавлено", color = colors.text, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text("Последние композиции на устройстве", color = colors.muted, fontSize = 11.sp)
            }
            if (queue.isNotEmpty()) {
                Text("${queue.size}", color = colors.secondary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.height(8.dp))
        if (queue.isEmpty()) {
            GlitchPanel(
                modifier = Modifier.fillMaxWidth(),
                colors = colors,
                preset = preset,
                shape = RoundedCornerShape(23.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(22.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.LibraryMusic, contentDescription = null, tint = colors.primary, modifier = Modifier.size(36.dp))
                    Spacer(Modifier.height(9.dp))
                    Text("Медиатека пока пуста", color = colors.text, fontWeight = FontWeight.SemiBold)
                    Text("Нажми «Найти музыку», чтобы Глитчик просканировал аудиофайлы на устройстве. Можно также добавить отдельные файлы вручную.", color = colors.muted, fontSize = 11.sp, textAlign = TextAlign.Center, lineHeight = 16.sp)
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = onScan) { Text("Просканировать устройство") }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f),
                verticalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                itemsIndexed(queue.take(8), key = { index, track -> "${track.uri}#${index}" }) { index, track ->
                    TrackRow(
                        track = track,
                        index = index,
                        selected = index == currentIndex,
                        colors = colors,
                        onClick = { onPlay(index) }
                    )
                }
                if (queue.size > 8) {
                    item {
                        Text(
                            "Открой плеер, чтобы управлять всей очередью",
                            color = colors.primary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenPlayer).padding(vertical = 15.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LibraryScreen(
    modifier: Modifier,
    tracks: List<TrackEntry>,
    currentUri: Uri?,
    colors: GlitchPalette,
    preset: VisualPreset,
    playlists: List<StoredPlaylist>,
    queueCount: Int,
    listeningHistory: List<PlayedTrack>,
    onPlay: (Int) -> Unit,
    onAdd: () -> Unit,
    onScan: () -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onPlayPlaylist: (String) -> Unit,
    onAddQueueToPlaylist: (String) -> Unit,
    onDeletePlaylist: (String) -> Unit,
    onPlayHistoryItem: (PlayedTrack) -> Unit,
    onClearHistory: () -> Unit
) {
    var librarySection by remember { mutableStateOf(LibrarySection.TRACKS) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var playlistName by remember { mutableStateOf("") }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Медиатека", color = colors.text, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                Text("${tracks.size} ${trackWord(tracks.size)} · локальные файлы", color = colors.muted, fontSize = 11.sp)
            }
            IconButton(onClick = onScan) {
                Icon(Icons.Filled.FolderOpen, contentDescription = "Просканировать устройство", tint = colors.primary)
            }
            IconButton(onClick = onAdd) {
                Icon(Icons.Filled.Add, contentDescription = "Добавить файлы", tint = colors.primary)
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            listOf(
                LibrarySection.TRACKS to "Треки",
                LibrarySection.PLAYLISTS to "Плейлисты",
                LibrarySection.HISTORY to "История"
            ).forEach { (section, label) ->
                Button(
                    onClick = { librarySection = section },
                    modifier = Modifier.weight(1f),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp, vertical = 9.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (librarySection == section) colors.primary else colors.surfaceStrong,
                        contentColor = if (librarySection == section) colors.onPrimary else colors.text
                    )
                ) { Text(label, maxLines = 1, fontSize = 12.sp) }
            }
        }
        Spacer(Modifier.height(10.dp))
        if (librarySection == LibrarySection.PLAYLISTS) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Твои подборки", color = colors.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text(playlists.size.toString() + " плейлист(ов) · " + queueCount + " трек(ов) в очереди", color = colors.muted, fontSize = 11.sp)
                }
                Button(
                    onClick = { playlistName = ""; showCreateDialog = true },
                    enabled = queueCount > 0
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Spacer(Modifier.width(5.dp))
                    Text("Из очереди")
                }
            }
            Spacer(Modifier.height(8.dp))
            if (playlists.isEmpty()) {
                GlitchPanel(
                    modifier = Modifier.fillMaxWidth(),
                    colors = colors,
                    preset = preset,
                    shape = RoundedCornerShape(24.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(22.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Filled.QueueMusic, contentDescription = null, tint = colors.primary, modifier = Modifier.size(40.dp))
                        Spacer(Modifier.height(10.dp))
                        Text("Плейлистов пока нет", color = colors.text, fontWeight = FontWeight.Bold)
                        Text(
                            if (queueCount == 0) "Добавь музыку в очередь, затем сохрани её как плейлист." else "Сохрани текущую очередь — подборка останется на устройстве.",
                            color = colors.muted, fontSize = 11.sp, textAlign = TextAlign.Center, lineHeight = 16.sp
                        )
                        Spacer(Modifier.height(12.dp))
                        Button(onClick = { playlistName = ""; showCreateDialog = true }, enabled = queueCount > 0) {
                            Text("Создать из очереди")
                        }
                    }
                }
            } else {
                LazyColumn(modifier = Modifier.fillMaxWidth().weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(playlists, key = { it.id }) { playlist ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            color = colors.surface,
                            border = BorderStroke(1.dp, colors.border)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f).clickable { onPlayPlaylist(playlist.id) }.padding(vertical = 5.dp)
                                ) {
                                    Text(playlist.name, color = colors.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(playlist.tracks.size.toString() + " " + trackWord(playlist.tracks.size) + " · нажми, чтобы слушать", color = colors.muted, fontSize = 11.sp)
                                }
                                IconButton(onClick = { onPlayPlaylist(playlist.id) }) {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = "Воспроизвести " + playlist.name, tint = colors.primary)
                                }
                                IconButton(onClick = { onAddQueueToPlaylist(playlist.id) }, enabled = queueCount > 0) {
                                    Icon(Icons.Filled.Add, contentDescription = "Добавить очередь в " + playlist.name, tint = colors.text)
                                }
                                IconButton(onClick = { onDeletePlaylist(playlist.id) }) {
                                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Удалить " + playlist.name, tint = colors.muted)
                                }
                            }
                        }
                    }
                }
            }
        } else if (librarySection == LibrarySection.HISTORY) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Недавно прослушано", color = colors.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text("${listeningHistory.size} записей · только на этом устройстве", color = colors.muted, fontSize = 11.sp)
                }
                IconButton(onClick = onClearHistory, enabled = listeningHistory.isNotEmpty()) {
                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Очистить историю", tint = if (listeningHistory.isNotEmpty()) colors.primary else colors.muted)
                }
            }
            Spacer(Modifier.height(8.dp))
            if (listeningHistory.isEmpty()) {
                GlitchPanel(
                    modifier = Modifier.fillMaxWidth(),
                    colors = colors,
                    preset = preset,
                    shape = RoundedCornerShape(24.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(22.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = colors.primary, modifier = Modifier.size(40.dp))
                        Spacer(Modifier.height(10.dp))
                        Text("История пока пуста", color = colors.text, fontWeight = FontWeight.Bold)
                        Text("Запущенные композиции появятся здесь автоматически — даже если приложение свёрнуто.", color = colors.muted, fontSize = 11.sp, textAlign = TextAlign.Center, lineHeight = 16.sp)
                    }
                }
            } else {
                LazyColumn(modifier = Modifier.fillMaxWidth().weight(1f)) {
                    items(listeningHistory, key = { it.uri + "#" + it.playedAt }) { entry ->
                        TrackRow(
                            track = TrackEntry(
                                uri = Uri.parse(entry.uri),
                                title = entry.title,
                                artist = entry.artist,
                                album = entry.album,
                                artworkUri = entry.artworkUri?.let { Uri.parse(it) }
                            ),
                            index = 0,
                            selected = entry.uri == currentUri?.toString(),
                            colors = colors,
                            onClick = { onPlayHistoryItem(entry) },
                            trailing = {
                                Text(
                                    formatHistoryTime(entry.playedAt),
                                    color = colors.muted,
                                    fontSize = 9.sp,
                                    modifier = Modifier.padding(start = 5.dp)
                                )
                            }
                        )
                    }
                }
            }
        } else if (tracks.isEmpty()) {
            GlitchPanel(
                modifier = Modifier.fillMaxWidth(),
                colors = colors,
                preset = preset,
                shape = RoundedCornerShape(24.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(22.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.LibraryMusic, contentDescription = null, tint = colors.primary, modifier = Modifier.size(40.dp))
                    Spacer(Modifier.height(10.dp))
                    Text("Пока нет композиций", color = colors.text, fontWeight = FontWeight.Bold)
                    Text("Медиатека автоматически собирается из локальных аудиофайлов. Дай доступ к музыке или выбери нужные файлы вручную.", color = colors.muted, fontSize = 11.sp, textAlign = TextAlign.Center, lineHeight = 16.sp)
                    Spacer(Modifier.height(14.dp))
                    Button(onClick = onScan, modifier = Modifier.fillMaxWidth()) { Text("Сканировать устройство") }
                    Button(
                        onClick = onAdd,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.surfaceStrong, contentColor = colors.text)
                    ) { Text("Выбрать файлы вручную") }
                }
            }
        } else {
            LazyColumn(modifier = Modifier.fillMaxWidth().weight(1f)) {
                itemsIndexed(tracks, key = { _, track -> track.uri.toString() }) { index, track ->
                    TrackRow(
                        track = track,
                        index = index,
                        selected = track.uri == currentUri,
                        colors = colors,
                        onClick = { onPlay(index) }
                    )
                }
            }
        }
    }
    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("Новый плейлист") },
            text = {
                Column {
                    Text("Сохраним текущую очередь в локальную подборку.", color = colors.muted, fontSize = 12.sp)
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = playlistName,
                        onValueChange = { playlistName = it.take(60) },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Название плейлиста") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onCreatePlaylist(playlistName)
                        showCreateDialog = false
                        playlistName = ""
                    },
                    enabled = playlistName.isNotBlank() && queueCount > 0
                ) { Text("Создать") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("Отмена") }
            }
        )
    }
}

@Composable
private fun PlayerScreen(
    modifier: Modifier,
    player: Player?,
    queue: List<TrackEntry>,
    currentIndex: Int,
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
    colors: GlitchPalette,
    preset: VisualPreset,
    hasTrack: Boolean,
    onScrubStart: () -> Unit,
    onScrub: (Float) -> Unit,
    onScrubEnd: () -> Unit,
    onTogglePlay: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onToggleShuffle: () -> Unit,
    onToggleRepeat: () -> Unit,
    onPickAudio: () -> Unit,
    onMascotSpeak: () -> Unit,
    onOpenQueue: () -> Unit,
    onPlayQueueItem: (Int) -> Unit
) {
    val isExpressive = preset == VisualPreset.MATERIAL3_EXPRESSIVE
    val playMotion = if (isExpressive) {
        MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    } else {
        spring<Float>(dampingRatio = 0.78f, stiffness = 520f)
    }
    val playScale by animateFloatAsState(
        targetValue = if (isPlaying) 1.04f else 1f,
        animationSpec = playMotion,
        label = "play-button-spring"
    )

    Column(
        modifier = modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        GlitchPanel(
            modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
            colors = colors,
            preset = preset,
            shape = if (isExpressive) RoundedCornerShape(38.dp, 28.dp, 38.dp, 28.dp) else RoundedCornerShape(34.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(if (isExpressive) 17.dp else 20.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height((LocalConfiguration.current.screenHeightDp.dp * 0.30f).coerceIn(185.dp, 278.dp))
                        .clip(if (isExpressive) RoundedCornerShape(32.dp, 22.dp, 32.dp, 22.dp) else RoundedCornerShape(27.dp))
                        .background(Brush.linearGradient(listOf(colors.coverStart, colors.coverMiddle, colors.coverEnd))),
                    contentAlignment = Alignment.Center
                ) {
                    if (artworkUri != null) {
                        AsyncImage(
                            model = artworkUri,
                            contentDescription = "Обложка альбома",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    if (artworkUri == null) {
                        BlobbyMascot(size = if (isExpressive) 78.dp else 70.dp, onTap = onMascotSpeak)
                    }
                    Surface(
                        modifier = Modifier.align(if (isExpressive) Alignment.TopStart else Alignment.TopEnd).padding(13.dp),
                        shape = RoundedCornerShape(50),
                        color = Color.Black.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f))
                    ) {
                        Text("NOW PLAYING", color = Color.White.copy(alpha = 0.86f), fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.0.sp, modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp))
                    }
                    Text(
                        "BLOOBBYFY",
                        modifier = Modifier.align(Alignment.BottomStart).padding(17.dp),
                        color = Color.White.copy(alpha = 0.70f),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.4.sp
                    )
                    if (uiBuilder.showMascot) {
                        LocalBloobbyMascotMachine.current?.let { machine ->
                            FullscreenMascotView(
                                machine = machine,
                                modifier = Modifier.align(Alignment.BottomEnd).padding(10.dp),
                                size = 86.dp,
                                showMoodLabel = false
                            )
                        }
                    }
                }

                Spacer(Modifier.height(20.dp))
                Text(
                    title,
                    color = colors.text,
                    fontSize = if (isExpressive) 23.sp else 21.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(5.dp))
                Text(artist, color = colors.muted, fontSize = 13.sp, textAlign = TextAlign.Center)
                Spacer(Modifier.height(18.dp))

                Slider(
                    value = (if (isScrubbing) scrubPosition else positionMs).coerceIn(0f, durationMs.coerceAtLeast(1f)),
                    onValueChange = {
                        if (!isScrubbing) onScrubStart()
                        onScrub(it)
                    },
                    onValueChangeFinished = onScrubEnd,
                    valueRange = 0f..durationMs.coerceAtLeast(1f),
                    enabled = hasTrack && player != null && durationMs > 0f
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(formatTime(if (isScrubbing) scrubPosition else positionMs), color = colors.muted, fontSize = 11.sp)
                    Text(formatTime(durationMs), color = colors.muted, fontSize = 11.sp)
                }
                Spacer(Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onToggleShuffle, enabled = hasTrack) {
                        Icon(Icons.Filled.Shuffle, contentDescription = "Перемешать", tint = if (isShuffle) colors.primary else colors.muted)
                    }
                    IconButton(onClick = onPrevious, enabled = hasTrack) {
                        Icon(Icons.Filled.SkipPrevious, contentDescription = "Предыдущий трек", tint = colors.text, modifier = Modifier.size(31.dp))
                    }
                    Surface(
                        shape = if (isExpressive) RoundedCornerShape(24.dp, 35.dp, 24.dp, 35.dp) else CircleShape,
                        color = colors.primary,
                        modifier = Modifier
                            .size(if (isExpressive) 76.dp else 70.dp)
                            .graphicsLayer { scaleX = playScale; scaleY = playScale }
                            .clickable(enabled = hasTrack, onClick = onTogglePlay)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = if (isPlaying) "Пауза" else "Воспроизвести",
                                tint = colors.onPrimary,
                                modifier = Modifier.size(39.dp)
                            )
                        }
                    }
                    IconButton(onClick = onNext, enabled = hasTrack) {
                        Icon(Icons.Filled.SkipNext, contentDescription = "Следующий трек", tint = colors.text, modifier = Modifier.size(31.dp))
                    }
                    IconButton(onClick = onToggleRepeat, enabled = hasTrack) {
                        Icon(Icons.Filled.Repeat, contentDescription = "Повторять очередь", tint = if (repeatMode == Player.REPEAT_MODE_ALL) colors.primary else colors.muted)
                    }
                }
                Text(
                    when {
                        !hasTrack -> "Выбери трек"
                        isPlaying -> "Нажми, чтобы поставить на паузу"
                        else -> "Нажми, чтобы продолжить"
                    },
                    color = colors.muted,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(top = 3.dp)
                )
            }
        }

        Spacer(Modifier.height(15.dp))
        Button(
            onClick = onPickAudio,
            colors = ButtonDefaults.buttonColors(containerColor = colors.surfaceStrong, contentColor = colors.text),
            border = BorderStroke(1.dp, colors.border),
            shape = if (isExpressive) RoundedCornerShape(22.dp, 30.dp, 22.dp, 30.dp) else RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth().height(58.dp)
        ) {
            Icon(Icons.Filled.FolderOpen, contentDescription = null)
            Spacer(Modifier.width(10.dp))
            Text("Добавить аудиофайлы", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(13.dp))
        Text(
            if (hasTrack) "Локальное воспроизведение · интернет не нужен" else "Выбирай музыку с устройства — без регистрации и подписки",
            color = colors.muted,
            fontSize = 12.sp,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(16.dp))
        GlitchPanel(
            modifier = Modifier.fillMaxWidth(),
            colors = colors,
            preset = preset,
            shape = RoundedCornerShape(24.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(14.dp)
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Очередь воспроизведения",
                            color = colors.text,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            if (queue.isEmpty()) "Пока нет добавленных композиций" else queue.size.toString() + " треков",
                            color = colors.muted,
                            fontSize = 10.sp
                        )
                    }
                    TextButton(onClick = onOpenQueue) {
                        Text("Вся очередь")
                    }
                }

                if (queue.isEmpty()) {
                    Text(
                        "Добавь аудиофайлы — они появятся здесь.",
                        color = colors.muted,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(vertical = 10.dp)
                    )
                } else {
                    queue.take(20).forEachIndexed { index, track ->
                        val isCurrent = index == currentIndex
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (isCurrent) colors.primary.copy(alpha = 0.12f)
                                    else Color.Transparent
                                )
                                .clickable(role = Role.Button) { onPlayQueueItem(index) }
                                .padding(horizontal = 7.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TrackArtwork(track, 42.dp, colors)
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    track.title,
                                    color = if (isCurrent) colors.primary else colors.text,
                                    fontSize = 12.sp,
                                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    track.artist,
                                    color = colors.muted,
                                    fontSize = 10.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (isCurrent) {
                                Icon(
                                    Icons.Filled.GraphicEq,
                                    contentDescription = "Сейчас играет",
                                    tint = colors.primary,
                                    modifier = Modifier.size(21.dp)
                                )
                            } else {
                                Text(
                                    (index + 1).toString(),
                                    color = colors.muted,
                                    fontSize = 10.sp
                                )
                            }
                        }
                    }
                    if (queue.size > 20) {
                        Text(
                            "Показаны ближайшие 20 треков из " + queue.size + ". Открой всю очередь для остальных.",
                            color = colors.muted,
                            fontSize = 10.sp,
                            modifier = Modifier.padding(top = 7.dp)
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(18.dp))
    }
}

@Composable
private fun MiniPlayerBar(
    title: String,
    artist: String,
    isPlaying: Boolean,
    hasTrack: Boolean,
    progressFraction: Float,
    artworkUri: Uri?,
    colors: GlitchPalette,
    preset: VisualPreset,
    onOpen: () -> Unit,
    onTogglePlay: () -> Unit
) {
    val uiBuilder = LocalUiBuilderConfig.current
    val shape = if (uiBuilder.cornerRadiusDp != 24f) {
        RoundedCornerShape(uiBuilder.cornerRadiusDp.dp)
    } else if (preset == VisualPreset.MATERIAL3_EXPRESSIVE) {
        RoundedCornerShape(22.dp, 28.dp, 22.dp, 28.dp)
    } else RoundedCornerShape(20.dp)
    val artworkShape = when (uiBuilder.artworkShape) {
        UiArtworkShape.ROUNDED -> RoundedCornerShape(uiBuilder.cornerRadiusDp.dp)
        UiArtworkShape.CIRCLE -> CircleShape
        UiArtworkShape.SQUARE -> RoundedCornerShape(4.dp)
    }
    val miniHeight = if (uiBuilder.compactMiniPlayer) 56.dp else 66.dp
    val miniArtworkSize = if (uiBuilder.compactMiniPlayer) 40.dp else 48.dp
    val textGap = if (uiBuilder.compactMiniPlayer) 7.dp else 11.dp
    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
        shape = shape,
        color = colors.surfaceStrong,
        border = BorderStroke(1.dp, colors.border),
        tonalElevation = 2.dp
    ) {
        Box {
            Row(
                modifier = Modifier.fillMaxWidth().height(miniHeight).padding(start = 9.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier.size(miniArtworkSize).clip(artworkShape)
                        .background(Brush.linearGradient(listOf(colors.coverStart, colors.coverMiddle, colors.coverEnd))),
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
                        Icon(Icons.Filled.MusicNote, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
                    }
                }
                LocalBloobbyMascotMachine.current?.let { machine ->
                    if (uiBuilder.showMascot) {
                        CompactMascotView(machine, size = 27.dp, modifier = Modifier.padding(end = 4.dp))
                    }
                }
                Spacer(Modifier.width(textGap))
                Column(
                    modifier = Modifier.weight(1f).fillMaxSize().clickable(onClick = onOpen),
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(title, color = colors.text, fontWeight = FontWeight.SemiBold, fontSize = if (uiBuilder.compactMiniPlayer) 12.sp else 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(artist, color = colors.muted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                IconButton(onClick = onOpen, enabled = hasTrack, modifier = Modifier.size(38.dp)) {
                    Icon(Icons.Filled.Album, contentDescription = "Открыть плеер", tint = colors.muted, modifier = Modifier.size(19.dp))
                }
                IconButton(onClick = onTogglePlay, enabled = hasTrack, modifier = Modifier.size(42.dp)) {
                    Icon(
                        if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (isPlaying) "Пауза" else "Продолжить",
                        tint = colors.primary,
                        modifier = Modifier.size(27.dp)
                    )
                }
            }
            Box(
                Modifier.align(Alignment.BottomStart).fillMaxWidth().height(2.dp)
                    .background(colors.border.copy(alpha = 0.45f))
            ) {
                Box(
                    Modifier.fillMaxWidth(progressFraction.coerceIn(0f, 1f)).fillMaxSize()
                        .background(Brush.horizontalGradient(listOf(colors.secondary, colors.primary)))
                )
            }
        }
    }
}

@Composable
private fun MiniPlayerRail(
    title: String,
    artist: String,
    artworkUri: Uri?,
    isPlaying: Boolean,
    hasTrack: Boolean,
    progressFraction: Float,
    colors: GlitchPalette,
    onOpen: () -> Unit,
    onTogglePlay: () -> Unit
) {
    val uiBuilder = LocalUiBuilderConfig.current
    val artworkShape = when (uiBuilder.artworkShape) {
        UiArtworkShape.ROUNDED -> RoundedCornerShape(uiBuilder.cornerRadiusDp.dp)
        UiArtworkShape.CIRCLE -> CircleShape
        UiArtworkShape.SQUARE -> RoundedCornerShape(4.dp)
    }
    Surface(
        modifier = Modifier.width(72.dp).fillMaxHeight().padding(vertical = 8.dp, horizontal = 5.dp),
        shape = RoundedCornerShape(22.dp),
        color = colors.surfaceStrong,
        border = BorderStroke(1.dp, colors.border),
        tonalElevation = 2.dp
    ) {
        Column(
            modifier = Modifier.fillMaxHeight().padding(vertical = 12.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text("NOW", color = colors.muted, fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            if (LocalUiBuilderConfig.current.showMascot) {
                LocalBloobbyMascotMachine.current?.let { machine ->
                    CompactMascotView(machine, size = 27.dp)
                }
            }
            Box(
                modifier = Modifier.size(48.dp).clip(artworkShape)
                    .background(Brush.linearGradient(listOf(colors.coverStart, colors.coverMiddle, colors.coverEnd)))
                    .clickable(onClick = onOpen),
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
                    Icon(Icons.Filled.MusicNote, contentDescription = null, tint = Color.White, modifier = Modifier.size(23.dp))
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f).padding(top = 10.dp)) {
                Text(title, color = colors.text, fontSize = 9.sp, fontWeight = FontWeight.SemiBold, maxLines = 3, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
                Spacer(Modifier.height(3.dp))
                Text(artist, color = colors.muted, fontSize = 8.sp, maxLines = 3, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
            }
            Box(
                Modifier.width(3.dp).height(64.dp).clip(CircleShape).background(colors.border.copy(alpha = 0.55f)),
                contentAlignment = Alignment.BottomCenter
            ) {
                Box(
                    Modifier.fillMaxWidth().fillMaxHeight(progressFraction.coerceIn(0f, 1f)).clip(CircleShape)
                        .background(Brush.verticalGradient(listOf(colors.secondary, colors.primary)))
                )
            }
            IconButton(onClick = onTogglePlay, enabled = hasTrack, modifier = Modifier.size(42.dp)) {
                Icon(
                    if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = if (isPlaying) "Пауза" else "Продолжить",
                    tint = colors.primary,
                    modifier = Modifier.size(26.dp)
                )
            }
        }
    }
}

@Composable
private fun SearchScreen(
    modifier: Modifier,
    queue: List<TrackEntry>,
    query: String,
    onQueryChange: (String) -> Unit,
    serviceState: ServiceUiState,
    onUnifiedSearch: (String) -> Unit,
    onOpenExternalUrl: (String) -> Unit,
    onAudiusTrackPlay: (AudiusTrackResult) -> Unit,
    onRadioStationPlay: (RadioBrowserStation) -> Unit,
    colors: GlitchPalette,
    preset: VisualPreset,
    onPlay: (Int) -> Unit,
    onAdd: () -> Unit
) {
    val matches = remember(queue, query) {
        queue.mapIndexed { index, track -> index to track }.filter { (_, track) ->
            query.isBlank() ||
                track.title.contains(query.trim(), ignoreCase = true) ||
                track.artist.contains(query.trim(), ignoreCase = true) ||
                track.album.orEmpty().contains(query.trim(), ignoreCase = true)
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Text("Единый поиск", color = colors.text, fontSize = 25.sp, fontWeight = FontWeight.Bold)
        Text(
            "Локальная музыка · Spotify · YouTube · PeerTube · Audius · интернет-радио",
            color = colors.muted,
            fontSize = 11.sp
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            placeholder = { Text("Название, исполнитель или видео") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            shape = RoundedCornerShape(if (preset == VisualPreset.MATERIAL3_EXPRESSIVE) 24.dp else 20.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = colors.text,
                unfocusedTextColor = colors.text,
                focusedBorderColor = colors.primary,
                unfocusedBorderColor = colors.border,
                cursorColor = colors.primary,
                focusedLeadingIconColor = colors.primary,
                unfocusedLeadingIconColor = colors.muted
            )
        )
        Spacer(Modifier.height(8.dp))
        Button(
            onClick = { onUnifiedSearch(query) },
            enabled = query.isNotBlank(),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Filled.Search, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Искать в доступных источниках")
        }
        Spacer(Modifier.height(10.dp))

        LazyColumn(
            modifier = Modifier.fillMaxWidth().weight(1f),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            item {
                Text(
                    "На устройстве · " + matches.size + " результатов",
                    color = colors.primary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            if (queue.isEmpty()) {
                item {
                    GlitchPanel(
                        modifier = Modifier.fillMaxWidth(),
                        colors = colors,
                        preset = preset,
                        shape = RoundedCornerShape(22.dp),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Filled.LibraryMusic, contentDescription = null, tint = colors.primary, modifier = Modifier.size(34.dp))
                            Text("Локальная медиатека пока пуста", color = colors.text, fontWeight = FontWeight.SemiBold)
                            Text(
                                "Добавь аудиофайлы, чтобы искать по своей коллекции.",
                                color = colors.muted,
                                fontSize = 11.sp,
                                textAlign = TextAlign.Center
                            )
                            Button(onClick = onAdd) { Text("Добавить музыку") }
                        }
                    }
                }
            } else if (matches.isEmpty()) {
                item {
                    Text(
                        if (query.isBlank()) "Введи запрос, чтобы найти музыку." else "В локальной медиатеке совпадений нет.",
                        color = colors.muted
                    )
                }
            } else {
                items(matches, key = { "local-${it.second.uri}#${it.first}" }) { (index, track) ->
                    TrackRow(
                        track = track,
                        index = index,
                        selected = false,
                        colors = colors,
                        onClick = { onPlay(index) }
                    )
                }
            }

            item {
                Spacer(Modifier.height(6.dp))
                Text("Spotify", color = colors.primary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Text(serviceState.spotifyStatus, color = colors.muted, fontSize = 10.sp)
            }
            if (serviceState.spotifyResults.isEmpty() && serviceState.spotifyConnected) {
                item {
                    Text("Нажми «Искать во всех источниках», чтобы получить каталог Spotify.", color = colors.muted, fontSize = 11.sp)
                }
            }
            items(serviceState.spotifyResults, key = { "spotify-${it.id}" }) { track ->
                Row(
                    modifier = Modifier.fillMaxWidth()
                        .clip(RoundedCornerShape(15.dp))
                        .background(colors.surface.copy(alpha = 0.58f))
                        .clickable { onOpenExternalUrl(track.spotifyUrl) }
                        .padding(9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!track.artworkUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = track.artworkUrl,
                            contentDescription = null,
                            modifier = Modifier.size(44.dp).clip(RoundedCornerShape(10.dp)),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Icon(Icons.Filled.MusicNote, contentDescription = null, tint = colors.primary, modifier = Modifier.size(44.dp).padding(8.dp))
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(track.title, color = colors.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(track.artist + " · " + track.album, color = colors.muted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Text("Открыть", color = colors.primary, fontSize = 10.sp)
                }
            }

            item {
                Spacer(Modifier.height(6.dp))
                Text("YouTube", color = colors.primary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Text(serviceState.youtubeStatus, color = colors.muted, fontSize = 10.sp)
            }
            items(serviceState.youtubeResults, key = { "youtube-${it.videoId}" }) { video ->
                Row(
                    modifier = Modifier.fillMaxWidth()
                        .clip(RoundedCornerShape(15.dp))
                        .background(colors.surface.copy(alpha = 0.58f))
                        .clickable { onOpenExternalUrl(video.watchUrl) }
                        .padding(9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (video.thumbnailUrl.isNotBlank()) {
                        AsyncImage(
                            model = video.thumbnailUrl,
                            contentDescription = null,
                            modifier = Modifier.size(width = 74.dp, height = 48.dp).clip(RoundedCornerShape(9.dp)),
                            contentScale = ContentScale.Crop
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(video.title, color = colors.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(video.channelTitle, color = colors.muted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Text("Смотреть", color = colors.primary, fontSize = 10.sp)
                }
            }

            item {
                Spacer(Modifier.height(6.dp))
                Text("PeerTube", color = colors.primary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Text(serviceState.peerTubeStatus, color = colors.muted, fontSize = 10.sp)
            }
            items(serviceState.peerTubeResults, key = { "peertube-${it.id}" }) { video ->
                Row(
                    modifier = Modifier.fillMaxWidth()
                        .clip(RoundedCornerShape(15.dp))
                        .background(colors.surface.copy(alpha = 0.58f))
                        .clickable { onOpenExternalUrl(video.watchUrl) }
                        .padding(9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.PlayCircle, contentDescription = null, tint = colors.primary, modifier = Modifier.size(42.dp))
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(video.title, color = colors.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text("Лицензия: " + video.licence.ifBlank { "не указана" }, color = colors.muted, fontSize = 10.sp)
                    }
                    Text("Открыть", color = colors.primary, fontSize = 10.sp)
                }
            }

            item {
                Spacer(Modifier.height(6.dp))
                Text("Audius · открытая музыка", color = colors.primary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Text(serviceState.audiusStatus, color = colors.muted, fontSize = 10.sp)
            }
            items(serviceState.audiusResults, key = { "audius-${it.id}" }) { track ->
                Row(
                    modifier = Modifier.fillMaxWidth()
                        .clip(RoundedCornerShape(15.dp))
                        .background(colors.surface.copy(alpha = 0.58f))
                        .clickable { onAudiusTrackPlay(track) }
                        .padding(9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!track.artworkUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = track.artworkUrl,
                            contentDescription = "Обложка ${track.title}",
                            modifier = Modifier.size(46.dp).clip(RoundedCornerShape(10.dp)),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Icon(Icons.Filled.MusicNote, contentDescription = null, tint = colors.primary, modifier = Modifier.size(46.dp).padding(8.dp))
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(track.title, color = colors.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(track.artist + " · Audius", color = colors.muted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Text("Слушать", color = colors.primary, fontSize = 10.sp)
                }
            }

            item {
                Spacer(Modifier.height(6.dp))
                Text("Radio Browser · интернет-радио", color = colors.primary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Text(serviceState.radioStatus, color = colors.muted, fontSize = 10.sp)
            }
            items(serviceState.radioResults, key = { "radio-${it.id}" }) { station ->
                Row(
                    modifier = Modifier.fillMaxWidth()
                        .clip(RoundedCornerShape(15.dp))
                        .background(colors.surface.copy(alpha = 0.58f))
                        .clickable { onRadioStationPlay(station) }
                        .padding(9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!station.faviconUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = station.faviconUrl,
                            contentDescription = null,
                            modifier = Modifier.size(42.dp).clip(RoundedCornerShape(9.dp)),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Icon(Icons.Filled.MusicNote, contentDescription = null, tint = colors.primary, modifier = Modifier.size(42.dp))
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(station.name, color = colors.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        val details = listOf(station.country, station.codec, station.bitrateKbps.takeIf { it > 0 }?.let { "${it} kbps" })
                            .filterNotNull().filter { it.isNotBlank() }.joinToString(" · ")
                        Text(details.ifBlank { station.tags }, color = colors.muted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Text("Слушать", color = colors.primary, fontSize = 10.sp)
                }
            }
        }
    }
}

@Composable
private fun YoutubeScreen(
    modifier: Modifier,
    colors: GlitchPalette,
    preset: VisualPreset,
    onSearch: (String) -> Unit,
    onMascotSpeak: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    Column(modifier = modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
        GlitchPanel(
            modifier = Modifier.fillMaxWidth(), colors = colors, preset = preset,
            shape = RoundedCornerShape(28.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(18.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BlobbyMascot(size = 74.dp, onTap = onMascotSpeak)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text("Блобби нашёл YouTube", color = colors.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text("Найди клип, микс или концерт", color = colors.muted, fontSize = 11.sp)
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        Text("Поиск YouTube", color = colors.text, fontSize = 23.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            label = { Text("Видео, канал или запрос") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = colors.text, unfocusedTextColor = colors.text,
                focusedBorderColor = colors.primary, unfocusedBorderColor = colors.border,
                focusedLabelColor = colors.primary, unfocusedLabelColor = colors.muted,
                cursorColor = colors.primary
            )
        )
        Spacer(Modifier.height(10.dp))
        Button(
            onClick = { onSearch(query) }, enabled = query.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = colors.onPrimary)
        ) {
            Icon(Icons.Filled.PlayCircle, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Искать в YouTube")
        }
        Spacer(Modifier.height(10.dp))
        Button(
            onClick = { onSearch("") },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = colors.surfaceStrong, contentColor = colors.text)
        ) { Text("Открыть главную YouTube") }
        Spacer(Modifier.height(12.dp))
        Text(
            "Просмотр открывается в официальном приложении YouTube или браузере. Реклама, элементы управления и стандартный плеер остаются у YouTube. Глитчик не извлекает аудио, не скачивает ролики и не включает YouTube в фоновом режиме.",
            color = colors.muted, fontSize = 11.sp, lineHeight = 16.sp
        )
        Spacer(Modifier.height(18.dp))
    }
}

@Composable
private fun EqualizerScreen(
    modifier: Modifier,
    colors: GlitchPalette,
    state: EqualizerUiState,
    preset: VisualPreset,
    onEnabledChange: (Boolean) -> Unit,
    onBandLevelChange: (Int, Int) -> Unit
) {
    Column(
        modifier = modifier.fillMaxWidth().verticalScroll(rememberScrollState())
    ) {
        Text("Эквалайзер", color = colors.text, fontSize = 25.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(5.dp))
        Text(
            "Системный аудиоэффект Android для текущей аудиосессии Глитчика.",
            color = colors.muted,
            fontSize = 12.sp,
            lineHeight = 17.sp
        )
        Spacer(Modifier.height(14.dp))

        GlitchPanel(
            modifier = Modifier.fillMaxWidth(),
            colors = colors,
            preset = preset,
            shape = RoundedCornerShape(22.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(15.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Системный эквалайзер", color = colors.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Text(state.status, color = colors.muted, fontSize = 11.sp, lineHeight = 15.sp)
                }
                Switch(
                    checked = state.enabled,
                    onCheckedChange = onEnabledChange,
                    enabled = state.available
                )
            }
        }
        Spacer(Modifier.height(14.dp))

        if (!state.available || state.bands.isEmpty()) {
            GlitchPanel(
                modifier = Modifier.fillMaxWidth(),
                colors = colors,
                preset = preset,
                shape = RoundedCornerShape(22.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(18.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = colors.primary, modifier = Modifier.size(38.dp))
                    Spacer(Modifier.height(9.dp))
                    Text(
                        if (
                            state.status.contains("недоступен", ignoreCase = true) ||
                            state.status.contains("занят", ignoreCase = true)
                        ) "Эффект недоступен" else "Ожидается аудиосессия",
                        color = colors.text,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "Запусти локальную композицию. Глитчик запросит параметры системного эквалайзера; число полос и диапазон регулировки определяет Android на этом устройстве.",
                        color = colors.muted,
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center,
                        lineHeight = 16.sp
                    )
                }
            }
        } else {
            Text(
                state.bands.size.toString() + " полос · диапазон " +
                    (state.minLevelMb / 100f).toInt() + "… " +
                    (state.maxLevelMb / 100f).toInt() + " dB",
                color = colors.muted,
                fontSize = 11.sp
            )
            Spacer(Modifier.height(5.dp))
            state.bands.forEach { band ->
                val frequencyLabel = if (band.centerFrequencyHz >= 1_000) {
                    String.format(Locale.getDefault(), "%.1f kHz", band.centerFrequencyHz / 1_000f)
                } else {
                    band.centerFrequencyHz.toString() + " Hz"
                }
                val gainLabel = String.format(Locale.getDefault(), "%+.1f dB", band.levelMb / 100f)
                Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            frequencyLabel,
                            modifier = Modifier.weight(1f),
                            color = colors.text,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(gainLabel, color = colors.primary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    Slider(
                        value = band.levelMb.toFloat().coerceIn(
                            state.minLevelMb.toFloat(),
                            state.maxLevelMb.toFloat()
                        ),
                        onValueChange = { value ->
                            onBandLevelChange(band.index, value.roundToInt())
                        },
                        valueRange = state.minLevelMb.toFloat()..state.maxLevelMb.toFloat(),
                        enabled = state.available
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                "Ползунки управляют реальными полосами системного эффекта. Значения сохраняются на устройстве и применяются к текущей аудиосессии.",
                color = colors.muted,
                fontSize = 10.sp,
                lineHeight = 14.sp
            )
        }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun QueueScreen(
    modifier: Modifier,
    queue: List<TrackEntry>,
    currentIndex: Int,
    colors: GlitchPalette,
    preset: VisualPreset,
    onPlay: (Int) -> Unit,
    onAdd: () -> Unit,
    onClear: () -> Unit,
    title: String = "Очередь"
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = colors.text, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                Text("${queue.size} ${trackWord(queue.size)}", color = colors.muted, fontSize = 12.sp)
            }
            IconButton(onClick = onAdd) { Icon(Icons.Filled.Add, contentDescription = "Добавить", tint = colors.text) }
            IconButton(onClick = onClear, enabled = queue.isNotEmpty()) { Icon(Icons.Filled.DeleteOutline, contentDescription = "Очистить очередь", tint = colors.primary) }
        }
        Spacer(Modifier.height(10.dp))
        if (queue.isEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(26.dp),
                color = colors.surface,
                border = BorderStroke(1.dp, colors.border)
            ) {
                Column(modifier = Modifier.padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Filled.LibraryMusic, contentDescription = null, tint = colors.primary, modifier = Modifier.size(42.dp))
                    Spacer(Modifier.height(12.dp))
                    Text("Здесь пока тихо", color = colors.text, fontWeight = FontWeight.SemiBold)
                    Text("Добавь аудиофайлы, чтобы собрать очередь", color = colors.muted, fontSize = 12.sp, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = onAdd) { Text("Выбрать музыку") }
                }
            }
        } else {
            LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                itemsIndexed(queue, key = { index, track -> "${track.uri}#${index}" }) { index, track ->
                    TrackRow(
                        track = track,
                        index = index,
                        selected = index == currentIndex,
                        colors = colors,
                        onClick = { onPlay(index) },
                        trailing = {
                            Text(
                                "${index + 1}",
                                color = if (index == currentIndex) colors.primary else colors.muted,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 8.dp)
                            )
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsScreen(
    modifier: Modifier,
    colors: GlitchPalette,
    selectedPreset: VisualPreset,
    onPresetSelected: (VisualPreset) -> Unit,
    accentChoice: AccentChoice,
    onAccentChoiceSelected: (AccentChoice) -> Unit,
    surfaceTreatment: SurfaceTreatment,
    onSurfaceTreatmentSelected: (SurfaceTreatment) -> Unit,
    miniPlayerPlacement: MiniPlayerPlacement,
    onMiniPlayerPlacementSelected: (MiniPlayerPlacement) -> Unit,
    uiBuilder: UiBuilderConfig,
    onUiBuilderChange: (UiBuilderConfig) -> Unit,
    onDownloadUrl: (String, Boolean) -> Unit,
    serviceUiState: ServiceUiState,
    onSpotifyConnect: (String) -> Unit,
    onSpotifyDisconnect: () -> Unit,
    onSpotifySearch: (String) -> Unit,
    onSpotifyLibraryLoad: () -> Unit,
    onYouTubeAuthorize: () -> Unit,
    onYouTubeSearch: (String, String) -> Unit,
    onPeerTubeSearch: (String, String) -> Unit,
    onPeerTubePlay: (PeerTubeVideo) -> Unit,
    onSponsorBlockLookup: (String) -> Unit,
    onOpenExternalUrl: (String) -> Unit,
    onOpenGdDesign: () -> Unit
) {
    var directMediaUrl by remember { mutableStateOf("") }
    var confirmsRights by remember { mutableStateOf(false) }
    var wifiOnly by remember { mutableStateOf(true) }
    Column(modifier = modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
        Text("Design Studio", color = colors.text, fontSize = 25.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(5.dp))
        Text("Собирай собственный стиль из независимых элементов", color = colors.muted, fontSize = 12.sp)
        Spacer(Modifier.height(20.dp))
        UiBuilderPanel(
            config = uiBuilder,
            accent = colors.primary,
            surfaceColor = colors.surfaceStrong,
            textColor = colors.text,
            mutedColor = colors.muted,
            borderColor = colors.border,
            onChange = onUiBuilderChange
        )
        LocalBloobbyMascotMachine.current?.let { machine ->
            MascotVoiceControl(machine, modifier = Modifier.padding(top = 8.dp))
        }
        Spacer(Modifier.height(10.dp))
        Button(
            onClick = onOpenGdDesign,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Открыть новый интерфейс GD")
        }
        Spacer(Modifier.height(18.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Palette, contentDescription = null, tint = colors.primary)
            Spacer(Modifier.width(9.dp))
            Text("Основа интерфейса", color = colors.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(6.dp))
        Text(
            "Это оригинальные темы Глитчика, вдохновлённые разными визуальными направлениями. Названия сервисов обозначают только настроение оформления: логотипы, фирменные экраны и закрытые элементы не копируются.",
            color = colors.muted, fontSize = 11.sp, lineHeight = 16.sp
        )
        Spacer(Modifier.height(11.dp))
        VisualPreset.entries.groupBy { it.category }.forEach { (category, presets) ->
            Text(
                category,
                color = colors.primary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 8.dp, bottom = 6.dp)
            )
            presets.chunked(2).forEach { presetRow ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    presetRow.forEach { preset ->
                        PresetCard(
                            preset = preset,
                            selected = selectedPreset == preset,
                            modifier = Modifier.weight(1f),
                            onClick = { onPresetSelected(preset) }
                        )
                    }
                    if (presetRow.size == 1) Spacer(Modifier.weight(1f))
                }
                Spacer(Modifier.height(8.dp))
            }
        }

        Spacer(Modifier.height(10.dp))
        Text("Акцентный цвет", color = colors.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(9.dp))
        AccentChoice.entries.forEach { choice ->
            Row(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                    .clickable { onAccentChoiceSelected(choice) }
                    .padding(vertical = 9.dp, horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.size(25.dp).clip(CircleShape).background(Brush.linearGradient(listOf(choice.primary, choice.secondary))))
                Spacer(Modifier.width(11.dp))
                Text(choice.title, color = colors.text, modifier = Modifier.weight(1f), fontSize = 14.sp)
                if (choice == accentChoice) Icon(Icons.Filled.Check, contentDescription = "Выбрано", tint = colors.primary)
            }
        }

        Spacer(Modifier.height(12.dp))
        Text("Материал поверхностей", color = colors.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        SurfaceTreatment.entries.forEach { treatment ->
            Row(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp))
                    .clickable { onSurfaceTreatmentSelected(treatment) }
                    .padding(vertical = 10.dp, horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(treatment.title, color = colors.text, modifier = Modifier.weight(1f), fontSize = 14.sp)
                if (treatment == surfaceTreatment) Icon(Icons.Filled.Check, contentDescription = "Выбрано", tint = colors.primary)
            }
        }

        Spacer(Modifier.height(18.dp))
        Text("Положение мини-плеера", color = colors.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Text("Выбери, где панель управления будет находиться на главных экранах.", color = colors.muted, fontSize = 11.sp, lineHeight = 15.sp)
        Spacer(Modifier.height(8.dp))
        MiniPlayerPlacement.entries.forEach { placement ->
            Surface(
                modifier = Modifier.fillMaxWidth().padding(bottom = 7.dp)
                    .clickable { onMiniPlayerPlacementSelected(placement) },
                shape = RoundedCornerShape(17.dp),
                color = if (placement == miniPlayerPlacement) colors.primary.copy(alpha = 0.13f) else colors.surface,
                border = BorderStroke(1.dp, if (placement == miniPlayerPlacement) colors.primary.copy(alpha = 0.55f) else colors.border)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(placement.title, color = colors.text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Text(placement.description, color = colors.muted, fontSize = 10.sp)
                    }
                    if (placement == miniPlayerPlacement) {
                        Icon(Icons.Filled.Check, contentDescription = "Выбрано", tint = colors.primary)
                    }
                }
            }
        }

        Spacer(Modifier.height(17.dp))
        Text("Загрузка аудио и видео", color = colors.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Text(
            "Вставь прямую HTTPS-ссылку именно на файл, который разрешено сохранять. Глитчик скачивает исходные байты без перекодирования и искусственного ограничения размера. Доступное качество определяется самим файлом по ссылке.",
            color = colors.muted, fontSize = 11.sp, lineHeight = 16.sp
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "Аудио: MP3, M4A, AAC, WAV, FLAC, OGG, OPUS. Видео: MP4, M4V, MKV, WEBM, MOV, AVI, 3GP, MPEG.",
            color = colors.muted, fontSize = 11.sp, lineHeight = 16.sp
        )
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = directMediaUrl,
            onValueChange = { directMediaUrl = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Прямая HTTPS-ссылка на аудио или видео") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = colors.text,
                unfocusedTextColor = colors.text,
                focusedBorderColor = colors.primary,
                unfocusedBorderColor = colors.border,
                focusedLabelColor = colors.primary,
                unfocusedLabelColor = colors.muted
            )
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = wifiOnly, onCheckedChange = { wifiOnly = it })
            Column(modifier = Modifier.weight(1f)) {
                Text("Только Wi-Fi", color = colors.text, fontSize = 12.sp)
                Text("Рекомендуется для больших файлов", color = colors.muted, fontSize = 10.sp)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = confirmsRights, onCheckedChange = { confirmsRights = it })
            Text("У меня есть право скачать и хранить этот файл", color = colors.muted, fontSize = 11.sp)
        }
        Button(
            onClick = { onDownloadUrl(directMediaUrl.trim(), wifiOnly) },
            enabled = confirmsRights && directMediaUrl.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = colors.onPrimary)
        ) {
            Icon(Icons.Filled.Add, contentDescription = null)
            Spacer(Modifier.width(7.dp))
            Text("Скачать оригинальный файл")
        }
        Text(
            "Spotify, YouTube, SoundCloud, Яндекс Музыка и VK: нельзя скачивать защищённые потоки или извлекать из них медиа. Официальные офлайн-функции сервиса остаются внутри самого сервиса.",
            color = colors.muted, fontSize = 10.sp, lineHeight = 14.sp
        )

        Spacer(Modifier.height(22.dp))
        ServiceIntegrationsPanel(
            state = serviceUiState,
            colors = colors,
            preset = selectedPreset,
            onSpotifyConnect = onSpotifyConnect,
            onSpotifyDisconnect = onSpotifyDisconnect,
            onSpotifySearch = onSpotifySearch,
            onSpotifyLibraryLoad = onSpotifyLibraryLoad,
            onYouTubeAuthorize = onYouTubeAuthorize,
            onYouTubeSearch = onYouTubeSearch,
            onPeerTubeSearch = onPeerTubeSearch,
            onSponsorBlockLookup = onSponsorBlockLookup,
            onOpenExternalUrl = onOpenExternalUrl,
            onDownloadUrl = onDownloadUrl
        )

        Spacer(Modifier.height(18.dp))
        AiProvidersPanel()

        Spacer(Modifier.height(17.dp))
        Text("Что дальше", color = colors.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        InfoTile("Локальное воспроизведение", "Media3 · фоновая сессия · Play/Pause · очередь", Icons.Filled.GraphicEq, colors)
        InfoTile("Интеграции", "Spotify PKCE · YouTube Data API · PeerTube REST · SponsorBlock · Audius · Radio Browser", Icons.Filled.FolderOpen, colors)
        InfoTile("Открытые каталоги", "Audius — поток музыки из каталога; Radio Browser — HTTPS интернет-радио", Icons.Filled.Radio, colors)
        InfoTile("SoundCloud", "Официальный API ожидает защищённый backend для хранения Client Secret", Icons.Filled.PlayCircle, colors)
        Spacer(Modifier.height(12.dp))
        Text(
            "Оформление сохраняется на устройстве. Названия и логотипы сторонних сервисов не копируются; будущие подключения будут обозначаться как независимые интеграции. Скачивание сервисных потоков и обход ограничений не выполняются.",
            color = colors.muted, fontSize = 11.sp, lineHeight = 16.sp
        )
        Spacer(Modifier.height(22.dp))
    }
}


@Composable
private fun ServiceIntegrationsPanel(
    state: ServiceUiState,
    colors: GlitchPalette,
    preset: VisualPreset,
    onSpotifyConnect: (String) -> Unit,
    onSpotifyDisconnect: () -> Unit,
    onSpotifySearch: (String) -> Unit,
    onSpotifyLibraryLoad: () -> Unit,
    onYouTubeAuthorize: () -> Unit,
    onYouTubeSearch: (String, String) -> Unit,
    onPeerTubeSearch: (String, String) -> Unit,
    onPeerTubePlay: (PeerTubeVideo) -> Unit,
    onSponsorBlockLookup: (String) -> Unit,
    onOpenExternalUrl: (String) -> Unit,
    onDownloadUrl: (String, Boolean) -> Unit
) {
    var spotifyClientId by remember(state.spotifyClientId) { mutableStateOf(state.spotifyClientId) }
    var spotifyQuery by remember { mutableStateOf("") }
    var youtubeApiKey by remember(state.youtubeApiKey) { mutableStateOf(state.youtubeApiKey) }
    var youtubeQuery by remember { mutableStateOf("") }
    var peerTubeInstance by remember { mutableStateOf("https://peertube.tv") }
    var peerTubeQuery by remember { mutableStateOf("") }
    var sponsorInput by remember { mutableStateOf("") }
    var peerTubeRightsConfirmed by remember { mutableStateOf(false) }
    var peerTubeWifiOnly by remember { mutableStateOf(true) }

    Column(modifier = Modifier.fillMaxWidth()) {
        Text("Источники и интеграции", color = colors.text, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Text(
            "Подключения работают через API конкретного сервиса. Глитчик не подменяет авторизацию и не выдаёт метаданные за аудиопоток.",
            color = colors.muted, fontSize = 11.sp, lineHeight = 16.sp
        )
        Spacer(Modifier.height(13.dp))

        GlitchPanel(
            modifier = Modifier.fillMaxWidth(),
            colors = colors,
            preset = preset,
            shape = RoundedCornerShape(22.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(14.dp)
        ) {
            Column {
                Text("Spotify · официальный Web API", color = colors.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text(
                    "Вход через Authorization Code + PKCE. Клиентский секрет в APK не хранится. API используется для профиля и поиска каталога; воспроизведение и офлайн-функции остаются в Spotify.",
                    color = colors.muted, fontSize = 10.sp, lineHeight = 15.sp
                )
                Spacer(Modifier.height(9.dp))
                OutlinedTextField(
                    value = spotifyClientId,
                    onValueChange = { spotifyClientId = it.trim() },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("Spotify Client ID") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
                    colors = integrationFieldColors(colors)
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Button(
                        onClick = { onSpotifyConnect(spotifyClientId) },
                        enabled = spotifyClientId.isNotBlank() && !state.spotifyConnected,
                        colors = ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = colors.onPrimary)
                    ) { Text("Подключить") }
                    if (state.spotifyConnected) {
                        Spacer(Modifier.width(8.dp))
                        TextButton(onClick = onSpotifyDisconnect) { Text("Отключить") }
                    }
                }
                Text(state.spotifyStatus, color = if (state.spotifyConnected) colors.primary else colors.muted, fontSize = 11.sp)
                Spacer(Modifier.height(7.dp))
                Button(
                    onClick = onSpotifyLibraryLoad,
                    enabled = state.spotifyConnected && !state.spotifyLibraryLoading,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (state.spotifyLibraryLoading) "Загружаю избранное…" else "Загрузить моё избранное")
                }
                Text(state.spotifyLibraryStatus, color = colors.muted, fontSize = 10.sp, lineHeight = 14.sp)
                state.spotifySavedTracks.take(30).forEach { track ->
                    Row(
                        modifier = Modifier.fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onOpenExternalUrl(track.spotifyUrl) }
                            .padding(vertical = 7.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(track.title, color = colors.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(track.artist + " · " + track.album, color = colors.muted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Text("Spotify", color = colors.primary, fontSize = 10.sp)
                    }
                    DividerLine(colors)
                }
                if (state.spotifySavedTracks.size > 30) {
                    Text(
                        "Показаны первые 30 из " + state.spotifySavedTracks.size + " сохранённых композиций.",
                        color = colors.muted,
                        fontSize = 10.sp
                    )
                }
                Spacer(Modifier.height(7.dp))
                OutlinedTextField(
                    value = spotifyQuery,
                    onValueChange = { spotifyQuery = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("Найти трек в Spotify") },
                    colors = integrationFieldColors(colors)
                )
                Button(
                    onClick = { onSpotifySearch(spotifyQuery) },
                    enabled = state.spotifyConnected && spotifyQuery.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Искать каталог Spotify") }
                state.spotifyResults.forEach { track ->
                    Row(
                        modifier = Modifier.fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onOpenExternalUrl(track.spotifyUrl) }
                            .padding(vertical = 8.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(track.title, color = colors.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${track.artist} · ${track.album}", color = colors.muted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Text("Открыть", color = colors.primary, fontSize = 10.sp)
                    }
                    DividerLine(colors)
                }
                Text(
                    "Создай приложение в Spotify Developer Dashboard и зарегистрируй Redirect URI http://127.0.0.1. Доступность API зависит от аккаунта и правил Spotify.",
                    color = colors.muted, fontSize = 9.sp, lineHeight = 13.sp
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        GlitchPanel(
            modifier = Modifier.fillMaxWidth(),
            colors = colors,
            preset = preset,
            shape = RoundedCornerShape(22.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(14.dp)
        ) {
            Column {
                Text("Google / YouTube · официальный API", color = colors.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text(
                    "Google AuthorizationClient запрашивает только YouTube read-only. Для публичного поиска нужен свой YouTube Data API v3 key; ключ рекомендуется ограничить пакетом приложения и SHA-1 сертификата.",
                    color = colors.muted, fontSize = 10.sp, lineHeight = 15.sp
                )
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = onYouTubeAuthorize,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = colors.onPrimary)
                ) {
                    Text(if (state.youtubeAuthorized) "Обновить доступ Google" else "Авторизовать Google")
                }
                Text(state.youtubeStatus, color = if (state.youtubeAuthorized) colors.primary else colors.muted, fontSize = 11.sp)
                Spacer(Modifier.height(7.dp))
                OutlinedTextField(
                    value = youtubeApiKey,
                    onValueChange = { youtubeApiKey = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("YouTube Data API key") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
                    colors = integrationFieldColors(colors)
                )
                OutlinedTextField(
                    value = youtubeQuery,
                    onValueChange = { youtubeQuery = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("Что найти на YouTube?") },
                    colors = integrationFieldColors(colors)
                )
                Button(
                    onClick = { onYouTubeSearch(youtubeApiKey, youtubeQuery) },
                    enabled = youtubeApiKey.isNotBlank() && youtubeQuery.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Найти публичные видео") }
                state.youtubeResults.forEach { video ->
                    Row(
                        modifier = Modifier.fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onOpenExternalUrl(video.watchUrl) }
                            .padding(vertical = 8.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(video.title, color = colors.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(video.channelTitle, color = colors.muted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Text("Смотреть", color = colors.primary, fontSize = 10.sp)
                    }
                    DividerLine(colors)
                }
                Text(
                    "Официальный API даёт поиск и метаданные, но не URL защищённого аудио/видео для скачивания. Просмотр открывается в YouTube.",
                    color = colors.muted, fontSize = 9.sp, lineHeight = 13.sp
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        GlitchPanel(
            modifier = Modifier.fillMaxWidth(),
            colors = colors,
            preset = preset,
            shape = RoundedCornerShape(22.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(14.dp)
        ) {
            Column {
                Text("PeerTube · открытый видеокаталог", color = colors.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text(
                    "Адаптер документированного REST API: поиск публичных роликов, просмотр, лицензия и URL файлов, которые публикует сам экземпляр. Возможность скачивания определяется автором и лицензией.",
                    color = colors.muted, fontSize = 10.sp, lineHeight = 15.sp
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = peerTubeInstance,
                    onValueChange = { peerTubeInstance = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("HTTPS-адрес PeerTube-инстанса") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    colors = integrationFieldColors(colors)
                )
                OutlinedTextField(
                    value = peerTubeQuery,
                    onValueChange = { peerTubeQuery = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("Поисковый запрос") },
                    colors = integrationFieldColors(colors)
                )
                Button(
                    onClick = { onPeerTubeSearch(peerTubeInstance, peerTubeQuery) },
                    enabled = peerTubeInstance.startsWith("https://") && peerTubeQuery.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Искать на PeerTube") }
                Text(state.peerTubeStatus, color = colors.muted, fontSize = 11.sp)
                state.peerTubeResults.forEach { video ->
                    Column(Modifier.fillMaxWidth().padding(vertical = 7.dp)) {
                        Text(video.title, color = colors.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        Text("Лицензия: ${video.licence.ifBlank { "не указана" }}", color = colors.muted, fontSize = 10.sp)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = { onOpenExternalUrl(video.watchUrl) }) { Text("Открыть") }
                            if (!video.streamUrl.isNullOrBlank()) {
                                TextButton(onClick = { onPeerTubePlay(video) }) { Text("Слушать в Глитчике") }
                            }
                            video.downloadUrl?.takeIf { it.isNotBlank() }?.let { fileUrl ->
                                TextButton(
                                    onClick = { onDownloadUrl(fileUrl, peerTubeWifiOnly) },
                                    enabled = peerTubeRightsConfirmed
                                ) { Text("Скачать файл") }
                            }
                        }
                    }
                    DividerLine(colors)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = peerTubeRightsConfirmed, onCheckedChange = { peerTubeRightsConfirmed = it })
                    Text("У меня есть право скачать выбранное видео", color = colors.muted, fontSize = 10.sp)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = peerTubeWifiOnly, onCheckedChange = { peerTubeWifiOnly = it })
                    Text("Загружать только по Wi-Fi", color = colors.muted, fontSize = 10.sp)
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        GlitchPanel(
            modifier = Modifier.fillMaxWidth(),
            colors = colors,
            preset = preset,
            shape = RoundedCornerShape(22.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(14.dp)
        ) {
            Column {
                Text("SponsorBlock · сегменты сообщества", color = colors.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text(
                    "Проверяет временные отметки сообщества для рекламных интеграций, интро, аутро и саморекламы.",
                    color = colors.muted, fontSize = 10.sp, lineHeight = 15.sp
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = sponsorInput,
                    onValueChange = { sponsorInput = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("Ссылка или ID YouTube-видео") },
                    colors = integrationFieldColors(colors)
                )
                Button(
                    onClick = { onSponsorBlockLookup(sponsorInput) },
                    enabled = sponsorInput.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Найти сегменты SponsorBlock") }
                Text(state.sponsorStatus, color = colors.muted, fontSize = 11.sp)
                state.sponsorSegments.forEach { segment ->
                    val start = segment.startSeconds.toInt().coerceAtLeast(0)
                    val end = segment.endSeconds.toInt().coerceAtLeast(0)
                    val range = "%02d:%02d–%02d:%02d".format(start / 60, start % 60, end / 60, end % 60)
                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(range, color = colors.primary, fontSize = 11.sp, modifier = Modifier.weight(1f))
                        Text(segment.category, color = colors.muted, fontSize = 10.sp)
                    }
                }
                Text(
                    "YouTube сейчас воспроизводится во внешнем официальном приложении. Глитчик показывает найденные отметки, но не может автоматически перематывать внешний плеер.",
                    color = colors.muted, fontSize = 9.sp, lineHeight = 13.sp
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        GlitchPanel(
            modifier = Modifier.fillMaxWidth(),
            colors = colors,
            preset = preset,
            shape = RoundedCornerShape(22.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(14.dp)
        ) {
            Column {
                Text("Audius и Radio Browser · подключены без аккаунта", color = colors.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text(
                    "Audius: поиск открытого каталога и воспроизведение через официальный stream endpoint. Radio Browser: поиск станций и запуск проверенных HTTPS-потоков. HLS и небезопасные HTTP-потоки исключены.",
                    color = colors.muted, fontSize = 10.sp, lineHeight = 15.sp
                )
                Spacer(Modifier.height(14.dp))
                Text("SoundCloud · официальный API", color = colors.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text(
                    "SoundCloud использует OAuth 2.1/PKCE, но текущий обмен токена требует Client Secret. Его нельзя безопасно хранить в APK. Для настоящего входа и поиска нужен отдельный HTTPS backend, который хранит секрет и управляет токенами.",
                    color = colors.muted, fontSize = 10.sp, lineHeight = 15.sp
                )
                Text("Подключение честно отмечено как ожидающее backend — выдуманного входа здесь нет.", color = colors.primary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun integrationFieldColors(colors: GlitchPalette) =
    OutlinedTextFieldDefaults.colors(
        focusedTextColor = colors.text,
        unfocusedTextColor = colors.text,
        focusedBorderColor = colors.primary,
        unfocusedBorderColor = colors.border,
        focusedLabelColor = colors.primary,
        unfocusedLabelColor = colors.muted,
        cursorColor = colors.primary
    )

@Composable
private fun PresetCard(
    preset: VisualPreset,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val palette = paletteFor(preset)
    val isLiquid = preset == VisualPreset.LIQUID_GLASS
    val isOneUi = preset == VisualPreset.ONE_UI_9
    val isWindows = preset == VisualPreset.WINDOWS_FLUENT
    val cardShape = when {
        isLiquid -> RoundedCornerShape(18.dp)
        isOneUi -> RoundedCornerShape(21.dp)
        isWindows -> RoundedCornerShape(12.dp)
        else -> RoundedCornerShape(14.dp, 20.dp, 14.dp, 20.dp)
    }
    val previewShape = when {
        isLiquid -> RoundedCornerShape(14.dp)
        isOneUi -> RoundedCornerShape(17.dp)
        isWindows -> RoundedCornerShape(10.dp)
        else -> RoundedCornerShape(11.dp, 16.dp, 11.dp, 16.dp)
    }
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(92.dp)
            .clip(cardShape)
            .clickable(onClick = onClick),
        shape = cardShape,
        color = if (selected) palette.primary.copy(alpha = 0.14f) else palette.surfaceStrong,
        border = BorderStroke(
            if (selected) 1.5.dp else 0.7.dp,
            if (selected) palette.primary else palette.border.copy(alpha = 0.8f)
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(previewShape)
                    .background(
                        Brush.linearGradient(
                            listOf(palette.coverStart, palette.coverMiddle, palette.coverEnd)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Filled.MusicNote,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.92f),
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.width(9.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    preset.title,
                    color = palette.text,
                    fontSize = 11.sp,
                    lineHeight = 14.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    preset.description,
                    color = palette.muted,
                    fontSize = 9.sp,
                    lineHeight = 11.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (selected) {
                Spacer(Modifier.width(4.dp))
                Icon(
                    Icons.Filled.Check,
                    contentDescription = "Выбрано",
                    tint = palette.primary,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    }
}

@Composable
private fun InfoTile(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    colors: GlitchPalette
) {
    Surface(
        modifier = Modifier.fillMaxWidth().padding(bottom = 9.dp),
        shape = RoundedCornerShape(20.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.border)
    ) {
        Row(modifier = Modifier.padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = colors.primary, modifier = Modifier.size(23.dp))
            Spacer(Modifier.width(13.dp))
            Column {
                Text(title, color = colors.text, fontWeight = FontWeight.SemiBold)
                Text(subtitle, color = colors.muted, fontSize = 11.sp)
            }
        }
    }
}

private fun formatHistoryTime(timestamp: Long): String =
    java.text.SimpleDateFormat("dd.MM · HH:mm", Locale.getDefault()).format(java.util.Date(timestamp))

private fun formatTime(milliseconds: Float): String {
    val totalSeconds = (milliseconds.coerceAtLeast(0f) / 1000f).toLong()
    return String.format(Locale.getDefault(), "%d:%02d", totalSeconds / 60, totalSeconds % 60)
}

private fun trackWord(count: Int): String = when {
    count % 10 == 1 && count % 100 != 11 -> "трек"
    count % 10 in 2..4 && count % 100 !in 12..14 -> "трека"
    else -> "треков"
}