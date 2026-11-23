package com.glitchik.app

import androidx.compose.ui.graphics.Color

data class DesignThemeColors(
    val backgroundTop: Long, val backgroundBottom: Long,
    val surface: Long, val surfaceStrong: Long,
    val primary: Long, val onPrimary: Long, val secondary: Long,
    val text: Long, val muted: Long, val border: Long
)

enum class DesignSurfaceStyle { GLASS, EXPRESSIVE, BRUTAL, MATTE, NEON, HOLOGRAPHIC, NEUMORPHIC, AURORA, GRADIENT, OUTLINE, PAPER, FLAT, PIXEL, INDUSTRIAL, PASTEL }

enum class DesignVisualPreset(
    val title: String,
    val description: String,
    val colors: DesignThemeColors,
    val radiusDp: Int,
    val surfaceStyle: DesignSurfaceStyle
) {
    LIQUID_GLASS("Liquid Glass", "Полупрозрачные слои и направленный свет", DesignThemeColors(0xFF111827L, 0xFF080C16L, 0x22FFFFFFL, 0x32FFFFFFL, 0xFFFF8EC8L, 0xFF301426L, 0xFF82E5DFL, 0xFFF7F6FFL, 0xFFB9C2D8L, 0x66FFFFFFL), 28, DesignSurfaceStyle.GLASS),
    MATERIAL3_EXPRESSIVE("Material 3 Expressive", "Выразительная геометрия и адаптивное движение", DesignThemeColors(0xFF211A34L, 0xFF100F1BL, 0xFF29243BL, 0xFF342C4BL, 0xFFD0BCFFL, 0xFF2D1B4BL, 0xFFB5E7C8L, 0xFFF7F1FFL, 0xFFC4B9D8L, 0xFF514568L), 30, DesignSurfaceStyle.EXPRESSIVE),
    NEO_BRUTALISM("Neo Brutalism", "Жёсткие контуры и смелый контраст", DesignThemeColors(0xFFF4EEDCL, 0xFFE9E1CEL, 0xFFFFF9E9L, 0xFFFFFFFFL, 0xFFFF5B35L, 0xFF171717L, 0xFF1A1A1AL, 0xFF171717L, 0xFF4A443BL, 0xFF171717L), 9, DesignSurfaceStyle.BRUTAL),
    SOFT_MINIMAL("Soft Minimal", "Воздух и спокойные нейтрали", DesignThemeColors(0xFFF4F5F7L, 0xFFE9ECF1L, 0xFFFFFFFFL, 0xFFF9FAFCL, 0xFF5669D8L, 0xFFFFFFFFL, 0xFF80A8B8L, 0xFF202532L, 0xFF697386L, 0xFFD9DEE7L), 22, DesignSurfaceStyle.MATTE),
    CYBERPUNK("Cyberpunk", "Ночной неон и техно-панели", DesignThemeColors(0xFF090B18L, 0xFF050610L, 0xFF14162BL, 0xFF202442L, 0xFFFF3CACL, 0xFF30051FL, 0xFF00E5FFL, 0xFFF7F2FFL, 0xFFA9A4C9L, 0xFF4B4D86L), 18, DesignSurfaceStyle.NEON),
    Y2K("Y2K", "Хромированные акценты и футуристические формы", DesignThemeColors(0xFFEAF2FFL, 0xFFDCEBFFL, 0xFFFFFFFFL, 0xFFF5F8FFL, 0xFF7667F5L, 0xFFFFFFFFL, 0xFFFF8BCBL, 0xFF20213AL, 0xFF6F7597L, 0xFFB8C9E8L), 32, DesignSurfaceStyle.HOLOGRAPHIC),
    NEUMORPHISM("Neumorphism", "Мягкий рельеф и однотонная база", DesignThemeColors(0xFFE4E8EFL, 0xFFD9DEE7L, 0xFFE4E8EFL, 0xFFE4E8EFL, 0xFF6479C8L, 0xFFFFFFFFL, 0xFF83A6B9L, 0xFF273044L, 0xFF6D778AL, 0xFFC4CBD7L), 24, DesignSurfaceStyle.NEUMORPHIC),
    AURORA("Aurora", "Северное сияние и холодные оттенки", DesignThemeColors(0xFF101C25L, 0xFF071117L, 0xFF192B35L, 0xFF263F4AL, 0xFF9A8CFFL, 0xFF241D46L, 0xFF72E0C0L, 0xFFF0FAF8L, 0xFFB0C9C7L, 0xFF49636BL), 26, DesignSurfaceStyle.AURORA),
    OCEANIC("Oceanic", "Морские синие и бирюза", DesignThemeColors(0xFF071C2AL, 0xFF04121DL, 0xFF0D2B3DL, 0xFF164257L, 0xFF53C7E8L, 0xFF062B3AL, 0xFF63D6BCL, 0xFFF0FAFFL, 0xFFA4C8D8L, 0xFF315C70L), 22, DesignSurfaceStyle.MATTE),
    SUNSET("Sunset", "Закатный свет и сумеречные тени", DesignThemeColors(0xFF251827L, 0xFF160F1DL, 0xFF382333L, 0xFF4A3040L, 0xFFFF9B72L, 0xFF3A1C1AL, 0xFFFFC66EL, 0xFFFFF5F0L, 0xFFD9B6ACL, 0xFF77505AL), 26, DesignSurfaceStyle.GRADIENT),
    FOREST("Forest", "Природные зелёные и древесные нейтрали", DesignThemeColors(0xFF122019L, 0xFF09150EL, 0xFF1B2D23L, 0xFF2B4032L, 0xFF9BCB82L, 0xFF1A331CL, 0xFFD0B77DL, 0xFFF2F6ECL, 0xFFBACAB5L, 0xFF526B57L), 20, DesignSurfaceStyle.MATTE),
    MONOCHROME("Monochrome", "Монохром и точная типографика", DesignThemeColors(0xFF101010L, 0xFF000000L, 0xFF1D1D1DL, 0xFF292929L, 0xFFF4F4F4L, 0xFF101010L, 0xFFA8A8A8L, 0xFFFFFFFFL, 0xFFB6B6B6L, 0xFF565656L), 16, DesignSurfaceStyle.OUTLINE),
    PAPER("Paper", "Тёплая бумага и печатная ясность", DesignThemeColors(0xFFF2EBDDL, 0xFFE8E0D1L, 0xFFFAF6ECL, 0xFFE8E0D1L, 0xFF9B5E42L, 0xFFFFFFFFL, 0xFF55766BL, 0xFF28251FL, 0xFF766E62L, 0xFFD2C8B7L), 10, DesignSurfaceStyle.PAPER),
    GLASSMORPHISM("Glassmorphism", "Прозрачные панели с управляемой глубиной", DesignThemeColors(0xFF15182AL, 0xFF0B0D19L, 0x55343B59L, 0x77343B59L, 0xFFA7B5FFL, 0xFF161A38L, 0xFF80E0D2L, 0xFFF7F8FFL, 0xFFC1C9EAL, 0xFF6875A4L), 24, DesignSurfaceStyle.GLASS),
    FLAT_DESIGN("Flat Design", "Плоские поверхности и читаемые блоки", DesignThemeColors(0xFFF3F5F8L, 0xFFE7ECF2L, 0xFFFFFFFFL, 0xFFE7ECF2L, 0xFF316FEAL, 0xFFFFFFFFL, 0xFF00A88FL, 0xFF172033L, 0xFF667085L, 0xFFD5DDE8L), 12, DesignSurfaceStyle.FLAT),
    RETRO_ARCADE("Retro Arcade", "Аркадная эстетика и игровые панели", DesignThemeColors(0xFF151027L, 0xFF0B0719L, 0xFF21183BL, 0xFF30244FL, 0xFFFFDA55L, 0xFF30210AL, 0xFF65E6A5L, 0xFFFFF8D9L, 0xFFC8BCEBL, 0xFF65548CL), 10, DesignSurfaceStyle.PIXEL),
    INDUSTRIAL("Industrial", "Технические поверхности и металл", DesignThemeColors(0xFF20252BL, 0xFF13171CL, 0xFF2B323AL, 0xFF39434DL, 0xFFE5A94DL, 0xFF33220BL, 0xFF80B9C8L, 0xFFF1F4F6L, 0xFFB7C0C8L, 0xFF58636DL), 8, DesignSurfaceStyle.INDUSTRIAL),
    PASTEL("Pastel", "Пастель и контролируемый контраст", DesignThemeColors(0xFFF7F0F5L, 0xFFF0E5EFL, 0xFFFFF9FCL, 0xFFF0E5EFL, 0xFFA77CB8L, 0xFFFFFFFFL, 0xFF6A9F9AL, 0xFF30263AL, 0xFF74687BL, 0xFFDCCEDDL), 26, DesignSurfaceStyle.PASTEL),
    HIGH_CONTRAST("High Contrast", "Максимальная чёткость и доступность", DesignThemeColors(0xFF000000L, 0xFF000000L, 0xFF111111L, 0xFF202020L, 0xFFFFFF00L, 0xFF000000L, 0xFF00FFFFL, 0xFFFFFFFFL, 0xFFE0E0E0L, 0xFFFFFFFFL), 8, DesignSurfaceStyle.OUTLINE),
    SCANDI("Scandinavian", "Природные нейтрали и функциональный порядок", DesignThemeColors(0xFFEDEBE5L, 0xFFE3E0D8L, 0xFFF8F7F2L, 0xFFE3E0D8L, 0xFF526F69L, 0xFFFFFFFFL, 0xFFB17A55L, 0xFF262B29L, 0xFF6F7772L, 0xFFD1CEC5L), 18, DesignSurfaceStyle.PAPER),
    HOLOGRAPHIC("Holographic", "Перламутровые переливы и световые акценты", DesignThemeColors(0xFF171729L, 0xFF0A0A17L, 0xFF24243BL, 0xFF35334FL, 0xFFD5B5FFL, 0xFF2A1840L, 0xFF8FE7E0L, 0xFFF9F5FFL, 0xFFC9C0DFL, 0xFF686080L), 26, DesignSurfaceStyle.HOLOGRAPHIC),
    DASHBOARD_PRO("Dashboard Pro", "Плотная сетка для рабочих интерфейсов", DesignThemeColors(0xFF111827L, 0xFF0B1220L, 0xFF1F2937L, 0xFF273449L, 0xFF60A5FAL, 0xFF102D4DL, 0xFF34D399L, 0xFFF9FAFBL, 0xFF9CA3AFL, 0xFF4B5563L), 12, DesignSurfaceStyle.INDUSTRIAL),
    ;

    val isGlass: Boolean get() = surfaceStyle == DesignSurfaceStyle.GLASS
    val isExpressive: Boolean get() = surfaceStyle == DesignSurfaceStyle.EXPRESSIVE
}

data class DesignThemePalette(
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

fun designPaletteFor(preset: DesignVisualPreset): DesignThemePalette = DesignThemePalette(
    backgroundTop = Color(preset.colors.backgroundTop),
    backgroundBottom = Color(preset.colors.backgroundBottom),
    surface = Color(preset.colors.surface),
    surfaceStrong = Color(preset.colors.surfaceStrong),
    primary = Color(preset.colors.primary),
    onPrimary = Color(preset.colors.onPrimary),
    secondary = Color(preset.colors.secondary),
    text = Color(preset.colors.text),
    muted = Color(preset.colors.muted),
    border = Color(preset.colors.border),
    coverStart = Color(preset.colors.primary),
    coverMiddle = Color(preset.colors.secondary),
    coverEnd = Color(preset.colors.surfaceStrong),
    nav = Color(preset.colors.backgroundBottom).copy(alpha = 0.96f)
)
