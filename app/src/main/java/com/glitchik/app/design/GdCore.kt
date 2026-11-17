package com.glitchik.app.design

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.spring
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale

/*
 * Глитчик, дизайн-кит (пакет com.glitchik.app.design).
 * Стили: Spotify, YT Music, SoundCloud, Telegram, Discord, Steam, MySpoti, Material You, M3 Expressive, Liquid Glass.
 * Файлы: GdCore (модель и тема), GdGlass (стекло и фон), GdKit (компоненты), GdScreens (экраны и GdApp).
 * Быстрая проверка без подключения данных: setContent { GdDemoApp() }
 * Нужно: material3 с Expressive (в твоём APK 1.5.0-beta02), Compose UI 1.7+, Coil 3, material-icons-extended.
 */

enum class GdM3Version(val title: String) {
    V1("Material 3 · 1"),
    V2("Material 3 · 2"),
    V3("Material 3 · 3"),
    V4("Material 3 · 4"),
}

enum class GdStyle(val title: String) {
    SPOTIFY("Spotify"),
    YOUTUBE_MUSIC("YT Music"),
    SOUNDCLOUD("SoundCloud"),
    TELEGRAM("Telegram"),
    DISCORD("Discord"),
    STEAM("Steam"),
    MYSPOTI("MySpoti"),
    MATERIAL_YOU("Material You"),
    EXPRESSIVE("M3 Expressive"),
    LIQUID_GLASS("Liquid Glass"),
    OLED_MINT("Pure OLED · Mint"),
    SOFT_BLUE("Soft Blue"),
    EDGE_CYAN("Edge Cyan"),
    RETRO_EMBER("Retro Ember"),
    SYMPHONY_VIOLET("Symphony Violet"),
    CARBON_INDIGO("Carbon Indigo"),
    PIXEL_LAVENDER("Pixel Lavender"),
    MONO_TYPE("Mono Type"),
    TEAL_MINIMAL("Teal Minimal"),
    NEON_CORAL("Neon Coral"),
    SQUARE_AMBER("Square Amber"),
    MATRIX_GREEN("Matrix Green"),
}

enum class GdSource(val title: String) {
    LOCAL("Устройство"),
    SPOTIFY("Spotify"),
    YOUTUBE("YouTube"),
    SOUNDCLOUD("SoundCloud"),
    PEERTUBE("PeerTube"),
}

enum class GdDownload { NONE, QUEUED, ACTIVE, DONE }
enum class GdRepeat { OFF, ALL, ONE }
enum class GdMiniPos { BOTTOM, TOP }
enum class GdCover { SQUARE, ROUNDED, CIRCLE, COOKIE }
enum class GdGlassQuality { OFF, BLUR, FULL }
enum class GdNavKind { BAR, PILL, DOCK }
enum class GdMiniKind { CARD, BAR, PILL, GLASS }
enum class GdSeekKind { LINE, BOLD, WAVEFORM, WAVY, GLASS }
enum class GdPlayKind { WHITE, ACCENT, MORPH, GLASS }
enum class GdHomeKind { TILES, PICKS, HERO }

enum class GdTab(val title: String) {
    HOME("Главная"),
    SEARCH("Поиск"),
    LIBRARY("Библиотека"),
    SETTINGS("Настройки"),
}

@Immutable
data class GdTrack(
    val id: String,
    val title: String,
    val artist: String,
    val album: String = "",
    val artwork: Any? = null,
    val durationMs: Long = 0L,
    val source: GdSource = GdSource.LOCAL,
    val download: GdDownload = GdDownload.NONE,
    val downloadProgress: Float = 0f,
    val tint: Color? = null,
    val permalink: String? = null,
    val downloadUrl: String? = null,
)

@Immutable
data class GdPlaylist(val id: String, val name: String, val tracks: List<GdTrack>)

@Immutable
data class GdPlayer(
    val track: GdTrack? = null,
    val playing: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffle: Boolean = false,
    val repeat: GdRepeat = GdRepeat.OFF,
    val liked: Boolean = false,
    val queue: List<GdTrack> = emptyList(),
)

@Immutable
data class GdLibrary(
    val recent: List<GdTrack> = emptyList(),
    val tracks: List<GdTrack> = emptyList(),
    val playlists: List<GdPlaylist> = emptyList(),
    val history: List<GdTrack> = emptyList(),
    val downloads: List<GdTrack> = emptyList(),
    val online: List<GdTrack> = emptyList(),
)

class GdActions(
    val playPause: () -> Unit = {},
    val next: () -> Unit = {},
    val previous: () -> Unit = {},
    val seekTo: (Long) -> Unit = {},
    val shuffle: () -> Unit = {},
    val repeat: () -> Unit = {},
    val like: () -> Unit = {},
    val play: (GdTrack, List<GdTrack>) -> Unit = { _, _ -> },
    val download: (GdTrack) -> Unit = {},
    val search: (String, GdSource?) -> Unit = { _, _ -> },
)

@Immutable
data class GdSettings(
    val style: GdStyle = GdStyle.LIQUID_GLASS,
    val dark: Boolean = true,
    val accent: Color? = null,
    val corners: Float = 1f,
    val density: Float = 1f,
    val mini: GdMiniPos = GdMiniPos.BOTTOM,
    val cover: GdCover = GdCover.ROUNDED,
    val glass: GdGlassQuality = GdGlassQuality.FULL,
    val compactMini: Boolean = false,
    val m3Version: GdM3Version = GdM3Version.V4,
    val navOverride: GdNavKind? = null,
)

/** Имена совпадают с AccentChoice из приложения. */
val GdAccents: List<Pair<String, Color>> = listOf(
    "AMBER" to Color(0xFFFFB300),
    "BLUE" to Color(0xFF4C8DFF),
    "MINT" to Color(0xFF2EE6A6),
    "ROSE" to Color(0xFFFF5C8A),
    "VIOLET" to Color(0xFF9B7BFF),
)

fun gdAccent(name: String?): Color? = GdAccents.firstOrNull { it.first == name }?.second

@Immutable
data class GdColors(
    val bg: Color,
    val surface: Color,
    val surfaceHigh: Color,
    val text: Color,
    val muted: Color,
    val accent: Color,
    val onAccent: Color,
    val line: Color,
    val container: Color,
    val onContainer: Color,
)

@Immutable
data class GdType(
    val hero: TextStyle,
    val title: TextStyle,
    val section: TextStyle,
    val body: TextStyle,
    val caption: TextStyle,
    val label: TextStyle,
)

@Immutable
data class GdSpec(
    val style: GdStyle,
    val dark: Boolean,
    val c: GdColors,
    val t: GdType,
    val nav: GdNavKind,
    val mini: GdMiniKind,
    val seek: GdSeekKind,
    val play: GdPlayKind,
    val home: GdHomeKind,
    val glass: Boolean,
    val glassQuality: GdGlassQuality,
    val rCard: Dp,
    val rArt: Dp,
    val rChip: Dp,
    val rBar: Dp,
    val density: Float,
    val cover: GdCover,
    val springy: Boolean,
    val compactMini: Boolean,
)

/** Пружины: у Expressive и стекла упругие, у остальных спокойные. */
fun <T> GdSpec.spatial(): FiniteAnimationSpec<T> =
    if (springy) spring(dampingRatio = 0.62f, stiffness = 380f) else spring(dampingRatio = 0.9f, stiffness = 700f)

fun <T> GdSpec.effects(): FiniteAnimationSpec<T> = spring(dampingRatio = 1f, stiffness = 1600f)

fun gdSeedColor(seed: Int, v: Float = 0.82f): Color =
    Color.hsv(((seed.toLong() and 0x7fffffffL) % 360L).toFloat(), 0.58f, v)

fun GdTrack.tintColor(): Color = tint ?: gdSeedColor(id.hashCode())

fun gdTime(ms: Long): String {
    val s = (ms / 1000L).coerceAtLeast(0L)
    return String.format(Locale.ROOT, "%d:%02d", s / 60L, s % 60L)
}

fun buildGdSpec(s: GdSettings): GdSpec {
    val dark = if (s.style == GdStyle.SPOTIFY || s.style == GdStyle.YOUTUBE_MUSIC) true else s.dark
    val colors = gdColors(s.style, dark, s.accent)
    val type = gdType(s.style)
    val k = s.corners.coerceIn(0.4f, 1.6f)
    val density = s.density.coerceIn(0.85f, 1.2f)

    fun make(
        nav: GdNavKind, mini: GdMiniKind, seek: GdSeekKind, play: GdPlayKind, home: GdHomeKind,
        card: Float, artR: Float, chip: Float, bar: Float,
        glass: Boolean = false, springy: Boolean = false,
    ) = GdSpec(
        style = s.style, dark = dark, c = colors, t = type,
        nav = s.navOverride ?: nav, mini = mini, seek = seek, play = play, home = home,
        glass = glass, glassQuality = if (glass) s.glass else GdGlassQuality.OFF,
        rCard = (card * k).dp, rArt = (artR * k).dp, rChip = (chip * k).dp, rBar = (bar * k).dp,
        density = density, cover = s.cover, springy = springy, compactMini = s.compactMini,
    )

    return when (s.style) {
        GdStyle.SPOTIFY -> make(GdNavKind.BAR, GdMiniKind.CARD, GdSeekKind.LINE, GdPlayKind.WHITE, GdHomeKind.TILES, 8f, 6f, 50f, 8f)
        GdStyle.YOUTUBE_MUSIC -> make(GdNavKind.BAR, GdMiniKind.BAR, GdSeekKind.BOLD, GdPlayKind.WHITE, GdHomeKind.PICKS, 8f, 6f, 8f, 0f)
        GdStyle.SOUNDCLOUD -> make(GdNavKind.BAR, GdMiniKind.BAR, GdSeekKind.WAVEFORM, GdPlayKind.ACCENT, GdHomeKind.HERO, 6f, 4f, 50f, 0f)
        GdStyle.TELEGRAM -> make(GdNavKind.PILL, GdMiniKind.BAR, GdSeekKind.LINE, GdPlayKind.ACCENT, GdHomeKind.PICKS, 18f, 14f, 50f, 18f)
        GdStyle.DISCORD -> make(GdNavKind.PILL, GdMiniKind.CARD, GdSeekKind.BOLD, GdPlayKind.ACCENT, GdHomeKind.TILES, 18f, 16f, 50f, 18f)
        GdStyle.STEAM -> make(GdNavKind.BAR, GdMiniKind.CARD, GdSeekKind.BOLD, GdPlayKind.ACCENT, GdHomeKind.HERO, 12f, 8f, 16f, 12f)
        GdStyle.MYSPOTI -> make(GdNavKind.DOCK, GdMiniKind.GLASS, GdSeekKind.WAVY, GdPlayKind.MORPH, GdHomeKind.TILES, 24f, 20f, 50f, 30f, glass = true, springy = true)
        GdStyle.MATERIAL_YOU, GdStyle.EXPRESSIVE -> when (s.m3Version) {
            GdM3Version.V1 -> make(GdNavKind.BAR, GdMiniKind.CARD, GdSeekKind.LINE, GdPlayKind.ACCENT, GdHomeKind.PICKS, 16f, 18f, 24f, 14f)
            GdM3Version.V2 -> make(GdNavKind.PILL, GdMiniKind.PILL, GdSeekKind.BOLD, GdPlayKind.ACCENT, GdHomeKind.PICKS, 20f, 22f, 36f, 22f)
            GdM3Version.V3 -> make(GdNavKind.PILL, GdMiniKind.PILL, GdSeekKind.WAVY, GdPlayKind.MORPH, GdHomeKind.HERO, 24f, 26f, 44f, 28f, springy = true)
            GdM3Version.V4 -> make(GdNavKind.PILL, GdMiniKind.PILL, GdSeekKind.WAVY, GdPlayKind.MORPH, GdHomeKind.HERO, 28f, 28f, 50f, 32f, springy = true)
        }
        GdStyle.LIQUID_GLASS -> make(GdNavKind.DOCK, GdMiniKind.GLASS, GdSeekKind.GLASS, GdPlayKind.GLASS, GdHomeKind.TILES, 26f, 22f, 50f, 34f, glass = true, springy = true)
        GdStyle.OLED_MINT -> make(GdNavKind.DOCK, GdMiniKind.GLASS, GdSeekKind.WAVY, GdPlayKind.ACCENT, GdHomeKind.TILES, 18f, 16f, 40f, 18f, glass = true)
        GdStyle.SOFT_BLUE -> make(GdNavKind.BAR, GdMiniKind.CARD, GdSeekKind.LINE, GdPlayKind.WHITE, GdHomeKind.PICKS, 18f, 16f, 28f, 16f)
        GdStyle.EDGE_CYAN -> make(GdNavKind.DOCK, GdMiniKind.BAR, GdSeekKind.WAVEFORM, GdPlayKind.ACCENT, GdHomeKind.HERO, 16f, 12f, 30f, 12f)
        GdStyle.RETRO_EMBER -> make(GdNavKind.BAR, GdMiniKind.CARD, GdSeekKind.BOLD, GdPlayKind.WHITE, GdHomeKind.PICKS, 20f, 18f, 22f, 18f)
        GdStyle.SYMPHONY_VIOLET -> make(GdNavKind.PILL, GdMiniKind.GLASS, GdSeekKind.WAVY, GdPlayKind.MORPH, GdHomeKind.HERO, 26f, 24f, 44f, 28f, glass = true, springy = true)
        GdStyle.CARBON_INDIGO -> make(GdNavKind.BAR, GdMiniKind.CARD, GdSeekKind.LINE, GdPlayKind.ACCENT, GdHomeKind.TILES, 14f, 12f, 18f, 12f)
        GdStyle.PIXEL_LAVENDER -> make(GdNavKind.PILL, GdMiniKind.PILL, GdSeekKind.BOLD, GdPlayKind.MORPH, GdHomeKind.PICKS, 24f, 22f, 40f, 24f, springy = true)
        GdStyle.MONO_TYPE -> make(GdNavKind.BAR, GdMiniKind.BAR, GdSeekKind.LINE, GdPlayKind.WHITE, GdHomeKind.TILES, 8f, 4f, 8f, 0f)
        GdStyle.TEAL_MINIMAL -> make(GdNavKind.BAR, GdMiniKind.CARD, GdSeekKind.WAVEFORM, GdPlayKind.ACCENT, GdHomeKind.PICKS, 14f, 12f, 18f, 12f)
        GdStyle.NEON_CORAL -> make(GdNavKind.PILL, GdMiniKind.BAR, GdSeekKind.BOLD, GdPlayKind.MORPH, GdHomeKind.HERO, 20f, 18f, 40f, 20f, springy = true)
        GdStyle.SQUARE_AMBER -> make(GdNavKind.BAR, GdMiniKind.CARD, GdSeekKind.LINE, GdPlayKind.ACCENT, GdHomeKind.TILES, 4f, 2f, 8f, 2f)
        GdStyle.MATRIX_GREEN -> make(GdNavKind.BAR, GdMiniKind.BAR, GdSeekKind.LINE, GdPlayKind.WHITE, GdHomeKind.TILES, 4f, 2f, 8f, 2f)
    }
}

private fun gdColors(style: GdStyle, dark: Boolean, accent: Color?): GdColors {
    val base = when (style) {
        GdStyle.SPOTIFY -> GdColors(
            bg = Color(0xFF121212), surface = Color(0xFF181818), surfaceHigh = Color(0xFF2A2A2A),
            text = Color.White, muted = Color(0xFFB3B3B3), accent = Color(0xFF1ED760), onAccent = Color.Black,
            line = Color(0xFF2A2A2A), container = Color(0xFF2A2A2A), onContainer = Color.White,
        )
        GdStyle.YOUTUBE_MUSIC -> GdColors(
            bg = Color(0xFF000000), surface = Color(0xFF0F0F0F), surfaceHigh = Color(0xFF272727),
            text = Color.White, muted = Color(0xFFAAAAAA), accent = Color(0xFFFF1A3C), onAccent = Color.White,
            line = Color(0xFF2B2B2B), container = Color(0xFF272727), onContainer = Color.White,
        )
        GdStyle.TELEGRAM -> if (dark) GdColors(
            bg = Color(0xFF17212B), surface = Color(0xFF202B36), surfaceHigh = Color(0xFF293A4A),
            text = Color(0xFFF5F7FA), muted = Color(0xFF9EACB8), accent = Color(0xFF55A7E8), onAccent = Color.White,
            line = Color(0xFF344657), container = Color(0xFF29445C), onContainer = Color.White,
        ) else GdColors(
            bg = Color(0xFFF4F7FA), surface = Color.White, surfaceHigh = Color(0xFFE8F0F7),
            text = Color(0xFF17212B), muted = Color(0xFF708090), accent = Color(0xFF229ED9), onAccent = Color.White,
            line = Color(0xFFDCE5ED), container = Color(0xFFDDEFFC), onContainer = Color(0xFF17212B),
        )
        GdStyle.DISCORD -> if (dark) GdColors(
            bg = Color(0xFF1E1F22), surface = Color(0xFF2B2D31), surfaceHigh = Color(0xFF383A40),
            text = Color(0xFFF2F3F5), muted = Color(0xFFB5BAC1), accent = Color(0xFF5865F2), onAccent = Color.White,
            line = Color(0xFF3F4147), container = Color(0xFF4049A8), onContainer = Color.White,
        ) else GdColors(
            bg = Color(0xFFF2F3F5), surface = Color.White, surfaceHigh = Color(0xFFE3E5E8),
            text = Color(0xFF232428), muted = Color(0xFF5C6068), accent = Color(0xFF5865F2), onAccent = Color.White,
            line = Color(0xFFD4D7DC), container = Color(0xFFE0E3FF), onContainer = Color(0xFF252B68),
        )
        GdStyle.STEAM -> if (dark) GdColors(
            bg = Color(0xFF101A24), surface = Color(0xFF182633), surfaceHigh = Color(0xFF253747),
            text = Color(0xFFE8F1F8), muted = Color(0xFF9CB0C2), accent = Color(0xFF66C0F4), onAccent = Color(0xFF071522),
            line = Color(0xFF334A5C), container = Color(0xFF29445C), onContainer = Color.White,
        ) else GdColors(
            bg = Color(0xFFE8EEF3), surface = Color(0xFFF7FAFC), surfaceHigh = Color(0xFFDCE5ED),
            text = Color(0xFF162533), muted = Color(0xFF536B7E), accent = Color(0xFF2177A8), onAccent = Color.White,
            line = Color(0xFFC5D2DD), container = Color(0xFFD3E7F5), onContainer = Color(0xFF10283A),
        )
        GdStyle.MYSPOTI -> if (dark) GdColors(
            bg = Color(0xFF101820), surface = Color(0xFF18232C), surfaceHigh = Color(0xFF26343F),
            text = Color(0xFFF1F7FA), muted = Color(0xFFA9BAC4), accent = Color(0xFF37D6C0), onAccent = Color(0xFF06221F),
            line = Color(0xFF344852), container = Color(0xFF1D514D), onContainer = Color.White,
        ) else GdColors(
            bg = Color(0xFFF0F8F7), surface = Color.White, surfaceHigh = Color(0xFFDDEEEB),
            text = Color(0xFF142624), muted = Color(0xFF607875), accent = Color(0xFF087F73), onAccent = Color.White,
            line = Color(0xFFC8DFDB), container = Color(0xFFD6F0EB), onContainer = Color(0xFF103B36),
        )
        GdStyle.MATERIAL_YOU -> if (dark) GdColors(
            bg = Color(0xFF141218), surface = Color(0xFF1D1B20), surfaceHigh = Color(0xFF2B2930),
            text = Color(0xFFE6E0E9), muted = Color(0xFFCAC4D0), accent = Color(0xFFD0BCFF), onAccent = Color(0xFF381E72),
            line = Color(0xFF49454F), container = Color(0xFF4F378B), onContainer = Color(0xFFEADDFF),
        ) else GdColors(
            bg = Color(0xFFFEF7FF), surface = Color(0xFFF3EDF7), surfaceHigh = Color(0xFFE6E0E9),
            text = Color(0xFF1D1B20), muted = Color(0xFF49454F), accent = Color(0xFF6750A4), onAccent = Color.White,
            line = Color(0xFFCAC4D0), container = Color(0xFFEADDFF), onContainer = Color(0xFF21005D),
        )
        GdStyle.SOUNDCLOUD -> if (dark) GdColors(
            bg = Color(0xFF111111), surface = Color(0xFF1A1A1A), surfaceHigh = Color(0xFF2A2A2A),
            text = Color(0xFFF5F5F5), muted = Color(0xFF9A9A9A), accent = Color(0xFFFF5500), onAccent = Color.White,
            line = Color(0xFF2E2E2E), container = Color(0xFF2A2A2A), onContainer = Color(0xFFF5F5F5),
        ) else GdColors(
            bg = Color.White, surface = Color(0xFFF4F4F4), surfaceHigh = Color(0xFFE8E8E8),
            text = Color(0xFF111111), muted = Color(0xFF6B6B6B), accent = Color(0xFFFF5500), onAccent = Color.White,
            line = Color(0xFFDDDDDD), container = Color(0xFFE8E8E8), onContainer = Color(0xFF111111),
        )
        GdStyle.EXPRESSIVE -> if (dark) GdColors(
            bg = Color(0xFF141218), surface = Color(0xFF1D1B20), surfaceHigh = Color(0xFF2B2930),
            text = Color(0xFFE6E0E9), muted = Color(0xFFCAC4D0), accent = Color(0xFFD0BCFF), onAccent = Color(0xFF381E72),
            line = Color(0xFF49454F), container = Color(0xFF4F378B), onContainer = Color(0xFFEADDFF),
        ) else GdColors(
            bg = Color(0xFFFEF7FF), surface = Color(0xFFF3EDF7), surfaceHigh = Color(0xFFE6E0E9),
            text = Color(0xFF1D1B20), muted = Color(0xFF49454F), accent = Color(0xFF6750A4), onAccent = Color.White,
            line = Color(0xFFCAC4D0), container = Color(0xFFEADDFF), onContainer = Color(0xFF21005D),
        )
        GdStyle.LIQUID_GLASS -> if (dark) GdColors(
            bg = Color(0xFF070A12), surface = Color(0x1FFFFFFF), surfaceHigh = Color(0x33FFFFFF),
            text = Color.White, muted = Color(0xB3FFFFFF), accent = Color(0xFF9CC0FF), onAccent = Color(0xFF06122B),
            line = Color(0x40FFFFFF), container = Color(0x2EFFFFFF), onContainer = Color.White,
        ) else GdColors(
            bg = Color(0xFFE9EEF8), surface = Color(0x99FFFFFF), surfaceHigh = Color(0xCCFFFFFF),
            text = Color(0xFF0E1424), muted = Color(0xFF4C566A), accent = Color(0xFF2F6BFF), onAccent = Color.White,
            line = Color(0x66FFFFFF), container = Color(0x66FFFFFF), onContainer = Color(0xFF0E1424),
        )
        GdStyle.OLED_MINT -> GdColors(
            bg = Color(0xFF000000), surface = Color(0xFF0D0D0F), surfaceHigh = Color(0xFF16161A),
            text = Color(0xFFF4F4F6), muted = Color(0xFF8E8E93), accent = Color(0xFF00FFA3), onAccent = Color(0xFF00251A),
            line = Color(0xFF29292D), container = Color(0xFF073B2D), onContainer = Color.White,
        )
        GdStyle.SOFT_BLUE -> GdColors(
            bg = Color(0xFF101722), surface = Color(0xFF192432), surfaceHigh = Color(0xFF253246),
            text = Color(0xFFEAF2FC), muted = Color(0xFF9EADC1), accent = Color(0xFFA8C7FA), onAccent = Color(0xFF172B49),
            line = Color(0xFF394A60), container = Color(0xFF273C5D), onContainer = Color.White,
        )
        GdStyle.EDGE_CYAN -> GdColors(
            bg = Color(0xFF0E1116), surface = Color(0xFF151B23), surfaceHigh = Color(0xFF202A35),
            text = Color(0xFFF1F7FA), muted = Color(0xFF94A3B8), accent = Color(0xFF7DD3FC), onAccent = Color(0xFF103044),
            line = Color(0xFF334554), container = Color(0xFF1D3548), onContainer = Color.White,
        )
        GdStyle.RETRO_EMBER -> GdColors(
            bg = Color(0xFF171014), surface = Color(0xFF211820), surfaceHigh = Color(0xFF30212B),
            text = Color(0xFFF8EDEB), muted = Color(0xFFD0B8B8), accent = Color(0xFFFFB4AB), onAccent = Color(0xFF4B211E),
            line = Color(0xFF59404A), container = Color(0xFF3F2635), onContainer = Color.White,
        )
        GdStyle.SYMPHONY_VIOLET -> GdColors(
            bg = Color(0xFF0B0E14), surface = Color(0xFF131822), surfaceHigh = Color(0xFF1D2433),
            text = Color(0xFFF8FAFC), muted = Color(0xFF94A3B8), accent = Color(0xFFC084FC), onAccent = Color(0xFF35175B),
            line = Color(0xFF39314E), container = Color(0xFF282D54), onContainer = Color.White,
        )
        GdStyle.CARBON_INDIGO -> GdColors(
            bg = Color(0xFF090A0F), surface = Color(0xFF12141D), surfaceHigh = Color(0xFF1B1F2E),
            text = Color.White, muted = Color(0xFF9CA3AF), accent = Color(0xFF818CF8), onAccent = Color(0xFF24245F),
            line = Color(0xFF34384D), container = Color(0xFF1B244E), onContainer = Color.White,
        )
        GdStyle.PIXEL_LAVENDER -> GdColors(
            bg = Color(0xFF111318), surface = Color(0xFF191C22), surfaceHigh = Color(0xFF242831),
            text = Color(0xFFE6E1E5), muted = Color(0xFFCAC4D0), accent = Color(0xFFD0BCFF), onAccent = Color(0xFF30224C),
            line = Color(0xFF46414F), container = Color(0xFF33364F), onContainer = Color.White,
        )
        GdStyle.MONO_TYPE -> GdColors(
            bg = Color(0xFF080808), surface = Color(0xFF111111), surfaceHigh = Color(0xFF1A1A1A),
            text = Color.White, muted = Color(0xFF858585), accent = Color(0xFFE5E5E5), onAccent = Color(0xFF202020),
            line = Color(0xFF393939), container = Color(0xFF161616), onContainer = Color.White,
        )
        GdStyle.TEAL_MINIMAL -> GdColors(
            bg = Color(0xFF0A0F12), surface = Color(0xFF11191E), surfaceHigh = Color(0xFF18242B),
            text = Color(0xFFF0FDFA), muted = Color(0xFF88A3B0), accent = Color(0xFF2DD4BF), onAccent = Color(0xFF073B36),
            line = Color(0xFF314A50), container = Color(0xFF173A44), onContainer = Color.White,
        )
        GdStyle.NEON_CORAL -> GdColors(
            bg = Color(0xFF0B090A), surface = Color(0xFF161214), surfaceHigh = Color(0xFF241D20),
            text = Color(0xFFFFF1F2), muted = Color(0xFFA1888E), accent = Color(0xFFF43F5E), onAccent = Color(0xFF4A1020),
            line = Color(0xFF53323B), container = Color(0xFF351D32), onContainer = Color.White,
        )
        GdStyle.SQUARE_AMBER -> GdColors(
            bg = Color(0xFF050505), surface = Color(0xFF0F0F0F), surfaceHigh = Color(0xFF1A1A1A),
            text = Color.White, muted = Color(0xFF888888), accent = Color(0xFFFACC15), onAccent = Color(0xFF443400),
            line = Color(0xFF383838), container = Color(0xFF262313), onContainer = Color.White,
        )
        GdStyle.MATRIX_GREEN -> GdColors(
            bg = Color(0xFF191923), surface = Color(0xFF252533), surfaceHigh = Color(0xFF323244),
            text = Color(0xFFDAFFDA), muted = Color(0xFF9E9EB3), accent = Color(0xFF00FF00), onAccent = Color(0xFF003300),
            line = Color(0xFF3D3D50), container = Color(0xFF172B25), onContainer = Color.White,
        )
    }
    if (accent == null) return base
    val on = if (accent.luminance() > 0.5f) Color.Black else Color.White
    val cont = when (style) {
        GdStyle.EXPRESSIVE, GdStyle.MATERIAL_YOU -> lerp(base.bg, accent, if (dark) 0.34f else 0.22f)
        GdStyle.LIQUID_GLASS, GdStyle.MYSPOTI -> accent.copy(alpha = 0.30f)
        else -> base.container
    }
    val onCont = when {
        style == GdStyle.LIQUID_GLASS || style == GdStyle.MYSPOTI -> base.onContainer
        cont.luminance() > 0.5f -> Color.Black
        else -> Color.White
    }
    return base.copy(accent = accent, onAccent = on, container = cont, onContainer = onCont)
}

private fun gdType(style: GdStyle): GdType {
    val f = FontFamily.SansSerif
    fun ts(size: Float, w: FontWeight, ls: Float = 0f) =
        TextStyle(fontFamily = f, fontSize = size.sp, fontWeight = w, letterSpacing = ls.sp, lineHeight = (size * 1.25f).sp)
    return when (style) {
        GdStyle.SPOTIFY -> GdType(
            ts(26f, FontWeight.Bold, -0.4f), ts(22f, FontWeight.Bold), ts(22f, FontWeight.Bold),
            ts(16f, FontWeight.Medium), ts(13f, FontWeight.Normal), ts(11f, FontWeight.Medium),
        )
        GdStyle.YOUTUBE_MUSIC -> GdType(
            ts(24f, FontWeight.Medium), ts(20f, FontWeight.Medium), ts(22f, FontWeight.Bold),
            ts(16f, FontWeight.Medium), ts(13f, FontWeight.Normal), ts(11f, FontWeight.Medium),
        )
        GdStyle.SOUNDCLOUD -> GdType(
            ts(24f, FontWeight.Bold), ts(18f, FontWeight.Bold), ts(20f, FontWeight.Bold),
            ts(15f, FontWeight.SemiBold), ts(13f, FontWeight.Normal), ts(11f, FontWeight.SemiBold),
        )
        GdStyle.TELEGRAM, GdStyle.STEAM -> GdType(
            ts(28f, FontWeight.Bold), ts(22f, FontWeight.SemiBold), ts(22f, FontWeight.SemiBold),
            ts(16f, FontWeight.Medium), ts(13f, FontWeight.Normal), ts(11f, FontWeight.Medium),
        )
        GdStyle.DISCORD, GdStyle.MYSPOTI -> GdType(
            ts(28f, FontWeight.Bold), ts(22f, FontWeight.Bold), ts(22f, FontWeight.Bold),
            ts(16f, FontWeight.SemiBold), ts(13f, FontWeight.Normal), ts(11f, FontWeight.SemiBold),
        )
        GdStyle.MATERIAL_YOU -> GdType(
            ts(34f, FontWeight.Bold, -0.6f), ts(24f, FontWeight.Bold), ts(24f, FontWeight.Bold),
            ts(17f, FontWeight.SemiBold), ts(14f, FontWeight.Medium), ts(12f, FontWeight.SemiBold, 0.2f),
        )
        GdStyle.EXPRESSIVE -> GdType(
            ts(34f, FontWeight.Bold, -0.6f), ts(24f, FontWeight.Bold), ts(24f, FontWeight.Bold),
            ts(17f, FontWeight.SemiBold), ts(14f, FontWeight.Medium), ts(12f, FontWeight.SemiBold, 0.2f),
        )
        GdStyle.LIQUID_GLASS -> GdType(
            ts(30f, FontWeight.SemiBold, -0.5f), ts(22f, FontWeight.SemiBold), ts(21f, FontWeight.SemiBold),
            ts(16f, FontWeight.Medium), ts(13f, FontWeight.Normal, 0.1f), ts(11f, FontWeight.Medium, 0.2f),
        )
        GdStyle.OLED_MINT, GdStyle.EDGE_CYAN, GdStyle.TEAL_MINIMAL -> GdType(
            ts(26f, FontWeight.Bold, -0.3f), ts(21f, FontWeight.Bold), ts(20f, FontWeight.SemiBold),
            ts(15f, FontWeight.Medium), ts(13f, FontWeight.Normal), ts(11f, FontWeight.Medium),
        )
        GdStyle.SOFT_BLUE, GdStyle.PIXEL_LAVENDER, GdStyle.SYMPHONY_VIOLET -> GdType(
            ts(30f, FontWeight.SemiBold, -0.4f), ts(22f, FontWeight.Bold), ts(21f, FontWeight.SemiBold),
            ts(16f, FontWeight.Medium), ts(13f, FontWeight.Normal), ts(11f, FontWeight.Medium),
        )
        GdStyle.RETRO_EMBER, GdStyle.NEON_CORAL -> GdType(
            ts(27f, FontWeight.Bold, -0.2f), ts(21f, FontWeight.Bold), ts(21f, FontWeight.Bold),
            ts(16f, FontWeight.SemiBold), ts(13f, FontWeight.Normal), ts(11f, FontWeight.SemiBold),
        )
        GdStyle.CARBON_INDIGO, GdStyle.MONO_TYPE, GdStyle.SQUARE_AMBER, GdStyle.MATRIX_GREEN -> GdType(
            ts(24f, FontWeight.Bold), ts(20f, FontWeight.Bold), ts(20f, FontWeight.Bold),
            ts(15f, FontWeight.Medium), ts(12f, FontWeight.Normal), ts(10f, FontWeight.Medium),
        )
    }
}

private fun GdSpec.toColorScheme(): ColorScheme =
    if (dark) darkColorScheme(
        primary = c.accent, onPrimary = c.onAccent, primaryContainer = c.container, onPrimaryContainer = c.onContainer,
        secondaryContainer = c.container, onSecondaryContainer = c.onContainer,
        background = c.bg, onBackground = c.text, surface = c.bg, onSurface = c.text,
        surfaceVariant = c.surfaceHigh, onSurfaceVariant = c.muted, outline = c.muted, outlineVariant = c.line,
    ) else lightColorScheme(
        primary = c.accent, onPrimary = c.onAccent, primaryContainer = c.container, onPrimaryContainer = c.onContainer,
        secondaryContainer = c.container, onSecondaryContainer = c.onContainer,
        background = c.bg, onBackground = c.text, surface = c.bg, onSurface = c.text,
        surfaceVariant = c.surfaceHigh, onSurfaceVariant = c.muted, outline = c.muted, outlineVariant = c.line,
    )

val LocalGd = staticCompositionLocalOf<GdSpec> { error("GdTheme is missing") }

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun GdTheme(settings: GdSettings, content: @Composable (GdSpec) -> Unit) {
    val spec = remember(settings) { buildGdSpec(settings) }
    val scheme = remember(spec) { spec.toColorScheme() }
    val baseDensity = LocalDensity.current
    val scaledDensity = remember(baseDensity, spec.density) {
        Density(density = baseDensity.density * spec.density, fontScale = baseDensity.fontScale)
    }
    MaterialExpressiveTheme(
        colorScheme = scheme,
        motionScheme = if (spec.springy) MotionScheme.expressive() else MotionScheme.standard(),
    ) {
        CompositionLocalProvider(LocalGd provides spec, LocalDensity provides scaledDensity) { content(spec) }
    }
}

object GdDemoData {
    private fun t(
        n: Int, title: String, artist: String, album: String, sec: Int,
        src: GdSource = GdSource.LOCAL, dl: GdDownload = GdDownload.NONE, p: Float = 0f,
    ) = GdTrack("demo$n", title, artist, album, null, sec * 1000L, src, dl, p)

    val tracks: List<GdTrack> = listOf(
        t(1, "Неоновая кассета", "Глитч-Оркестр", "Пульс", 214, dl = GdDownload.DONE),
        t(2, "Пиксели в дожде", "Лоу-фай Сад", "Серые окна", 187),
        t(3, "Ночной автобус", "Мята и Бас", "Маршрут 12", 243, dl = GdDownload.ACTIVE, p = 0.62f),
        t(4, "Кремниевый рассвет", "Тихий Процессор", "Рассвет.exe", 201, GdSource.SOUNDCLOUD),
        t(5, "Эхо в подземке", "Станция Север", "Переходы", 256, GdSource.YOUTUBE, GdDownload.QUEUED),
        t(6, "Холодный свет", "Аврора FM", "Полярный день", 178, GdSource.SPOTIFY),
        t(7, "Сломанный ритм", "Сбой и Шум", "Дребезг", 229),
        t(8, "Медленный байт", "Нуль Один", "Двоичный закат", 265, GdSource.PEERTUBE),
        t(9, "Стеклянный город", "Рефракция", "Кварц", 193, dl = GdDownload.DONE),
        t(10, "Утро без звонка", "Мягкий Ресет", "Перезагрузка", 211),
    )

    val library = GdLibrary(
        recent = tracks.take(6),
        tracks = tracks,
        playlists = listOf(
            GdPlaylist("p1", "Для дороги", tracks.take(4)),
            GdPlaylist("p2", "Ночной режим", tracks.drop(4)),
        ),
        history = tracks.reversed().take(6),
        downloads = tracks.filter { it.download != GdDownload.NONE },
        online = tracks.filter { it.source != GdSource.LOCAL },
    )
}