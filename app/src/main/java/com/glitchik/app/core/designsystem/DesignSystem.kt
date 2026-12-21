package com.glitchik.app.core.designsystem

import androidx.compose.ui.graphics.Color

/**
 * Набор независимых визуальных решений одного пресета.
 * Цвета хранятся как ARGB Long, чтобы их можно было сериализовать
 * в .glitchtheme без привязки к Compose.
 */
data class DesignTokens(
    val background: Long = 0xFF09090B,
    val surface: Long = 0xFF101014,
    val card: Long = 0xFF18181F,
    val primary: Long = 0xFFA78BFA,
    val primaryDark: Long = 0xFF8B5CF6,
    val secondary: Long = 0xFF22D3EE,
    val text: Long = 0xFFF4F4F5,
    val secondaryText: Long = 0xFFA1A1AA,
    val border: Long = 0xFF27272A,
    val success: Long = 0xFF4ADE80,
    val error: Long = 0xFFFB7185
) {
    fun toCompose(): ComposeTokens = ComposeTokens(
        background = Color(background),
        surface = Color(surface),
        card = Color(card),
        primary = Color(primary),
        primaryDark = Color(primaryDark),
        secondary = Color(secondary),
        text = Color(text),
        secondaryText = Color(secondaryText),
        border = Color(border),
        success = Color(success),
        error = Color(error)
    )
}

/** Тот же набор в типах Compose — используется только в слое UI. */
data class ComposeTokens(
    val background: Color,
    val surface: Color,
    val card: Color,
    val primary: Color,
    val primaryDark: Color,
    val secondary: Color,
    val text: Color,
    val secondaryText: Color,
    val border: Color,
    val success: Color,
    val error: Color
)

enum class NavKind(val title: String) {
    BOTTOM_BAR("Нижняя панель"),
    RAIL("Боковая навигация"),
    DRAWER("Выдвижное меню"),
    TOP_BAR("Верхняя панель")
}

enum class CardShape(val title: String) {
    SHARP("Прямые углы"),
    ROUNDED("Скруглённые"),
    SQUIRCLE("Squircle"),
    GLASS("Стекло"),
    PIXEL("Пиксельная сетка"),
    RECTANGLE("Прямоугольник")
}

enum class ProgressStyle(val title: String) {
    LINEAR("Линейный"),
    WAVY("Волновой"),
    RADIAL("Радиальный"),
    SEGMENTED("Сегментированный"),
    PIXEL("Пиксельный"),
    MINIMAL("Минималистичный")
}

enum class MiniPlayerStyle(val title: String) {
    CLASSIC("Классический"),
    FLOATING("Плавающий"),
    CAPSULE("Капсула"),
    GLASS("Стеклянный"),
    COMPACT("Однострочный"),
    PIXEL("Пиксельный"),
    RAIL("Вертикальная рейка")
}

enum class PlayerLayout(val title: String) {
    CLASSIC("Классическая"),
    BIG_ART("Крупная обложка"),
    BORDERLESS("Безрамочная обложка"),
    ATMOSPHERIC("Атмосферная"),
    VINYL("Виниловая пластинка"),
    COMPACT("Компактная"),
    MINIMAL("Минималистичная"),
    DYNAMIC("Динамическая"),
    PIXEL("Пиксельная"),
    VISUALIZER("Полноэкранный визуализатор"),
    LYRICS("Текст песни")
}

enum class SurfaceFinish(val title: String) {
    SOLID("Плотная"),
    SOFT("Мягкая матовая"),
    GLASS("Жидкое стекло"),
    FROSTED("Матовое стекло"),
    AMOLED("AMOLED"),
    NEON("Неон")
}

enum class MotionStyle(val title: String) {
    STANDARD("Стандартная"),
    EXPRESSIVE("Expressive"),
    SPRING("Пружинная"),
    REDUCED("Минимальная")
}

enum class CoverShape(val title: String) {
    SQUARE("Квадрат"),
    CIRCLE("Круг"),
    VINYL("Винил"),
    ROUNDED("Скруглённый квадрат"),
    RECTANGLE("Прямоугольник"),
    DYNAMIC("Динамическая форма")
}

enum class VisualizerStyle(val title: String) {
    NONE("Без визуализатора"),
    SPECTRUM("Спектр"),
    WAVEFORM("Волна"),
    CIRCULAR("Круговой спектр"),
    OSCILLOSCOPE("Осциллограф"),
    PARTICLES("Частицы"),
    NEON_BARS("Неоновые полосы"),
    PIXEL_SPECTRUM("Пиксельный спектр"),
    LIQUID_WAVE("Жидкая волна"),
    AMBIENT("Атмосферный фон")
}

data class DesignPreset(
    val id: String,
    val name: String,
    val description: String,
    val tokens: DesignTokens,
    val nav: NavKind = NavKind.BOTTOM_BAR,
    val cardShape: CardShape = CardShape.ROUNDED,
    val progressStyle: ProgressStyle = ProgressStyle.LINEAR,
    val miniPlayer: MiniPlayerStyle = MiniPlayerStyle.CLASSIC,
    val playerLayout: PlayerLayout = PlayerLayout.CLASSIC,
    val surfaceFinish: SurfaceFinish = SurfaceFinish.SOLID,
    val motion: MotionStyle = MotionStyle.STANDARD,
    val coverShape: CoverShape = CoverShape.ROUNDED,
    val visualizer: VisualizerStyle = VisualizerStyle.NONE,
    val cornerRadiusDp: Int = 20,
    val animated: Boolean = true
)

/**
 * Реестр встроенных пресетов оформления.
 *
 * Пресеты отличаются не только палитрой: у каждого собственная навигация,
 * форма карточек, вид мини-плеера и полноэкранного плеера.
 */
object DesignSystemRegistry {

    val GLITCH_ORIGINAL = DesignPreset(
        id = "glitch.original",
        name = "Glitch Original",
        description = "Исходная палитра Глитчика: глубокий фон, фиолетовый акцент, мягкие карточки.",
        tokens = DesignTokens()
    )

    val EMERALD = DesignPreset(
        id = "emerald",
        name = "Emerald",
        description = "Спокойная зелень, плотные поверхности, сдержанная анимация.",
        tokens = DesignTokens(
            background = 0xFF04110C,
            surface = 0xFF08201A,
            card = 0xFF0C2B22,
            primary = 0xFF4ADE80,
            primaryDark = 0xFF16A34A,
            secondary = 0xFF67E8F9,
            text = 0xFFECFDF5,
            secondaryText = 0xFF9CC3B2,
            border = 0xFF17453A,
            success = 0xFF4ADE80,
            error = 0xFFF87171
        ),
        cardShape = CardShape.ROUNDED,
        motion = MotionStyle.REDUCED,
        visualizer = VisualizerStyle.LIQUID_WAVE
    )

    val CINEMA = DesignPreset(
        id = "cinema",
        name = "Cinema",
        description = "Тёплый янтарь, широкие карточки, кинематографичный полноэкранный плеер.",
        tokens = DesignTokens(
            background = 0xFF0D0A08,
            surface = 0xFF191310,
            card = 0xFF241B16,
            primary = 0xFFFBBF24,
            primaryDark = 0xFFD97706,
            secondary = 0xFFF87171,
            text = 0xFFFDF6E9,
            secondaryText = 0xFFC4A98F,
            border = 0xFF3B2C22,
            success = 0xFF86EFAC,
            error = 0xFFFCA5A5
        ),
        playerLayout = PlayerLayout.ATMOSPHERIC,
        cardShape = CardShape.RECTANGLE,
        visualizer = VisualizerStyle.AMBIENT
    )

    val WAVE = DesignPreset(
        id = "wave",
        name = "Wave",
        description = "Волновая дорожка в духе SoundCloud и плавные переходы.",
        tokens = DesignTokens(
            background = 0xFF05070F,
            surface = 0xFF0A0F1E,
            card = 0xFF101830,
            primary = 0xFF38BDF8,
            primaryDark = 0xFF0284C7,
            secondary = 0xFFA78BFA,
            text = 0xFFF1F5F9,
            secondaryText = 0xFF94A3B8,
            border = 0xFF1E293B,
            success = 0xFF4ADE80,
            error = 0xFFFB7185
        ),
        progressStyle = ProgressStyle.WAVY,
        visualizer = VisualizerStyle.WAVEFORM,
        coverShape = CoverShape.DYNAMIC
    )

    val CLASSIC_MATERIAL2 = DesignPreset(
        id = "material2",
        name = "Classic Material 2",
        description = "Классический Material 2: нижняя панель, скругления 4–8 dp, стандартное движение.",
        tokens = DesignTokens(
            background = 0xFFFAFAFA,
            surface = 0xFFF1F3F4,
            card = 0xFFFFFFFF,
            primary = 0xFF6750A4,
            primaryDark = 0xFF4F378B,
            secondary = 0xFF03DAC5,
            text = 0xFF1C1B1F,
            secondaryText = 0xFF49454F,
            border = 0xFFE0E0E0,
            success = 0xFF2E7D32,
            error = 0xFFC62828
        ),
        nav = NavKind.BOTTOM_BAR,
        cardShape = CardShape.SHARP,
        cornerRadiusDp = 8,
        motion = MotionStyle.STANDARD
    )

    val MATERIAL3 = DesignPreset(
        id = "material3",
        name = "Material 3",
        description = "Актуальный Material 3 с динамической палитрой и сдержанной геометрией.",
        tokens = DesignTokens(
            background = 0xFF141218,
            surface = 0xFF1D1B20,
            card = 0xFF211F26,
            primary = 0xFFD0BCFF,
            primaryDark = 0xFFB69DF8,
            secondary = 0xFFEFB8C8,
            text = 0xFFE6E1E5,
            secondaryText = 0xFFCAC4D0,
            border = 0xFF49454F,
            success = 0xFF8BD8A6,
            error = 0xFFF2B8B5
        ),
        cornerRadiusDp = 16,
        motion = MotionStyle.STANDARD
    )

    val MATERIAL_YOU = DesignPreset(
        id = "material_you",
        name = "Monet / Material You",
        description = "Палитра обоев устройства: токены заменяются динамическими цветами системы.",
        tokens = DesignTokens(
            background = 0xFF202124,
            surface = 0xFF2D2F33,
            card = 0xFF35373B,
            primary = 0xFFA8C7FA,
            primaryDark = 0xFF8AB4F8,
            secondary = 0xFFC2E7FF,
            text = 0xFFE3E3E3,
            secondaryText = 0xFFC4C7C5,
            border = 0xFF444746,
            success = 0xFF77E0B5,
            error = 0xFFFFB4AB
        ),
        motion = MotionStyle.STANDARD
    )

    val MATERIAL3_EXPRESSIVE = DesignPreset(
        id = "material3_expressive",
        name = "Material 3 Expressive",
        description = "Пружинящие переходы, асимметричная геометрия и выразительные формы.",
        tokens = DesignTokens(
            background = 0xFF211A34,
            surface = 0xFF29243B,
            card = 0xFF342C4B,
            primary = 0xFFD0BCFF,
            primaryDark = 0xFFB69DF8,
            secondary = 0xFFB5E7C8,
            text = 0xFFF7F1FF,
            secondaryText = 0xFFC4B9D8,
            border = 0xFF514568,
            success = 0xFF8BD8A6,
            error = 0xFFF2B8B5
        ),
        motion = MotionStyle.EXPRESSIVE,
        cardShape = CardShape.SQUIRCLE,
        cornerRadiusDp = 28,
        playerLayout = PlayerLayout.DYNAMIC
    )

    val LIQUID_GLASS = DesignPreset(
        id = "liquid_glass",
        name = "Liquid Glass",
        description = "Жидкое стекло: прозрачность, блики, преломление и глубина поверхности.",
        tokens = DesignTokens(
            background = 0xFF171A2A,
            surface = 0xFF10121B,
            card = 0xFF1C2038,
            primary = 0xFFFF9BC5,
            primaryDark = 0xFFD96BA8,
            secondary = 0xFF9CE9DC,
            text = 0xFFF8F5FC,
            secondaryText = 0xFFBEB9CB,
            border = 0xFF3B3550,
            success = 0xFF4ADE80,
            error = 0xFFFB7185
        ),
        surfaceFinish = SurfaceFinish.GLASS,
        miniPlayer = MiniPlayerStyle.GLASS,
        cardShape = CardShape.GLASS,
        cornerRadiusDp = 25,
        motion = MotionStyle.SPRING
    )

    val FROSTED_GLASS = DesignPreset(
        id = "frosted_glass",
        name = "Frosted Glass",
        description = "Матовое стекло: сильное размытие, низкая насыщенность, мягкие края.",
        tokens = DesignTokens(
            background = 0xFF1B2430,
            surface = 0xFF222E3C,
            card = 0xFF2B3948,
            primary = 0xFFB7E4FF,
            primaryDark = 0xFF7FB8E8,
            secondary = 0xFFD6C9FF,
            text = 0xFFF4F8FC,
            secondaryText = 0xFFB6C2CF,
            border = 0xFF3E5061,
            success = 0xFF7BE3B0,
            error = 0xFFFF9AA2
        ),
        surfaceFinish = SurfaceFinish.FROSTED,
        cardShape = CardShape.GLASS,
        cornerRadiusDp = 32,
        visualizer = VisualizerStyle.AMBIENT
    )

    val AMOLED = DesignPreset(
        id = "amoled",
        name = "AMOLED",
        description = "Чёрный фон для OLED-панелей, минимальная подсветка, максимальная экономия.",
        tokens = DesignTokens(
            background = 0xFF000000,
            surface = 0xFF050505,
            card = 0xFF0B0B0B,
            primary = 0xFFA78BFA,
            primaryDark = 0xFF7C3AED,
            secondary = 0xFF22D3EE,
            text = 0xFFF4F4F5,
            secondaryText = 0xFF8B8B93,
            border = 0xFF1A1A1A,
            success = 0xFF4ADE80,
            error = 0xFFFB7185
        ),
        surfaceFinish = SurfaceFinish.AMOLED,
        motion = MotionStyle.REDUCED,
        visualizer = VisualizerStyle.SPECTRUM
    )

    val MINIMAL = DesignPreset(
        id = "minimal",
        name = "Minimal",
        description = "Светлый минимализм: тонкие линии, мало цвета, упор на типографику.",
        tokens = DesignTokens(
            background = 0xFFFFFFFF,
            surface = 0xFFF6F6F8,
            card = 0xFFFFFFFF,
            primary = 0xFF111111,
            primaryDark = 0xFF333333,
            secondary = 0xFF7A7A85,
            text = 0xFF141416,
            secondaryText = 0xFF6B6B74,
            border = 0xFFE3E3E8,
            success = 0xFF1F9D55,
            error = 0xFFD93040
        ),
        progressStyle = ProgressStyle.MINIMAL,
        miniPlayer = MiniPlayerStyle.COMPACT,
        motion = MotionStyle.REDUCED,
        visualizer = VisualizerStyle.NONE
    )

    val PIXEL = DesignPreset(
        id = "pixel",
        name = "Pixel",
        description = "Пиксельная сетка, ступенчатые края и ретро-палитра без сглаживания.",
        tokens = DesignTokens(
            background = 0xFF0D0F1A,
            surface = 0xFF141830,
            card = 0xFF1B2145,
            primary = 0xFF00E5A0,
            primaryDark = 0xFF00B27A,
            secondary = 0xFFFFC857,
            text = 0xFFF2F7FF,
            secondaryText = 0xFF8FA3C8,
            border = 0xFF2E3A6B,
            success = 0xFF00E5A0,
            error = 0xFFFF5C7A
        ),
        cardShape = CardShape.PIXEL,
        progressStyle = ProgressStyle.PIXEL,
        miniPlayer = MiniPlayerStyle.PIXEL,
        playerLayout = PlayerLayout.PIXEL,
        coverShape = CoverShape.SQUARE,
        cornerRadiusDp = 0,
        visualizer = VisualizerStyle.PIXEL_SPECTRUM
    )

    val RETRO = DesignPreset(
        id = "retro",
        name = "Retro",
        description = "Тёплый ретро-терминал: янтарь на коричневом, моноширинные акценты.",
        tokens = DesignTokens(
            background = 0xFF100C08,
            surface = 0xFF1A140D,
            card = 0xFF241B10,
            primary = 0xFFFFB000,
            primaryDark = 0xFFCC8800,
            secondary = 0xFF7CFC00,
            text = 0xFFFFF2CC,
            secondaryText = 0xFFB9A06A,
            border = 0xFF3A2C17,
            success = 0xFF7CFC00,
            error = 0xFFFF6B4A
        ),
        cardShape = CardShape.SHARP,
        progressStyle = ProgressStyle.SEGMENTED,
        cornerRadiusDp = 4
    )

    val NEON = DesignPreset(
        id = "neon",
        name = "Neon",
        description = "Неоновые полосы и светящиеся границы на глубоком синем фоне.",
        tokens = DesignTokens(
            background = 0xFF04060F,
            surface = 0xFF080C1C,
            card = 0xFF0D1230,
            primary = 0xFFFF4DFF,
            primaryDark = 0xFFCC1FCC,
            secondary = 0xFF00F0FF,
            text = 0xFFEAF6FF,
            secondaryText = 0xFF8FA6D8,
            border = 0xFF27306B,
            success = 0xFF39FF14,
            error = 0xFFFF3B6B
        ),
        surfaceFinish = SurfaceFinish.NEON,
        progressStyle = ProgressStyle.WAVY,
        cardShape = CardShape.GLASS,
        visualizer = VisualizerStyle.NEON_BARS,
        motion = MotionStyle.SPRING
    )

    val CUSTOM = DesignPreset(
        id = "custom",
        name = "Custom",
        description = "Пользовательская конфигурация: токены и раскладка собираются в Glitch Studio.",
        tokens = DesignTokens()
    )

    val presets: List<DesignPreset> = listOf(
        GLITCH_ORIGINAL,
        EMERALD,
        CINEMA,
        WAVE,
        CLASSIC_MATERIAL2,
        MATERIAL3,
        MATERIAL_YOU,
        MATERIAL3_EXPRESSIVE,
        LIQUID_GLASS,
        FROSTED_GLASS,
        AMOLED,
        MINIMAL,
        PIXEL,
        RETRO,
        NEON,
        CUSTOM
    )

    private val byId: Map<String, DesignPreset> = presets.associateBy { it.id }

    fun byId(id: String?): DesignPreset? = byId[id]

    fun default(): DesignPreset = GLITCH_ORIGINAL

    /** Устойчивый выбор: неизвестный или повреждённый идентификатор даёт безопасный пресет. */
    fun safe(id: String?): DesignPreset = byId[id] ?: GLITCH_ORIGINAL
}

/** Экраны, для которых можно переопределить компоненты. */
enum class ScreenId {
    HOME,
    LIBRARY,
    PLAYER,
    MINI_PLAYER,
    QUEUE,
    LYRICS,
    SETTINGS,
    EQUALIZER,
    SEARCH,
    ASSISTANT,
    STUDIO
}

/**
 * Описание компонента, которое пользователь может изменить в Glitch Studio.
 * Значения по умолчанию берутся из пресета, поэтому пользовательский override
 * всегда можно сбросить до безопасного состояния.
 */
data class ComponentSpec(
    val id: String,
    val screen: ScreenId,
    val style: String = "preset",
    val cornerRadiusDp: Int? = null,
    val alpha: Float? = null,
    val borderWidthDp: Int? = null,
    val visible: Boolean = true,
    val pinned: Boolean = false,
    val custom: Map<String, String> = emptyMap()
)

/** Реестр пользовательских переопределений компонентов. */
class ComponentRegistry(initial: Map<String, ComponentSpec> = emptyMap()) {

    private val overrides = initial.toMutableMap()

    fun get(id: String): ComponentSpec? = overrides[id]

    fun set(spec: ComponentSpec) {
        overrides[spec.id] = spec
    }

    fun reset(id: String) {
        overrides.remove(id)
    }

    fun resetScreen(screen: ScreenId) {
        val iterator = overrides.entries.iterator()
        while (iterator.hasNext()) {
            if (iterator.next().value.screen == screen) iterator.remove()
        }
    }

    fun resetAll() = overrides.clear()

    fun snapshot(): Map<String, ComponentSpec> = overrides.toMap()

    fun restore(snapshot: Map<String, ComponentSpec>) {
        overrides.clear()
        overrides.putAll(snapshot)
    }
}

/** Раскладка одного экрана, которую выдаёт LayoutEngine. */
data class ScreenLayout(
    val screen: ScreenId,
    val nav: NavKind,
    val cardShape: CardShape,
    val progressStyle: ProgressStyle,
    val miniPlayer: MiniPlayerStyle,
    val playerLayout: PlayerLayout,
    val surfaceFinish: SurfaceFinish,
    val motion: MotionStyle,
    val coverShape: CoverShape,
    val visualizer: VisualizerStyle,
    val cornerRadiusDp: Int,
    val animated: Boolean
)

/**
 * Раскладка пресета — единственный источник формы экранов.
 * LayoutEngine применяет её к конкретному экрану и учитывает
 * пользовательские override компонентов.
 */
object LayoutEngine {

    fun layoutFor(screen: ScreenId, preset: DesignPreset, components: ComponentRegistry): ScreenLayout {
        val base = ScreenLayout(
            screen = screen,
            nav = preset.nav,
            cardShape = preset.cardShape,
            progressStyle = preset.progressStyle,
            miniPlayer = preset.miniPlayer,
            playerLayout = preset.playerLayout,
            surfaceFinish = preset.surfaceFinish,
            motion = preset.motion,
            coverShape = preset.coverShape,
            visualizer = preset.visualizer,
            cornerRadiusDp = preset.cornerRadiusDp,
            animated = preset.animated
        )
        return applyOverrides(base, screen, components)
    }

    private fun applyOverrides(base: ScreenLayout, screen: ScreenId, components: ComponentRegistry): ScreenLayout {
        var result = base
        for (spec in components.snapshot().values.filter { it.screen == screen }) {
            result = when (spec.id) {
                "corner_radius" -> spec.cornerRadiusDp?.let { result.copy(cornerRadiusDp = it) } ?: result
                "surface_finish" -> spec.style.takeIf { it != "preset" }?.let {
                    runCatching { SurfaceFinish.valueOf(it.uppercase()) }.getOrNull()
                }?.let { result.copy(surfaceFinish = it) } ?: result
                "card_shape" -> spec.style.takeIf { it != "preset" }?.let {
                    runCatching { CardShape.valueOf(it.uppercase()) }.getOrNull()
                }?.let { result.copy(cardShape = it) } ?: result
                "progress_style" -> spec.style.takeIf { it != "preset" }?.let {
                    runCatching { ProgressStyle.valueOf(it.uppercase()) }.getOrNull()
                }?.let { result.copy(progressStyle = it) } ?: result
                "mini_player_style" -> spec.style.takeIf { it != "preset" }?.let {
                    runCatching { MiniPlayerStyle.valueOf(it.uppercase()) }.getOrNull()
                }?.let { result.copy(miniPlayer = it) } ?: result
                "player_layout" -> spec.style.takeIf { it != "preset" }?.let {
                    runCatching { PlayerLayout.valueOf(it.uppercase()) }.getOrNull()
                }?.let { result.copy(playerLayout = it) } ?: result
                "visualizer" -> spec.style.takeIf { it != "preset" }?.let {
                    runCatching { VisualizerStyle.valueOf(it.uppercase()) }.getOrNull()
                }?.let { result.copy(visualizer = it) } ?: result
                "animations" -> result.copy(animated = spec.visible)
                else -> result
            }
        }
        return result
    }
}

/**
 * Приоритет настроек (от высшего к низшему):
 *   1. индивидуальные параметры компонента;
 *   2. настройки конкретного экрана;
 *   3. пользовательский пресет;
 *   4. глобальная тема;
 *   5. безопасные системные значения по умолчанию.
 */
class ThemeResolver(
    private val components: ComponentRegistry = ComponentRegistry()
) {

    data class ResolvedTheme(
        val preset: DesignPreset,
        val layout: ScreenLayout,
        val tokens: DesignTokens
    )

    fun resolve(
        screen: ScreenId,
        userPresetId: String?,
        globalThemeId: String?
    ): ResolvedTheme {
        val preset = when {
            userPresetId != null -> DesignSystemRegistry.byId(userPresetId)
            globalThemeId != null -> DesignSystemRegistry.byId(globalThemeId)
            else -> null
        } ?: DesignSystemRegistry.default()
        val layout = LayoutEngine.layoutFor(screen, preset, components)
        return ResolvedTheme(preset = preset, layout = layout, tokens = preset.tokens)
    }

    /** Безопасный режим: повреждённая конфигурация не может закрыть настройки. */
    fun safeResolve(screen: ScreenId): ResolvedTheme =
        resolve(screen, userPresetId = null, globalThemeId = null)

    fun componentRegistry(): ComponentRegistry = components
}
