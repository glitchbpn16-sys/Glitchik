package com.glitchik.app.design

import androidx.compose.ui.graphics.Color

enum class PlayerControlShape {
    CIRCLE,
    ROUNDED,
    PILL
}

enum class PlayerProgressStyle {
    LINEAR,
    THICK,
    WAVEFORM
}

/**
 * Visual tokens of one player style. [artRadiusDp] is the artwork corner
 * radius (before the Design Studio corner factor), [controlShape] the
 * play-button geometry and [progress] the seek-bar rendering.
 */
data class PlayerStyleTokens(
    val backgroundTop: Color,
    val backgroundBottom: Color,
    val surface: Color,
    val border: Color,
    val accent: Color,
    val accent2: Color,
    val onAccent: Color,
    val text: Color,
    val muted: Color,
    val artRadiusDp: Float,
    val controlShape: PlayerControlShape,
    val progress: PlayerProgressStyle
)

/**
 * Player styles with their own layout/geometry, not just recolors.
 *
 * Entries inspired by platform eras (Material 2014/2/You/Expressive,
 * Android 5/10/12/16) and by the *kind* of layout some big players use are
 * expressed with Glitchik's own tokens, icons and copy — no third-party
 * artwork, logos or proprietary fonts are reproduced. On old Android
 * versions glass/refraction effects that need newer RenderEffect APIs are
 * replaced with gradient sheens and translucent layers, which look similar
 * and cost nothing on API 21+.
 */
enum class PlayerStyle(
    val title: String,
    val description: String,
    val tokens: PlayerStyleTokens
) {
    GLITCHIK(
        title = "Глитчик",
        description = "Фирменный стиль: роза и мята, круглые кнопки",
        tokens = PlayerStyleTokens(
            backgroundTop = Color(0xFF171A2A), backgroundBottom = Color(0xFF080A11),
            surface = Color(0xFF232038), border = Color(0xFF454066),
            accent = Color(0xFFFF9BC5), accent2 = Color(0xFF9CE9DC), onAccent = Color(0xFF28131F),
            text = Color(0xFFF8F5FC), muted = Color(0xFFBEB9CB),
            artRadiusDp = 27f, controlShape = PlayerControlShape.CIRCLE, progress = PlayerProgressStyle.LINEAR
        )
    ),
    LIQUID_GLASS(
        title = "Liquid Glass",
        description = "Настоящее прозрачное стекло: слои, блики по краям, минимум заливки",
        tokens = PlayerStyleTokens(
            backgroundTop = Color(0xFF171A2A), backgroundBottom = Color(0xFF080A11),
            surface = Color(0x14FFFFFF), border = Color(0x59FFFFFF),
            accent = Color(0xFFFF9BC5), accent2 = Color(0xFF9CE9DC), onAccent = Color(0xFF28131F),
            text = Color(0xFFF8F5FC), muted = Color(0xFFBEB9CB),
            artRadiusDp = 32f, controlShape = PlayerControlShape.CIRCLE, progress = PlayerProgressStyle.THICK
        )
    ),
    DARK_PULSE(
        title = "Тёмный пульс",
        description = "Строгий тёмный экран, большой квадрат обложки и зелёный акцент",
        tokens = PlayerStyleTokens(
            backgroundTop = Color(0xFF121212), backgroundBottom = Color(0xFF0A0A0A),
            surface = Color(0xFF1E1E1E), border = Color(0xFF2E2E2E),
            accent = Color(0xFF1ED760), accent2 = Color(0xFF9BF6C3), onAccent = Color(0xFF04150A),
            text = Color(0xFFFFFFFF), muted = Color(0xFFB3B3B3),
            artRadiusDp = 10f, controlShape = PlayerControlShape.PILL, progress = PlayerProgressStyle.LINEAR
        )
    ),
    CINEMA_NIGHT(
        title = "Кино-ночь",
        description = "Чёрный экран кинозала, красная кнопка-пилюля",
        tokens = PlayerStyleTokens(
            backgroundTop = Color(0xFF000000), backgroundBottom = Color(0xFF170607),
            surface = Color(0xFF1F1F1F), border = Color(0xFF333333),
            accent = Color(0xFFFF4E45), accent2 = Color(0xFFFF8A7A), onAccent = Color(0xFF140404),
            text = Color(0xFFFFFFFF), muted = Color(0xFFA8A8A8),
            artRadiusDp = 18f, controlShape = PlayerControlShape.PILL, progress = PlayerProgressStyle.THICK
        )
    ),
    ORANGE_WAVE(
        title = "Оранжевая волна",
        description = "Тёплый тёмный экран и волнообразный ползунок прогресса",
        tokens = PlayerStyleTokens(
            backgroundTop = Color(0xFF1A120B), backgroundBottom = Color(0xFF0D0906),
            surface = Color(0xFF26201A), border = Color(0xFF40342A),
            accent = Color(0xFFFF6A22), accent2 = Color(0xFFFFB37A), onAccent = Color(0xFF180A02),
            text = Color(0xFFFFF7F0), muted = Color(0xFFC9BBAE),
            artRadiusDp = 6f, controlShape = PlayerControlShape.ROUNDED, progress = PlayerProgressStyle.WAVEFORM
        )
    ),
    MATERIAL_2014(
        title = "Material 2014",
        description = "Эпоха Android 5: плоские поверхности, бирюза, острые углы",
        tokens = PlayerStyleTokens(
            backgroundTop = Color(0xFFFAFAFA), backgroundBottom = Color(0xFFE8E8E8),
            surface = Color(0xFFFFFFFF), border = Color(0xFFE0E0E0),
            accent = Color(0xFF009688), accent2 = Color(0xFF4DB6AC), onAccent = Color(0xFFFFFFFF),
            text = Color(0xFF212121), muted = Color(0xFF757575),
            artRadiusDp = 2f, controlShape = PlayerControlShape.CIRCLE, progress = PlayerProgressStyle.LINEAR
        )
    ),
    MATERIAL_2016(
        title = "Material 2",
        description = "Фиолет и розовый, сдержанная геометрия Material Design 2",
        tokens = PlayerStyleTokens(
            backgroundTop = Color(0xFF121218), backgroundBottom = Color(0xFF0B0B10),
            surface = Color(0xFF1E1E26), border = Color(0xFF34343F),
            accent = Color(0xFFFF4081), accent2 = Color(0xFFBB86FC), onAccent = Color(0xFFFFFFFF),
            text = Color(0xFFFFFFFF), muted = Color(0xFFB0B0BE),
            artRadiusDp = 4f, controlShape = PlayerControlShape.ROUNDED, progress = PlayerProgressStyle.LINEAR
        )
    ),
    MATERIAL_YOU(
        title = "Material You",
        description = "Тональные пастельные поверхности Android 12–14",
        tokens = PlayerStyleTokens(
            backgroundTop = Color(0xFF24202E), backgroundBottom = Color(0xFF17141F),
            surface = Color(0xFF322C42), border = Color(0xFF554C6E),
            accent = Color(0xFFD0BCFF), accent2 = Color(0xFFFFB1C8), onAccent = Color(0xFF2D1B4B),
            text = Color(0xFFF7F1FF), muted = Color(0xFFCCCBF0),
            artRadiusDp = 28f, controlShape = PlayerControlShape.ROUNDED, progress = PlayerProgressStyle.THICK
        )
    ),
    MATERIAL_EXPRESSIVE(
        title = "Material 3 Expressive",
        description = "Пружинящие формы и смелая геометрия Android 16+",
        tokens = PlayerStyleTokens(
            backgroundTop = Color(0xFF211A34), backgroundBottom = Color(0xFF100F1B),
            surface = Color(0xFF29243B), border = Color(0xFF514568),
            accent = Color(0xFFD0BCFF), accent2 = Color(0xFFB5E7C8), onAccent = Color(0xFF2D1B4B),
            text = Color(0xFFF7F1FF), muted = Color(0xFFC4B9D8),
            artRadiusDp = 36f, controlShape = PlayerControlShape.ROUNDED, progress = PlayerProgressStyle.THICK
        )
    ),
    ANDROID_5(
        title = "Android 5 · Lollipop",
        description = "Светлая тема пятой версии: белый фон и бирюза",
        tokens = PlayerStyleTokens(
            backgroundTop = Color(0xFFFFFFFF), backgroundBottom = Color(0xFFF0F4F4),
            surface = Color(0xFFFFFFFF), border = Color(0xFFE3E3E3),
            accent = Color(0xFF009688), accent2 = Color(0xFFFF4081), onAccent = Color(0xFFFFFFFF),
            text = Color(0xFF212121), muted = Color(0xFF616161),
            artRadiusDp = 2f, controlShape = PlayerControlShape.CIRCLE, progress = PlayerProgressStyle.LINEAR
        )
    ),
    ANDROID_10(
        title = "Android 10 · Тёмная",
        description = "Системная тёмная тема десятой версии с синим акцентом",
        tokens = PlayerStyleTokens(
            backgroundTop = Color(0xFF0E0E12), backgroundBottom = Color(0xFF050507),
            surface = Color(0xFF1B1B21), border = Color(0xFF2E2E36),
            accent = Color(0xFF8AB4F8), accent2 = Color(0xFF81C995), onAccent = Color(0xFF0A1626),
            text = Color(0xFFFFFFFF), muted = Color(0xFFA8ADB4),
            artRadiusDp = 16f, controlShape = PlayerControlShape.ROUNDED, progress = PlayerProgressStyle.LINEAR
        )
    ),
    ANDROID_12(
        title = "Android 12 · You",
        description = "Пастельный зелёный от обоев эпохи Material You",
        tokens = PlayerStyleTokens(
            backgroundTop = Color(0xFF1E2A24), backgroundBottom = Color(0xFF121A16),
            surface = Color(0xFF2A3830), border = Color(0xFF46564C),
            accent = Color(0xFF9BD7B4), accent2 = Color(0xFFB8D8F0), onAccent = Color(0xFF0E2A18),
            text = Color(0xFFEFF5EF), muted = Color(0xFFB9C6BB),
            artRadiusDp = 24f, controlShape = PlayerControlShape.ROUNDED, progress = PlayerProgressStyle.THICK
        )
    ),
    ANDROID_16(
        title = "Android 16 · Expressive",
        description = "Очень круглые формы и яркие контрасты свежих версий",
        tokens = PlayerStyleTokens(
            backgroundTop = Color(0xFF1B1B2F), backgroundBottom = Color(0xFF0E0E1A),
            surface = Color(0xFF282840), border = Color(0xFF4A4A6E),
            accent = Color(0xFFC2B3FF), accent2 = Color(0xFFFFD166), onAccent = Color(0xFF1B1033),
            text = Color(0xFFFFFFFF), muted = Color(0xFFB8B8D8),
            artRadiusDp = 40f, controlShape = PlayerControlShape.ROUNDED, progress = PlayerProgressStyle.THICK
        )
    ),
    NEON_TOKYO(
        title = "Неон Токио",
        description = "Авторский стиль: неоновый розовый и циан на глубокой ночи",
        tokens = PlayerStyleTokens(
            backgroundTop = Color(0xFF0A0618), backgroundBottom = Color(0xFF050310),
            surface = Color(0xFF1B1030), border = Color(0xFF3A2A5E),
            accent = Color(0xFFFF5FD2), accent2 = Color(0xFF38E8FF), onAccent = Color(0xFF2A0019),
            text = Color(0xFFFFFFFF), muted = Color(0xFFC9B8E8),
            artRadiusDp = 20f, controlShape = PlayerControlShape.CIRCLE, progress = PlayerProgressStyle.THICK
        )
    ),
    AQUAMARINE(
        title = "Аквамарин",
        description = "Авторский стиль: глубокая бирюза и морская пена",
        tokens = PlayerStyleTokens(
            backgroundTop = Color(0xFF062A33), backgroundBottom = Color(0xFF04161B),
            surface = Color(0xFF0C3B47), border = Color(0xFF1D5A6E),
            accent = Color(0xFF3EDAD2), accent2 = Color(0xFF7AD9FF), onAccent = Color(0xFF02282A),
            text = Color(0xFFF2FEFF), muted = Color(0xFFA8CCD4),
            artRadiusDp = 22f, controlShape = PlayerControlShape.ROUNDED, progress = PlayerProgressStyle.LINEAR
        )
    ),
    CASSETTE(
        title = "Кассетник",
        description = "Авторский стиль: тёплая плёнка и янтарная волна",
        tokens = PlayerStyleTokens(
            backgroundTop = Color(0xFF241708), backgroundBottom = Color(0xFF140D03),
            surface = Color(0xFF332412), border = Color(0xFF5A3E1E),
            accent = Color(0xFFFFC24D), accent2 = Color(0xFFFF8A5C), onAccent = Color(0xFF2A1800),
            text = Color(0xFFFFF3DC), muted = Color(0xFFD8BC93),
            artRadiusDp = 8f, controlShape = PlayerControlShape.ROUNDED, progress = PlayerProgressStyle.WAVEFORM
        )
    ),
    MONO(
        title = "Монохром",
        description = "Авторский стиль: строгая чёрно-белая графика",
        tokens = PlayerStyleTokens(
            backgroundTop = Color(0xFF111111), backgroundBottom = Color(0xFF000000),
            surface = Color(0xFF1C1C1C), border = Color(0xFF3A3A3A),
            accent = Color(0xFFFFFFFF), accent2 = Color(0xFF9E9E9E), onAccent = Color(0xFF000000),
            text = Color(0xFFFFFFFF), muted = Color(0xFFA3A3A3),
            artRadiusDp = 4f, controlShape = PlayerControlShape.PILL, progress = PlayerProgressStyle.LINEAR
        )
    ),
    SUNSET(
        title = "Закат",
        description = "Авторский стиль: оранжево-розовый закат",
        tokens = PlayerStyleTokens(
            backgroundTop = Color(0xFF2B1020), backgroundBottom = Color(0xFF150812),
            surface = Color(0xFF3A1C2C), border = Color(0xFF63324A),
            accent = Color(0xFFFF7A59), accent2 = Color(0xFFFF5F8F), onAccent = Color(0xFF2B0E02),
            text = Color(0xFFFFF5EF), muted = Color(0xFFE3B7A8),
            artRadiusDp = 26f, controlShape = PlayerControlShape.CIRCLE, progress = PlayerProgressStyle.THICK
        )
    ),
    FOREST(
        title = "Хвоя",
        description = "Авторский стиль: глубокий лес и лаймовый акцент",
        tokens = PlayerStyleTokens(
            backgroundTop = Color(0xFF0C1F14), backgroundBottom = Color(0xFF060F09),
            surface = Color(0xFF15301F), border = Color(0xFF2C5339),
            accent = Color(0xFF6FD68A), accent2 = Color(0xFFD8F26F), onAccent = Color(0xFF06240F),
            text = Color(0xFFF2FFF5), muted = Color(0xFFA9C9B2),
            artRadiusDp = 18f, controlShape = PlayerControlShape.ROUNDED, progress = PlayerProgressStyle.LINEAR
        )
    ),
    AURA(
        title = "Aura",
        description = "Элегантная тёмная тема: мягкое приветствие, большой герой-чарт",
        tokens = PlayerStyleTokens(
            backgroundTop = Color(0xFF1B1533), backgroundBottom = Color(0xFF0B0818),
            surface = Color(0xFF241C42), border = Color(0xFF3D3468),
            accent = Color(0xFFA78BFA), accent2 = Color(0xFFF0ABFC), onAccent = Color(0xFF1B1035),
            text = Color(0xFFF5F3FF), muted = Color(0xFFB9B3D9),
            artRadiusDp = 26f, controlShape = PlayerControlShape.CIRCLE, progress = PlayerProgressStyle.LINEAR
        )
    ),
    LIQUID_WAVE(
        title = "Liquid Wave",
        description = "Экран подкрашивается под обложку трека, волнообразный прогресс",
        tokens = PlayerStyleTokens(
            backgroundTop = Color(0xFF0E2233), backgroundBottom = Color(0xFF08131F),
            surface = Color(0x1FFFFFFF), border = Color(0x59FFFFFF),
            accent = Color(0xFF67E8F9), accent2 = Color(0xFFA5B4FC), onAccent = Color(0xFF06222B),
            text = Color(0xFFF0F9FF), muted = Color(0xFFB6CADA),
            artRadiusDp = 30f, controlShape = PlayerControlShape.CIRCLE, progress = PlayerProgressStyle.WAVEFORM
        )
    );

    /** True when this style should override the app palette wholesale (all but the default). */
    val overridesPalette: Boolean get() = this != GLITCHIK
}
