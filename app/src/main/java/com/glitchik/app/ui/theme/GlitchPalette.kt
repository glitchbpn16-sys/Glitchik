package com.glitchik.app.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.glitchik.app.core.designsystem.DesignPreset
import com.glitchik.app.core.designsystem.DesignSystemRegistry

enum class VisualPreset(
    val title: String,
    val description: String,
    val corner: Int = 20,
    val fixedColors: Boolean = false
) {
    LIQUID_GLASS(
        title = "Liquid Glass",
        description = "Светопреломление, стеклянные слои и мягкая глубина",
        corner = 25
    ),
    MATERIAL_YOU(
        title = "Material You",
        description = "Динамические цвета обоев устройства (Android 12+), форма и поверхности Material 3",
        corner = 20,
        fixedColors = true
    ),
    MATERIAL3_EXPRESSIVE(
        title = "Material 3 Expressive",
        description = "Пружинящие переходы, адаптивные формы и выразительная геометрия"
    ),
    MATERIAL2("Material 2", "Тёмная классика с малыми скруглениями", 4, true),
    MATERIAL3("Material 3", "Спокойные тональные поверхности", 12, true),
    SPOTIFY_LIKE("Зелёная сцена", "В духе Spotify: чёрный фон и зелёный акцент", 6, true),
    YTMUSIC_LIKE("Ночной эфир", "В духе YouTube Music: чёрный фон и белые кнопки", 8, true),
    SOUNDCLOUD_LIKE("Оранжевая волна", "В духе SoundCloud: оранжевый акцент", 3, true),
    // Дизайн-системы из PR #31 (core/designsystem/DesignSystem.kt).
    GLITCH_ORIGINAL("Glitch Original", "Исходная палитра Глитчика: глубокий фон, фиолетовый акцент", 20, true),
    EMERALD("Emerald", "Спокойная зелень и плотные поверхности", 20, true),
    CINEMA("Cinema", "Тёплый янтарь и кинематографичные широкие карточки", 20, true),
    WAVE("Wave", "Волновая дорожка и плавные переходы", 20, true),
    FROSTED_GLASS("Frosted Glass", "Матовое стекло: мягкие края и низкая насыщенность", 32, true),
    AMOLED("AMOLED", "Чёрный фон для OLED-панелей", 20, true),
    MINIMAL("Minimal", "Светлый минимализм: упор на типографику", 20, true),
    PIXEL("Pixel", "Пиксельная сетка, ступенчатые края", 0, true),
    RETRO("Retro", "Тёплый ретро-терминал: янтарь на коричневом", 4, true),
    NEON("Neon", "Неоновые полосы и светящиеся границы", 20, true)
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

private fun readableOn(background: Color): Color =
    if (background.luminance() > 0.45f) Color(0xFF101010) else Color.White

/** Переводит токены дизайн-системы из PR #31 в палитру текущего приложения. */
private fun fromDesignPreset(preset: DesignPreset): GlitchPalette {
    val t = preset.tokens
    val primary = Color(t.primary)
    return GlitchPalette(
        backgroundTop = Color(t.background),
        backgroundBottom = Color(t.background),
        surface = Color(t.surface),
        surfaceStrong = Color(t.card),
        primary = primary,
        onPrimary = readableOn(primary),
        secondary = Color(t.secondary),
        text = Color(t.text),
        muted = Color(t.secondaryText),
        border = Color(t.border),
        coverStart = Color(t.primary),
        coverMiddle = Color(t.secondary),
        coverEnd = Color(t.card),
        nav = Color(t.surface)
    )
}

fun paletteFor(preset: VisualPreset) = when (preset) {
    VisualPreset.LIQUID_GLASS -> fromDesignPreset(DesignSystemRegistry.LIQUID_GLASS)
    VisualPreset.MATERIAL_YOU -> fromDesignPreset(DesignSystemRegistry.MATERIAL_YOU)
    VisualPreset.MATERIAL3_EXPRESSIVE -> fromDesignPreset(DesignSystemRegistry.MATERIAL3_EXPRESSIVE)
    VisualPreset.MATERIAL2 -> flatPalette(0xFF121212, 0xFF1E1E1E, 0xFFBB86FC, 0xFF03DAC6)
    VisualPreset.MATERIAL3 -> fromDesignPreset(DesignSystemRegistry.MATERIAL3)
    VisualPreset.SPOTIFY_LIKE -> flatPalette(0xFF0B0B0B, 0xFF1B1B1B, 0xFF2EE66B, 0xFF9AF5B8)
    VisualPreset.YTMUSIC_LIKE -> flatPalette(0xFF030303, 0xFF1D1D1D, 0xFFFFFFFF, 0xFFFF4E45)
    VisualPreset.SOUNDCLOUD_LIKE -> flatPalette(0xFF111111, 0xFF222222, 0xFFFF6A1A, 0xFFFFB083)
    VisualPreset.GLITCH_ORIGINAL -> fromDesignPreset(DesignSystemRegistry.GLITCH_ORIGINAL)
    VisualPreset.EMERALD -> fromDesignPreset(DesignSystemRegistry.EMERALD)
    VisualPreset.CINEMA -> fromDesignPreset(DesignSystemRegistry.CINEMA)
    VisualPreset.WAVE -> fromDesignPreset(DesignSystemRegistry.WAVE)
    VisualPreset.FROSTED_GLASS -> fromDesignPreset(DesignSystemRegistry.FROSTED_GLASS)
    VisualPreset.AMOLED -> fromDesignPreset(DesignSystemRegistry.AMOLED)
    VisualPreset.MINIMAL -> fromDesignPreset(DesignSystemRegistry.MINIMAL)
    VisualPreset.PIXEL -> fromDesignPreset(DesignSystemRegistry.PIXEL)
    VisualPreset.RETRO -> fromDesignPreset(DesignSystemRegistry.RETRO)
    VisualPreset.NEON -> fromDesignPreset(DesignSystemRegistry.NEON)
}

fun flatPalette(background: Long, surface: Long, primary: Long, secondary: Long) = GlitchPalette(
    backgroundTop = Color(background),
    backgroundBottom = Color(background),
    surface = Color(surface),
    surfaceStrong = Color(surface),
    primary = Color(primary),
    onPrimary = readableOn(Color(primary)),
    secondary = Color(secondary),
    text = Color(0xFFF5F5F5),
    muted = Color(0xFFB0B0B0),
    border = Color(0xFF303030),
    coverStart = Color(primary),
    coverMiddle = Color(secondary),
    coverEnd = Color(surface),
    nav = Color(background)
)

/** Динамическая палитра Material You из обоев устройства (Android 12+). */
fun materialYouPalette(
    primary: Color,
    onPrimary: Color,
    secondary: Color,
    onSecondary: Color,
    background: Color,
    surface: Color,
    surfaceVariant: Color,
    onSurface: Color,
    onSurfaceVariant: Color,
    outlineVariant: Color,
    tertiaryContainer: Color
) = GlitchPalette(
    backgroundTop = surface,
    backgroundBottom = background,
    surface = surfaceVariant.copy(alpha = 0.40f),
    surfaceStrong = surfaceVariant.copy(alpha = 0.82f),
    primary = primary,
    onPrimary = onPrimary,
    secondary = secondary,
    text = onSurface,
    muted = onSurfaceVariant,
    border = outlineVariant,
    coverStart = primary,
    coverMiddle = secondary,
    coverEnd = tertiaryContainer,
    nav = surface.copy(alpha = 0.96f)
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
