package com.glitchik.app.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

enum class VisualPreset(
    val title: String,
    val description: String,
    val corner: Int = 20,
    val fixedColors: Boolean = false
) {
    LIQUID_GLASS(
        title = "Liquid Glass",
        description = "Светопреломление, стеклянные слои и мягкая глубина"
    ),
    MATERIAL3_EXPRESSIVE(
        title = "Material 3 Expressive",
        description = "Пружинящие переходы, адаптивные формы и выразительная геометрия"
    ),
    MATERIAL2("Material 2", "Тёмная классика с малыми скруглениями", 4, true),
    MATERIAL3("Material 3", "Спокойные тональные поверхности", 12, true),
    SPOTIFY_LIKE("Зелёная сцена", "В духе Spotify: чёрный фон и зелёный акцент", 6, true),
    YTMUSIC_LIKE("Ночной эфир", "В духе YouTube Music: чёрный фон и белые кнопки", 8, true),
    SOUNDCLOUD_LIKE("Оранжевая волна", "В духе SoundCloud: оранжевый акцент", 3, true)
}

// These are independent design tokens, not copies of any third-party service interface.
enum class AccentChoice(val title: String, val primary: Color, val secondary: Color) {
    ROSE("Розовый", Color(0xFFFF9BC5), Color(0xFF9CE9DC)),
    VIOLET("Фиолетовый", Color(0xFFC3A5FF), Color(0xFF8DD8E8)),
    MINT("Мятный", Color(0xFF80D9BC), Color(0xFFB9D9FF)),
    AMBER("Янтарный", Color(0xFFFFBD72), Color(0xFFFF8FB0)),
    BLUE("Синий", Color(0xFF8DBBFF), Color(0xFFB7A2FF))
}

enum class SurfaceTreatment(val title: String) {
    GLASS("Стекло"),
    SOFT("Мягкая матовая"),
    SOLID("Плотная")
}

enum class MiniPlayerPlacement(val title: String, val description: String) {
    TOP("Сверху", "Под шапкой приложения"),
    BOTTOM("Снизу", "Над нижней навигацией"),
    LEFT("Слева", "Узкая боковая панель"),
    RIGHT("Справа", "Узкая боковая панель")
}

data class GlitchPalette(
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

fun paletteFor(preset: VisualPreset) = when (preset) {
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
    VisualPreset.MATERIAL2 -> flatPalette(0xFF121212, 0xFF1E1E1E, 0xFFBB86FC, 0xFF03DAC6)
    VisualPreset.MATERIAL3 -> flatPalette(0xFF141218, 0xFF211F26, 0xFFD0BCFF, 0xFFCCC2DC)
    VisualPreset.SPOTIFY_LIKE -> flatPalette(0xFF0B0B0B, 0xFF1B1B1B, 0xFF2EE66B, 0xFF9AF5B8)
    VisualPreset.YTMUSIC_LIKE -> flatPalette(0xFF030303, 0xFF1D1D1D, 0xFFFFFFFF, 0xFFFF4E45)
    VisualPreset.SOUNDCLOUD_LIKE -> flatPalette(0xFF111111, 0xFF222222, 0xFFFF6A1A, 0xFFFFB083)
}

fun flatPalette(background: Long, surface: Long, primary: Long, secondary: Long) = GlitchPalette(
    backgroundTop = Color(background),
    backgroundBottom = Color(background),
    surface = Color(surface),
    surfaceStrong = Color(surface),
    primary = Color(primary),
    onPrimary = Color(0xFF101010),
    secondary = Color(secondary),
    text = Color(0xFFF5F5F5),
    muted = Color(0xFFB0B0B0),
    border = Color(0xFF303030),
    coverStart = Color(primary),
    coverMiddle = Color(secondary),
    coverEnd = Color(surface),
    nav = Color(background)
)

fun applyDesignTokens(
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
