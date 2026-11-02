package com.glitchik.app

import android.Manifest
import android.app.DownloadManager
import android.content.ContentUris
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.speech.tts.TextToSpeech
import android.provider.OpenableColumns
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.glitchik.app.player.PlaybackService
import com.glitchik.app.player.ArchiveVideoActivity
import com.glitchik.app.online.ArchiveMediaItem
import com.glitchik.app.online.ArchiveMediaKind
import com.glitchik.app.online.ArchiveMediaRepository
import com.glitchik.app.online.SponsorBlockRepository
import com.glitchik.app.online.SponsorBlockSegment
import com.glitchik.app.data.GlitchikDatabase
import com.glitchik.app.data.GlitchikPreferences
import com.glitchik.app.data.TrackEntity
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.collect
import java.util.Locale
import java.util.concurrent.Executor
import org.json.JSONObject

private data class TrackEntry(
    val uri: Uri,
    val title: String,
    val artist: String = "Локальный файл"
) {
    fun toMediaItem(): MediaItem = MediaItem.Builder()
        .setMediaId(uri.toString())
        .setUri(uri)
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(title)
                .setArtist(artist)
                .build()
        )
        .build()
}

private enum class VisualPreset(val title: String, val description: String) {
    LIQUID_GLASS(
        title = "Liquid Glass",
        description = "Светопреломление, стеклянные слои и мягкая глубина"
    ),
    MATERIAL3_EXPRESSIVE(
        title = "Material 3 Expressive",
        description = "Пружинящие переходы, адаптивные формы и выразительная геометрия"
    )
}

/** A component can follow the base preset or explicitly choose one independent engine. */
private enum class ComponentEngineOverride(val title: String) {
    AUTO("Как в основе"),
    LIQUID_GLASS("Liquid Glass"),
    MATERIAL3_EXPRESSIVE("Material 3 Expressive")
}

private fun ComponentEngineOverride.resolve(base: VisualPreset): VisualPreset = when (this) {
    ComponentEngineOverride.AUTO -> base
    ComponentEngineOverride.LIQUID_GLASS -> VisualPreset.LIQUID_GLASS
    ComponentEngineOverride.MATERIAL3_EXPRESSIVE -> VisualPreset.MATERIAL3_EXPRESSIVE
}

private enum class MiniPlayerPosition(val title: String) {
    BOTTOM("Снизу"),
    TOP("Сверху"),
    LEFT("Слева"),
    RIGHT("Справа")
}

// Style kits are independent Glitchik palettes inspired by broad visual moods.
 // They do not reproduce third-party layouts, logos, icons, text, or assets.
private enum class DesignProfile(val title: String, val description: String) {
    GLITCHIK("Glitchik", "Оригинальная стеклянная тема"),
    KODA("Koda · Calm Drift", "Спокойная минималистичная палитра"),
    SQUARE("Square · Mono Grid", "Геометрия и строгий монохром"),
    MYSPOTI("MySpoti · Night Pulse", "Тёмная музыкальная тема с мягким зелёным акцентом"),
    SOUNDCLOUD("SoundCloud · Amber Wave", "Тёплый графит и оранжевый акцент"),
    YOUTUBE_MUSIC("Coral Stage", "Тёмная сцена с коралловыми акцентами"),
    SPOTIFY("Spotify · Pulse Green", "Глубокий графит и яркий зелёный"),
    STEAM("Blue Forge", "Холодный сине-стальной интерфейс"),
    DISCORD("Violet Hub", "Сланцевый фон и лавандовые акценты"),
    VK("Ocean Blue", "Синий спектр и прохладные поверхности"),
    TELEGRAM("Skyline", "Воздушный голубой и тёмно-синий"),
    PIXEL_PLAYER("PixelPlayer · Soft Pixel", "Мягкие Material You оттенки"),
    MELD("Meld · Plum Mint", "Тёмная сливовая палитра с мятным свечением"),
    CHATGPT("ChatGPT", "Нейтральная тема диалога и помощника"),
    GMAIL("Gmail", "Светлая почтовая тема, чистые списки и синие акценты"),
    GOOGLE_CALENDAR("Google Calendar", "Сетка расписания, цветовые метки и события"),
    CANVA("Canva", "Творческий фиолетово-голубой холст и градиентные панели"),
    ADOBE("Adobe", "Тёмная студия редактирования и графитовые панели"),
    AI_VOICE_GENERATOR("AI Voice Generator", "Волновые формы и спокойные бирюзовые акценты"),
    OPENART("OpenArt", "Тёмная арт-галерея с насыщенными градиентами"),
    PICSART("Picsart", "Экспрессивная розово-фиолетовая тема редактора"),
    CODE("Code", "Терминальная сетка и зелёные статусы"),
    TEST_ANDROID("Test Android Apps", "Техническая панель тестирования устройств"),
    MOBILE_APP_BUILDER("Mobile App Builder", "Светлая конструкторская тема с голубыми блоками"),
    RAMUS("Ramus", "Тёмная лаборатория устройств и эмуляторов"),
    GITHUB("GitHub", "Репозиторная тема с нейтральными панелями и синими ссылками"),
    FIGMA("Figma", "Светлый редактор холста с цветными маркерами"),
    OPENAI_PLATFORM("OpenAI Platform", "Тёмная консоль API и разработчика"),
    YUMA_PLAYER("Yuma Player", "Плавные стеклянные панели и выразительная музыкальная сцена"),
    KITCHEN_PLAYER("Kitchen Player", "Домашний аудиоцентр с крупными и удобными элементами"),
    CONVX("Convx", "Сдержанное жидкое стекло и мягкая пространственная глубина"),
    NAMIDA("Namida Player", "Волновые формы, визуальный ритм и плотная медиатека"),
    SIMPLE_MUSIC("Simple Music", "Лаконичный офлайн-плеер с простыми списками"),
    MUSIC("Music", "Чистая системная музыкальная тема"),
    RAAZI_MP("Raazi Music Player", "Компактная музыкальная тема с тёплыми акцентами"),
    NOTE("Note", "Минималистичные заметки и спокойные списки"),
    PRONOTE("ProNote", "Светлая рабочая панель с аккуратной иерархией"),
    CLEAN_ROM("Clean ROM", "Нейтральная AOSP-палитра без привязки к бренду"),
    BLAZIFY("Blazify", "Яркая синяя музыкальная сцена с контрастными акцентами"),
    STASH("Stash", "Тёмная библиотека с фиолетовыми акцентами"),
    YMA("YMA", "Лаконичная музыкальная тема с золотистыми деталями"),
    SPOTUI("SPOTUI", "Компактный зелёный интерфейс музыкальной библиотеки"),
    MUSIFY("Musify", "Мягкие градиенты и выразительные музыкальные обложки"),
    MUSICPS26("MusicPS 26", "Плотная тёмная медиатека с ледяным синим акцентом"),
    LYRA("Lyra", "Воздушные поверхности и спокойные лиловые акценты")
}

// These are independent design tokens, not copies of any third-party service interface.
private enum class AccentChoice(val title: String, val primary: Color, val secondary: Color) {
    AUTO("Цвет выбранного стиля", Color(0xFFB7C2CC), Color(0xFF74899A)),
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

private enum class ComponentLanguage {
    GLASS, MINIMAL, GEOMETRIC, WAVE, POSTER, PLAYLIST, DASHBOARD, CHAT, FLAT, BUBBLE, MATERIAL, PLUM,
    CHATGPT, MAIL, CALENDAR, CANVAS, EDITOR, VOICE, ARTWORK, REMIX, TERMINAL, TEST_LAB, BUILDER,
    DEVICE_LAB, REPOSITORY, FIGMA, AI_STUDIO,
    YUMA, KITCHEN, CONVX, NAMIDA, SIMPLE_MUSIC, ANDROID_MUSIC, RAAZI, NOTE, PRONOTE, AOSP
}

private enum class PlayerLayout(val title: String) {
    AUTO("Как в профиле"),
    CENTER_HERO("Обложка по центру"),
    WIDE_ART("Широкая обложка"),
    COMPACT_ART("Компактная"),
    FULL_BLEED("Большой постер"),
    SPLIT_DETAILS("Плеер с разделёнными блоками")
}
private enum class NavigationStyle(val title: String) {
    AUTO("Как в профиле"),
    FLOATING_PILL("Плавающая капсула"),
    FLAT_BAR("Плоская панель"),
    SQUARE_TABS("Квадратные вкладки"),
    COMPACT_DOCK("Компактный док"),
    BUBBLE_BAR("Округлые кнопки")
}
private enum class ArtworkShape(val title: String) {
    AUTO("Как в профиле"),
    ROUNDED("Скруглённая"),
    SQUARE("Квадратная"),
    CIRCLE("Круглая"),
    ASYMMETRIC("Асимметричная")
}
private enum class DensityChoice(val title: String) {
    AUTO("Как в профиле"),
    COMFORTABLE("Свободная"),
    COMPACT("Компактная")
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
    val nav: Color,
    val cornerRadiusDp: Int = 0,
    val componentLanguage: ComponentLanguage = ComponentLanguage.GLASS,
    val playerLayout: PlayerLayout = PlayerLayout.CENTER_HERO,
    val navigationStyle: NavigationStyle = NavigationStyle.FLOATING_PILL,
    val artworkShape: ArtworkShape = ArtworkShape.ROUNDED,
    val compactDensity: Boolean = false,
    val isLightTheme: Boolean = false
)

private fun basePaletteFor(preset: VisualPreset) = when (preset) {
    VisualPreset.LIQUID_GLASS -> GlitchPalette(
        backgroundTop = Color(0xFF171A2A),
        backgroundBottom = Color(0xFF080A11),
        surface = Color(0x18FFFFFF),
        surfaceStrong = Color(0x25FFFFFF),
        primary = Color(0xFFFF9BC5),
        onPrimary = Color(0xFF28131F),
        secondary = Color(0xFF9CE9DC),
        text = Color(0xFFF8F5FC),
        muted = Color(0xFFBEB9CB),
        border = Color(0x35FFFFFF),
        coverStart = Color(0xFF794C79),
        coverMiddle = Color(0xFF356C78),
        coverEnd = Color(0xFF292D50),
        nav = Color(0xD910121B)
    )
    VisualPreset.MATERIAL3_EXPRESSIVE -> GlitchPalette(
        backgroundTop = Color(0xFF211A34),
        backgroundBottom = Color(0xFF100F1B),
        surface = Color(0xFF29243B),
        surfaceStrong = Color(0xFF342C4B),
        primary = Color(0xFFD0BCFF),
        onPrimary = Color(0xFF2D1B4B),
        secondary = Color(0xFFB5E7C8),
        text = Color(0xFFF7F1FF),
        muted = Color(0xFFC4B9D8),
        border = Color(0xFF514568),
        coverStart = Color(0xFF8058B5),
        coverMiddle = Color(0xFF486C9C),
        coverEnd = Color(0xFF3E8D83),
        nav = Color(0xFF241F34)
    )
}

private fun profilePalette(profile: DesignProfile, fallback: GlitchPalette): GlitchPalette = when (profile) {
    DesignProfile.GLITCHIK -> fallback
    DesignProfile.KODA -> fallback.copy(
        backgroundTop = Color(0xFF18201F), backgroundBottom = Color(0xFF0B1110),
        surface = Color(0xFF202B28), surfaceStrong = Color(0xFF2A3733),
        primary = Color(0xFFB8D8C9), onPrimary = Color(0xFF10251D),
        secondary = Color(0xFF8FB8AD), text = Color(0xFFF0F5F1),
        muted = Color(0xFFABBAB4), border = Color(0xFF40534B),
        coverStart = Color(0xFF547A6A), coverMiddle = Color(0xFF7D9D91),
        coverEnd = Color(0xFF243D35), nav = Color(0xF2121B18), cornerRadiusDp = 28,
        componentLanguage = ComponentLanguage.MINIMAL, playerLayout = PlayerLayout.WIDE_ART, navigationStyle = NavigationStyle.FLAT_BAR, artworkShape = ArtworkShape.SQUARE, compactDensity = false
    )
    DesignProfile.SQUARE -> fallback.copy(
        backgroundTop = Color(0xFF17191C), backgroundBottom = Color(0xFF090A0C),
        surface = Color(0xFF24272B), surfaceStrong = Color(0xFF30343A),
        primary = Color(0xFFF1F2F4), onPrimary = Color(0xFF16181B),
        secondary = Color(0xFFAEB5BD), text = Color(0xFFF4F5F6),
        muted = Color(0xFFADB2B8), border = Color(0xFF4A5058),
        coverStart = Color(0xFF6A717B), coverMiddle = Color(0xFF343B44),
        coverEnd = Color(0xFF15191F), nav = Color(0xF0111316), cornerRadiusDp = 8,
        componentLanguage = ComponentLanguage.GEOMETRIC, playerLayout = PlayerLayout.COMPACT_ART, navigationStyle = NavigationStyle.SQUARE_TABS, artworkShape = ArtworkShape.SQUARE, compactDensity = true
    )
    DesignProfile.MYSPOTI -> fallback.copy(
        backgroundTop = Color(0xFF14231C), backgroundBottom = Color(0xFF080E0B),
        surface = Color(0xFF1C3025), surfaceStrong = Color(0xFF274332),
        primary = Color(0xFF80DDB0), onPrimary = Color(0xFF092316),
        secondary = Color(0xFFA6D7B7), text = Color(0xFFF1FAF4),
        muted = Color(0xFFB1C5B8), border = Color(0xFF3A5A46),
        coverStart = Color(0xFF28714A), coverMiddle = Color(0xFF315E50),
        coverEnd = Color(0xFF182D25), nav = Color(0xF00D1711), cornerRadiusDp = 23,
        componentLanguage = ComponentLanguage.PLAYLIST, playerLayout = PlayerLayout.CENTER_HERO, navigationStyle = NavigationStyle.FLOATING_PILL, artworkShape = ArtworkShape.ROUNDED, compactDensity = false
    )
    DesignProfile.SOUNDCLOUD -> fallback.copy(
        backgroundTop = Color(0xFF251913), backgroundBottom = Color(0xFF100A08),
        surface = Color(0xFF302019), surfaceStrong = Color(0xFF432A20),
        primary = Color(0xFFFFA267), onPrimary = Color(0xFF321707),
        secondary = Color(0xFFFFC18F), text = Color(0xFFFFF4EC),
        muted = Color(0xFFD1B9A9), border = Color(0xFF68432D),
        coverStart = Color(0xFFB45A29), coverMiddle = Color(0xFF7D3F25),
        coverEnd = Color(0xFF301A16), nav = Color(0xF018100D), cornerRadiusDp = 20,
        componentLanguage = ComponentLanguage.WAVE, playerLayout = PlayerLayout.WIDE_ART, navigationStyle = NavigationStyle.COMPACT_DOCK, artworkShape = ArtworkShape.ASYMMETRIC, compactDensity = true
    )
    DesignProfile.YOUTUBE_MUSIC -> fallback.copy(
        backgroundTop = Color(0xFF21191B), backgroundBottom = Color(0xFF100D0F),
        surface = Color(0xFF2C2225), surfaceStrong = Color(0xFF3B2B30),
        primary = Color(0xFFFF8D9A), onPrimary = Color(0xFF3A1018),
        secondary = Color(0xFFF0B7BE), text = Color(0xFFFFF4F5),
        muted = Color(0xFFD0B9BE), border = Color(0xFF5A3A42),
        coverStart = Color(0xFF9B485B), coverMiddle = Color(0xFF5F3D58),
        coverEnd = Color(0xFF241A28), nav = Color(0xF0161013), cornerRadiusDp = 24,
        componentLanguage = ComponentLanguage.POSTER, playerLayout = PlayerLayout.FULL_BLEED, navigationStyle = NavigationStyle.FLAT_BAR, artworkShape = ArtworkShape.CIRCLE, compactDensity = false
    )
    DesignProfile.SPOTIFY -> fallback.copy(
        backgroundTop = Color(0xFF171D18), backgroundBottom = Color(0xFF090D0A),
        surface = Color(0xFF202A22), surfaceStrong = Color(0xFF2C392E),
        primary = Color(0xFF8DE0A5), onPrimary = Color(0xFF0C2915),
        secondary = Color(0xFFB6E6C2), text = Color(0xFFF2FAF3),
        muted = Color(0xFFB8C7BA), border = Color(0xFF405544),
        coverStart = Color(0xFF357449), coverMiddle = Color(0xFF315F56),
        coverEnd = Color(0xFF172A1E), nav = Color(0xF0101711), cornerRadiusDp = 20,
        componentLanguage = ComponentLanguage.PLAYLIST, playerLayout = PlayerLayout.CENTER_HERO, navigationStyle = NavigationStyle.FLOATING_PILL, artworkShape = ArtworkShape.ROUNDED, compactDensity = false
    )
    DesignProfile.STEAM -> fallback.copy(
        backgroundTop = Color(0xFF172338), backgroundBottom = Color(0xFF0A111E),
        surface = Color(0xFF1F3048), surfaceStrong = Color(0xFF2A405D),
        primary = Color(0xFF88C4F1), onPrimary = Color(0xFF10283C),
        secondary = Color(0xFFA6C8E5), text = Color(0xFFF0F6FC),
        muted = Color(0xFFB2C1D2), border = Color(0xFF3F5B7B),
        coverStart = Color(0xFF326A9B), coverMiddle = Color(0xFF354F7D),
        coverEnd = Color(0xFF17263D), nav = Color(0xF0101B2B), cornerRadiusDp = 13,
        componentLanguage = ComponentLanguage.DASHBOARD, playerLayout = PlayerLayout.SPLIT_DETAILS, navigationStyle = NavigationStyle.SQUARE_TABS, artworkShape = ArtworkShape.SQUARE, compactDensity = true
    )
    DesignProfile.DISCORD -> fallback.copy(
        backgroundTop = Color(0xFF1B1D2B), backgroundBottom = Color(0xFF10121B),
        surface = Color(0xFF25283A), surfaceStrong = Color(0xFF30354B),
        primary = Color(0xFFB8B0FF), onPrimary = Color(0xFF242044),
        secondary = Color(0xFF9CCFE4), text = Color(0xFFF1F2FA),
        muted = Color(0xFFB7B9CE), border = Color(0xFF494D68),
        coverStart = Color(0xFF6B66A9), coverMiddle = Color(0xFF4C7892),
        coverEnd = Color(0xFF252944), nav = Color(0xF0141622), cornerRadiusDp = 22,
        componentLanguage = ComponentLanguage.CHAT, playerLayout = PlayerLayout.COMPACT_ART, navigationStyle = NavigationStyle.BUBBLE_BAR, artworkShape = ArtworkShape.CIRCLE, compactDensity = true
    )
    DesignProfile.VK -> fallback.copy(
        backgroundTop = Color(0xFF17243A), backgroundBottom = Color(0xFF0A1321),
        surface = Color(0xFF20334F), surfaceStrong = Color(0xFF2B4365),
        primary = Color(0xFF82B9FF), onPrimary = Color(0xFF0D2748),
        secondary = Color(0xFFA7D5F0), text = Color(0xFFF1F7FF),
        muted = Color(0xFFB6C7DA), border = Color(0xFF3C5E87),
        coverStart = Color(0xFF3979BD), coverMiddle = Color(0xFF426C9A),
        coverEnd = Color(0xFF1A304D), nav = Color(0xF0111C2D), cornerRadiusDp = 22,
        componentLanguage = ComponentLanguage.FLAT, playerLayout = PlayerLayout.WIDE_ART, navigationStyle = NavigationStyle.FLAT_BAR, artworkShape = ArtworkShape.ROUNDED, compactDensity = false
    )
    DesignProfile.TELEGRAM -> fallback.copy(
        backgroundTop = Color(0xFF172934), backgroundBottom = Color(0xFF0B151D),
        surface = Color(0xFF203743), surfaceStrong = Color(0xFF2B4654),
        primary = Color(0xFF83D0ED), onPrimary = Color(0xFF0D2B3A),
        secondary = Color(0xFFB3DCE8), text = Color(0xFFF0F8FA),
        muted = Color(0xFFB5C9D1), border = Color(0xFF3B5D6A),
        coverStart = Color(0xFF3B8DAF), coverMiddle = Color(0xFF346B82),
        coverEnd = Color(0xFF1A303C), nav = Color(0xF0102029), cornerRadiusDp = 28,
        componentLanguage = ComponentLanguage.BUBBLE, playerLayout = PlayerLayout.COMPACT_ART, navigationStyle = NavigationStyle.BUBBLE_BAR, artworkShape = ArtworkShape.CIRCLE, compactDensity = true
    )
    DesignProfile.PIXEL_PLAYER -> fallback.copy(
        backgroundTop = Color(0xFF22231F), backgroundBottom = Color(0xFF12130F),
        surface = Color(0xFF30332A), surfaceStrong = Color(0xFF414536),
        primary = Color(0xFFD3D7A0), onPrimary = Color(0xFF282B17),
        secondary = Color(0xFFAED4C0), text = Color(0xFFF4F4E8),
        muted = Color(0xFFC4C6B5), border = Color(0xFF5A604C),
        coverStart = Color(0xFF778A63), coverMiddle = Color(0xFF678A83),
        coverEnd = Color(0xFF3C4A40), nav = Color(0xF01B1D18), cornerRadiusDp = 27,
        componentLanguage = ComponentLanguage.MATERIAL, playerLayout = PlayerLayout.CENTER_HERO, navigationStyle = NavigationStyle.FLOATING_PILL, artworkShape = ArtworkShape.ASYMMETRIC, compactDensity = false
    )
    DesignProfile.MELD -> fallback.copy(
        backgroundTop = Color(0xFF251B2D), backgroundBottom = Color(0xFF110D18),
        surface = Color(0xFF33253C), surfaceStrong = Color(0xFF45324F),
        primary = Color(0xFFB7E6CF), onPrimary = Color(0xFF153126),
        secondary = Color(0xFFD3A9E3), text = Color(0xFFFAF2FC),
        muted = Color(0xFFCAB8D0), border = Color(0xFF654A70),
        coverStart = Color(0xFF80558B), coverMiddle = Color(0xFF477C73),
        coverEnd = Color(0xFF2B1C39), nav = Color(0xF0181020), cornerRadiusDp = 30,
        componentLanguage = ComponentLanguage.PLUM, playerLayout = PlayerLayout.SPLIT_DETAILS, navigationStyle = NavigationStyle.COMPACT_DOCK, artworkShape = ArtworkShape.ASYMMETRIC, compactDensity = false
    )
    DesignProfile.CHATGPT -> fallback.copy(
        backgroundTop = Color(0xFFF7F7F8), backgroundBottom = Color(0xFFEEEEF0),
        surface = Color(0xFFF1F1F3), surfaceStrong = Color(0xFFFFFFFF),
        primary = Color(0xFF16866A), onPrimary = Color(0xFFFFFFFF),
        secondary = Color(0xFF52645E), text = Color(0xFF202123),
        muted = Color(0xFF66686D), border = Color(0xFFE0E1E4),
        coverStart = Color(0xFF16866A), coverMiddle = Color(0xFF8AB9A8),
        coverEnd = Color(0xFF354A43), nav = Color(0xF3FFFFFF), cornerRadiusDp = 24,
        componentLanguage = ComponentLanguage.CHATGPT, playerLayout = PlayerLayout.CENTER_HERO,
        navigationStyle = NavigationStyle.FLOATING_PILL, artworkShape = ArtworkShape.ROUNDED,
        compactDensity = false, isLightTheme = true
    )
    DesignProfile.GMAIL -> fallback.copy(
        backgroundTop = Color(0xFFF4F6FA), backgroundBottom = Color(0xFFE9EDF5),
        surface = Color(0xFFF9FAFC), surfaceStrong = Color(0xFFFFFFFF),
        primary = Color(0xFF1769D2), onPrimary = Color(0xFFFFFFFF),
        secondary = Color(0xFF5B6A7E), text = Color(0xFF202B3C),
        muted = Color(0xFF596579), border = Color(0xFFD7DFEA),
        coverStart = Color(0xFF4285F4), coverMiddle = Color(0xFF34A853),
        coverEnd = Color(0xFFEA4335), nav = Color(0xFFE3ECFA), cornerRadiusDp = 24,
        componentLanguage = ComponentLanguage.MAIL, playerLayout = PlayerLayout.WIDE_ART,
        navigationStyle = NavigationStyle.BUBBLE_BAR, artworkShape = ArtworkShape.ROUNDED,
        compactDensity = true, isLightTheme = true
    )
    DesignProfile.GOOGLE_CALENDAR -> fallback.copy(
        backgroundTop = Color(0xFFF6F8FC), backgroundBottom = Color(0xFFEAF0F8),
        surface = Color(0xFFF9FBFF), surfaceStrong = Color(0xFFFFFFFF),
        primary = Color(0xFF1967D2), onPrimary = Color(0xFFFFFFFF),
        secondary = Color(0xFF188038), text = Color(0xFF202B3C),
        muted = Color(0xFF5E6877), border = Color(0xFFD5DFEC),
        coverStart = Color(0xFF4285F4), coverMiddle = Color(0xFF34A853),
        coverEnd = Color(0xFFF9AB00), nav = Color(0xFFE6EEF9), cornerRadiusDp = 16,
        componentLanguage = ComponentLanguage.CALENDAR, playerLayout = PlayerLayout.SPLIT_DETAILS,
        navigationStyle = NavigationStyle.FLAT_BAR, artworkShape = ArtworkShape.SQUARE,
        compactDensity = true, isLightTheme = true
    )
    DesignProfile.CANVA -> fallback.copy(
        backgroundTop = Color(0xFF25144A), backgroundBottom = Color(0xFF100C2C),
        surface = Color(0xFF30205D), surfaceStrong = Color(0xFF3E2C76),
        primary = Color(0xFF9A75FF), onPrimary = Color(0xFF170C3C),
        secondary = Color(0xFF79DDE7), text = Color(0xFFF8F5FF),
        muted = Color(0xFFC6B9EA), border = Color(0xFF6855A0),
        coverStart = Color(0xFF7B61FF), coverMiddle = Color(0xFF28B9D3),
        coverEnd = Color(0xFFFF83C7), nav = Color(0xF0181037), cornerRadiusDp = 25,
        componentLanguage = ComponentLanguage.CANVAS, playerLayout = PlayerLayout.FULL_BLEED,
        navigationStyle = NavigationStyle.FLOATING_PILL, artworkShape = ArtworkShape.ASYMMETRIC,
        compactDensity = false
    )
    DesignProfile.ADOBE -> fallback.copy(
        backgroundTop = Color(0xFF252525), backgroundBottom = Color(0xFF111111),
        surface = Color(0xFF2D2D2D), surfaceStrong = Color(0xFF393939),
        primary = Color(0xFFFF4B42), onPrimary = Color(0xFF260A09),
        secondary = Color(0xFFB6B6B6), text = Color(0xFFF4F4F4),
        muted = Color(0xFFB7B7B7), border = Color(0xFF525252),
        coverStart = Color(0xFFFF4B42), coverMiddle = Color(0xFF7C7C7C),
        coverEnd = Color(0xFF292929), nav = Color(0xF0181818), cornerRadiusDp = 9,
        componentLanguage = ComponentLanguage.EDITOR, playerLayout = PlayerLayout.SPLIT_DETAILS,
        navigationStyle = NavigationStyle.SQUARE_TABS, artworkShape = ArtworkShape.SQUARE,
        compactDensity = true
    )
    DesignProfile.AI_VOICE_GENERATOR -> fallback.copy(
        backgroundTop = Color(0xFF10262B), backgroundBottom = Color(0xFF08171B),
        surface = Color(0xFF18363C), surfaceStrong = Color(0xFF21464D),
        primary = Color(0xFF5BE0C1), onPrimary = Color(0xFF073028),
        secondary = Color(0xFF7DC8F0), text = Color(0xFFEFFFFB),
        muted = Color(0xFFB1CFCC), border = Color(0xFF37636A),
        coverStart = Color(0xFF4FD6BA), coverMiddle = Color(0xFF4CA8D5),
        coverEnd = Color(0xFF254E67), nav = Color(0xF00D2025), cornerRadiusDp = 21,
        componentLanguage = ComponentLanguage.VOICE, playerLayout = PlayerLayout.CENTER_HERO,
        navigationStyle = NavigationStyle.COMPACT_DOCK, artworkShape = ArtworkShape.ROUNDED,
        compactDensity = false
    )
    DesignProfile.OPENART -> fallback.copy(
        backgroundTop = Color(0xFF211537), backgroundBottom = Color(0xFF0D0A1D),
        surface = Color(0xFF2E2050), surfaceStrong = Color(0xFF3D2B66),
        primary = Color(0xFFC18AFF), onPrimary = Color(0xFF260E45),
        secondary = Color(0xFF73E5D9), text = Color(0xFFFAF6FF),
        muted = Color(0xFFC5B7D8), border = Color(0xFF5F4A86),
        coverStart = Color(0xFF9E67F4), coverMiddle = Color(0xFF24B8C8),
        coverEnd = Color(0xFFEB70B8), nav = Color(0xF018102B), cornerRadiusDp = 23,
        componentLanguage = ComponentLanguage.ARTWORK, playerLayout = PlayerLayout.FULL_BLEED,
        navigationStyle = NavigationStyle.BUBBLE_BAR, artworkShape = ArtworkShape.ASYMMETRIC,
        compactDensity = false
    )
    DesignProfile.PICSART -> fallback.copy(
        backgroundTop = Color(0xFFFFF2F8), backgroundBottom = Color(0xFFF0E9FF),
        surface = Color(0xFFFFF7FB), surfaceStrong = Color(0xFFFFFFFF),
        primary = Color(0xFFE33D98), onPrimary = Color(0xFFFFFFFF),
        secondary = Color(0xFF7654D6), text = Color(0xFF292039),
        muted = Color(0xFF6E637E), border = Color(0xFFE8D7EF),
        coverStart = Color(0xFFFF5EA8), coverMiddle = Color(0xFF8B68F4),
        coverEnd = Color(0xFFFFB45E), nav = Color(0xF8FFFFFF), cornerRadiusDp = 27,
        componentLanguage = ComponentLanguage.REMIX, playerLayout = PlayerLayout.FULL_BLEED,
        navigationStyle = NavigationStyle.FLOATING_PILL, artworkShape = ArtworkShape.ASYMMETRIC,
        compactDensity = false, isLightTheme = true
    )
    DesignProfile.CODE -> fallback.copy(
        backgroundTop = Color(0xFF171A1F), backgroundBottom = Color(0xFF0D1014),
        surface = Color(0xFF1C2229), surfaceStrong = Color(0xFF252D35),
        primary = Color(0xFF75D69C), onPrimary = Color(0xFF10261A),
        secondary = Color(0xFF7DB8F3), text = Color(0xFFE5EDF4),
        muted = Color(0xFF9DAAB7), border = Color(0xFF37434F),
        coverStart = Color(0xFF4F9E79), coverMiddle = Color(0xFF3F779F),
        coverEnd = Color(0xFF1C2834), nav = Color(0xF012171D), cornerRadiusDp = 7,
        componentLanguage = ComponentLanguage.TERMINAL, playerLayout = PlayerLayout.SPLIT_DETAILS,
        navigationStyle = NavigationStyle.SQUARE_TABS, artworkShape = ArtworkShape.SQUARE,
        compactDensity = true
    )
    DesignProfile.TEST_ANDROID -> fallback.copy(
        backgroundTop = Color(0xFF1A2428), backgroundBottom = Color(0xFF0B1418),
        surface = Color(0xFF233239), surfaceStrong = Color(0xFF2C414A),
        primary = Color(0xFF80D9A8), onPrimary = Color(0xFF102C20),
        secondary = Color(0xFF86C9F4), text = Color(0xFFEAF5F7),
        muted = Color(0xFFADC3C9), border = Color(0xFF405B65),
        coverStart = Color(0xFF4E9E77), coverMiddle = Color(0xFF4A90C1),
        coverEnd = Color(0xFF263F4B), nav = Color(0xF0142329), cornerRadiusDp = 11,
        componentLanguage = ComponentLanguage.TEST_LAB, playerLayout = PlayerLayout.SPLIT_DETAILS,
        navigationStyle = NavigationStyle.COMPACT_DOCK, artworkShape = ArtworkShape.SQUARE,
        compactDensity = true
    )
    DesignProfile.MOBILE_APP_BUILDER -> fallback.copy(
        backgroundTop = Color(0xFFF3F7FF), backgroundBottom = Color(0xFFE6EEFF),
        surface = Color(0xFFF8FAFF), surfaceStrong = Color(0xFFFFFFFF),
        primary = Color(0xFF4468DB), onPrimary = Color(0xFFFFFFFF),
        secondary = Color(0xFF8A65D8), text = Color(0xFF202A42),
        muted = Color(0xFF64708B), border = Color(0xFFD5DFF2),
        coverStart = Color(0xFF4D72E6), coverMiddle = Color(0xFF6AB8E9),
        coverEnd = Color(0xFF9E7BE0), nav = Color(0xFFE4ECFB), cornerRadiusDp = 18,
        componentLanguage = ComponentLanguage.BUILDER, playerLayout = PlayerLayout.SPLIT_DETAILS,
        navigationStyle = NavigationStyle.BUBBLE_BAR, artworkShape = ArtworkShape.ROUNDED,
        compactDensity = false, isLightTheme = true
    )
    DesignProfile.RAMUS -> fallback.copy(
        backgroundTop = Color(0xFF1B1D2A), backgroundBottom = Color(0xFF0B0E18),
        surface = Color(0xFF252A3C), surfaceStrong = Color(0xFF303850),
        primary = Color(0xFFB39AFF), onPrimary = Color(0xFF21143F),
        secondary = Color(0xFF8AE0B7), text = Color(0xFFF2F2FC),
        muted = Color(0xFFB2B7CC), border = Color(0xFF4B5574),
        coverStart = Color(0xFF7664C7), coverMiddle = Color(0xFF3E8E90),
        coverEnd = Color(0xFF29334D), nav = Color(0xF0111522), cornerRadiusDp = 12,
        componentLanguage = ComponentLanguage.DEVICE_LAB, playerLayout = PlayerLayout.SPLIT_DETAILS,
        navigationStyle = NavigationStyle.COMPACT_DOCK, artworkShape = ArtworkShape.SQUARE,
        compactDensity = true
    )
    DesignProfile.GITHUB -> fallback.copy(
        backgroundTop = Color(0xFFF6F8FA), backgroundBottom = Color(0xFFEEF1F4),
        surface = Color(0xFFF8FAFC), surfaceStrong = Color(0xFFFFFFFF),
        primary = Color(0xFF0969DA), onPrimary = Color(0xFFFFFFFF),
        secondary = Color(0xFF1A7F37), text = Color(0xFF1F2328),
        muted = Color(0xFF59636E), border = Color(0xFFD0D7DE),
        coverStart = Color(0xFF0969DA), coverMiddle = Color(0xFF8250DF),
        coverEnd = Color(0xFF1A7F37), nav = Color(0xFFEAEFF4), cornerRadiusDp = 14,
        componentLanguage = ComponentLanguage.REPOSITORY, playerLayout = PlayerLayout.COMPACT_ART,
        navigationStyle = NavigationStyle.FLAT_BAR, artworkShape = ArtworkShape.SQUARE,
        compactDensity = true, isLightTheme = true
    )
    DesignProfile.FIGMA -> fallback.copy(
        backgroundTop = Color(0xFFF7F6F4), backgroundBottom = Color(0xFFEDEBE8),
        surface = Color(0xFFFAF9F7), surfaceStrong = Color(0xFFFFFFFF),
        primary = Color(0xFF8A5CF6), onPrimary = Color(0xFFFFFFFF),
        secondary = Color(0xFF0D9B8B), text = Color(0xFF24232A),
        muted = Color(0xFF696772), border = Color(0xFFE1DEE7),
        coverStart = Color(0xFFF24E1E), coverMiddle = Color(0xFF1ABCFE),
        coverEnd = Color(0xFFA259FF), nav = Color(0xF8FFFFFF), cornerRadiusDp = 13,
        componentLanguage = ComponentLanguage.FIGMA, playerLayout = PlayerLayout.SPLIT_DETAILS,
        navigationStyle = NavigationStyle.COMPACT_DOCK, artworkShape = ArtworkShape.SQUARE,
        compactDensity = true, isLightTheme = true
    )
    DesignProfile.OPENAI_PLATFORM -> fallback.copy(
        backgroundTop = Color(0xFF171A1D), backgroundBottom = Color(0xFF0B0E11),
        surface = Color(0xFF20272B), surfaceStrong = Color(0xFF2A3338),
        primary = Color(0xFF9AE6C7), onPrimary = Color(0xFF0E2B20),
        secondary = Color(0xFF9DB7CE), text = Color(0xFFF1F5F4),
        muted = Color(0xFFB4C0C1), border = Color(0xFF414E53),
        coverStart = Color(0xFF5AC4A1), coverMiddle = Color(0xFF427B8D),
        coverEnd = Color(0xFF273E48), nav = Color(0xF0131A1E), cornerRadiusDp = 14,
        componentLanguage = ComponentLanguage.AI_STUDIO, playerLayout = PlayerLayout.SPLIT_DETAILS,
        navigationStyle = NavigationStyle.FLAT_BAR, artworkShape = ArtworkShape.SQUARE,
        compactDensity = true
    )
    DesignProfile.YUMA_PLAYER -> fallback.copy(
        backgroundTop = Color(0xFF182622), backgroundBottom = Color(0xFF09110F),
        surface = Color(0xFF21332E), surfaceStrong = Color(0xFF2D4940),
        primary = Color(0xFF8EE4BF), onPrimary = Color(0xFF0A2B1D),
        secondary = Color(0xFF8CCBE8), text = Color(0xFFF2FBF6),
        muted = Color(0xFFB3C9BE), border = Color(0xFF45675A),
        coverStart = Color(0xFF368D6D), coverMiddle = Color(0xFF4B91A0),
        coverEnd = Color(0xFF263B59), nav = Color(0xF010201A), cornerRadiusDp = 26,
        componentLanguage = ComponentLanguage.YUMA, playerLayout = PlayerLayout.FULL_BLEED,
        navigationStyle = NavigationStyle.FLOATING_PILL, artworkShape = ArtworkShape.ROUNDED,
        compactDensity = false
    )
    DesignProfile.KITCHEN_PLAYER -> fallback.copy(
        backgroundTop = Color(0xFF29251D), backgroundBottom = Color(0xFF14120E),
        surface = Color(0xFF373127), surfaceStrong = Color(0xFF49402F),
        primary = Color(0xFFE3BD78), onPrimary = Color(0xFF30220A),
        secondary = Color(0xFFAFC9A2), text = Color(0xFFFFF8E9),
        muted = Color(0xFFC9BFA8), border = Color(0xFF65583F),
        coverStart = Color(0xFFB38B4E), coverMiddle = Color(0xFF6F8A65),
        coverEnd = Color(0xFF3B4E45), nav = Color(0xF01D1A14), cornerRadiusDp = 22,
        componentLanguage = ComponentLanguage.KITCHEN, playerLayout = PlayerLayout.WIDE_ART,
        navigationStyle = NavigationStyle.BUBBLE_BAR, artworkShape = ArtworkShape.ROUNDED,
        compactDensity = false
    )
    DesignProfile.CONVX -> fallback.copy(
        backgroundTop = Color(0xFF171C2B), backgroundBottom = Color(0xFF090D18),
        surface = Color(0xFF222B40), surfaceStrong = Color(0xFF303D58),
        primary = Color(0xFF9ABEFF), onPrimary = Color(0xFF102340),
        secondary = Color(0xFFB7A8F5), text = Color(0xFFF4F6FF),
        muted = Color(0xFFB4BED5), border = Color(0xFF465A7D),
        coverStart = Color(0xFF4F78B8), coverMiddle = Color(0xFF6D65A7),
        coverEnd = Color(0xFF25354F), nav = Color(0xD9101728), cornerRadiusDp = 28,
        componentLanguage = ComponentLanguage.CONVX, playerLayout = PlayerLayout.CENTER_HERO,
        navigationStyle = NavigationStyle.FLOATING_PILL, artworkShape = ArtworkShape.ASYMMETRIC,
        compactDensity = false
    )
    DesignProfile.NAMIDA -> fallback.copy(
        backgroundTop = Color(0xFF18231F), backgroundBottom = Color(0xFF09100D),
        surface = Color(0xFF23342D), surfaceStrong = Color(0xFF30483C),
        primary = Color(0xFF9CD59B), onPrimary = Color(0xFF153018),
        secondary = Color(0xFF82D5D1), text = Color(0xFFF1F8F1),
        muted = Color(0xFFB3C7B5), border = Color(0xFF476451),
        coverStart = Color(0xFF4D9364), coverMiddle = Color(0xFF3D878E),
        coverEnd = Color(0xFF263B35), nav = Color(0xF0111C16), cornerRadiusDp = 18,
        componentLanguage = ComponentLanguage.NAMIDA, playerLayout = PlayerLayout.WIDE_ART,
        navigationStyle = NavigationStyle.COMPACT_DOCK, artworkShape = ArtworkShape.ROUNDED,
        compactDensity = true
    )
    DesignProfile.SIMPLE_MUSIC -> fallback.copy(
        backgroundTop = Color(0xFF202521), backgroundBottom = Color(0xFF111512),
        surface = Color(0xFF2A322C), surfaceStrong = Color(0xFF354139),
        primary = Color(0xFFB7D6C1), onPrimary = Color(0xFF183222),
        secondary = Color(0xFF9DBCAF), text = Color(0xFFF1F6F2),
        muted = Color(0xFFB5C0B8), border = Color(0xFF4B5B50),
        coverStart = Color(0xFF638D70), coverMiddle = Color(0xFF4C766A),
        coverEnd = Color(0xFF293E35), nav = Color(0xF0171E19), cornerRadiusDp = 14,
        componentLanguage = ComponentLanguage.SIMPLE_MUSIC, playerLayout = PlayerLayout.COMPACT_ART,
        navigationStyle = NavigationStyle.FLAT_BAR, artworkShape = ArtworkShape.SQUARE,
        compactDensity = true
    )
    DesignProfile.MUSIC -> fallback.copy(
        backgroundTop = Color(0xFF20252C), backgroundBottom = Color(0xFF10141A),
        surface = Color(0xFF2B333D), surfaceStrong = Color(0xFF394451),
        primary = Color(0xFFA8C7FA), onPrimary = Color(0xFF1B304E),
        secondary = Color(0xFFC0D1E8), text = Color(0xFFF2F6FC),
        muted = Color(0xFFB7C3D3), border = Color(0xFF4C5C70),
        coverStart = Color(0xFF537FAE), coverMiddle = Color(0xFF658FA3),
        coverEnd = Color(0xFF334C67), nav = Color(0xF0182029), cornerRadiusDp = 20,
        componentLanguage = ComponentLanguage.ANDROID_MUSIC, playerLayout = PlayerLayout.CENTER_HERO,
        navigationStyle = NavigationStyle.FLAT_BAR, artworkShape = ArtworkShape.ROUNDED,
        compactDensity = false
    )
    DesignProfile.RAAZI_MP -> fallback.copy(
        backgroundTop = Color(0xFF282019), backgroundBottom = Color(0xFF120E0B),
        surface = Color(0xFF392C22), surfaceStrong = Color(0xFF4A3829),
        primary = Color(0xFFE6A96E), onPrimary = Color(0xFF3B200D),
        secondary = Color(0xFFD8C19D), text = Color(0xFFFFF6EC),
        muted = Color(0xFFCDB9A7), border = Color(0xFF654A34),
        coverStart = Color(0xFFB56E3D), coverMiddle = Color(0xFF8F6750),
        coverEnd = Color(0xFF3B2A25), nav = Color(0xF01B140F), cornerRadiusDp = 17,
        componentLanguage = ComponentLanguage.RAAZI, playerLayout = PlayerLayout.CENTER_HERO,
        navigationStyle = NavigationStyle.COMPACT_DOCK, artworkShape = ArtworkShape.ROUNDED,
        compactDensity = true
    )
    DesignProfile.NOTE -> fallback.copy(
        backgroundTop = Color(0xFFF6F4EE), backgroundBottom = Color(0xFFEAE7DD),
        surface = Color(0xFFFAF9F4), surfaceStrong = Color(0xFFFFFFFF),
        primary = Color(0xFF6B806C), onPrimary = Color(0xFFFFFFFF),
        secondary = Color(0xFFB28A57), text = Color(0xFF2B302C),
        muted = Color(0xFF696F68), border = Color(0xFFDAD8CE),
        coverStart = Color(0xFF849C81), coverMiddle = Color(0xFFC5A779),
        coverEnd = Color(0xFF596F68), nav = Color(0xFFE5E4DA), cornerRadiusDp = 16,
        componentLanguage = ComponentLanguage.NOTE, playerLayout = PlayerLayout.WIDE_ART,
        navigationStyle = NavigationStyle.FLAT_BAR, artworkShape = ArtworkShape.ROUNDED,
        compactDensity = false, isLightTheme = true
    )
    DesignProfile.PRONOTE -> fallback.copy(
        backgroundTop = Color(0xFFF4F6FB), backgroundBottom = Color(0xFFE9EDF6),
        surface = Color(0xFFF9FAFD), surfaceStrong = Color(0xFFFFFFFF),
        primary = Color(0xFF5D6FC5), onPrimary = Color(0xFFFFFFFF),
        secondary = Color(0xFF3F8F85), text = Color(0xFF20283B),
        muted = Color(0xFF657087), border = Color(0xFFD8DFEC),
        coverStart = Color(0xFF687ED4), coverMiddle = Color(0xFF54A99C),
        coverEnd = Color(0xFF46527C), nav = Color(0xFFE5EAF5), cornerRadiusDp = 16,
        componentLanguage = ComponentLanguage.PRONOTE, playerLayout = PlayerLayout.SPLIT_DETAILS,
        navigationStyle = NavigationStyle.BUBBLE_BAR, artworkShape = ArtworkShape.SQUARE,
        compactDensity = true, isLightTheme = true
    )
    DesignProfile.CLEAN_ROM -> fallback.copy(
        backgroundTop = Color(0xFF1C2128), backgroundBottom = Color(0xFF11161C),
        surface = Color(0xFF252D36), surfaceStrong = Color(0xFF303A45),
        primary = Color(0xFFB3C8E2), onPrimary = Color(0xFF1D2C3D),
        secondary = Color(0xFF9CCAB8), text = Color(0xFFF1F5F9),
        muted = Color(0xFFB6C2CE), border = Color(0xFF465463),
        coverStart = Color(0xFF5F7B9A), coverMiddle = Color(0xFF5B9A8A),
        coverEnd = Color(0xFF3D526D), nav = Color(0xF0171D24), cornerRadiusDp = 24,
        componentLanguage = ComponentLanguage.AOSP, playerLayout = PlayerLayout.CENTER_HERO,
        navigationStyle = NavigationStyle.FLAT_BAR, artworkShape = ArtworkShape.ROUNDED,
        compactDensity = false
    )
    DesignProfile.BLAZIFY -> fallback.copy(
        backgroundTop = Color(0xFF111D34), backgroundBottom = Color(0xFF080E1B),
        surface = Color(0xFF1C2C49), surfaceStrong = Color(0xFF263D60),
        primary = Color(0xFF73B4FF), onPrimary = Color(0xFF082747),
        secondary = Color(0xFF8DE1E2), text = Color(0xFFF0F7FF),
        muted = Color(0xFFB0C4DC), border = Color(0xFF3E5D83),
        coverStart = Color(0xFF2878D0), coverMiddle = Color(0xFF3E9FAF),
        coverEnd = Color(0xFF342C70), nav = Color(0xF00D1729), cornerRadiusDp = 20,
        componentLanguage = ComponentLanguage.DASHBOARD, playerLayout = PlayerLayout.FULL_BLEED,
        navigationStyle = NavigationStyle.FLOATING_PILL, artworkShape = ArtworkShape.ROUNDED,
        compactDensity = false
    )
    DesignProfile.STASH -> fallback.copy(
        backgroundTop = Color(0xFF201B2B), backgroundBottom = Color(0xFF100D17),
        surface = Color(0xFF2D263B), surfaceStrong = Color(0xFF3A3150),
        primary = Color(0xFFC2A2FF), onPrimary = Color(0xFF2B1748),
        secondary = Color(0xFF8BD8CC), text = Color(0xFFF7F2FC),
        muted = Color(0xFFC3B9D0), border = Color(0xFF594B70),
        coverStart = Color(0xFF8361B2), coverMiddle = Color(0xFF4F7D83),
        coverEnd = Color(0xFF30223F), nav = Color(0xF0181222), cornerRadiusDp = 25,
        componentLanguage = ComponentLanguage.PLUM, playerLayout = PlayerLayout.SPLIT_DETAILS,
        navigationStyle = NavigationStyle.BUBBLE_BAR, artworkShape = ArtworkShape.ASYMMETRIC,
        compactDensity = false
    )
    DesignProfile.YMA -> fallback.copy(
        backgroundTop = Color(0xFF23231E), backgroundBottom = Color(0xFF11120F),
        surface = Color(0xFF303128), surfaceStrong = Color(0xFF414231),
        primary = Color(0xFFE6D27B), onPrimary = Color(0xFF332A08),
        secondary = Color(0xFFAFC9A2), text = Color(0xFFF8F7ED),
        muted = Color(0xFFC7C5B0), border = Color(0xFF5D6048),
        coverStart = Color(0xFF9C8C45), coverMiddle = Color(0xFF697D5D),
        coverEnd = Color(0xFF353C2A), nav = Color(0xF01B1C14), cornerRadiusDp = 17,
        componentLanguage = ComponentLanguage.MATERIAL, playerLayout = PlayerLayout.CENTER_HERO,
        navigationStyle = NavigationStyle.FLAT_BAR, artworkShape = ArtworkShape.ROUNDED,
        compactDensity = true
    )
    DesignProfile.SPOTUI -> fallback.copy(
        backgroundTop = Color(0xFF12241A), backgroundBottom = Color(0xFF08110C),
        surface = Color(0xFF1B3022), surfaceStrong = Color(0xFF27452F),
        primary = Color(0xFF9DDC79), onPrimary = Color(0xFF14280B),
        secondary = Color(0xFFB6D5A0), text = Color(0xFFF1F8EC),
        muted = Color(0xFFB7C7AE), border = Color(0xFF405F43),
        coverStart = Color(0xFF508C4B), coverMiddle = Color(0xFF577F6D),
        coverEnd = Color(0xFF1E3828), nav = Color(0xF00F1C13), cornerRadiusDp = 18,
        componentLanguage = ComponentLanguage.PLAYLIST, playerLayout = PlayerLayout.COMPACT_ART,
        navigationStyle = NavigationStyle.COMPACT_DOCK, artworkShape = ArtworkShape.ROUNDED,
        compactDensity = true
    )
    DesignProfile.MUSIFY -> fallback.copy(
        backgroundTop = Color(0xFF221A36), backgroundBottom = Color(0xFF100C1D),
        surface = Color(0xFF302448), surfaceStrong = Color(0xFF40305E),
        primary = Color(0xFFB49AFF), onPrimary = Color(0xFF2A174D),
        secondary = Color(0xFF82D8E4), text = Color(0xFFF8F4FF),
        muted = Color(0xFFC4B9D9), border = Color(0xFF5B4A7C),
        coverStart = Color(0xFF805BD0), coverMiddle = Color(0xFF3C9AB0),
        coverEnd = Color(0xFFB86AAB), nav = Color(0xF019122A), cornerRadiusDp = 26,
        componentLanguage = ComponentLanguage.POSTER, playerLayout = PlayerLayout.FULL_BLEED,
        navigationStyle = NavigationStyle.BUBBLE_BAR, artworkShape = ArtworkShape.ASYMMETRIC,
        compactDensity = false
    )
    DesignProfile.MUSICPS26 -> fallback.copy(
        backgroundTop = Color(0xFF151D29), backgroundBottom = Color(0xFF090F19),
        surface = Color(0xFF202C3B), surfaceStrong = Color(0xFF2B3B50),
        primary = Color(0xFF86BFFF), onPrimary = Color(0xFF102B48),
        secondary = Color(0xFF9AD8DF), text = Color(0xFFF0F6FC),
        muted = Color(0xFFB1C0D1), border = Color(0xFF415B78),
        coverStart = Color(0xFF3F74AB), coverMiddle = Color(0xFF398E9B),
        coverEnd = Color(0xFF202F50), nav = Color(0xF0111A27), cornerRadiusDp = 12,
        componentLanguage = ComponentLanguage.GEOMETRIC, playerLayout = PlayerLayout.COMPACT_ART,
        navigationStyle = NavigationStyle.SQUARE_TABS, artworkShape = ArtworkShape.SQUARE,
        compactDensity = true
    )
    DesignProfile.LYRA -> fallback.copy(
        backgroundTop = Color(0xFF252138), backgroundBottom = Color(0xFF100F20),
        surface = Color(0xFF332E4A), surfaceStrong = Color(0xFF413B5E),
        primary = Color(0xFFD0B8FF), onPrimary = Color(0xFF2C1B4C),
        secondary = Color(0xFF9AD8E1), text = Color(0xFFF6F3FF),
        muted = Color(0xFFC4BDD7), border = Color(0xFF5E557A),
        coverStart = Color(0xFF896CC5), coverMiddle = Color(0xFF4D9BA7),
        coverEnd = Color(0xFF39345A), nav = Color(0xF01B1830), cornerRadiusDp = 25,
        componentLanguage = ComponentLanguage.VOICE, playerLayout = PlayerLayout.WIDE_ART,
        navigationStyle = NavigationStyle.FLOATING_PILL, artworkShape = ArtworkShape.CIRCLE,
        compactDensity = false
    )
}

private fun parseHexColor(value: String): Color? = runCatching {
    val normalized = value.trim().removePrefix("#")
    require(normalized.length == 6 || normalized.length == 8)
    Color(android.graphics.Color.parseColor("#$normalized"))
}.getOrNull()

private fun applyCustomPalette(
    base: GlitchPalette,
    primaryHex: String,
    backgroundHex: String,
    surfaceHex: String,
    customCornerRadiusDp: Int
): GlitchPalette {
    val primary = parseHexColor(primaryHex) ?: base.primary
    val background = parseHexColor(backgroundHex)
    val surface = parseHexColor(surfaceHex)
    return base.copy(
        backgroundTop = background ?: base.backgroundTop,
        backgroundBottom = background?.copy(red = background.red * 0.55f, green = background.green * 0.55f, blue = background.blue * 0.55f) ?: base.backgroundBottom,
        primary = primary,
        coverStart = primary.copy(alpha = 0.88f),
        surface = surface?.copy(alpha = 0.76f) ?: base.surface,
        surfaceStrong = surface ?: base.surfaceStrong,
        cornerRadiusDp = if (customCornerRadiusDp in 1..36) customCornerRadiusDp else base.cornerRadiusDp
    )
}

private fun applyLayoutOverrides(
    base: GlitchPalette,
    navigation: NavigationStyle,
    player: PlayerLayout,
    artwork: ArtworkShape,
    density: DensityChoice
): GlitchPalette = base.copy(
    navigationStyle = if (navigation == NavigationStyle.AUTO) base.navigationStyle else navigation,
    playerLayout = if (player == PlayerLayout.AUTO) base.playerLayout else player,
    artworkShape = if (artwork == ArtworkShape.AUTO) base.artworkShape else artwork,
    compactDensity = when (density) {
        DensityChoice.AUTO -> base.compactDensity
        DensityChoice.COMPACT -> true
        DensityChoice.COMFORTABLE -> false
    }
)

private fun applyDesignTokens(
    base: GlitchPalette,
    accent: AccentChoice,
    surfaceTreatment: SurfaceTreatment,
    customPrimaryHex: String,
    customBackgroundHex: String,
    customSurfaceHex: String,
    customCornerRadiusDp: Int
): GlitchPalette {
    val surfaces = when (surfaceTreatment) {
        SurfaceTreatment.GLASS -> if (base.isLightTheme) {
            Triple(
                Color.White.copy(alpha = 0.72f),
                Color.White.copy(alpha = 0.94f),
                Color.Black.copy(alpha = 0.09f)
            )
        } else {
            Triple(
                Color.White.copy(alpha = 0.075f),
                Color.White.copy(alpha = 0.15f),
                Color.White.copy(alpha = 0.23f)
            )
        }
        SurfaceTreatment.SOFT -> if (base.isLightTheme) {
            Triple(
                base.surface.copy(alpha = 0.90f),
                base.surfaceStrong.copy(alpha = 0.98f),
                base.border.copy(alpha = 0.90f)
            )
        } else {
            Triple(
                base.surfaceStrong.copy(alpha = 0.62f),
                base.surfaceStrong.copy(alpha = 0.84f),
                base.border.copy(alpha = 0.65f)
            )
        }
        SurfaceTreatment.SOLID -> Triple(
            base.surfaceStrong.copy(alpha = 0.96f),
            base.surfaceStrong,
            base.border.copy(alpha = 0.95f)
        )
    }
    val resolvedPrimary = if (accent == AccentChoice.AUTO) base.primary else accent.primary
    val resolvedSecondary = if (accent == AccentChoice.AUTO) base.secondary else accent.secondary
    return base.copy(
        primary = resolvedPrimary,
        secondary = resolvedSecondary,
        surface = surfaces.first,
        surfaceStrong = surfaces.second,
        border = surfaces.third,
        coverStart = resolvedPrimary.copy(alpha = 0.82f),
        coverMiddle = resolvedSecondary.copy(alpha = 0.72f)
    ).let { applyCustomPalette(it, customPrimaryHex, customBackgroundHex, customSurfaceHex, customCornerRadiusDp) }
}

private val LocalEnergySaver = androidx.compose.runtime.staticCompositionLocalOf { true }

private enum class AppTab(val title: String) {
    HOME("Главная"),
    NOW_PLAYING("Сейчас играет"),
    SEARCH("Поиск"),
    LIBRARY("Медиатека"),
    ONLINE("Онлайн"),
    SETTINGS("Настройки")
}

class MainActivity : ComponentActivity() {
    private val activityScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var preferencesStore: GlitchikPreferences
    private lateinit var trackDao: com.glitchik.app.data.TrackDao
    private val controllerState = mutableStateOf<MediaController?>(null)
    private val queueState = mutableStateOf<List<TrackEntry>>(emptyList())
    private val isScanningState = mutableStateOf(false)
    private val scanStatusState = mutableStateOf("")
    private val visualPresetState = mutableStateOf(VisualPreset.LIQUID_GLASS)
    private val accentChoiceState = mutableStateOf(AccentChoice.AUTO)
    private val surfaceTreatmentState = mutableStateOf(SurfaceTreatment.GLASS)
    private val designProfileState = mutableStateOf(DesignProfile.GLITCHIK)
    private val customPrimaryHexState = mutableStateOf("")
    private val customBackgroundHexState = mutableStateOf("")
    private val customSurfaceHexState = mutableStateOf("")
    private val customCornerRadiusDpState = mutableIntStateOf(0)
    private val navigationOverrideState = mutableStateOf(NavigationStyle.AUTO)
    private val playerLayoutOverrideState = mutableStateOf(PlayerLayout.AUTO)
    private val artworkOverrideState = mutableStateOf(ArtworkShape.AUTO)
    private val densityOverrideState = mutableStateOf(DensityChoice.AUTO)
    private val playerEngineOverrideState = mutableStateOf(ComponentEngineOverride.AUTO)
    private val miniPlayerEngineOverrideState = mutableStateOf(ComponentEngineOverride.AUTO)
    private val navigationEngineOverrideState = mutableStateOf(ComponentEngineOverride.AUTO)
    private val panelsEngineOverrideState = mutableStateOf(ComponentEngineOverride.AUTO)
    private val miniPlayerPositionState = mutableStateOf(MiniPlayerPosition.BOTTOM)
    private val energySaverState = mutableStateOf(true)
    private val keepScreenOnState = mutableStateOf(false)
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var pendingTracks: List<TrackEntry> = emptyList()
    private var mascotTts: TextToSpeech? = null
    private val openAudio = registerForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) addTracks(uris.map(::trackFromUri))
    }

    private val requestAudioPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) scanDeviceLibrary()
        else Toast.makeText(this, "Без доступа к аудиофайлам сканирование невозможно", Toast.LENGTH_LONG).show()
    }

    private val createThemeDocument = registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        uri?.let(::exportAppearance)
    }

    private val openThemeDocument = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let(::importAppearance)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        preferencesStore = GlitchikPreferences(applicationContext)
        trackDao = GlitchikDatabase.getInstance(applicationContext).trackDao()

        // DataStore performs a one-time migration from the old SharedPreferences file.
        activityScope.launch {
            preferencesStore.appearance.collect { saved ->
                visualPresetState.value = VisualPreset.entries.firstOrNull { it.name == saved.visualPreset }
                    ?: VisualPreset.LIQUID_GLASS
                accentChoiceState.value = AccentChoice.entries.firstOrNull { it.name == saved.accentChoice }
                    ?: AccentChoice.AUTO
                surfaceTreatmentState.value = SurfaceTreatment.entries.firstOrNull { it.name == saved.surfaceTreatment }
                    ?: SurfaceTreatment.GLASS
                designProfileState.value = DesignProfile.entries.firstOrNull { it.name == saved.designProfile }
                    ?: DesignProfile.GLITCHIK
                customPrimaryHexState.value = saved.customPrimaryHex
                customBackgroundHexState.value = saved.customBackgroundHex
                customSurfaceHexState.value = saved.customSurfaceHex
                customCornerRadiusDpState.intValue = saved.customCornerRadiusDp
                navigationOverrideState.value = NavigationStyle.entries.firstOrNull { it.name == saved.navigationStyleOverride } ?: NavigationStyle.AUTO
                playerLayoutOverrideState.value = PlayerLayout.entries.firstOrNull { it.name == saved.playerLayoutOverride } ?: PlayerLayout.AUTO
                artworkOverrideState.value = ArtworkShape.entries.firstOrNull { it.name == saved.artworkShapeOverride } ?: ArtworkShape.AUTO
                densityOverrideState.value = DensityChoice.entries.firstOrNull { it.name == saved.densityOverride } ?: DensityChoice.AUTO
                playerEngineOverrideState.value = ComponentEngineOverride.entries.firstOrNull { it.name == saved.playerEngineOverride } ?: ComponentEngineOverride.AUTO
                miniPlayerEngineOverrideState.value = ComponentEngineOverride.entries.firstOrNull { it.name == saved.miniPlayerEngineOverride } ?: ComponentEngineOverride.AUTO
                navigationEngineOverrideState.value = ComponentEngineOverride.entries.firstOrNull { it.name == saved.navigationEngineOverride } ?: ComponentEngineOverride.AUTO
                panelsEngineOverrideState.value = ComponentEngineOverride.entries.firstOrNull { it.name == saved.panelsEngineOverride } ?: ComponentEngineOverride.AUTO
                miniPlayerPositionState.value = MiniPlayerPosition.entries.firstOrNull { it.name == saved.miniPlayerPosition } ?: MiniPlayerPosition.BOTTOM
                energySaverState.value = saved.energySaver
                keepScreenOnState.value = saved.keepScreenOn
                applyKeepScreenOn(saved.keepScreenOn)
            }
        }

        setContent {
            GlitchikApp(
                player = controllerState.value,
                queue = queueState.value,
                isScanning = isScanningState.value,
                scanStatus = scanStatusState.value,
                visualPreset = visualPresetState.value,
                accentChoice = accentChoiceState.value,
                surfaceTreatment = surfaceTreatmentState.value,
                designProfile = designProfileState.value,
                customPrimaryHex = customPrimaryHexState.value,
                customBackgroundHex = customBackgroundHexState.value,
                customSurfaceHex = customSurfaceHexState.value,
                customCornerRadiusDp = customCornerRadiusDpState.intValue,
                navigationOverride = navigationOverrideState.value,
                playerLayoutOverride = playerLayoutOverrideState.value,
                artworkOverride = artworkOverrideState.value,
                densityOverride = densityOverrideState.value,
                playerEngineOverride = playerEngineOverrideState.value,
                miniPlayerEngineOverride = miniPlayerEngineOverrideState.value,
                navigationEngineOverride = navigationEngineOverrideState.value,
                panelsEngineOverride = panelsEngineOverrideState.value,
                miniPlayerPosition = miniPlayerPositionState.value,
                energySaver = energySaverState.value,
                keepScreenOn = keepScreenOnState.value,
                onKeepScreenOnChange = ::saveKeepScreenOn,
                onLayoutOverridesChange = ::saveLayoutOverrides,
                onComponentEngineOverridesChange = ::saveComponentEngineOverrides,
                onMiniPlayerPositionChange = ::saveMiniPlayerPosition,
                onEnergySaverChange = ::saveEnergySaver,
                onOpenSpotify = ::openSpotifyOfficial,
                onShareTrack = ::shareTrack,
                onSetSleepTimer = ::setSleepTimer,
                onOpenExternalService = ::openExternalService,
                onPlayStreamUrl = ::playAuthorizedStream,
                onVisualPresetChange = ::saveVisualPreset,
                onAccentChoiceChange = ::saveAccentChoice,
                onSurfaceTreatmentChange = ::saveSurfaceTreatment,
                onDesignProfileChange = ::saveDesignProfile,
                onCustomPaletteChange = ::saveCustomPalette,
                onExportTheme = { createThemeDocument.launch("Glitchik-theme.json") },
                onImportTheme = { openThemeDocument.launch(arrayOf("application/json", "text/json")) },
                onPickAudio = { openAudio.launch(arrayOf("audio/*")) },
                onPlayQueueItem = ::playQueueItem,
                onAddAudio = { openAudio.launch(arrayOf("audio/*")) },
                onScanLibrary = ::requestLibraryScan,
                onClearQueue = ::clearQueue,
                onOpenYoutubeSearch = ::openYoutubeSearch,
                onPlayArchiveAudio = ::playArchiveAudio,
                onOpenArchiveVideo = ::openArchiveVideo,
                onDownloadArchiveMedia = ::queueArchiveDownload,
                onOpenYoutubeTimestamp = ::openExternalService,
                onMascotSpeak = ::speakMascot
            )
        }
    }

    override fun onStart() {
        super.onStart()
        connectController()
    }

    override fun onDestroy() {
        activityScope.cancel()
        mascotTts?.stop()
        mascotTts?.shutdown()
        mascotTts = null
        super.onDestroy()
    }

    private fun exportAppearance(uri: Uri) {
        val json = JSONObject()
            .put("format", "glitchik-theme")
            .put("version", 1)
            .put("visualPreset", visualPresetState.value.name)
            .put("designProfile", designProfileState.value.name)
            .put("accentChoice", accentChoiceState.value.name)
            .put("surfaceTreatment", surfaceTreatmentState.value.name)
            .put("customPrimaryHex", customPrimaryHexState.value)
            .put("customBackgroundHex", customBackgroundHexState.value)
            .put("customSurfaceHex", customSurfaceHexState.value)
            .put("customCornerRadiusDp", customCornerRadiusDpState.intValue)
            .put("navigationStyleOverride", navigationOverrideState.value.name)
            .put("playerLayoutOverride", playerLayoutOverrideState.value.name)
            .put("artworkShapeOverride", artworkOverrideState.value.name)
            .put("densityOverride", densityOverrideState.value.name)
            .put("playerEngineOverride", playerEngineOverrideState.value.name)
            .put("miniPlayerEngineOverride", miniPlayerEngineOverrideState.value.name)
            .put("navigationEngineOverride", navigationEngineOverrideState.value.name)
            .put("panelsEngineOverride", panelsEngineOverrideState.value.name)
            .put("miniPlayerPosition", miniPlayerPositionState.value.name)
            .put("energySaver", energySaverState.value)

        runCatching {
            val output = contentResolver.openOutputStream(uri)
                ?: error("Не удалось открыть файл для записи")
            output.bufferedWriter(Charsets.UTF_8).use { it.write(json.toString(2)) }
        }.onSuccess {
            Toast.makeText(this, "Тема Glitchik экспортирована", Toast.LENGTH_LONG).show()
        }.onFailure {
            Toast.makeText(this, "Не удалось сохранить тему: ${it.localizedMessage ?: "ошибка"}", Toast.LENGTH_LONG).show()
        }
    }

    private fun importAppearance(uri: Uri) {
        runCatching {
            val input = contentResolver.openInputStream(uri)
                ?: error("Не удалось открыть файл")
            val raw = input.bufferedReader(Charsets.UTF_8).use { it.readText() }
            require(raw.length <= 32_768) { "Файл темы слишком большой" }
            val json = JSONObject(raw)
            require(json.optString("format") == "glitchik-theme") { "Это не файл темы Glitchik" }
            require(json.optInt("version", 0) == 1) { "Версия файла темы не поддерживается" }

            val preset = VisualPreset.entries.firstOrNull { it.name == json.optString("visualPreset") }
                ?: error("Неизвестный движок оформления")
            val profile = DesignProfile.entries.firstOrNull { it.name == json.optString("designProfile") }
                ?: error("Неизвестный стиль")
            val accent = AccentChoice.entries.firstOrNull { it.name == json.optString("accentChoice") }
                ?: error("Неизвестный акцент")
            val surface = SurfaceTreatment.entries.firstOrNull { it.name == json.optString("surfaceTreatment") }
                ?: error("Неизвестный материал поверхности")
            val primary = json.optString("customPrimaryHex", "")
            val background = json.optString("customBackgroundHex", "")
            val panel = json.optString("customSurfaceHex", "")
            val cornerRadius = json.optInt("customCornerRadiusDp", 0)
            require(cornerRadius == 0 || cornerRadius in 1..36) { "Некорректный радиус углов" }
            val navigationOverride = NavigationStyle.entries.firstOrNull { it.name == json.optString("navigationStyleOverride", "AUTO") } ?: error("Неизвестная навигация")
            val playerOverride = PlayerLayout.entries.firstOrNull { it.name == json.optString("playerLayoutOverride", "AUTO") } ?: error("Неизвестный плеер")
            val artworkOverride = ArtworkShape.entries.firstOrNull { it.name == json.optString("artworkShapeOverride", "AUTO") } ?: error("Неизвестная форма обложки")
            val densityOverride = DensityChoice.entries.firstOrNull { it.name == json.optString("densityOverride", "AUTO") } ?: error("Неизвестная плотность")
            val playerEngineOverride = ComponentEngineOverride.entries.firstOrNull { it.name == json.optString("playerEngineOverride", "AUTO") } ?: error("Неизвестный движок плеера")
            val miniPlayerEngineOverride = ComponentEngineOverride.entries.firstOrNull { it.name == json.optString("miniPlayerEngineOverride", "AUTO") } ?: error("Неизвестный движок мини-плеера")
            val navigationEngineOverride = ComponentEngineOverride.entries.firstOrNull { it.name == json.optString("navigationEngineOverride", "AUTO") } ?: error("Неизвестный движок навигации")
            val panelsEngineOverride = ComponentEngineOverride.entries.firstOrNull { it.name == json.optString("panelsEngineOverride", "AUTO") } ?: error("Неизвестный движок панелей")
            val miniPlayerPosition = MiniPlayerPosition.entries.firstOrNull { it.name == json.optString("miniPlayerPosition", "BOTTOM") } ?: error("Неизвестная позиция мини-плеера")
            val energySaver = json.optBoolean("energySaver", true)
            require(primary.isBlank() || parseHexColor(primary) != null) { "Некорректный HEX акцента" }
            require(background.isBlank() || parseHexColor(background) != null) { "Некорректный HEX фона" }
            require(panel.isBlank() || parseHexColor(panel) != null) { "Некорректный HEX панелей" }

            visualPresetState.value = preset
            designProfileState.value = profile
            accentChoiceState.value = accent
            surfaceTreatmentState.value = surface
            customPrimaryHexState.value = primary
            customBackgroundHexState.value = background
            customSurfaceHexState.value = panel
            customCornerRadiusDpState.intValue = cornerRadius
            navigationOverrideState.value = navigationOverride
            playerLayoutOverrideState.value = playerOverride
            artworkOverrideState.value = artworkOverride
            densityOverrideState.value = densityOverride
            playerEngineOverrideState.value = playerEngineOverride
            miniPlayerEngineOverrideState.value = miniPlayerEngineOverride
            navigationEngineOverrideState.value = navigationEngineOverride
            panelsEngineOverrideState.value = panelsEngineOverride
            miniPlayerPositionState.value = miniPlayerPosition
            energySaverState.value = energySaver
            activityScope.launch {
                preferencesStore.setAppearance(
                    visualPreset = preset.name,
                    designProfile = profile.name,
                    accentChoice = accent.name,
                    surfaceTreatment = surface.name,
                    customPrimaryHex = primary,
                    customBackgroundHex = background,
                    customSurfaceHex = panel,
                    customCornerRadiusDp = cornerRadius,
                    navigationStyleOverride = navigationOverride.name,
                    playerLayoutOverride = playerOverride.name,
                    artworkShapeOverride = artworkOverride.name,
                    densityOverride = densityOverride.name,
                    energySaver = energySaver
                )
                preferencesStore.setComponentEngineOverrides(
                    playerEngineOverride.name,
                    miniPlayerEngineOverride.name,
                    navigationEngineOverride.name,
                    panelsEngineOverride.name
                )
                preferencesStore.setMiniPlayerPosition(miniPlayerPosition.name)
            }
        }.onSuccess {
            Toast.makeText(this, "Тема импортирована и применена", Toast.LENGTH_LONG).show()
        }.onFailure {
            Toast.makeText(this, "Не удалось импортировать тему: ${it.localizedMessage ?: "ошибка"}", Toast.LENGTH_LONG).show()
        }
    }

    private var blobbyLineIndex = 0

    private fun speakMascot() {
        val lines = listOf(
            "Привет! Я Блобби. Что сегодня слушаем?",
            "Эй, я тут вообще-то тоже участвую! Выбирай трек.",
            "Хмф! Опять без меня выбрали музыку. Ладно, включай.",
            "О, музыка! Теперь я доволен. Почти.",
            "Так-так, а где моя любимая песня? Поищем?",
            "Я не капризничаю. Я просто очень избирательный комочек!"
        )
        val line = lines[blobbyLineIndex % lines.size]
        blobbyLineIndex += 1

        fun say(tts: TextToSpeech) {
            tts.language = Locale("ru", "RU")
            tts.setPitch(1.56f)
            tts.setSpeechRate(1.00f)
            tts.speak(line, TextToSpeech.QUEUE_FLUSH, null, "blobby-line-${blobbyLineIndex}")
        }

        val existing = mascotTts
        if (existing != null) {
            say(existing)
            return
        }

        mascotTts = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) {
                mascotTts?.let(::say)
            } else {
                Toast.makeText(this, "На устройстве не удалось запустить голосовой движок", Toast.LENGTH_SHORT).show()
            }
        }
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

    private fun saveVisualPreset(preset: VisualPreset) {
        visualPresetState.value = preset
        activityScope.launch { preferencesStore.setVisualPreset(preset.name) }
    }

    private fun saveAccentChoice(choice: AccentChoice) {
        accentChoiceState.value = choice
        activityScope.launch { preferencesStore.setAccentChoice(choice.name) }
    }

    private fun saveSurfaceTreatment(treatment: SurfaceTreatment) {
        surfaceTreatmentState.value = treatment
        activityScope.launch { preferencesStore.setSurfaceTreatment(treatment.name) }
    }

    private fun saveDesignProfile(profile: DesignProfile) {
        designProfileState.value = profile
        activityScope.launch { preferencesStore.setDesignProfile(profile.name) }
    }

    private fun saveCustomPalette(primary: String, background: String, surface: String, cornerRadiusDp: Int) {
        customPrimaryHexState.value = primary
        customBackgroundHexState.value = background
        customSurfaceHexState.value = surface
        customCornerRadiusDpState.intValue = cornerRadiusDp.coerceIn(0, 36)
        activityScope.launch { preferencesStore.setCustomPalette(primary, background, surface, cornerRadiusDp.coerceIn(0, 36)) }
    }

    private fun saveLayoutOverrides(navigation: NavigationStyle, player: PlayerLayout, artwork: ArtworkShape, density: DensityChoice) {
        navigationOverrideState.value = navigation
        playerLayoutOverrideState.value = player
        artworkOverrideState.value = artwork
        densityOverrideState.value = density
        activityScope.launch {
            preferencesStore.setLayoutOverrides(navigation.name, player.name, artwork.name, density.name)
        }
    }

    private fun saveComponentEngineOverrides(
        player: ComponentEngineOverride,
        miniPlayer: ComponentEngineOverride,
        navigation: ComponentEngineOverride,
        panels: ComponentEngineOverride
    ) {
        playerEngineOverrideState.value = player
        miniPlayerEngineOverrideState.value = miniPlayer
        navigationEngineOverrideState.value = navigation
        panelsEngineOverrideState.value = panels
        activityScope.launch {
            preferencesStore.setComponentEngineOverrides(player.name, miniPlayer.name, navigation.name, panels.name)
        }
    }

    private fun saveMiniPlayerPosition(position: MiniPlayerPosition) {
        miniPlayerPositionState.value = position
        activityScope.launch { preferencesStore.setMiniPlayerPosition(position.name) }
    }

    private fun saveEnergySaver(enabled: Boolean) {
        energySaverState.value = enabled
        activityScope.launch { preferencesStore.setEnergySaver(enabled) }
    }
    private fun saveKeepScreenOn(enabled: Boolean) {
        keepScreenOnState.value = enabled
        activityScope.launch { preferencesStore.setKeepScreenOn(enabled) }
        applyKeepScreenOn(enabled)
    }
    private fun applyKeepScreenOn(enabled: Boolean) {
        if (enabled) window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        else window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    private fun openSpotifyOfficial() = openExternalService("https://open.spotify.com/")

    private fun shareTrack(title: String, artist: String) {
        val safeTitle = title.trim().take(180)
        val safeArtist = artist.trim().take(180)
        if (safeTitle.isBlank()) {
            Toast.makeText(this, "Сейчас нечего отправлять", Toast.LENGTH_SHORT).show()
            return
        }
        val shareText = buildString {
            append("Слушаю: ")
            append(safeTitle)
            if (safeArtist.isNotBlank()) {
                append(" — ")
                append(safeArtist)
            }
            append("\nВ Glitchik")
        }
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        runCatching { startActivity(Intent.createChooser(sendIntent, "Поделиться треком")) }
            .onFailure { Toast.makeText(this, "Не удалось открыть меню отправки", Toast.LENGTH_SHORT).show() }
    }

    private fun setSleepTimer(minutes: Int) {
        val safeMinutes = if (minutes <= 0) 0 else minutes.coerceIn(1, 240)
        val timerIntent = Intent(this, PlaybackService::class.java).apply {
            action = PlaybackService.ACTION_SET_SLEEP_TIMER
            putExtra(PlaybackService.EXTRA_SLEEP_TIMER_MINUTES, safeMinutes)
        }
        runCatching { startService(timerIntent) }
            .onSuccess {
                val message = if (safeMinutes == 0) {
                    "Таймер сна отключён"
                } else {
                    "Музыка остановится через $safeMinutes мин."
                }
                Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
            }
            .onFailure {
                Toast.makeText(this, "Не удалось запустить таймер сна", Toast.LENGTH_LONG).show()
            }
    }

    private fun openExternalService(rawUrl: String) {
        val uri = runCatching { Uri.parse(rawUrl) }.getOrNull()
        if (uri == null || uri.scheme != "https" || uri.host.isNullOrBlank()) {
            Toast.makeText(this, "Недопустимая ссылка", Toast.LENGTH_SHORT).show()
            return
        }
        val intent = Intent(Intent.ACTION_VIEW, uri).addCategory(Intent.CATEGORY_BROWSABLE)
        runCatching { startActivity(intent) }
            .onFailure { Toast.makeText(this, "Не удалось открыть сервис", Toast.LENGTH_SHORT).show() }
    }

    /**
     * Plays one direct HTTPS audio stream/file that the user is authorised to access.
     * This does not download, persist, proxy, extract, decrypt or cache provider content.
     */
    private fun playAuthorizedStream(rawUrl: String) {
        val uri = runCatching { Uri.parse(rawUrl.trim()) }.getOrNull()
        if (uri == null || uri.scheme != "https" || uri.host.isNullOrBlank()) {
            Toast.makeText(this, "Нужна прямая HTTPS-ссылка на аудио", Toast.LENGTH_LONG).show()
            return
        }

        val host = uri.host!!.lowercase(Locale.ROOT)
        val restrictedServiceHosts = listOf(
            "spotify.com", "youtube.com", "youtu.be", "soundcloud.com",
            "music.yandex.ru", "yandex.ru", "vk.com", "vk.ru"
        )
        if (restrictedServiceHosts.any { host == it || host.endsWith(".$it") }) {
            Toast.makeText(
                this,
                "Ссылки на страницы музыкальных сервисов не воспроизводятся. Открой сервис в его официальном приложении.",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        val extension = uri.lastPathSegment.orEmpty().substringAfterLast('.', "").lowercase(Locale.ROOT)
        val videoExtensions = setOf("mp4", "m4v", "mkv", "webm", "mov", "avi", "3gp", "mpeg", "mpg")
        val manifestExtensions = setOf("m3u8", "mpd")
        if (extension in videoExtensions || extension in manifestExtensions) {
            Toast.makeText(
                this,
                "Поддерживаются прямые аудиопотоки, а не видеофайлы или потоковые манифесты.",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        val title = uri.lastPathSegment
            ?.substringBeforeLast('.', uri.lastPathSegment.orEmpty())
            ?.replace(Regex("[_+-]"), " ")
            ?.takeIf { it.isNotBlank() }
            ?: host
        val stream = TrackEntry(
            uri = uri,
            title = title,
            artist = "Интернет-поток · $host"
        )
        val controller = controllerState.value
        if (controller == null) {
            Toast.makeText(this, "Плеер ещё запускается. Попробуй воспроизвести поток ещё раз.", Toast.LENGTH_LONG).show()
            return
        }

        // A stream is a one-item, online-only playback session. It is intentionally
        // excluded from Room library records and from playback-resume storage.
        controller.setMediaItem(stream.toMediaItem())
        controller.prepare()
        controller.play()
        queueState.value = listOf(stream)
        Toast.makeText(this, "Воспроизведение прямого потока: $host", Toast.LENGTH_LONG).show()
    }

    private fun playArchiveAudio(rawUrl: String, title: String, creator: String, append: Boolean) {
        val uri = runCatching { Uri.parse(rawUrl) }.getOrNull()
        if (uri == null || !ArchiveMediaRepository.isTrustedDownload(uri)) {
            Toast.makeText(this, "Адрес онлайн-аудио не прошёл проверку", Toast.LENGTH_LONG).show()
            return
        }
        val controller = controllerState.value ?: run {
            Toast.makeText(this, "Плеер ещё подключается. Повтори действие.", Toast.LENGTH_SHORT).show()
            return
        }
        val entry = TrackEntry(uri, title, creator)
        if (append && controller.mediaItemCount > 0) {
            controller.addMediaItem(entry.toMediaItem())
            queueState.value = queueState.value + entry
        } else {
            controller.setMediaItem(entry.toMediaItem())
            controller.prepare()
            controller.play()
            queueState.value = listOf(entry)
        }
    }

    private fun openArchiveVideo(rawUrl: String, title: String) {
        val uri = runCatching { Uri.parse(rawUrl) }.getOrNull()
        if (uri == null || !ArchiveMediaRepository.isTrustedDownload(uri)) {
            Toast.makeText(this, "Адрес видео не прошёл проверку", Toast.LENGTH_LONG).show()
            return
        }
        runCatching {
            startActivity(
                Intent(this, ArchiveVideoActivity::class.java)
                    .setData(uri)
                    .putExtra(ArchiveVideoActivity.EXTRA_TITLE, title)
            )
        }.onFailure {
            Toast.makeText(this, "Не удалось открыть видео", Toast.LENGTH_LONG).show()
        }
    }

    private fun queueArchiveDownload(item: ArchiveMediaItem, wifiOnly: Boolean) {
        activityScope.launch {
            runCatching {
                val details = ArchiveMediaRepository.details(item)
                val file = (if (item.kind == ArchiveMediaKind.AUDIO) details.audioFile else details.videoFile)
                    ?: throw IllegalStateException("Подходящий файл в архиве не найден")
                val uri = Uri.parse(file.downloadUrl)
                check(ArchiveMediaRepository.isTrustedDownload(uri)) { "Недопустимый адрес загрузки" }
                check(ArchiveMediaRepository.isSupportedLicense(details.item.licenseUrl)) { "Лицензия не прошла проверку" }
                check(file.sizeBytes in 1L..2_000_000_000L) { "Файл превышает разрешённый размер" }

                val safeTitle = details.item.title
                    .replace(Regex("[^\\p{L}\\p{N}._ -]"), "_")
                    .trim().take(64).ifBlank { "Glitchik-media" }
                val extension = file.name.substringAfterLast('.', "media").take(8)
                val filename = "$safeTitle-${details.item.identifier.take(18)}.$extension"
                val request = DownloadManager.Request(uri)
                    .setTitle(details.item.title.take(120))
                    .setDescription("Internet Archive · ${ArchiveMediaRepository.licenseLabel(details.item.licenseUrl)}")
                    .setMimeType(file.mimeType)
                    .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                    .setAllowedOverMetered(!wifiOnly)
                    .setAllowedOverRoaming(false)

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    request.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, filename)
                } else {
                    request.setDestinationInExternalFilesDir(this@MainActivity, Environment.DIRECTORY_DOWNLOADS, filename)
                }
                (getSystemService(DOWNLOAD_SERVICE) as DownloadManager).enqueue(request)
            }.onSuccess {
                Toast.makeText(
                    this@MainActivity,
                    if (wifiOnly) "Загрузка передана Android DownloadManager (только Wi-Fi)." else "Загрузка передана Android DownloadManager.",
                    Toast.LENGTH_LONG
                ).show()
            }.onFailure { error ->
                Toast.makeText(this@MainActivity, error.localizedMessage ?: "Не удалось создать загрузку", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun requestLibraryScan() {
        val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
        if (checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED) {
            scanDeviceLibrary()
        } else {
            requestAudioPermission.launch(permission)
        }
    }

    /**
     * Scans only audio rows that Android classifies as music. The operating system
     * retains file access; Room stores content URIs and basic labels, never file bytes.
     */
    private fun scanDeviceLibrary() {
        if (isScanningState.value) return
        activityScope.launch {
            isScanningState.value = true
            scanStatusState.value = "Сканирую аудиофайлы устройства…"
            try {
                val scannedTracks = withContext(Dispatchers.IO) {
                    val projection = arrayOf(
                        MediaStore.Audio.Media._ID,
                        MediaStore.Audio.Media.TITLE,
                        MediaStore.Audio.Media.ARTIST
                    )
                    // VOLUME_EXTERNAL is a merged view of shared external volumes,
                    // including removable storage on Android 10 and later.
                    val collectionUri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
                    } else {
                        MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
                    }
                    contentResolver.query(
                        collectionUri,
                        projection,
                        "${MediaStore.Audio.Media.IS_MUSIC} != 0",
                        null,
                        "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC"
                    )?.use { cursor ->
                        val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                        val titleColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                        val artistColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                        buildList {
                            while (cursor.moveToNext()) {
                                val id = cursor.getLong(idColumn)
                                val title = cursor.getString(titleColumn)
                                    ?.takeIf { it.isNotBlank() && it != "<unknown>" }
                                    ?: "Без названия"
                                val artist = cursor.getString(artistColumn)
                                    ?.takeIf { it.isNotBlank() && it != "<unknown>" }
                                    ?: "Неизвестный исполнитель"
                                add(
                                    TrackEntry(
                                        uri = ContentUris.withAppendedId(collectionUri, id),
                                        title = title,
                                        artist = artist
                                    )
                                )
                            }
                        }
                    } ?: emptyList()
                }

                trackDao.upsertAll(scannedTracks.map { track ->
                    TrackEntity(
                        uri = track.uri.toString(),
                        title = track.title,
                        artist = track.artist
                    )
                })

                val libraryTracks = trackDao.getAll().map { row ->
                    TrackEntry(Uri.parse(row.uri), row.title, row.artist)
                }
                val controller = controllerState.value
                when {
                    controller == null -> {
                        queueState.value = libraryTracks
                    }
                    controller.mediaItemCount == 0 -> {
                        queueState.value = libraryTracks
                        if (libraryTracks.isNotEmpty()) {
                            controller.setMediaItems(libraryTracks.map(TrackEntry::toMediaItem))
                            controller.prepare()
                        }
                    }
                    else -> {
                        // Keep Compose's queue aligned with the actual Media3 playlist.
                        // This preserves an active, authorised audio stream while the scan
                        // appends any newly discovered local tracks.
                        val currentQueue = (0 until controller.mediaItemCount)
                            .mapNotNull { index ->
                                trackEntryFromMediaItem(controller.getMediaItemAt(index))
                            }
                        val knownUris = currentQueue.map { it.uri.toString() }.toSet()
                        val newTracks = libraryTracks.filterNot { it.uri.toString() in knownUris }
                        if (newTracks.isNotEmpty()) {
                            controller.addMediaItems(newTracks.map(TrackEntry::toMediaItem))
                        }
                        queueState.value = currentQueue + newTracks
                    }
                }

                scanStatusState.value = if (scannedTracks.isEmpty()) {
                    "Музыкальные файлы не найдены"
                } else {
                    "Найдено ${scannedTracks.size} ${trackWord(scannedTracks.size)}"
                }
            } catch (_: SecurityException) {
                scanStatusState.value = "Android не предоставил доступ к аудиофайлам"
            } catch (error: Exception) {
                scanStatusState.value = "Не удалось просканировать медиатеку: ${error.localizedMessage ?: "ошибка"}"
            } finally {
                isScanningState.value = false
            }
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
                    activityScope.launch {
                        if (controller.mediaItemCount > 0) {
                            // An already-running queue takes priority over saved Room
                            // state so reconnecting the Activity never interrupts playback.
                            queueState.value = (0 until controller.mediaItemCount)
                                .mapNotNull { index ->
                                    trackEntryFromMediaItem(controller.getMediaItemAt(index))
                                }
                        } else {
                            val persistedTracks = runCatching { trackDao.getAll() }
                                .getOrDefault(emptyList())
                            val savedPlayback = PlaybackService.readSavedPlaybackState(this@MainActivity)
                            val restoredTracks = if (savedPlayback.mediaItems.isNotEmpty()) {
                                savedPlayback.mediaItems.mapNotNull(::trackEntryFromMediaItem)
                            } else {
                                persistedTracks.map { row ->
                                    TrackEntry(Uri.parse(row.uri), row.title, row.artist)
                                }
                            }
                            queueState.value = restoredTracks

                            // Restore a saved local queue, its position, repeat/shuffle
                            // and speed, but never start audio automatically on app launch.
                            if (savedPlayback.mediaItems.isNotEmpty() && restoredTracks.isNotEmpty()) {
                                controller.shuffleModeEnabled = savedPlayback.shuffleEnabled
                                controller.repeatMode = savedPlayback.repeatMode
                                controller.setPlaybackSpeed(savedPlayback.playbackSpeed)
                                controller.setMediaItems(
                                    savedPlayback.mediaItems,
                                    savedPlayback.startIndex.coerceIn(savedPlayback.mediaItems.indices),
                                    savedPlayback.startPositionMs
                                )
                                controller.prepare()
                            } else if (restoredTracks.isNotEmpty()) {
                                controller.setMediaItems(restoredTracks.map(TrackEntry::toMediaItem))
                                controller.prepare()
                            }
                        }

                        if (pendingTracks.isNotEmpty()) {
                            val waiting = pendingTracks
                            pendingTracks = emptyList()
                            addTracks(waiting)
                        }
                    }
                } catch (_: Exception) {
                    controllerState.value = null
                }
            },
            Executor { command -> this@MainActivity.runOnUiThread(command) }
        )
    }

    private fun trackFromUri(uri: Uri): TrackEntry {
        runCatching {
            contentResolver.takePersistableUriPermission(
                uri,
                android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }
        // Document providers are external code: a temporarily unavailable provider
        // must not crash the Activity while importing a batch of otherwise valid URIs.
        val displayName = runCatching {
            contentResolver.query(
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
        }.getOrNull()
        val fallback = uri.lastPathSegment?.substringAfterLast('/') ?: "Аудиофайл"
        val rawName = displayName?.takeIf { it.isNotBlank() } ?: fallback
        val title = rawName.substringBeforeLast('.', rawName).ifBlank { "Аудиофайл" }
        return TrackEntry(uri = uri, title = title)
    }

    private fun trackEntryFromMediaItem(item: MediaItem): TrackEntry? {
        val uri = item.localConfiguration?.uri ?: return null
        val title = item.mediaMetadata.title?.toString()
            ?.takeIf { it.isNotBlank() }
            ?: uri.lastPathSegment?.substringBeforeLast('.')?.takeIf { it.isNotBlank() }
            ?: "Аудиофайл"
        val artist = item.mediaMetadata.artist?.toString()
            ?.takeIf { it.isNotBlank() }
            ?: if (uri.scheme == "https") "Интернет-поток" else "Локальный файл"
        return TrackEntry(uri = uri, title = title, artist = artist)
    }

    private fun addTracks(tracks: List<TrackEntry>) {
        val controller = controllerState.value
        if (controller == null) {
            pendingTracks = pendingTracks + tracks
            return
        }

        activityScope.launch {
            trackDao.upsertAll(tracks.map { track ->
                TrackEntity(
                    uri = track.uri.toString(),
                    title = track.title,
                    artist = track.artist
                )
            })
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

    private fun playQueueItem(index: Int) {
        val controller = controllerState.value ?: return
        if (index in 0 until controller.mediaItemCount) {
            controller.seekToDefaultPosition(index)
            controller.play()
        }
    }

    private fun clearQueue() {
        controllerState.value?.clearMediaItems()
        queueState.value = emptyList()
        activityScope.launch { trackDao.clearAll() }
    }
}

@Composable
private fun GlitchikApp(
    player: Player?,
    queue: List<TrackEntry>,
    isScanning: Boolean,
    scanStatus: String,
    visualPreset: VisualPreset,
    accentChoice: AccentChoice,
    surfaceTreatment: SurfaceTreatment,
    designProfile: DesignProfile,
    customPrimaryHex: String,
    customBackgroundHex: String,
    customSurfaceHex: String,
    customCornerRadiusDp: Int,
    navigationOverride: NavigationStyle,
    playerLayoutOverride: PlayerLayout,
    artworkOverride: ArtworkShape,
    densityOverride: DensityChoice,
    playerEngineOverride: ComponentEngineOverride,
    miniPlayerEngineOverride: ComponentEngineOverride,
    navigationEngineOverride: ComponentEngineOverride,
    panelsEngineOverride: ComponentEngineOverride,
    miniPlayerPosition: MiniPlayerPosition,
    energySaver: Boolean,
    keepScreenOn: Boolean,
    onKeepScreenOnChange: (Boolean) -> Unit,
    onOpenSpotify: () -> Unit,
    onShareTrack: (String, String) -> Unit,
    onSetSleepTimer: (Int) -> Unit,
    onOpenExternalService: (String) -> Unit,
    onPlayStreamUrl: (String) -> Unit,
    onVisualPresetChange: (VisualPreset) -> Unit,
    onAccentChoiceChange: (AccentChoice) -> Unit,
    onSurfaceTreatmentChange: (SurfaceTreatment) -> Unit,
    onDesignProfileChange: (DesignProfile) -> Unit,
    onCustomPaletteChange: (String, String, String, Int) -> Unit,
    onLayoutOverridesChange: (NavigationStyle, PlayerLayout, ArtworkShape, DensityChoice) -> Unit,
    onComponentEngineOverridesChange: (ComponentEngineOverride, ComponentEngineOverride, ComponentEngineOverride, ComponentEngineOverride) -> Unit,
    onMiniPlayerPositionChange: (MiniPlayerPosition) -> Unit,
    onEnergySaverChange: (Boolean) -> Unit,
    onExportTheme: () -> Unit,
    onImportTheme: () -> Unit,
    onPickAudio: () -> Unit,
    onPlayQueueItem: (Int) -> Unit,
    onAddAudio: () -> Unit,
    onScanLibrary: () -> Unit,
    onClearQueue: () -> Unit,
    onOpenYoutubeSearch: (String) -> Unit,
    onPlayArchiveAudio: (String, String, String, Boolean) -> Unit,
    onOpenArchiveVideo: (String, String) -> Unit,
    onDownloadArchiveMedia: (ArchiveMediaItem, Boolean) -> Unit,
    onOpenYoutubeTimestamp: (String) -> Unit,
    onMascotSpeak: () -> Unit
) {
    val context = LocalContext.current
    val baseColors = remember(visualPreset, designProfile, context) {
        val base = profilePalette(designProfile, basePaletteFor(visualPreset))
        if (designProfile == DesignProfile.GLITCHIK && visualPreset == VisualPreset.MATERIAL3_EXPRESSIVE && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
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
    val colors = remember(baseColors, accentChoice, surfaceTreatment, customPrimaryHex, customBackgroundHex, customSurfaceHex, customCornerRadiusDp, navigationOverride, playerLayoutOverride, artworkOverride, densityOverride) {
        val tokenized = applyDesignTokens(baseColors, accentChoice, surfaceTreatment, customPrimaryHex, customBackgroundHex, customSurfaceHex, customCornerRadiusDp)
        applyLayoutOverrides(tokenized, navigationOverride, playerLayoutOverride, artworkOverride, densityOverride)
    }
    val playerPreset = playerEngineOverride.resolve(visualPreset)
    val miniPlayerPreset = miniPlayerEngineOverride.resolve(visualPreset)
    val navigationPreset = navigationEngineOverride.resolve(visualPreset)
    val panelsPreset = panelsEngineOverride.resolve(visualPreset)
    var selectedTab by remember { mutableStateOf(AppTab.HOME) }
    var searchQuery by remember { mutableStateOf("") }
    var collapseScrollPx by remember { mutableFloatStateOf(0f) }
    androidx.activity.compose.BackHandler(enabled = selectedTab != AppTab.HOME) {
        selectedTab = AppTab.HOME
        collapseScrollPx = 0f
    }
    val density = androidx.compose.ui.platform.LocalDensity.current
    val maxCollapsePx = with(density) { 72.dp.toPx() }
    val scrollConnection = remember(maxCollapsePx) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput) {
                    // Upward list motion compresses the dock; downward motion restores it.
                    collapseScrollPx = (collapseScrollPx - available.y).coerceIn(0f, maxCollapsePx)
                }
                return Offset.Zero
            }
        }
    }
    val collapseProgress = (collapseScrollPx / maxCollapsePx.coerceAtLeast(1f)).coerceIn(0f, 1f)

    var isPlaying by remember(player) { mutableStateOf(player?.isPlaying == true) }
    var isShuffle by remember(player) { mutableStateOf(player?.shuffleModeEnabled == true) }
    var repeatMode by remember(player) { mutableIntStateOf(player?.repeatMode ?: Player.REPEAT_MODE_OFF) }
    var playbackSpeed by remember(player) {
        mutableFloatStateOf(player?.playbackParameters?.speed ?: 1f)
    }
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
        playbackSpeed = activePlayer.playbackParameters.speed
    }

    DisposableEffect(player, queue) {
        val activePlayer = player
        if (activePlayer == null) {
            onDispose { }
        } else {
            val listener = object : Player.Listener {
                override fun onIsPlayingChanged(playing: Boolean) { isPlaying = playing }
                override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) { syncPlayerDetails() }
                override fun onMediaMetadataChanged(mediaMetadata: MediaMetadata) { artworkUri = mediaMetadata.artworkUri }
                override fun onPlaybackStateChanged(playbackState: Int) { syncPlayerDetails() }
                override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) { isShuffle = shuffleModeEnabled }
                override fun onRepeatModeChanged(newRepeatMode: Int) { repeatMode = newRepeatMode }
                override fun onPlaybackParametersChanged(playbackParameters: PlaybackParameters) {
                    playbackSpeed = playbackParameters.speed
                }
                override fun onPlayerError(error: PlaybackException) {
                    Toast.makeText(
                        context,
                        "Не удалось воспроизвести аудио. Проверь прямую ссылку, доступность и разрешение источника.",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
            activePlayer.addListener(listener)
            syncPlayerDetails()
            onDispose { activePlayer.removeListener(listener) }
        }
    }

    // Poll position only while actively playing; the paused state does not wake the UI timer.
    LaunchedEffect(player, isPlaying, isScrubbing, energySaver) {
        val activePlayer = player ?: return@LaunchedEffect
        syncPlayerDetails()
        while (isPlaying && !isScrubbing) {
            positionMs = activePlayer.currentPosition.coerceAtLeast(0L).toFloat()
            delay(if (energySaver) 1_250L else 500L)
        }
    }

    androidx.compose.runtime.CompositionLocalProvider(LocalEnergySaver provides energySaver) {
    GlitchikTheme(colors = colors, expressive = visualPreset == VisualPreset.MATERIAL3_EXPRESSIVE) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(colors.backgroundTop, colors.backgroundBottom)))
        ) {
            if (visualPreset == VisualPreset.LIQUID_GLASS) {
                Box(
                    Modifier.align(Alignment.TopEnd).offset(x = 118.dp, y = (-85).dp).size(300.dp)
                        .background(
                            Brush.radialGradient(
                                listOf(colors.primary.copy(alpha = 0.24f), colors.secondary.copy(alpha = 0.10f), Color.Transparent)
                            ),
                            CircleShape
                        )
                )
                Box(
                    Modifier.align(Alignment.BottomStart).offset(x = (-115).dp, y = 65.dp).size(280.dp)
                        .background(
                            Brush.radialGradient(listOf(colors.secondary.copy(alpha = 0.17f), Color.Transparent)),
                            CircleShape
                        )
                )
            } else {
                Box(
                    Modifier.align(Alignment.TopEnd).offset(x = 105.dp, y = (-105).dp).size(260.dp)
                        .background(
                            Brush.radialGradient(listOf(colors.primary.copy(alpha = 0.18f), colors.secondary.copy(alpha = 0.07f), Color.Transparent)),
                            CircleShape
                        )
                )
            }

            Scaffold(
                containerColor = Color.Transparent,
                bottomBar = {
                    if (selectedTab != AppTab.NOW_PLAYING) {
                    val navHorizontalInset = when (colors.navigationStyle) {
                        NavigationStyle.AUTO -> 12.dp
                        NavigationStyle.FLOATING_PILL -> 12.dp
                        NavigationStyle.FLAT_BAR -> 0.dp
                        NavigationStyle.SQUARE_TABS -> 5.dp
                        NavigationStyle.COMPACT_DOCK -> 22.dp
                        NavigationStyle.BUBBLE_BAR -> 14.dp
                    }
                    val profileNavCorner = when (colors.navigationStyle) {
                        NavigationStyle.AUTO -> 30.dp
                        NavigationStyle.FLOATING_PILL -> 30.dp
                        NavigationStyle.FLAT_BAR -> 0.dp
                        NavigationStyle.SQUARE_TABS -> 8.dp
                        NavigationStyle.COMPACT_DOCK -> 18.dp
                        NavigationStyle.BUBBLE_BAR -> 26.dp
                    }
                    val navCorner = when (navigationPreset) {
                        VisualPreset.LIQUID_GLASS -> profileNavCorner
                        VisualPreset.MATERIAL3_EXPRESSIVE -> (profileNavCorner.value - 4f).coerceAtLeast(8f).dp
                    }
                    val navigationContainer = when (navigationPreset) {
                        VisualPreset.LIQUID_GLASS -> colors.nav.copy(alpha = 0.86f)
                        VisualPreset.MATERIAL3_EXPRESSIVE -> colors.nav
                    }
                    NavigationBar(
                        modifier = Modifier.padding(horizontal = navHorizontalInset)
                            .clip(RoundedCornerShape(navCorner)),
                        containerColor = navigationContainer,
                        contentColor = colors.text,
                        tonalElevation = 0.dp
                    ) {
                        listOf(AppTab.HOME, AppTab.SEARCH, AppTab.ONLINE, AppTab.LIBRARY, AppTab.SETTINGS).forEach { tab ->
                            NavigationBarItem(
                                selected = selectedTab == tab || (selectedTab == AppTab.NOW_PLAYING && tab == AppTab.HOME),
                                onClick = { selectedTab = tab; collapseScrollPx = 0f },
                                icon = {
                                    Icon(
                                        when (tab) {
                                            AppTab.HOME -> Icons.Filled.MusicNote
                                            AppTab.SEARCH -> Icons.Filled.Search
                                            AppTab.ONLINE -> Icons.Filled.PlayCircle
                                            AppTab.LIBRARY -> Icons.Filled.LibraryMusic
                                            AppTab.SETTINGS -> Icons.Filled.Settings
                                            else -> Icons.Filled.MusicNote
                                        },
                                        contentDescription = tab.title
                                    )
                                },
                                label = { Text(tab.title) },
                                alwaysShowLabel = true
                            )
                        }
                    }
                    }
                }
            ) { innerPadding ->
                Box(Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .padding(horizontal = if (selectedTab == AppTab.NOW_PLAYING) 12.dp else 20.dp)
                            // Reserve only the edge occupied by the dock; keep the selected screen scrollable.
                            .padding(
                                top = if (selectedTab != AppTab.NOW_PLAYING && miniPlayerPosition == MiniPlayerPosition.TOP) 82.dp else 0.dp,
                                bottom = if (selectedTab != AppTab.NOW_PLAYING && miniPlayerPosition == MiniPlayerPosition.BOTTOM) 82.dp else 0.dp,
                                start = if (selectedTab != AppTab.NOW_PLAYING && miniPlayerPosition == MiniPlayerPosition.LEFT) 82.dp else 0.dp,
                                end = if (selectedTab != AppTab.NOW_PLAYING && miniPlayerPosition == MiniPlayerPosition.RIGHT) 82.dp else 0.dp
                            )
                            .nestedScroll(scrollConnection)
                    ) {
                    if (selectedTab != AppTab.NOW_PLAYING) {
                        Header(
                            colors = colors,
                            preset = visualPreset,
                            isSettings = selectedTab == AppTab.SETTINGS,
                            isYoutube = selectedTab == AppTab.ONLINE,
                            onYoutubeClick = {
                                selectedTab = if (selectedTab == AppTab.ONLINE) AppTab.HOME else AppTab.ONLINE
                                collapseScrollPx = 0f
                            },
                            onSettingsClick = {
                                selectedTab = if (selectedTab == AppTab.SETTINGS) AppTab.HOME else AppTab.SETTINGS
                                collapseScrollPx = 0f
                            }
                        )
                        Spacer(Modifier.height(18.dp))
                    }
                    when (selectedTab) {
                        AppTab.HOME -> HomeScreen(
                            modifier = Modifier.weight(1f), queue = queue,
                            currentIndex = currentIndex, colors = colors, preset = panelsPreset,
                            isScanning = isScanning, scanStatus = scanStatus,
                            onPlay = onPlayQueueItem, onAdd = onAddAudio, onScan = onScanLibrary,
                            onOpenPlayer = { selectedTab = AppTab.NOW_PLAYING },
                            onOpenOnline = { selectedTab = AppTab.ONLINE; collapseScrollPx = 0f },
                            onMascotSpeak = onMascotSpeak
                        )
                        AppTab.NOW_PLAYING -> PlayerScreen(
                            modifier = Modifier.weight(1f), player = player,
                            queue = queue, currentIndex = currentIndex,
                            title = trackTitle, artist = trackArtist, artworkUri = artworkUri, isPlaying = isPlaying,
                            isShuffle = isShuffle, repeatMode = repeatMode,
                            positionMs = positionMs, durationMs = durationMs,
                            isScrubbing = isScrubbing, scrubPosition = scrubPosition,
                            playbackSpeed = playbackSpeed,
                            colors = colors, preset = playerPreset, hasTrack = hasTrack,
                            onScrubStart = { isScrubbing = true; scrubPosition = positionMs },
                            onScrub = { scrubPosition = it },
                            onScrubEnd = { player?.seekTo(scrubPosition.toLong()); positionMs = scrubPosition; isScrubbing = false },
                            onTogglePlay = { if (isPlaying) player?.pause() else player?.play() },
                            onPrevious = { player?.seekToPreviousMediaItem() },
                            onNext = { player?.seekToNextMediaItem() },
                            onToggleShuffle = { player?.let { it.shuffleModeEnabled = !it.shuffleModeEnabled } },
                            onToggleRepeat = {
                                player?.let { activePlayer ->
                                    activePlayer.repeatMode = when (activePlayer.repeatMode) {
                                        Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                                        Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                                        else -> Player.REPEAT_MODE_OFF
                                    }
                                }
                            },
                            onCyclePlaybackSpeed = {
                                val speeds = listOf(0.75f, 1f, 1.25f, 1.5f, 1.75f, 2f)
                                val current = player?.playbackParameters?.speed ?: 1f
                                val currentIndex = speeds.indexOfFirst { kotlin.math.abs(it - current) < 0.01f }
                                val nextSpeed = speeds[(currentIndex + 1).mod(speeds.size)]
                                player?.setPlaybackSpeed(nextSpeed)
                            },
                            onPickAudio = onPickAudio,
                            onBack = { selectedTab = AppTab.HOME; collapseScrollPx = 0f },
                            onOpenQueue = { selectedTab = AppTab.LIBRARY; collapseScrollPx = 0f },
                            onPlayQueueItem = onPlayQueueItem,
                            onShareTrack = onShareTrack,
                            onSetSleepTimer = onSetSleepTimer
                        )
                        AppTab.SEARCH -> SearchScreen(
                            modifier = Modifier.weight(1f), queue = queue,
                            query = searchQuery, onQueryChange = { searchQuery = it },
                            colors = colors, preset = panelsPreset, onPlay = onPlayQueueItem, onAdd = onAddAudio
                        )
                        AppTab.ONLINE -> OnlineScreen(
                            modifier = Modifier.weight(1f), colors = colors, preset = panelsPreset,
                            onSearchYoutube = onOpenYoutubeSearch,
                            onPlayDirectStream = onPlayStreamUrl,
                            onOpenYoutubeTimestamp = onOpenYoutubeTimestamp,
                            onPlayAudio = onPlayArchiveAudio,
                            onOpenVideo = onOpenArchiveVideo,
                            onDownload = onDownloadArchiveMedia,
                            onMascotSpeak = onMascotSpeak
                        )
                        AppTab.LIBRARY -> QueueScreen(
                            modifier = Modifier.weight(1f), queue = queue,
                            currentIndex = currentIndex, colors = colors, preset = panelsPreset,
                            onPlay = onPlayQueueItem, onAdd = onAddAudio, onClear = onClearQueue,
                            title = "Медиатека"
                        )
                        AppTab.SETTINGS -> SettingsScreen(
                            modifier = Modifier.weight(1f), colors = colors,
                            selectedPreset = visualPreset, onPresetSelected = onVisualPresetChange,
                            designProfile = designProfile, onDesignProfileSelected = onDesignProfileChange,
                            accentChoice = accentChoice, onAccentChoiceSelected = onAccentChoiceChange,
                            surfaceTreatment = surfaceTreatment, onSurfaceTreatmentSelected = onSurfaceTreatmentChange,
                            customPrimaryHex = customPrimaryHex,
                            customBackgroundHex = customBackgroundHex,
                            customSurfaceHex = customSurfaceHex,
                            customCornerRadiusDp = customCornerRadiusDp,
                            navigationOverride = navigationOverride,
                            playerLayoutOverride = playerLayoutOverride,
                            artworkOverride = artworkOverride,
                            densityOverride = densityOverride,
                            playerEngineOverride = playerEngineOverride,
                            miniPlayerEngineOverride = miniPlayerEngineOverride,
                            navigationEngineOverride = navigationEngineOverride,
                            panelsEngineOverride = panelsEngineOverride,
                            onComponentEngineOverridesChange = onComponentEngineOverridesChange,
                            miniPlayerPosition = miniPlayerPosition,
                            onMiniPlayerPositionChange = onMiniPlayerPositionChange,
                            energySaver = energySaver,
                            keepScreenOn = keepScreenOn,
                            onKeepScreenOnChange = onKeepScreenOnChange,
                            onOpenSpotify = onOpenSpotify,
                            onOpenExternalService = onOpenExternalService,
                            onPlayStreamUrl = onPlayStreamUrl,
                            onCustomPaletteChange = onCustomPaletteChange,
                            onLayoutOverridesChange = onLayoutOverridesChange,
                            onEnergySaverChange = onEnergySaverChange,
                            onExportTheme = onExportTheme,
                            onImportTheme = onImportTheme,

                        )
                    }
                    }
                    if (selectedTab != AppTab.NOW_PLAYING) {
                        val openFullPlayer = { selectedTab = AppTab.NOW_PLAYING; collapseScrollPx = 0f }
                        val openMiniSearch = { selectedTab = AppTab.SEARCH; collapseScrollPx = 0f }
                        val togglePlayback = { if (hasTrack) { if (isPlaying) player?.pause() else player?.play() } }
                        when (miniPlayerPosition) {
                            MiniPlayerPosition.BOTTOM -> MiniPlayerBar(
                                modifier = Modifier.align(Alignment.BottomCenter)
                                    .padding(bottom = innerPadding.calculateBottomPadding() + 9.dp)
                                    .fillMaxWidth(0.94f)
                                    .testTag("mini-player-bottom"),
                                title = trackTitle,
                                artist = if (hasTrack) trackArtist else "Выбери музыку из медиатеки",
                                isPlaying = isPlaying,
                                hasTrack = hasTrack,
                                progressFraction = if (durationMs > 0f) (positionMs / durationMs).coerceIn(0f, 1f) else 0f,
                                collapseProgress = collapseProgress,
                                colors = colors,
                                preset = miniPlayerPreset,
                                onOpen = openFullPlayer,
                                onOpenSearch = openMiniSearch,
                                onMascotSpeak = onMascotSpeak,
                                onTogglePlay = togglePlayback
                            )
                            MiniPlayerPosition.TOP -> MiniPlayerBar(
                                modifier = Modifier.align(Alignment.TopCenter)
                                    .padding(top = innerPadding.calculateTopPadding() + 9.dp)
                                    .fillMaxWidth(0.94f)
                                    .testTag("mini-player-top"),
                                title = trackTitle,
                                artist = if (hasTrack) trackArtist else "Выбери музыку из медиатеки",
                                isPlaying = isPlaying,
                                hasTrack = hasTrack,
                                progressFraction = if (durationMs > 0f) (positionMs / durationMs).coerceIn(0f, 1f) else 0f,
                                collapseProgress = collapseProgress,
                                colors = colors,
                                preset = miniPlayerPreset,
                                onOpen = openFullPlayer,
                                onOpenSearch = openMiniSearch,
                                onMascotSpeak = onMascotSpeak,
                                onTogglePlay = togglePlayback
                            )
                            MiniPlayerPosition.LEFT, MiniPlayerPosition.RIGHT -> MiniPlayerSideDock(
                                modifier = Modifier
                                    .align(if (miniPlayerPosition == MiniPlayerPosition.LEFT) Alignment.CenterStart else Alignment.CenterEnd)
                                    .padding(horizontal = 7.dp),
                                title = trackTitle,
                                artist = if (hasTrack) trackArtist else "Выбери музыку",
                                isPlaying = isPlaying,
                                hasTrack = hasTrack,
                                progressFraction = if (durationMs > 0f) (positionMs / durationMs).coerceIn(0f, 1f) else 0f,
                                colors = colors,
                                preset = miniPlayerPreset,
                                testTag = "mini-player-" + miniPlayerPosition.name.lowercase(Locale.ROOT),
                                onOpen = openFullPlayer,
                                onOpenSearch = openMiniSearch,
                                onMascotSpeak = onMascotSpeak,
                                onTogglePlay = togglePlayback
                            )
                        }
                    }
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
    content: @Composable () -> Unit
) {
    val scheme = if (colors.isLightTheme) {
        lightColorScheme(
            primary = colors.primary,
            onPrimary = colors.onPrimary,
            secondary = colors.secondary,
            background = colors.backgroundBottom,
            surface = colors.surfaceStrong,
            onSurface = colors.text,
            onSurfaceVariant = colors.muted
        )
    } else {
        darkColorScheme(
            primary = colors.primary,
            onPrimary = colors.onPrimary,
            secondary = colors.secondary,
            background = colors.backgroundBottom,
            surface = colors.surfaceStrong,
            onSurface = colors.text,
            onSurfaceVariant = colors.muted
        )
    }
    if (expressive) {
        MaterialExpressiveTheme(
            colorScheme = scheme,
            motionScheme = MotionScheme.expressive(),
            shapes = Shapes(
                extraSmall = RoundedCornerShape(if (colors.cornerRadiusDp > 0) (colors.cornerRadiusDp * 0.25f).dp else 8.dp),
                small = RoundedCornerShape(if (colors.cornerRadiusDp > 0) (colors.cornerRadiusDp * 0.5f).dp else 14.dp),
                medium = RoundedCornerShape(if (colors.cornerRadiusDp > 0) (colors.cornerRadiusDp * 0.75f).dp else 20.dp),
                large = RoundedCornerShape(if (colors.cornerRadiusDp > 0) colors.cornerRadiusDp.dp else 28.dp),
                extraLarge = RoundedCornerShape(if (colors.cornerRadiusDp > 0) (colors.cornerRadiusDp * 1.3f).dp else 36.dp)
            ),
            content = content
        )
    } else {
        MaterialTheme(
            colorScheme = scheme,
            shapes = Shapes(),
            content = content
        )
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
    val isGlass = preset == VisualPreset.LIQUID_GLASS &&
        colors.componentLanguage in setOf(ComponentLanguage.GLASS, ComponentLanguage.PLUM, ComponentLanguage.CANVAS, ComponentLanguage.ARTWORK, ComponentLanguage.YUMA, ComponentLanguage.CONVX)
    val effectiveShape = if (colors.cornerRadiusDp > 0) RoundedCornerShape(colors.cornerRadiusDp.dp) else shape
    val panelBrush = when (colors.componentLanguage) {
        ComponentLanguage.MINIMAL, ComponentLanguage.FLAT ->
            Brush.verticalGradient(listOf(colors.surfaceStrong.copy(alpha = 0.92f), colors.surface.copy(alpha = 0.84f)))
        ComponentLanguage.GEOMETRIC, ComponentLanguage.DASHBOARD ->
            Brush.verticalGradient(listOf(colors.surfaceStrong, colors.surfaceStrong))
        ComponentLanguage.WAVE ->
            Brush.horizontalGradient(listOf(colors.surfaceStrong, colors.surface, colors.backgroundTop))
        ComponentLanguage.POSTER ->
            Brush.linearGradient(listOf(colors.coverStart.copy(alpha = 0.28f), colors.surfaceStrong, colors.surface))
        ComponentLanguage.CHAT, ComponentLanguage.BUBBLE ->
            Brush.verticalGradient(listOf(colors.surface.copy(alpha = 0.76f), colors.surfaceStrong.copy(alpha = 0.92f)))
        ComponentLanguage.MATERIAL ->
            Brush.linearGradient(listOf(colors.surfaceStrong, colors.surface, colors.backgroundTop))
        ComponentLanguage.CHATGPT ->
            Brush.verticalGradient(listOf(colors.surfaceStrong, colors.surface))
        ComponentLanguage.MAIL ->
            Brush.verticalGradient(listOf(colors.surfaceStrong, colors.surface.copy(alpha = 0.94f)))
        ComponentLanguage.CALENDAR ->
            Brush.verticalGradient(listOf(colors.surfaceStrong, colors.surfaceStrong.copy(alpha = 0.94f)))
        ComponentLanguage.CANVAS ->
            Brush.linearGradient(listOf(colors.coverStart.copy(alpha = 0.34f), colors.coverMiddle.copy(alpha = 0.18f), colors.surfaceStrong))
        ComponentLanguage.EDITOR ->
            Brush.verticalGradient(listOf(colors.surfaceStrong, colors.surfaceStrong.copy(alpha = 0.96f)))
        ComponentLanguage.VOICE ->
            Brush.horizontalGradient(listOf(colors.surfaceStrong, colors.coverStart.copy(alpha = 0.22f), colors.surfaceStrong))
        ComponentLanguage.ARTWORK ->
            Brush.linearGradient(listOf(colors.coverStart.copy(alpha = 0.33f), colors.coverMiddle.copy(alpha = 0.20f), colors.coverEnd.copy(alpha = 0.12f)))
        ComponentLanguage.REMIX ->
            Brush.linearGradient(listOf(colors.coverStart.copy(alpha = 0.24f), colors.coverMiddle.copy(alpha = 0.20f), colors.surfaceStrong))
        ComponentLanguage.TERMINAL ->
            Brush.verticalGradient(listOf(colors.surfaceStrong, colors.backgroundBottom))
        ComponentLanguage.TEST_LAB ->
            Brush.horizontalGradient(listOf(colors.surfaceStrong, colors.coverMiddle.copy(alpha = 0.12f), colors.surfaceStrong))
        ComponentLanguage.BUILDER ->
            Brush.verticalGradient(listOf(colors.surfaceStrong, colors.surface))
        ComponentLanguage.DEVICE_LAB ->
            Brush.verticalGradient(listOf(colors.surfaceStrong, colors.backgroundBottom))
        ComponentLanguage.REPOSITORY ->
            Brush.verticalGradient(listOf(colors.surfaceStrong, colors.surface))
        ComponentLanguage.FIGMA ->
            Brush.linearGradient(listOf(colors.surfaceStrong, colors.coverMiddle.copy(alpha = 0.08f), colors.surface))
        ComponentLanguage.AI_STUDIO ->
            Brush.verticalGradient(listOf(colors.surfaceStrong, colors.backgroundBottom))
        ComponentLanguage.YUMA ->
            Brush.linearGradient(listOf(colors.coverStart.copy(alpha = 0.18f), colors.surfaceStrong, colors.coverMiddle.copy(alpha = 0.14f)))
        ComponentLanguage.KITCHEN ->
            Brush.horizontalGradient(listOf(colors.surfaceStrong, colors.surface, colors.backgroundTop))
        ComponentLanguage.CONVX ->
            Brush.linearGradient(listOf(Color.White.copy(alpha = 0.12f), colors.surfaceStrong, colors.coverMiddle.copy(alpha = 0.10f)))
        ComponentLanguage.NAMIDA ->
            Brush.horizontalGradient(listOf(colors.surfaceStrong, colors.coverStart.copy(alpha = 0.16f), colors.surfaceStrong))
        ComponentLanguage.SIMPLE_MUSIC, ComponentLanguage.ANDROID_MUSIC, ComponentLanguage.AOSP ->
            Brush.verticalGradient(listOf(colors.surfaceStrong, colors.surface))
        ComponentLanguage.RAAZI ->
            Brush.verticalGradient(listOf(colors.surfaceStrong, colors.backgroundTop))
        ComponentLanguage.NOTE, ComponentLanguage.PRONOTE ->
            Brush.verticalGradient(listOf(colors.surfaceStrong, colors.surface.copy(alpha = 0.94f)))
        ComponentLanguage.PLAYLIST, ComponentLanguage.GLASS, ComponentLanguage.PLUM ->
            Brush.linearGradient(listOf(Color.White.copy(alpha = 0.13f), colors.surface.copy(alpha = 0.78f), colors.surfaceStrong))
    }
    val borderWidth = if (colors.componentLanguage in setOf(
            ComponentLanguage.GEOMETRIC, ComponentLanguage.TERMINAL, ComponentLanguage.TEST_LAB
        )) 1.5.dp else 1.dp
    Box(
        modifier = modifier
            .clip(effectiveShape)
            .background(panelBrush)
            .border(borderWidth, colors.border, effectiveShape),
    ) {
        if (isGlass) {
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
    isSettings: Boolean,
    isYoutube: Boolean,
    onYoutubeClick: () -> Unit,
    onSettingsClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                if (isSettings) "Настройки" else "Глитчик",
                color = colors.text,
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.7).sp
            )
            Text(
                if (isSettings) "Настрой плеер под себя" else if (preset == VisualPreset.LIQUID_GLASS) "Музыка в стекле · онлайн + офлайн" else "Музыка с характером · онлайн + офлайн",
                color = colors.muted,
                fontSize = 12.sp
            )
        }
        Surface(
            shape = if (preset == VisualPreset.LIQUID_GLASS) RoundedCornerShape(19.dp) else RoundedCornerShape(25.dp, 15.dp, 25.dp, 15.dp),
            color = if (isYoutube) colors.primary.copy(alpha = 0.22f) else colors.surfaceStrong,
            border = BorderStroke(1.dp, if (isYoutube) colors.primary.copy(alpha = 0.7f) else colors.border),
            modifier = Modifier.size(48.dp).clickable(onClick = onYoutubeClick)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    if (isYoutube) Icons.Filled.MusicNote else Icons.Filled.PlayCircle,
                    contentDescription = if (isYoutube) "Вернуться к музыке" else "Открыть онлайн-каталог",
                    tint = colors.primary,
                    modifier = Modifier.size(25.dp)
                )
            }
        }
        Spacer(Modifier.width(9.dp))
        Surface(
            shape = if (preset == VisualPreset.LIQUID_GLASS) RoundedCornerShape(19.dp) else RoundedCornerShape(25.dp, 15.dp, 25.dp, 15.dp),
            color = colors.surfaceStrong,
            border = BorderStroke(1.dp, colors.border),
            modifier = Modifier.size(48.dp).clickable(onClick = onSettingsClick)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    if (isSettings) Icons.Filled.ArrowBack else Icons.Filled.Settings,
                    contentDescription = if (isSettings) "Назад" else "Настройки",
                    tint = colors.primary,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

@Composable
private fun rememberBlobbyIdleMotion(enabled: Boolean): Pair<Float, Float> {
    if (!enabled) return 0f to 1f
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
    return bob to breathe
}

@Composable
private fun BlobbyMascot(
    size: androidx.compose.ui.unit.Dp,
    onTap: () -> Unit = {}
) {
    val reduceMotion = LocalEnergySaver.current
    val (bob, breathe) = rememberBlobbyIdleMotion(enabled = !reduceMotion)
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
private fun HomeScreen(
    modifier: Modifier,
    queue: List<TrackEntry>,
    currentIndex: Int,
    colors: GlitchPalette,
    preset: VisualPreset,
    onPlay: (Int) -> Unit,
    onAdd: () -> Unit,
    onOpenPlayer: () -> Unit,
    onOpenOnline: () -> Unit,
    onMascotSpeak: () -> Unit,
    isScanning: Boolean,
    scanStatus: String,
    onScan: () -> Unit
) {
    Column(modifier = modifier.fillMaxWidth()) {
        GlitchPanel(
            modifier = Modifier.fillMaxWidth(),
            colors = colors,
            preset = preset,
            shape = if (preset == VisualPreset.MATERIAL3_EXPRESSIVE) RoundedCornerShape(30.dp, 22.dp, 30.dp, 22.dp) else RoundedCornerShape(27.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(17.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BlobbyMascot(size = 58.dp, onTap = onMascotSpeak)
                Spacer(Modifier.width(13.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Твоя музыка", color = colors.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text("Онлайн-каталог + локальная медиатека", color = colors.muted, fontSize = 11.sp)
                }
            }
            Spacer(Modifier.height(14.dp))
            Button(
                onClick = onOpenOnline,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(25.dp, 17.dp, 25.dp, 17.dp),
                colors = ButtonDefaults.buttonColors(containerColor = colors.surfaceStrong, contentColor = colors.text)
            ) {
                Icon(Icons.Filled.PlayCircle, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Открыть онлайн-каталог")
            }
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = onOpenPlayer,
                modifier = Modifier.fillMaxWidth(),
                shape = if (preset == VisualPreset.MATERIAL3_EXPRESSIVE) RoundedCornerShape(19.dp, 28.dp, 19.dp, 28.dp) else RoundedCornerShape(18.dp)
            ) {
                Icon(Icons.Filled.GraphicEq, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(if (queue.isNotEmpty()) "Открыть плеер" else "Открыть полноэкранный плеер")
            }
        }
        Spacer(Modifier.height(18.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Недавно добавлено", color = colors.text, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text("${queue.size} ${trackWord(queue.size)} в твоей медиатеке", color = colors.muted, fontSize = 11.sp)
            }
            IconButton(onClick = onAdd) { Icon(Icons.Filled.Add, contentDescription = "Добавить музыку", tint = colors.primary) }
        }
        Spacer(Modifier.height(7.dp))
        Button(
            onClick = onScan,
            enabled = !isScanning,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.surfaceStrong,
                contentColor = colors.text,
                disabledContainerColor = colors.surface,
                disabledContentColor = colors.muted
            )
        ) {
            Icon(Icons.Filled.LibraryMusic, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(if (isScanning) "Сканирую устройство…" else "Сканировать устройство")
        }
        if (scanStatus.isNotBlank()) {
            Text(scanStatus, color = colors.muted, fontSize = 11.sp, modifier = Modifier.padding(top = 3.dp))
        }
        if (queue.isEmpty()) {
            GlitchPanel(
                modifier = Modifier.fillMaxWidth(), colors = colors, preset = preset,
                shape = RoundedCornerShape(25.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(24.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.LibraryMusic, contentDescription = null, tint = colors.primary, modifier = Modifier.size(40.dp))
                    Spacer(Modifier.height(10.dp))
                    Text("Начни с любимых треков", color = colors.text, fontWeight = FontWeight.SemiBold)
                    Text("Добавь аудиофайлы с устройства — они появятся здесь", color = colors.muted, fontSize = 11.sp, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(13.dp))
                    Button(onClick = onAdd) { Text("Добавить музыку") }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(queue) { index, track ->
                    Surface(
                        modifier = Modifier.fillMaxWidth().clickable { onPlay(index) },
                        shape = if (preset == VisualPreset.MATERIAL3_EXPRESSIVE) RoundedCornerShape(17.dp, 24.dp, 17.dp, 24.dp) else RoundedCornerShape(18.dp),
                        color = if (index == currentIndex) colors.primary.copy(alpha = 0.15f) else colors.surface,
                        border = BorderStroke(1.dp, if (index == currentIndex) colors.primary.copy(alpha = 0.52f) else colors.border)
                    ) {
                        Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Surface(shape = RoundedCornerShape(11.dp), color = colors.primary.copy(alpha = 0.15f), modifier = Modifier.size(40.dp)) {
                                Box(contentAlignment = Alignment.Center) { Icon(Icons.Filled.MusicNote, contentDescription = null, tint = colors.primary) }
                            }
                            Spacer(Modifier.width(11.dp))
                            Column(Modifier.weight(1f)) {
                                Text(track.title, color = colors.text, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                Text(track.artist, color = colors.muted, maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 11.sp)
                            }
                            if (index == currentIndex) Icon(Icons.Filled.GraphicEq, contentDescription = "Сейчас играет", tint = colors.primary)
                            else Icon(Icons.Filled.PlayArrow, contentDescription = "Воспроизвести", tint = colors.muted)
                        }
                    }
                }
            }
        }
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
    playbackSpeed: Float,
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
    onCyclePlaybackSpeed: () -> Unit,
    onPickAudio: () -> Unit,
    onBack: () -> Unit,
    onOpenQueue: () -> Unit,
    onPlayQueueItem: (Int) -> Unit,
    onShareTrack: (String, String) -> Unit,
    onSetSleepTimer: (Int) -> Unit
) {
    var showSleepTimerDialog by remember { mutableStateOf(false) }
    val expressive = preset == VisualPreset.MATERIAL3_EXPRESSIVE
    val coverHeight = when (colors.playerLayout) {
        PlayerLayout.COMPACT_ART -> 156.dp
        PlayerLayout.WIDE_ART -> 188.dp
        PlayerLayout.FULL_BLEED -> 264.dp
        PlayerLayout.SPLIT_DETAILS -> 202.dp
        else -> if (expressive) 246.dp else 232.dp
    }
    val coverWidth = when (colors.playerLayout) {
        PlayerLayout.COMPACT_ART -> 0.70f
        PlayerLayout.SPLIT_DETAILS -> 0.82f
        else -> 0.88f
    }
    val coverShape = when (colors.artworkShape) {
        ArtworkShape.SQUARE -> RoundedCornerShape(4.dp)
        ArtworkShape.CIRCLE -> CircleShape
        ArtworkShape.ASYMMETRIC -> RoundedCornerShape(30.dp, 12.dp, 30.dp, 12.dp)
        ArtworkShape.ROUNDED -> RoundedCornerShape(if (colors.cornerRadiusDp > 0) colors.cornerRadiusDp.dp else 22.dp)
        else -> RoundedCornerShape(22.dp)
    }
    val reduceMotion = LocalEnergySaver.current
    val playScale = if (reduceMotion) 1f else animateFloatAsState(
        targetValue = if (isPlaying) 1.035f else 1f,
        animationSpec = if (expressive) MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
        else spring(dampingRatio = 0.78f, stiffness = 520f),
        label = "now-playing-scale"
    ).value
    val nextItemIndex = player?.nextMediaItemIndex ?: -1
    val nextTrack = queue.getOrNull(nextItemIndex)

    Column(modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.Filled.ArrowBack, contentDescription = "Назад", tint = colors.text)
            }
            Column(Modifier.weight(1f)) {
                Text("СЕЙЧАС ИГРАЕТ", color = colors.text, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                Text(if (hasTrack) "Полноэкранный плеер" else "Добавь музыку, чтобы начать", color = colors.muted, fontSize = 10.sp)
            }
            IconButton(onClick = { onShareTrack(title, artist) }, enabled = hasTrack) {
                Icon(Icons.Filled.Share, contentDescription = "Поделиться треком", tint = colors.primary)
            }
            IconButton(onClick = { showSleepTimerDialog = true }, enabled = hasTrack) {
                Icon(Icons.Filled.Timer, contentDescription = "Таймер сна", tint = colors.primary)
            }
            IconButton(onClick = onOpenQueue, enabled = queue.isNotEmpty()) {
                Icon(Icons.Filled.QueueMusic, contentDescription = "Открыть очередь", tint = colors.primary)
            }
        }

        if (showSleepTimerDialog) {
            AlertDialog(
                onDismissRequest = { showSleepTimerDialog = false },
                title = { Text("Таймер сна") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Остановить воспроизведение через:")
                        listOf(15, 30, 45, 60, 90, 120).forEach { minutes ->
                            TextButton(onClick = {
                                onSetSleepTimer(minutes)
                                showSleepTimerDialog = false
                            }) {
                                Text("$minutes минут")
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        onSetSleepTimer(0)
                        showSleepTimerDialog = false
                    }) { Text("Отключить таймер") }
                },
                dismissButton = {
                    TextButton(onClick = { showSleepTimerDialog = false }) { Text("Закрыть") }
                }
            )
        }

        Spacer(Modifier.height(8.dp))
        Box(Modifier.fillMaxWidth(coverWidth).height(coverHeight).clip(coverShape)
            .background(Brush.linearGradient(listOf(colors.coverStart, colors.coverMiddle, colors.coverEnd))),
            contentAlignment = Alignment.Center) {
            if (artworkUri != null) AsyncImage(
                model = artworkUri, contentDescription = "Обложка альбома",
                contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()
            ) else Icon(Icons.Filled.Album, contentDescription = null,
                tint = Color.White.copy(alpha = 0.9f), modifier = Modifier.size(66.dp))
        }

        Spacer(Modifier.height(22.dp))
        Column(Modifier.fillMaxWidth().padding(horizontal = 8.dp), horizontalAlignment = Alignment.Start) {
            Text(title, color = colors.text, fontSize = 23.sp, lineHeight = 28.sp,
                fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(4.dp))
            Text(artist, color = colors.muted, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.height(14.dp))
        Slider(
            value = (if (isScrubbing) scrubPosition else positionMs).coerceIn(0f, durationMs.coerceAtLeast(1f)),
            onValueChange = { if (!isScrubbing) onScrubStart(); onScrub(it) },
            onValueChangeFinished = onScrubEnd,
            valueRange = 0f..durationMs.coerceAtLeast(1f),
            enabled = hasTrack && player != null && durationMs > 0f
        )
        Row(Modifier.fillMaxWidth().padding(horizontal = 5.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(formatTime(if (isScrubbing) scrubPosition else positionMs), color = colors.muted, fontSize = 11.sp)
            Text(formatTime(durationMs), color = colors.muted, fontSize = 11.sp)
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onToggleShuffle, enabled = hasTrack) {
                Icon(Icons.Filled.Shuffle, contentDescription = "Перемешать", tint = if (isShuffle) colors.primary else colors.muted)
            }
            IconButton(onClick = onPrevious, enabled = hasTrack) {
                Icon(Icons.Filled.SkipPrevious, contentDescription = "Предыдущий трек", tint = colors.text, modifier = Modifier.size(30.dp))
            }
            Surface(
                shape = if (expressive) RoundedCornerShape(20.dp, 30.dp, 20.dp, 30.dp) else CircleShape,
                color = colors.primary,
                modifier = Modifier.size(68.dp).graphicsLayer { scaleX = playScale; scaleY = playScale }
                    .clickable(enabled = hasTrack, onClick = onTogglePlay)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (isPlaying) "Пауза" else "Воспроизвести",
                        tint = colors.onPrimary, modifier = Modifier.size(36.dp))
                }
            }
            IconButton(onClick = onNext, enabled = hasTrack) {
                Icon(Icons.Filled.SkipNext, contentDescription = "Следующий трек", tint = colors.text, modifier = Modifier.size(30.dp))
            }
            IconButton(onClick = onToggleRepeat, enabled = hasTrack) {
                val repeatIcon = if (repeatMode == Player.REPEAT_MODE_ONE) Icons.Filled.RepeatOne else Icons.Filled.Repeat
                Icon(
                    repeatIcon,
                    contentDescription = when (repeatMode) {
                        Player.REPEAT_MODE_ONE -> "Повторять трек"
                        Player.REPEAT_MODE_ALL -> "Повторять очередь"
                        else -> "Повтор выключен"
                    },
                    tint = if (repeatMode == Player.REPEAT_MODE_OFF) colors.muted else colors.primary
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        Surface(
            modifier = Modifier.clip(RoundedCornerShape(50)).clickable(onClick = onCyclePlaybackSpeed),
            shape = RoundedCornerShape(50),
            color = colors.surfaceStrong,
            border = BorderStroke(1.dp, colors.border)
        ) {
            Text(
                "Скорость · ${playbackSpeed}×",
                color = colors.text,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 15.dp, vertical = 8.dp)
            )
        }

        Spacer(Modifier.height(22.dp))
        Row(Modifier.fillMaxWidth().padding(horizontal = 5.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Следующий трек", color = colors.text, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Text("Вся очередь", color = colors.primary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable(onClick = onOpenQueue).padding(horizontal = 8.dp, vertical = 7.dp))
        }
        if (nextTrack == null) {
            Text(
                if (queue.isEmpty()) "Очередь пуста. Добавь музыку с устройства." else "Следующего трека нет.",
                color = colors.muted,
                fontSize = 12.sp,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 5.dp, vertical = 14.dp)
            )
        } else {
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(13.dp))
                    .clickable { onPlayQueueItem(nextItemIndex) }
                    .padding(horizontal = 5.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.size(40.dp).clip(RoundedCornerShape(8.dp)).background(colors.surfaceStrong), contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.MusicNote, contentDescription = null, tint = colors.muted)
                }
                Spacer(Modifier.width(11.dp))
                Column(Modifier.weight(1f)) {
                    Text(nextTrack.title, color = colors.text, fontSize = 13.sp, fontWeight = FontWeight.Medium,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(nextTrack.artist, color = colors.muted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Icon(Icons.Filled.PlayArrow, contentDescription = "Воспроизвести", tint = colors.primary)
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(colors.border.copy(alpha = 0.45f)))
        }
        Spacer(Modifier.height(16.dp))
        Button(onClick = onPickAudio, modifier = Modifier.fillMaxWidth().height(52.dp),
            colors = ButtonDefaults.buttonColors(containerColor = colors.surfaceStrong, contentColor = colors.text),
            border = BorderStroke(1.dp, colors.border), shape = RoundedCornerShape(16.dp)) {
            Icon(Icons.Filled.FolderOpen, contentDescription = null)
            Spacer(Modifier.width(9.dp))
            Text("Добавить музыку")
        }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun MiniPlayerSideDock(
    modifier: Modifier = Modifier,
    title: String,
    artist: String,
    isPlaying: Boolean,
    hasTrack: Boolean,
    progressFraction: Float,
    colors: GlitchPalette,
    preset: VisualPreset,
    testTag: String,
    onOpen: () -> Unit,
    onOpenSearch: () -> Unit,
    onMascotSpeak: () -> Unit,
    onTogglePlay: () -> Unit
) {
    val dockShape = if (preset == VisualPreset.MATERIAL3_EXPRESSIVE) {
        RoundedCornerShape(24.dp, 30.dp, 24.dp, 30.dp)
    } else {
        RoundedCornerShape(25.dp)
    }
    GlitchPanel(
        modifier = modifier
            .width(76.dp)
            .height(224.dp)
            .testTag(testTag)
            .clickable(onClick = onOpen),
        colors = colors,
        preset = preset,
        shape = dockShape,
        contentPadding = androidx.compose.foundation.layout.PaddingValues(7.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            BlobbyMascot(size = 38.dp, onTap = onMascotSpeak)
            Spacer(Modifier.height(8.dp))
            Text(
                title,
                color = colors.text,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                artist,
                color = colors.muted,
                fontSize = 8.sp,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(8.dp))
            IconButton(onClick = onTogglePlay, enabled = hasTrack, modifier = Modifier.size(38.dp)) {
                Icon(
                    if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = if (isPlaying) "Пауза" else "Продолжить",
                    tint = colors.primary,
                    modifier = Modifier.size(23.dp)
                )
            }
            IconButton(onClick = onOpenSearch, modifier = Modifier.size(34.dp)) {
                Icon(Icons.Filled.Search, contentDescription = "Поиск", tint = colors.secondary, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.height(7.dp))
            Box(
                Modifier.fillMaxWidth().height(3.dp).clip(CircleShape)
                    .background(colors.border.copy(alpha = 0.55f))
            ) {
                Box(
                    Modifier.fillMaxWidth(progressFraction.coerceIn(0f, 1f))
                        .fillMaxSize().clip(CircleShape)
                        .background(Brush.horizontalGradient(listOf(colors.secondary, colors.primary)))
                )
            }
        }
    }
}

@Composable
private fun MiniPlayerBar(
    modifier: Modifier = Modifier,
    title: String,
    artist: String,
    isPlaying: Boolean,
    hasTrack: Boolean,
    progressFraction: Float,
    collapseProgress: Float,
    colors: GlitchPalette,
    preset: VisualPreset,
    onOpen: () -> Unit,
    onOpenSearch: () -> Unit,
    onMascotSpeak: () -> Unit,
    onTogglePlay: () -> Unit
) {
    // Scroll motion morphs the dock between two states. Liquid Glass adds a subtle
    // squash/stretch response; Expressive follows the official Material motion scheme.
    val morphSpec = if (preset == VisualPreset.MATERIAL3_EXPRESSIVE) {
        MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    } else {
        spring(dampingRatio = 0.62f, stiffness = 360f)
    }
    val reduceMotion = LocalEnergySaver.current
    val animatedMorph = if (reduceMotion) collapseProgress else animateFloatAsState(
        targetValue = collapseProgress.coerceIn(0f, 1f),
        animationSpec = morphSpec,
        label = "mini-player-morph"
    ).value
    val compact = animatedMorph.coerceIn(0f, 1f)
    val panelHeight = (66f - 22f * compact).dp
    val corner = (20f + 12f * compact).dp
    val fluidEnergy = 1f - kotlin.math.abs(0.5f - compact) * 2f
    val fluidScaleX = if (preset == VisualPreset.LIQUID_GLASS) 1f + 0.014f * fluidEnergy else 1f
    val fluidScaleY = if (preset == VisualPreset.LIQUID_GLASS) 1f - 0.009f * fluidEnergy else 1f

    GlitchPanel(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp)
            .clickable(onClick = onOpen)
            .graphicsLayer {
                scaleX = fluidScaleX
                scaleY = fluidScaleY
                rotationZ = if (preset == VisualPreset.LIQUID_GLASS) (0.5f - compact) * 0.35f else 0f
                translationY = -2f * (1f - compact)
            },
        colors = colors,
        preset = preset,
        shape = RoundedCornerShape(corner),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
    ) {
        Box(Modifier.fillMaxWidth().height(panelHeight)) {
            // Expanded state: artwork, two text lines and a direct play/pause control.
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        alpha = 1f - compact
                        scaleX = 1f - compact * 0.035f
                        scaleY = 1f - compact * 0.05f
                    }
                    .padding(start = 10.dp, end = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BlobbyMascot(size = 43.dp, onTap = onMascotSpeak)
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f).clickable(enabled = compact < 0.85f, onClick = onOpen)) {
                    Text(title, color = colors.text, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(artist, color = colors.muted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                IconButton(onClick = onTogglePlay, enabled = hasTrack && compact < 0.85f, modifier = Modifier.size(44.dp)) {
                    Icon(
                        if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (isPlaying) "Пауза" else "Продолжить",
                        tint = colors.primary,
                        modifier = Modifier.size(27.dp)
                    )
                }
            }

            // Scrolled state: note/avatar + one-line now-playing label + small search button.
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        alpha = compact
                        scaleX = 0.96f + compact * 0.04f
                        scaleY = 0.92f + compact * 0.08f
                    }
                    .padding(start = 9.dp, end = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BlobbyMascot(size = 31.dp, onTap = onMascotSpeak)
                Spacer(Modifier.width(9.dp))
                Column(
                    modifier = Modifier.weight(1f).clickable(enabled = compact > 0.85f, onClick = onOpen),
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(title, color = colors.text, fontWeight = FontWeight.SemiBold, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(artist, color = colors.muted, fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                IconButton(onClick = onOpenSearch, enabled = compact > 0.85f, modifier = Modifier.size(35.dp)) {
                    Icon(Icons.Filled.Search, contentDescription = "Поиск", tint = colors.primary, modifier = Modifier.size(20.dp))
                }
            }

            // Thin playback line is persistent in both shapes, like a tiny glass filament.
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
                    .height(2.dp)
                    .clip(CircleShape)
                    .background(colors.border.copy(alpha = 0.5f))
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(progressFraction.coerceIn(0f, 1f))
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(Brush.horizontalGradient(listOf(colors.secondary, colors.primary)))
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
    colors: GlitchPalette,
    preset: VisualPreset,
    onPlay: (Int) -> Unit,
    onAdd: () -> Unit
) {
    val matches = remember(queue, query) {
        queue.mapIndexed { index, track -> index to track }.filter { (_, track) ->
            query.isBlank() || track.title.contains(query.trim(), ignoreCase = true) || track.artist.contains(query.trim(), ignoreCase = true)
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Text("Поиск", color = colors.text, fontSize = 25.sp, fontWeight = FontWeight.Bold)
        Text("Ищи музыку в своей медиатеке", color = colors.muted, fontSize = 12.sp)
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            placeholder = { Text("Название или исполнитель") },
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
        Spacer(Modifier.height(12.dp))
        if (queue.isEmpty()) {
            GlitchPanel(
                modifier = Modifier.fillMaxWidth(), colors = colors, preset = preset,
                shape = RoundedCornerShape(25.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(22.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.LibraryMusic, contentDescription = null, tint = colors.primary, modifier = Modifier.size(38.dp))
                    Spacer(Modifier.height(9.dp))
                    Text("Медиатека пока пуста", color = colors.text, fontWeight = FontWeight.SemiBold)
                    Text("Добавь аудиофайлы — поиск будет работать по ним", color = colors.muted, fontSize = 11.sp, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = onAdd) { Text("Добавить музыку") }
                }
            }
        } else if (matches.isEmpty()) {
            Text("Ничего не найдено", color = colors.muted, modifier = Modifier.padding(top = 18.dp))
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(matches, key = { it.first }) { (index, track) ->
                    Surface(
                        modifier = Modifier.fillMaxWidth().clickable { onPlay(index) },
                        shape = if (preset == VisualPreset.MATERIAL3_EXPRESSIVE) RoundedCornerShape(18.dp, 25.dp, 18.dp, 25.dp) else RoundedCornerShape(18.dp),
                        color = colors.surface,
                        border = BorderStroke(1.dp, colors.border)
                    ) {
                        Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Surface(shape = RoundedCornerShape(11.dp), color = colors.primary.copy(alpha = 0.16f), modifier = Modifier.size(40.dp)) {
                                Box(contentAlignment = Alignment.Center) { Icon(Icons.Filled.MusicNote, contentDescription = null, tint = colors.primary) }
                            }
                            Spacer(Modifier.width(11.dp))
                            Column(Modifier.weight(1f)) {
                                Text(track.title, color = colors.text, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                Text(track.artist, color = colors.muted, maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 11.sp)
                            }
                            Icon(Icons.Filled.PlayArrow, contentDescription = "Воспроизвести", tint = colors.primary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OnlineScreen(
    modifier: Modifier,
    colors: GlitchPalette,
    preset: VisualPreset,
    onSearchYoutube: (String) -> Unit,
    onPlayDirectStream: (String) -> Unit,
    onOpenYoutubeTimestamp: (String) -> Unit,
    onPlayAudio: (String, String, String, Boolean) -> Unit,
    onOpenVideo: (String, String) -> Unit,
    onDownload: (ArchiveMediaItem, Boolean) -> Unit,
    onMascotSpeak: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var mediaKind by remember { mutableStateOf(ArchiveMediaKind.AUDIO) }
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<ArchiveMediaItem>>(emptyList()) }
    var searching by remember { mutableStateOf(false) }
    var resolvingId by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    var wifiOnly by remember { mutableStateOf(true) }
    var pendingDownload by remember { mutableStateOf<ArchiveMediaItem?>(null) }
    var directAudioUrl by remember { mutableStateOf("") }
    var confirmsDirectRights by remember { mutableStateOf(false) }

    var sponsorInput by remember { mutableStateOf("") }
    var sponsorLoading by remember { mutableStateOf(false) }
    var sponsorError by remember { mutableStateOf("") }
    var sponsorSegments by remember { mutableStateOf<List<SponsorBlockSegment>>(emptyList()) }
    var sponsorVideoId by remember { mutableStateOf("") }

    fun resolve(item: ArchiveMediaItem, action: String) {
        scope.launch {
            resolvingId = item.identifier
            error = ""
            try {
                val details = ArchiveMediaRepository.details(item)
                when (item.kind) {
                    ArchiveMediaKind.AUDIO -> {
                        val file = details.audioFile ?: throw IllegalStateException("В элементе нет поддерживаемого аудиофайла.")
                        when (action) {
                            "queue" -> onPlayAudio(file.downloadUrl, details.item.title, details.item.creator, true)
                            else -> onPlayAudio(file.downloadUrl, details.item.title, details.item.creator, false)
                        }
                    }
                    ArchiveMediaKind.VIDEO -> {
                        val file = details.videoFile ?: throw IllegalStateException("В элементе нет поддерживаемого видеофайла.")
                        onOpenVideo(file.downloadUrl, details.item.title)
                    }
                }
            } catch (failure: Exception) {
                error = failure.localizedMessage ?: "Не удалось получить файл из архива."
            } finally {
                resolvingId = ""
            }
        }
    }

    Column(
        modifier = modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        GlitchPanel(
            modifier = Modifier.fillMaxWidth(), colors = colors, preset = preset,
            shape = RoundedCornerShape(32.dp, 20.dp, 32.dp, 20.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(18.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BlobbyMascot(size = 58.dp, onTap = onMascotSpeak)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Глитчик Online", color = colors.text, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                    Text("Потоки, открытые записи и твоя медиатека", color = colors.muted, fontSize = 11.sp)
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(
                "Ищи музыку и видео в открытом каталоге. Онлайн-аудио попадает в ту же очередь, что и локальные файлы: перемотка, следующий трек, повтор, shuffle, скорость и фоновые системные кнопки.",
                color = colors.muted, fontSize = 12.sp, lineHeight = 17.sp
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = mediaKind == ArchiveMediaKind.AUDIO,
                onClick = { mediaKind = ArchiveMediaKind.AUDIO; results = emptyList(); error = "" },
                label = { Text("Музыка") },
                leadingIcon = { Icon(Icons.Filled.MusicNote, contentDescription = null) }
            )
            FilterChip(
                selected = mediaKind == ArchiveMediaKind.VIDEO,
                onClick = { mediaKind = ArchiveMediaKind.VIDEO; results = emptyList(); error = "" },
                label = { Text("Видео") },
                leadingIcon = { Icon(Icons.Filled.PlayCircle, contentDescription = null) }
            )
        }

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            label = { Text(if (mediaKind == ArchiveMediaKind.AUDIO) "Название, исполнитель, запись" else "Название фильма или видео") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            shape = RoundedCornerShape(if (preset == VisualPreset.MATERIAL3_EXPRESSIVE) 24.dp else 18.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = colors.text, unfocusedTextColor = colors.text,
                focusedBorderColor = colors.primary, unfocusedBorderColor = colors.border,
                focusedLabelColor = colors.primary, unfocusedLabelColor = colors.muted
            )
        )
        Button(
            onClick = {
                scope.launch {
                    searching = true
                    error = ""
                    results = emptyList()
                    try {
                        results = ArchiveMediaRepository.search(query, mediaKind)
                    } catch (failure: Exception) {
                        error = failure.localizedMessage ?: "Поиск временно недоступен."
                    } finally {
                        searching = false
                    }
                }
            },
            enabled = !searching,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = colors.onPrimary)
        ) {
            Icon(Icons.Filled.Search, contentDescription = null)
            Spacer(Modifier.width(7.dp))
            Text(if (searching) "Ищу в архиве…" else "Найти онлайн")
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = wifiOnly, onCheckedChange = { wifiOnly = it })
            Column(Modifier.weight(1f)) {
                Text("Скачивать только по Wi-Fi", color = colors.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Text("Загрузки идут через системный менеджер Android", color = colors.muted, fontSize = 10.sp)
            }
        }
        GlitchPanel(
            modifier = Modifier.fillMaxWidth(), colors = colors, preset = preset,
            shape = RoundedCornerShape(24.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp)
        ) {
            Text("Прямой онлайн-поток", color = colors.text, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            Text(
                "Добавь прямую HTTPS-ссылку на аудиофайл или интернет-радио. Поток использует тот же плеер и те же системные кнопки, но не сохраняется в офлайн-библиотеку.",
                color = colors.muted, fontSize = 11.sp, lineHeight = 15.sp
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = directAudioUrl,
                onValueChange = { directAudioUrl = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("Прямая HTTPS-ссылка на аудио") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = colors.text, unfocusedTextColor = colors.text,
                    focusedBorderColor = colors.primary, unfocusedBorderColor = colors.border,
                    focusedLabelColor = colors.primary, unfocusedLabelColor = colors.muted
                )
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = confirmsDirectRights, onCheckedChange = { confirmsDirectRights = it })
                Text("Источник разрешает стороннее воспроизведение", color = colors.muted, fontSize = 11.sp)
            }
            Button(
                onClick = { onPlayDirectStream(directAudioUrl.trim()) },
                enabled = confirmsDirectRights && directAudioUrl.startsWith("https://", ignoreCase = true),
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = colors.onPrimary)
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                Spacer(Modifier.width(7.dp))
                Text("Воспроизвести онлайн")
            }
        }

        if (error.isNotBlank()) Text(error, color = colors.secondary, fontSize = 12.sp)

        if (results.isNotEmpty()) {
            Text("Результаты · ${results.size}", color = colors.text, fontSize = 19.sp, fontWeight = FontWeight.Bold)
            results.forEach { item ->
                GlitchPanel(
                    modifier = Modifier.fillMaxWidth(), colors = colors, preset = preset,
                    shape = RoundedCornerShape(22.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            color = colors.primary.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(15.dp),
                            modifier = Modifier.size(45.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    if (item.kind == ArchiveMediaKind.AUDIO) Icons.Filled.MusicNote else Icons.Filled.PlayCircle,
                                    contentDescription = null, tint = colors.primary
                                )
                            }
                        }
                        Spacer(Modifier.width(11.dp))
                        Column(Modifier.weight(1f)) {
                            Text(item.title, color = colors.text, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(item.creator, color = colors.muted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(ArchiveMediaRepository.licenseLabel(item.licenseUrl), color = colors.secondary, fontSize = 10.sp)
                        }
                    }
                    Spacer(Modifier.height(9.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { resolve(item, "play") },
                            enabled = resolvingId != item.identifier,
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = colors.onPrimary)
                        ) {
                            Icon(if (item.kind == ArchiveMediaKind.AUDIO) Icons.Filled.PlayArrow else Icons.Filled.PlayCircle, contentDescription = null)
                            Spacer(Modifier.width(5.dp))
                            Text(if (item.kind == ArchiveMediaKind.AUDIO) "Слушать" else "Смотреть")
                        }
                        if (item.kind == ArchiveMediaKind.AUDIO) {
                            Button(
                                onClick = { resolve(item, "queue") },
                                enabled = resolvingId != item.identifier,
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = colors.surfaceStrong, contentColor = colors.text)
                            ) {
                                Icon(Icons.Filled.QueueMusic, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text("В очередь")
                            }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(
                            onClick = { pendingDownload = item },
                            enabled = resolvingId != item.identifier
                        ) { Text(if (item.kind == ArchiveMediaKind.AUDIO) "Скачать трек" else "Скачать видео") }
                        Spacer(Modifier.weight(1f))
                        TextButton(onClick = { onOpenYoutubeTimestamp("https://archive.org/details/${item.identifier}") }) {
                            Text("Источник")
                        }
                    }
                    if (resolvingId == item.identifier) Text("Проверяю файл и лицензию…", color = colors.muted, fontSize = 10.sp)
                }
            }
        } else if (!searching) {
            Text(
                "Пока пусто. Поиск использует Internet Archive и показывает только элементы с распознанными Creative Commons / Public Domain метаданными. Перед скачиванием проверяй страницу прав конкретного элемента.",
                color = colors.muted, fontSize = 11.sp, lineHeight = 16.sp
            )
        }

        GlitchPanel(
            modifier = Modifier.fillMaxWidth(), colors = colors, preset = preset,
            shape = RoundedCornerShape(27.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp)
        ) {
            Text("SponsorBlock", color = colors.text, fontSize = 19.sp, fontWeight = FontWeight.Bold)
            Text(
                "Сегменты спонсорских вставок и других категорий. ID видео отправляется не напрямую: поиск выполняется по первым четырём символам SHA-256.",
                color = colors.muted, fontSize = 11.sp, lineHeight = 16.sp
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = sponsorInput,
                onValueChange = { sponsorInput = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text("Ссылка или ID YouTube-видео") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = colors.text, unfocusedTextColor = colors.text,
                    focusedBorderColor = colors.primary, unfocusedBorderColor = colors.border
                )
            )
            Button(
                onClick = {
                    scope.launch {
                        sponsorLoading = true
                        sponsorError = ""
                        sponsorSegments = emptyList()
                        sponsorVideoId = SponsorBlockRepository.extractVideoId(sponsorInput).orEmpty()
                        try {
                            sponsorSegments = SponsorBlockRepository.segmentsFor(sponsorInput)
                        } catch (failure: Exception) {
                            sponsorError = failure.localizedMessage ?: "Не удалось получить сегменты SponsorBlock."
                        } finally {
                            sponsorLoading = false
                        }
                    }
                },
                enabled = !sponsorLoading && sponsorInput.isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = colors.surfaceStrong, contentColor = colors.text)
            ) { Text(if (sponsorLoading) "Проверяю…" else "Найти сегменты") }

            if (sponsorError.isNotBlank()) {
                Text(sponsorError, color = colors.secondary, fontSize = 11.sp)
            } else if (sponsorVideoId.isNotBlank() && sponsorSegments.isEmpty() && !sponsorLoading) {
                Text("Для этого видео сегменты не найдены.", color = colors.muted, fontSize = 11.sp)
            }
            sponsorSegments.forEach { segment ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(15.dp),
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.border)
                ) {
                    Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(segment.category.replace('_', ' '), color = colors.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            Text(
                                "${formatSponsorTime(segment.startSeconds)}–${formatSponsorTime(segment.endSeconds)} · ${segment.votes} голосов",
                                color = colors.muted, fontSize = 10.sp
                            )
                            if (segment.description.isNotBlank()) {
                                Text(segment.description, color = colors.muted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        TextButton(
                            onClick = {
                                val timestamp = segment.endSeconds.toInt().coerceAtLeast(0)
                                onOpenYoutubeTimestamp("https://www.youtube.com/watch?v=$sponsorVideoId&t=${timestamp}s")
                            }
                        ) { Text("Перейти") }
                    }
                }
            }
            Text(
                "Переход открывает официальный YouTube на отметке после сегмента. Это companion, а не встроенный автоскип: приложение не управляет YouTube-плеером и не удаляет его рекламу. SponsorBlock data: CC BY-NC-SA 4.0 · attribution to SponsorBlock contributors.",
                color = colors.muted, fontSize = 10.sp, lineHeight = 15.sp
            )
        }

        TextButton(onClick = { onSearchYoutube(query) }) {
            Text("Искать этот запрос на официальном YouTube")
        }
        Text(
            "Каталог загружает только прямые файлы Internet Archive с распознаваемой лицензией. Произвольные HTTPS-потоки воспроизводятся без загрузки и без обхода прав доступа. Страницы YouTube, Spotify, SoundCloud, DRM и закрытых сервисов не извлекаются и не скачиваются.",
            color = colors.muted, fontSize = 10.sp, lineHeight = 15.sp
        )
        Spacer(Modifier.height(14.dp))
    }

    pendingDownload?.let { item ->
        AlertDialog(
            onDismissRequest = { pendingDownload = null },
            title = { Text("Перед загрузкой") },
            text = {
                Text(
                    "Архив сообщает: ${ArchiveMediaRepository.licenseLabel(item.licenseUrl)}. Проверь страницу archive.org/details/${item.identifier}: права на конкретный файл могут отличаться от общей карточки. Загрузка будет только с archive.org/download, без обхода ограничений."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    pendingDownload = null
                    onDownload(item, wifiOnly)
                }) { Text("Проверил — скачать") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDownload = null }) { Text("Отмена") }
            }
        )
    }
}

private fun formatSponsorTime(seconds: Double): String {
    val total = seconds.toInt().coerceAtLeast(0)
    return "%d:%02d".format(Locale.ROOT, total / 60, total % 60)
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
                itemsIndexed(queue) { index, track ->
                    val isCurrent = index == currentIndex
                    Surface(
                        modifier = Modifier.fillMaxWidth().clickable { onPlay(index) }.animateContentSize(),
                        shape = when (colors.componentLanguage) {
                            ComponentLanguage.GEOMETRIC, ComponentLanguage.DASHBOARD -> RoundedCornerShape(7.dp)
                            ComponentLanguage.CHAT, ComponentLanguage.BUBBLE -> RoundedCornerShape(22.dp, 22.dp, 7.dp, 22.dp)
                            ComponentLanguage.MINIMAL, ComponentLanguage.FLAT -> RoundedCornerShape(12.dp)
                            else -> RoundedCornerShape(if (colors.cornerRadiusDp > 0) colors.cornerRadiusDp.dp else 19.dp)
                        },
                        color = if (isCurrent) colors.primary.copy(alpha = 0.16f) else colors.surface,
                        border = BorderStroke(1.dp, if (isCurrent) colors.primary.copy(alpha = 0.55f) else colors.border)
                    ) {
                        Row(modifier = Modifier.padding(horizontal = if (colors.compactDensity) 9.dp else 14.dp, vertical = if (colors.compactDensity) 8.dp else 13.dp), verticalAlignment = Alignment.CenterVertically) {
                            Surface(shape = RoundedCornerShape(13.dp), color = colors.surfaceStrong, modifier = Modifier.size(42.dp)) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(if (isCurrent) Icons.Filled.GraphicEq else Icons.Filled.Album, contentDescription = null, tint = if (isCurrent) colors.primary else colors.muted)
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(track.title, color = colors.text, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium)
                                Text(track.artist, color = colors.muted, fontSize = 11.sp)
                            }
                            if (isCurrent) Icon(Icons.Filled.GraphicEq, contentDescription = "Сейчас играет", tint = colors.primary)
                            else Text("${index + 1}", color = colors.muted, fontSize = 12.sp)
                        }
                    }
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
    designProfile: DesignProfile,
    onDesignProfileSelected: (DesignProfile) -> Unit,
    accentChoice: AccentChoice,
    onAccentChoiceSelected: (AccentChoice) -> Unit,
    surfaceTreatment: SurfaceTreatment,
    onSurfaceTreatmentSelected: (SurfaceTreatment) -> Unit,
    customPrimaryHex: String,
    customBackgroundHex: String,
    customSurfaceHex: String,
    customCornerRadiusDp: Int,
    navigationOverride: NavigationStyle,
    playerLayoutOverride: PlayerLayout,
    artworkOverride: ArtworkShape,
    densityOverride: DensityChoice,
    playerEngineOverride: ComponentEngineOverride,
    miniPlayerEngineOverride: ComponentEngineOverride,
    navigationEngineOverride: ComponentEngineOverride,
    panelsEngineOverride: ComponentEngineOverride,
    onComponentEngineOverridesChange: (ComponentEngineOverride, ComponentEngineOverride, ComponentEngineOverride, ComponentEngineOverride) -> Unit,
    miniPlayerPosition: MiniPlayerPosition,
    onMiniPlayerPositionChange: (MiniPlayerPosition) -> Unit,
    energySaver: Boolean,
    keepScreenOn: Boolean,
    onKeepScreenOnChange: (Boolean) -> Unit,
    onOpenSpotify: () -> Unit,
    onOpenExternalService: (String) -> Unit,
    onPlayStreamUrl: (String) -> Unit,
    onCustomPaletteChange: (String, String, String, Int) -> Unit,
    onLayoutOverridesChange: (NavigationStyle, PlayerLayout, ArtworkShape, DensityChoice) -> Unit,
    onEnergySaverChange: (Boolean) -> Unit,
    onExportTheme: () -> Unit,
    onImportTheme: () -> Unit,

) {
    var customPrimaryInput by remember(customPrimaryHex) { mutableStateOf(customPrimaryHex) }
    var customBackgroundInput by remember(customBackgroundHex) { mutableStateOf(customBackgroundHex) }
    var customSurfaceInput by remember(customSurfaceHex) { mutableStateOf(customSurfaceHex) }
    var customCornerRadiusInput by remember(customCornerRadiusDp) { mutableFloatStateOf(customCornerRadiusDp.toFloat()) }
    var directStreamUrl by remember { mutableStateOf("") }
    var confirmsStreamRights by remember { mutableStateOf(false) }
    var profileSearch by remember { mutableStateOf("") }
    val visibleProfiles = DesignProfile.entries.filter { profile ->
        profile.title.contains(profileSearch.trim(), ignoreCase = true) ||
            profile.description.contains(profileSearch.trim(), ignoreCase = true)
    }
    Column(modifier = modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
        Text("Design Studio", color = colors.text, fontSize = 25.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(5.dp))
        Text("Собирай собственный стиль из независимых элементов", color = colors.muted, fontSize = 12.sp)
        Spacer(Modifier.height(20.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Palette, contentDescription = null, tint = colors.primary)
            Spacer(Modifier.width(9.dp))
            Text("Готовые стили", color = colors.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(6.dp))
        Text(
            "Каждый профиль меняет не только цвета: он задаёт композицию плеера, форму обложек, геометрию карточек, плотность списка и вид нижней навигации. Это оригинальные реализации по функциональному настроению, без копирования чужих экранов.",
            color = colors.muted, fontSize = 11.sp, lineHeight = 16.sp
        )
        Spacer(Modifier.height(11.dp))
        OutlinedTextField(
            value = profileSearch,
            onValueChange = { profileSearch = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            label = { Text("Найти стиль или приложение") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            shape = RoundedCornerShape(18.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = colors.text,
                unfocusedTextColor = colors.text,
                focusedBorderColor = colors.primary,
                unfocusedBorderColor = colors.border,
                focusedLabelColor = colors.primary,
                unfocusedLabelColor = colors.muted
            )
        )
        Text(
            "${visibleProfiles.size} из ${DesignProfile.entries.size} стилей",
            color = colors.muted,
            fontSize = 10.sp
        )
        if (visibleProfiles.isEmpty()) {
            Text("Подходящего стиля не найдено.", color = colors.muted, fontSize = 12.sp)
        } else {
            visibleProfiles.forEach { profile ->
                DesignProfileCard(profile = profile, selected = designProfile == profile) {
                    onDesignProfileSelected(profile)
                }
                Spacer(Modifier.height(8.dp))
            }
        }

        Spacer(Modifier.height(10.dp))
        Text("Движок и анимации", color = colors.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Text(
            "Liquid Glass добавляет мягкие блики без постоянного размытия; Material 3 Expressive использует выразительные формы и пружинящие переходы.",
            color = colors.muted, fontSize = 11.sp, lineHeight = 16.sp
        )
        Spacer(Modifier.height(11.dp))
        VisualPreset.entries.forEach { preset ->
            PresetCard(preset = preset, selected = selectedPreset == preset, onClick = { onPresetSelected(preset) })
            Spacer(Modifier.height(10.dp))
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

        Spacer(Modifier.height(17.dp))
        Text("Своя палитра", color = colors.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Text(
            "Введи HEX-цвета. Допустимы #RRGGBB или #AARRGGBB. Пустое поле оставляет цвет выбранного стиля.",
            color = colors.muted, fontSize = 11.sp, lineHeight = 16.sp
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = customPrimaryInput, onValueChange = { customPrimaryInput = it },
            modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("Акцент · например #FF9BC5") },
            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = colors.text, unfocusedTextColor = colors.text, focusedBorderColor = colors.primary, unfocusedBorderColor = colors.border)
        )
        Spacer(Modifier.height(7.dp))
        OutlinedTextField(
            value = customBackgroundInput, onValueChange = { customBackgroundInput = it },
            modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("Фон · например #101820") },
            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = colors.text, unfocusedTextColor = colors.text, focusedBorderColor = colors.primary, unfocusedBorderColor = colors.border)
        )
        Spacer(Modifier.height(7.dp))
        OutlinedTextField(
            value = customSurfaceInput, onValueChange = { customSurfaceInput = it },
            modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("Панели · например #263238") },
            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = colors.text, unfocusedTextColor = colors.text, focusedBorderColor = colors.primary, unfocusedBorderColor = colors.border)
        )
        Text(
            "Радиус углов: " + if (customCornerRadiusInput.toInt() == 0) "по выбранному стилю" else customCornerRadiusInput.toInt().toString() + " dp",
            color = colors.text, fontSize = 13.sp, fontWeight = FontWeight.Medium
        )
        Slider(
            value = customCornerRadiusInput,
            onValueChange = { customCornerRadiusInput = it },
            valueRange = 0f..36f,
            steps = 35
        )

        Spacer(Modifier.height(17.dp))
        Text("UI-конструктор движков", color = colors.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Text("Material 3 Expressive и Liquid Glass остаются самостоятельными пресетами. Здесь можно назначить свой движок каждому компоненту или оставить «Как в основе».", color = colors.muted, fontSize = 11.sp, lineHeight = 15.sp)
        ThemeOptionPicker(
            title = "Полноэкранный плеер",
            selected = playerEngineOverride,
            options = ComponentEngineOverride.entries,
            titleOf = { it.title },
            colors = colors,
            onSelected = { onComponentEngineOverridesChange(it, miniPlayerEngineOverride, navigationEngineOverride, panelsEngineOverride) }
        )
        ThemeOptionPicker(
            title = "Мини-плеер",
            selected = miniPlayerEngineOverride,
            options = ComponentEngineOverride.entries,
            titleOf = { it.title },
            colors = colors,
            onSelected = { onComponentEngineOverridesChange(playerEngineOverride, it, navigationEngineOverride, panelsEngineOverride) }
        )
        ThemeOptionPicker(
            title = "Нижняя навигация",
            selected = navigationEngineOverride,
            options = ComponentEngineOverride.entries,
            titleOf = { it.title },
            colors = colors,
            onSelected = { onComponentEngineOverridesChange(playerEngineOverride, miniPlayerEngineOverride, it, panelsEngineOverride) }
        )
        ThemeOptionPicker(
            title = "Карточки и панели",
            selected = panelsEngineOverride,
            options = ComponentEngineOverride.entries,
            titleOf = { it.title },
            colors = colors,
            onSelected = { onComponentEngineOverridesChange(playerEngineOverride, miniPlayerEngineOverride, navigationEngineOverride, it) }
        )
        ThemeOptionPicker(
            title = "Расположение мини-плеера",
            selected = miniPlayerPosition,
            options = MiniPlayerPosition.entries,
            titleOf = { it.title },
            colors = colors,
            onSelected = onMiniPlayerPositionChange
        )
        Spacer(Modifier.height(12.dp))
        Text("Геометрия и композиция", color = colors.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        ThemeOptionPicker(
            title = "Навигация",
            selected = navigationOverride,
            options = NavigationStyle.entries,
            titleOf = { it.title },
            colors = colors,
            onSelected = { onLayoutOverridesChange(it, playerLayoutOverride, artworkOverride, densityOverride) }
        )
        ThemeOptionPicker(
            title = "Композиция плеера",
            selected = playerLayoutOverride,
            options = PlayerLayout.entries,
            titleOf = { it.title },
            colors = colors,
            onSelected = { onLayoutOverridesChange(navigationOverride, it, artworkOverride, densityOverride) }
        )
        ThemeOptionPicker(
            title = "Форма обложек",
            selected = artworkOverride,
            options = ArtworkShape.entries,
            titleOf = { it.title },
            colors = colors,
            onSelected = { onLayoutOverridesChange(navigationOverride, playerLayoutOverride, it, densityOverride) }
        )
        ThemeOptionPicker(
            title = "Плотность списков",
            selected = densityOverride,
            options = DensityChoice.entries,
            titleOf = { it.title },
            colors = colors,
            onSelected = { onLayoutOverridesChange(navigationOverride, playerLayoutOverride, artworkOverride, it) }
        )

        Spacer(Modifier.height(17.dp))
        Text("Поведение приложения", color = colors.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), color = colors.surface, border = BorderStroke(1.dp, colors.border)) {
            Column(Modifier.padding(horizontal = 13.dp, vertical = 8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Не выключать экран", color = colors.text, fontWeight = FontWeight.SemiBold)
                        Text("Пока Glitchik открыт на переднем плане", color = colors.muted, fontSize = 10.sp)
                    }
                    Switch(checked = keepScreenOn, onCheckedChange = onKeepScreenOnChange)
                }
            }
        }
        Spacer(Modifier.height(17.dp))
        Text("Экономия энергии", color = colors.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = colors.surface,
            border = BorderStroke(1.dp, colors.border)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Бережный режим", color = colors.text, fontWeight = FontWeight.SemiBold)
                    Text("Убирает постоянные анимации маскота, уменьшает частоту обновления прогресса и анимации интерфейса.", color = colors.muted, fontSize = 10.sp, lineHeight = 14.sp)
                }
                Switch(checked = energySaver, onCheckedChange = onEnergySaverChange)
            }
        }

        Spacer(Modifier.height(17.dp))
        Button(
            onClick = {
                val primaryValid = customPrimaryInput.isBlank() || parseHexColor(customPrimaryInput) != null
                val backgroundValid = customBackgroundInput.isBlank() || parseHexColor(customBackgroundInput) != null
                val surfaceValid = customSurfaceInput.isBlank() || parseHexColor(customSurfaceInput) != null
                if (primaryValid && backgroundValid && surfaceValid) {
                    onCustomPaletteChange(customPrimaryInput.trim(), customBackgroundInput.trim(), customSurfaceInput.trim(), customCornerRadiusInput.toInt())
                }
            },
            enabled = (customPrimaryInput.isBlank() || parseHexColor(customPrimaryInput) != null) &&
                (customBackgroundInput.isBlank() || parseHexColor(customBackgroundInput) != null) &&
                (customSurfaceInput.isBlank() || parseHexColor(customSurfaceInput) != null),
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = colors.surfaceStrong, contentColor = colors.text)
        ) { Text("Применить свою палитру") }
        Spacer(Modifier.height(17.dp))
        Text("Перенос темы", color = colors.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Text(
            "Экспортируй свой стиль в JSON или импортируй файл темы Glitchik на другом устройстве. Файл содержит только настройки оформления.",
            color = colors.muted, fontSize = 11.sp, lineHeight = 16.sp
        )
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = onExportTheme,
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = colors.surfaceStrong, contentColor = colors.text)
            ) { Text("Экспорт JSON") }
            Button(
                onClick = onImportTheme,
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = colors.onPrimary)
            ) { Text("Импорт JSON") }
        }

        Spacer(Modifier.height(20.dp))
        Text("Spotify", color = colors.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Text(
            "Spotify открывается в официальном приложении. Это не вход в аккаунт Glitchik и не подключение Spotify API. Встроенная привязка Spotify Platform в этой сборке отключена по правилам допуска Spotify для несовершеннолетних пользователей.",
            color = colors.muted, fontSize = 11.sp, lineHeight = 16.sp
        )
        Spacer(Modifier.height(8.dp))
        Button(
            onClick = onOpenSpotify,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = colors.surfaceStrong, contentColor = colors.text)
        ) { Text("Открыть Spotify") }

        Spacer(Modifier.height(17.dp))
        Text("Другие сервисы", color = colors.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Text(
            "Пока здесь только переходы в официальные приложения. Встроенная OAuth/аккаунтная привязка для этих источников не готова; статус не будет выдаваться за подключённый.",
            color = colors.muted, fontSize = 10.sp, lineHeight = 14.sp
        )
        ServiceLinkTile("YouTube Music", "Официальный клиент · собственные реклама и офлайн-режимы", "https://music.youtube.com/", colors, onOpenExternalService)
        ServiceLinkTile("SoundCloud", "API требует регистрации приложения и защищённого серверного client secret", "https://soundcloud.com/", colors, onOpenExternalService)
        ServiceLinkTile("VK", "Официальный VK · встроенная аудиоавторизация не подключена", "https://vk.com/", colors, onOpenExternalService)
        ServiceLinkTile("Discord", "Аккаунтная интеграция не подключена · не источник аудио", "https://discord.com/app", colors, onOpenExternalService)
        ServiceLinkTile("Steam", "Профиль и игровые функции · не источник аудио", "https://steamcommunity.com/", colors, onOpenExternalService)
        ServiceLinkTile("Telegram", "Официальный Telegram · TDLib/аккаунтная интеграция не подключена", "https://web.telegram.org/", colors, onOpenExternalService)

        Spacer(Modifier.height(20.dp))
        Text("Быстрый доступ к инструментам", color = colors.text, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Text(
            "Это ярлыки для открытия официальных приложений и сайтов. Они не подключают аккаунты и не передают данные Glitchik в эти сервисы. Для настоящей синхронизации нужны отдельные официальные API и OAuth-разрешения.",
            color = colors.muted, fontSize = 11.sp, lineHeight = 16.sp
        )
        Spacer(Modifier.height(9.dp))
        ServiceLinkTile("ChatGPT · Рассуждение / Deep Research / Учёба", "Открывает ChatGPT; режимы доступны внутри самого ChatGPT и не встраиваются в плеер", "https://chatgpt.com/", colors, onOpenExternalService)
        ServiceLinkTile("Gmail", "Официальная почта Google · пока только переход, без чтения писем из Glitchik", "https://mail.google.com/", colors, onOpenExternalService)
        ServiceLinkTile("Google Calendar", "Официальный календарь Google · без доступа к событиям из Glitchik", "https://calendar.google.com/", colors, onOpenExternalService)
        ServiceLinkTile("Canva", "Открыть редактор Canva", "https://www.canva.com/", colors, onOpenExternalService)
        ServiceLinkTile("Adobe Creative Cloud", "Открыть веб-сервисы Adobe", "https://www.adobe.com/creativecloud.html", colors, onOpenExternalService)
        ServiceLinkTile("AI Voice Generator", "Справка по официальному API синтеза речи OpenAI; генератор не встроен в приложение", "https://platform.openai.com/docs/guides/text-to-speech", colors, onOpenExternalService)
        ServiceLinkTile("OpenArt", "Открыть инструменты OpenArt", "https://openart.ai/", colors, onOpenExternalService)
        ServiceLinkTile("Picsart", "Открыть инструменты Picsart", "https://picsart.com/", colors, onOpenExternalService)
        ServiceLinkTile("Code · GitHub", "Репозиторий, код и совместная разработка", "https://github.com/", colors, onOpenExternalService)
        ServiceLinkTile("Test Android Apps · Ramus", "Открыть Android-эмулятор и сервис тестирования", "https://ramus.dev/", colors, onOpenExternalService)
        ServiceLinkTile("Mobile App Builder · Adalo", "Открыть веб-конструктор приложений; это внешний сервис, не встроенный конструктор", "https://www.adalo.com/", colors, onOpenExternalService)
        ServiceLinkTile("Spotify", "Официальный Spotify; воспроизведение и аккаунт остаются под контролем Spotify", "https://open.spotify.com/", colors, onOpenExternalService)
        ServiceLinkTile("Figma", "Открыть редактор интерфейсов Figma", "https://www.figma.com/", colors, onOpenExternalService)
        ServiceLinkTile("OpenAI Platform", "Документация и настройки разработчика; API-ключ нужно создавать отдельно", "https://platform.openai.com/", colors, onOpenExternalService)

        Text("Онлайн-воспроизведение", color = colors.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Text(
            "Можно открыть прямую HTTPS-ссылку на аудиофайл или интернет-радиопоток, если источник разрешает такое воспроизведение. Это только потоковое воспроизведение: Glitchik не скачивает, не сохраняет и не извлекает музыку из страниц сервисов. Для Spotify, YouTube, SoundCloud и других сервисов используй их официальные приложения.",
            color = colors.muted, fontSize = 11.sp, lineHeight = 16.sp
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = directStreamUrl,
            onValueChange = { directStreamUrl = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Прямая HTTPS-ссылка на аудиопоток") },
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
            Checkbox(checked = confirmsStreamRights, onCheckedChange = { confirmsStreamRights = it })
            Text("Я имею право слушать этот поток из стороннего плеера", color = colors.muted, fontSize = 11.sp)
        }
        Button(
            onClick = { onPlayStreamUrl(directStreamUrl.trim()) },
            enabled = confirmsStreamRights && directStreamUrl.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = colors.onPrimary)
        ) {
            Icon(Icons.Filled.PlayArrow, contentDescription = null)
            Spacer(Modifier.width(7.dp))
            Text("Воспроизвести поток")
        }

        Spacer(Modifier.height(22.dp))
        Text("Что уже предусмотрено", color = colors.text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        InfoTile("Без встроенной рекламы", "В Glitchik нет рекламных блоков или рекламного SDK; локальная музыка не требует подписки", Icons.Filled.GraphicEq, colors)
        InfoTile("Фоновое воспроизведение", "Media3 MediaSessionService · системные медиакнопки · локальные треки", Icons.Filled.PlayCircle, colors)
        InfoTile("Сервисы", "Подключения добавляются отдельными адаптерами только в пределах разрешённых функций", Icons.Filled.FolderOpen, colors)
        InfoTile("YouTube", "Поиск и просмотр открываются в официальном приложении или браузере; фон и скачивание не обходятся", Icons.Filled.PlayCircle, colors)
        Spacer(Modifier.height(12.dp))
        Text(
            "Оформление сохраняется на устройстве. Названия и логотипы сторонних сервисов не копируются; будущие подключения будут обозначаться как независимые интеграции. Glitchik воспроизводит локальные файлы и разрешённые прямые аудиопотоки; он не извлекает музыку из страниц сервисов и не обходит их ограничения.",
            color = colors.muted, fontSize = 11.sp, lineHeight = 16.sp
        )
        Spacer(Modifier.height(22.dp))
    }
}

@Composable
private fun PresetCard(preset: VisualPreset, selected: Boolean, onClick: () -> Unit) {
    val isLiquid = preset == VisualPreset.LIQUID_GLASS
    val preview = if (isLiquid) {
        listOf(Color(0xFF604E83), Color(0xFF326B78), Color(0xFF1C2038))
    } else {
        listOf(Color(0xFF8C68C4), Color(0xFF587FA8), Color(0xFF61A58F))
    }
    val scale by animateFloatAsState(
        targetValue = if (selected) 1f else 0.985f,
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>(),
        label = "preset-card-motion"
    )
    Surface(
        modifier = Modifier.fillMaxWidth().graphicsLayer { scaleX = scale; scaleY = scale }.clickable(onClick = onClick).animateContentSize(),
        shape = if (isLiquid) RoundedCornerShape(25.dp) else RoundedCornerShape(19.dp, 29.dp, 19.dp, 29.dp),
        color = if (selected) Color(0x263EBAA0) else Color(0x14FFFFFF),
        border = BorderStroke(1.dp, if (selected) Color(0xFF9CE9DC) else Color(0x30FFFFFF))
    ) {
        Row(modifier = Modifier.padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(width = 68.dp, height = 68.dp).clip(if (isLiquid) RoundedCornerShape(21.dp) else RoundedCornerShape(17.dp, 25.dp, 17.dp, 25.dp)).background(Brush.linearGradient(preview)),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    modifier = Modifier.size(33.dp),
                    shape = if (isLiquid) CircleShape else RoundedCornerShape(12.dp, 19.dp, 12.dp, 19.dp),
                    color = Color.White.copy(alpha = if (isLiquid) 0.24f else 0.30f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f))
                ) { }
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(preset.title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                Text(preset.description, color = Color(0xFFC4BED0), fontSize = 11.sp, lineHeight = 15.sp)
                if (selected) {
                    Spacer(Modifier.height(7.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Check, contentDescription = null, tint = Color(0xFF9CE9DC), modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Выбрано", color = Color(0xFF9CE9DC), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun DesignProfileCard(
    profile: DesignProfile,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = remember(profile) { profilePalette(profile, basePaletteFor(VisualPreset.LIQUID_GLASS)) }
    val cardShape = when (colors.componentLanguage) {
        ComponentLanguage.GEOMETRIC, ComponentLanguage.DASHBOARD, ComponentLanguage.TERMINAL,
        ComponentLanguage.EDITOR, ComponentLanguage.TEST_LAB, ComponentLanguage.DEVICE_LAB,
        ComponentLanguage.REPOSITORY, ComponentLanguage.AI_STUDIO -> RoundedCornerShape(8.dp)
        ComponentLanguage.CHAT, ComponentLanguage.BUBBLE -> RoundedCornerShape(22.dp, 22.dp, 7.dp, 22.dp)
        ComponentLanguage.MINIMAL, ComponentLanguage.FLAT, ComponentLanguage.MAIL,
        ComponentLanguage.CALENDAR -> RoundedCornerShape(13.dp)
        ComponentLanguage.CANVAS, ComponentLanguage.REMIX, ComponentLanguage.ARTWORK ->
            RoundedCornerShape(24.dp, 12.dp, 24.dp, 12.dp)
        ComponentLanguage.VOICE -> RoundedCornerShape(18.dp, 26.dp, 18.dp, 26.dp)
        ComponentLanguage.BUILDER, ComponentLanguage.FIGMA, ComponentLanguage.CHATGPT,
        ComponentLanguage.NOTE, ComponentLanguage.PRONOTE, ComponentLanguage.KITCHEN ->
            RoundedCornerShape(18.dp)
        ComponentLanguage.YUMA, ComponentLanguage.CONVX ->
            RoundedCornerShape(25.dp, 14.dp, 25.dp, 14.dp)
        ComponentLanguage.NAMIDA, ComponentLanguage.SIMPLE_MUSIC, ComponentLanguage.ANDROID_MUSIC,
        ComponentLanguage.RAAZI, ComponentLanguage.AOSP ->
            RoundedCornerShape(14.dp)
        else -> RoundedCornerShape(if (colors.cornerRadiusDp > 0) colors.cornerRadiusDp.dp else 19.dp)
    }
    val artShape = when (colors.artworkShape) {
        ArtworkShape.AUTO -> RoundedCornerShape(12.dp)
        ArtworkShape.ROUNDED -> RoundedCornerShape(12.dp)
        ArtworkShape.SQUARE -> RoundedCornerShape(3.dp)
        ArtworkShape.CIRCLE -> CircleShape
        ArtworkShape.ASYMMETRIC -> RoundedCornerShape(17.dp, 5.dp, 17.dp, 5.dp)
    }
    Surface(
        modifier = Modifier.fillMaxWidth().testTag("design-profile-${profile.name}").clickable(onClick = onClick).animateContentSize(),
        shape = cardShape,
        color = colors.surfaceStrong,
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) colors.primary else colors.border)
    ) {
        Row(
            Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(profile.title, color = colors.text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Spacer(Modifier.height(3.dp))
                Text(profile.description, color = colors.muted, fontSize = 10.sp, lineHeight = 13.sp)
                Spacer(Modifier.height(7.dp))
                Text(
                    when (colors.playerLayout) {
                        PlayerLayout.AUTO -> "Композиция из профиля"
                        PlayerLayout.CENTER_HERO -> "Обложка по центру · крупный плеер"
                        PlayerLayout.WIDE_ART -> "Широкая обложка · плоская навигация"
                        PlayerLayout.COMPACT_ART -> "Компактный плеер · плотные списки"
                        PlayerLayout.FULL_BLEED -> "Большая обложка · постерная композиция"
                        PlayerLayout.SPLIT_DETAILS -> "Разделённая композиция · панельные блоки"
                    },
                    color = colors.secondary,
                    fontSize = 9.sp,
                    lineHeight = 12.sp
                )
                Text(
                    if (colors.isLightTheme) "Светлая палитра · отдельная типографическая иерархия"
                    else "Тёмная палитра · контрастные панели и акценты",
                    color = colors.muted,
                    fontSize = 9.sp,
                    lineHeight = 12.sp
                )
                if (selected) {
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Check, contentDescription = null, tint = colors.primary, modifier = Modifier.size(13.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Активен целиком", color = colors.primary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Spacer(Modifier.width(10.dp))
            Box(
                Modifier.width(104.dp).height(96.dp).clip(RoundedCornerShape(12.dp))
                    .background(colors.backgroundBottom)
                    .border(1.dp, colors.border.copy(alpha = 0.8f), RoundedCornerShape(12.dp))
                    .padding(6.dp)
            ) {
                Column(Modifier.fillMaxSize()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(6.dp).clip(CircleShape).background(colors.primary))
                        Spacer(Modifier.width(4.dp))
                        Box(Modifier.weight(1f).height(3.dp).clip(CircleShape).background(colors.muted.copy(alpha = 0.55f)))
                        Box(Modifier.size(9.dp).clip(CircleShape).background(colors.secondary.copy(alpha = 0.7f)))
                    }
                    Spacer(Modifier.height(5.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier.size(39.dp).clip(artShape)
                                .background(Brush.linearGradient(listOf(colors.coverStart, colors.coverMiddle, colors.coverEnd)))
                        )
                        Spacer(Modifier.width(5.dp))
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Box(Modifier.fillMaxWidth(0.92f).height(4.dp).clip(CircleShape).background(colors.text.copy(alpha = 0.9f)))
                            Box(Modifier.fillMaxWidth(0.62f).height(3.dp).clip(CircleShape).background(colors.muted.copy(alpha = 0.72f)))
                            Box(Modifier.fillMaxWidth(0.42f).height(3.dp).clip(CircleShape).background(colors.secondary.copy(alpha = 0.7f)))
                        }
                    }
                    Spacer(Modifier.height(5.dp))
                    repeat(if (colors.compactDensity) 3 else 2) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(8.dp).clip(artShape).background(colors.secondary.copy(alpha = 0.45f)))
                            Spacer(Modifier.width(4.dp))
                            Box(Modifier.weight(1f).height(3.dp).clip(CircleShape).background(colors.text.copy(alpha = 0.46f)))
                        }
                        Spacer(Modifier.height(3.dp))
                    }
                    Spacer(Modifier.weight(1f))
                    Row(
                        Modifier.fillMaxWidth().clip(
                            when (colors.navigationStyle) {
                                NavigationStyle.AUTO -> RoundedCornerShape(20.dp)
                                NavigationStyle.SQUARE_TABS -> RoundedCornerShape(3.dp)
                                NavigationStyle.FLAT_BAR -> RoundedCornerShape(0.dp)
                                NavigationStyle.BUBBLE_BAR -> RoundedCornerShape(20.dp)
                                NavigationStyle.COMPACT_DOCK -> RoundedCornerShape(8.dp)
                                NavigationStyle.FLOATING_PILL -> RoundedCornerShape(20.dp)
                            }
                        ).background(colors.surface),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        repeat(3) { Box(Modifier.padding(vertical = 4.dp).size(5.dp).clip(CircleShape).background(colors.primary.copy(alpha = 0.78f))) }
                    }
                }
            }
        }
    }
}

@Composable
private fun <T> ThemeOptionPicker(
    title: String,
    selected: T,
    options: List<T>,
    titleOf: (T) -> String,
    colors: GlitchPalette,
    onSelected: (T) -> Unit
) {
    Column(Modifier.fillMaxWidth().padding(top = 12.dp)) {
        Text(title, color = colors.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(7.dp))
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            options.forEach { option ->
                val isSelected = option == selected
                Surface(
                    modifier = Modifier.clickable { onSelected(option) },
                    shape = RoundedCornerShape(if (isSelected) 18.dp else 12.dp),
                    color = if (isSelected) colors.primary.copy(alpha = 0.20f) else colors.surface,
                    border = BorderStroke(1.dp, if (isSelected) colors.primary else colors.border)
                ) {
                    Text(
                        titleOf(option),
                        color = if (isSelected) colors.primary else colors.text,
                        fontSize = 11.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 9.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ServiceLinkTile(
    title: String,
    description: String,
    url: String,
    colors: GlitchPalette,
    onOpen: (String) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth().padding(bottom = 7.dp),
        shape = RoundedCornerShape(if (colors.cornerRadiusDp > 0) colors.cornerRadiusDp.dp else 17.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.border)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, color = colors.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Text(description, color = colors.muted, fontSize = 9.sp, lineHeight = 12.sp)
            }
            Button(
                onClick = { onOpen(url) },
                colors = ButtonDefaults.buttonColors(containerColor = colors.surfaceStrong, contentColor = colors.primary)
            ) { Text("Открыть", fontSize = 10.sp) }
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

private fun formatTime(milliseconds: Float): String {
    val totalSeconds = (milliseconds.coerceAtLeast(0f) / 1000f).toLong()
    return String.format(Locale.getDefault(), "%d:%02d", totalSeconds / 60, totalSeconds % 60)
}

private fun trackWord(count: Int): String = when {
    count % 10 == 1 && count % 100 != 11 -> "трек"
    count % 10 in 2..4 && count % 100 !in 12..14 -> "трека"
    else -> "треков"
}