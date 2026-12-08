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
    ONE_UI_9("One UI concept", "Крупная типографика, спокойные поверхности и широкие зоны касания", DesignThemeColors(0xFF18212CL, 0xFF0D1219L, 0xFF26313EL, 0xFF303D4BL, 0xFF8AB4F8L, 0xFF10243EL, 0xFF9ADBCBL, 0xFFF0F4F9L, 0xFFB3C0CEL, 0xFF465565L), 30, DesignSurfaceStyle.EXPRESSIVE),
    YOUTUBE_MUSIC("Music Bloom", "Тёмная музыкальная подача, крупные обложки и розовый акцент", DesignThemeColors(0xFF291725L, 0xFF120D16L, 0xFF352331L, 0xFF432D3EL, 0xFFFF8FAEL, 0xFF42182BL, 0xFFFFC0D1L, 0xFFFFF2F6L, 0xFFD0B8C2L, 0xFF624151L), 26, DesignSurfaceStyle.MATTE),
    YOUTUBE("Cinema Red", "Контрастная видеоподача, строгая сетка и красный акцент", DesignThemeColors(0xFF202020L, 0xFF101010L, 0xFF292929L, 0xFF353535L, 0xFFFF555FL, 0xFF4A1016L, 0xFFFFB9B9L, 0xFFF7F7F7L, 0xFFBDBDBDL, 0xFF505050L), 14, DesignSurfaceStyle.BRUTAL),
    SPOTIFY("Evergreen", "Глубокие тёмные оттенки и зелёный музыкальный акцент", DesignThemeColors(0xFF10251CL, 0xFF07140FL, 0xFF1C3328L, 0xFF254536L, 0xFF1ED760L, 0xFF062D16L, 0xFFAFE8C2L, 0xFFF1F8F3L, 0xFFB1C7B8L, 0xFF3C5D49L), 20, DesignSurfaceStyle.MATTE),
    MYSPOTI("MySpoti", "Персональная фиолетово-розовая тема Bloobbyfy", DesignThemeColors(0xFF21132FL, 0xFF0D0915L, 0xFF30213FL, 0xFF3E2A52L, 0xFFD7A8FFL, 0xFF321348L, 0xFFFFA8D6L, 0xFFFAF2FFL, 0xFFCBB8D8L, 0xFF5A426AL), 28, DesignSurfaceStyle.GLASS),
    SOUNDCLOUD("Amber Wave", "Графитовая основа и тёплый оранжевый акцент", DesignThemeColors(0xFF271B14L, 0xFF100D0AL, 0xFF33251DL, 0xFF443126L, 0xFFFF873DL, 0xFF46200AL, 0xFFFFC08EL, 0xFFFFF5ECL, 0xFFD0BBAAL, 0xFF654B39L), 18, DesignSurfaceStyle.NEON),
    WINDOWS_FLUENT("Windows Fluent", "Сдержанная акриловая многослойность и холодная синяя палитра", DesignThemeColors(0xFF182438L, 0xFF0B1220L, 0xFF223149L, 0xFF2D405BL, 0xFF83B9FFL, 0xFF102846L, 0xFFB2D9FFL, 0xFFF1F6FCL, 0xFFB6C5D8L, 0xFF415773L), 24, DesignSurfaceStyle.GLASS),
    LINUX_ADWAITA("Adwaita", "Нейтральная графитовая поверхность и ясные системные акценты", DesignThemeColors(0xFF242A32L, 0xFF11151BL, 0xFF303842L, 0xFF3B4652L, 0xFF8AB4F8L, 0xFF182C49L, 0xFFB8D4FAL, 0xFFF1F3F5L, 0xFFB9C1CAL, 0xFF515D69L), 18, DesignSurfaceStyle.MATTE),
    OLED_MINT("Pure OLED · Mint", "Абсолютный чёрный фон и мятный акцент для AMOLED", DesignThemeColors(0xFF000000L, 0xFF000000L, 0xFF0D0D0FL, 0xFF16161AL, 0xFF00FFA3L, 0xFF00251AL, 0xFF80FFD1L, 0xFFF4F4F6L, 0xFF8E8E93L, 0xFF29292DL), 14, DesignSurfaceStyle.FLAT),
    SOFT_BLUE("Soft Blue", "Спокойная синяя палитра и мягкие панели", DesignThemeColors(0xFF101722L, 0xFF0A1019L, 0xFF192432L, 0xFF253246L, 0xFFA8C7FAL, 0xFF172B49L, 0xFFB5D8FFL, 0xFFEAF2FCL, 0xFF9EADC1L, 0xFF394A60L), 22, DesignSurfaceStyle.MATTE),
    EDGE_CYAN("Edge Cyan", "Холодный графит и голубая подсветка", DesignThemeColors(0xFF0E1116L, 0xFF080C11L, 0xFF151B23L, 0xFF202A35L, 0xFF7DD3FCL, 0xFF103044L, 0xFF9BE8F5L, 0xFFF1F7FAL, 0xFF94A3B8L, 0xFF334554L), 18, DesignSurfaceStyle.NEON),
    RETRO_EMBER("Retro Ember", "Тёплая винтажная палитра с янтарно-коралловым акцентом", DesignThemeColors(0xFF171014L, 0xFF0C090DL, 0xFF211820L, 0xFF30212BL, 0xFFFFB4ABL, 0xFF4B211EL, 0xFFFFD0A8L, 0xFFF8EDEBL, 0xFFD0B8B8L, 0xFF59404AL), 18, DesignSurfaceStyle.GRADIENT),
    SYMPHONY_VIOLET("Symphony Violet", "Ночной фиолетовый музыкальный зал", DesignThemeColors(0xFF0B0E14L, 0xFF070910L, 0xFF131822L, 0xFF1D2433L, 0xFFC084FCL, 0xFF35175BL, 0xFFB8A0F5L, 0xFFF8FAFCL, 0xFF94A3B8L, 0xFF39314EL), 24, DesignSurfaceStyle.GRADIENT),
    CARBON_INDIGO("Carbon Indigo", "Угольная сцена и глубокий индиго", DesignThemeColors(0xFF090A0FL, 0xFF05060AL, 0xFF12141DL, 0xFF1B1F2EL, 0xFF818CF8L, 0xFF24245FL, 0xFFA5B4FCL, 0xFFFFFFFFL, 0xFF9CA3AFL, 0xFF34384DL), 16, DesignSurfaceStyle.INDUSTRIAL),
    PIXEL_LAVENDER("Pixel Lavender", "Пиксельная геометрия и лавандовый акцент", DesignThemeColors(0xFF111318L, 0xFF090B10L, 0xFF191C22L, 0xFF242831L, 0xFFD0BCFFL, 0xFF30224CL, 0xFFE1D4FFL, 0xFFE6E1E5L, 0xFFCAC4D0L, 0xFF46414FL), 12, DesignSurfaceStyle.PIXEL),
    MONO_TYPE("Mono Type", "Минималистичная чёрно-белая типографика", DesignThemeColors(0xFF080808L, 0xFF000000L, 0xFF111111L, 0xFF1A1A1AL, 0xFFE5E5E5L, 0xFF202020L, 0xFFBDBDBDL, 0xFFFFFFFFL, 0xFF858585L, 0xFF393939L), 12, DesignSurfaceStyle.OUTLINE),
    TEAL_MINIMAL("Teal Minimal", "Компактная бирюзовая палитра", DesignThemeColors(0xFF0A0F12L, 0xFF060A0DL, 0xFF11191EL, 0xFF18242BL, 0xFF2DD4BFL, 0xFF073B36L, 0xFF8EE7DBL, 0xFFF0FDFAL, 0xFF88A3B0L, 0xFF314A50L), 16, DesignSurfaceStyle.FLAT),
    NEON_CORAL("Neon Coral", "Тёмная сцена и коралловый акцент", DesignThemeColors(0xFF0B090AL, 0xFF050405L, 0xFF161214L, 0xFF241D20L, 0xFFF43F5EL, 0xFF4A1020L, 0xFFFF9AAEL, 0xFFFFF1F2L, 0xFFA1888EL, 0xFF53323BL), 16, DesignSurfaceStyle.NEON),
    SQUARE_AMBER("Square Amber", "Геометричная графитовая палитра с янтарным акцентом", DesignThemeColors(0xFF050505L, 0xFF000000L, 0xFF0F0F0FL, 0xFF1A1A1AL, 0xFFFACC15L, 0xFF443400L, 0xFFFFE082L, 0xFFFFFFFFL, 0xFF888888L, 0xFF383838L), 8, DesignSurfaceStyle.BRUTAL),
    MATRIX_GREEN("Matrix Green", "Терминальный зелёный и строгие монохромные поверхности", DesignThemeColors(0xFF191923L, 0xFF0D0D13L, 0xFF252533L, 0xFF323244L, 0xFF00FF00L, 0xFF003300L, 0xFF80FF80L, 0xFFDAFFDAL, 0xFF9E9EB3L, 0xFF3D3D50L), 8, DesignSurfaceStyle.PIXEL),
    PORCELAIN_DAY("Porcelain Day", "Светлая фарфоровая поверхность с лавандовым акцентом", DesignThemeColors(0xFFF6F3FAL, 0xFFEDEAF3L, 0xFFFFFFFFL, 0xFFE5E1EDL, 0xFF6750A4L, 0xFFFFFFFFL, 0xFF625B71L, 0xFF1C1B20L, 0xFF625D6BL, 0xFFD3CEDBL), 22, DesignSurfaceStyle.PAPER),
    SAKURA_PAPER("Sakura Paper", "Бумажный розовый и мягкие винные акценты", DesignThemeColors(0xFFFFF4F5L, 0xFFF8E7EBL, 0xFFFFFBFCL, 0xFFF0DDE2L, 0xFFB74F70L, 0xFFFFFFFFL, 0xFF88536AL, 0xFF28181DL, 0xFF785C63L, 0xFFE4C8D0L), 20, DesignSurfaceStyle.PAPER),
    CREAM_PAPER("Cream Paper", "Тёплая бумага, угольный текст и медовый тон", DesignThemeColors(0xFFF6F0E5L, 0xFFECE2D2L, 0xFFFFFAF0L, 0xFFE5D9C6L, 0xFF805A2BL, 0xFFFFFFFFL, 0xFF76624BL, 0xFF251F17L, 0xFF756B5CL, 0xFFD5C8B4L), 12, DesignSurfaceStyle.PAPER),
    ARCTIC_LIGHT("Arctic Light", "Холодный дневной интерфейс с небесным синим", DesignThemeColors(0xFFF0F6FCL, 0xFFE4EDF6L, 0xFFFAFCFFL, 0xFFDCE8F4L, 0xFF356B9AL, 0xFFFFFFFFL, 0xFF547C9FL, 0xFF172534L, 0xFF5E7183L, 0xFFC6D5E3L), 20, DesignSurfaceStyle.PAPER),
    MIST_BLUE("Mist Blue", "Туманно-голубая светлая тема без стеклянных слоёв", DesignThemeColors(0xFFEAF1F5L, 0xFFDDE8EFL, 0xFFF7FAFCL, 0xFFD7E3EBL, 0xFF456F86L, 0xFFFFFFFFL, 0xFF6D93A7L, 0xFF172B35L, 0xFF617985L, 0xFFC0D2DBL), 20, DesignSurfaceStyle.MATTE),
    CHALK_WHITE("Chalk White", "Чистая меловая поверхность и монохромные детали", DesignThemeColors(0xFFF7F7F5L, 0xFFECEDEAL, 0xFFFFFFFFL, 0xFFE4E5E1L, 0xFF444A50L, 0xFFFFFFFFL, 0xFF747B80L, 0xFF171A1DL, 0xFF697176L, 0xFFD1D4D2L), 12, DesignSurfaceStyle.FLAT),
    MATCHA_GARDEN("Matcha Garden", "Матча, светлый шалфей и спокойная ботаническая палитра", DesignThemeColors(0xFF18211AL, 0xFF0C120EL, 0xFF222D24L, 0xFF2D3B30L, 0xFFB6D69AL, 0xFF23351BL, 0xFFD5E9C5L, 0xFFF1F6ECL, 0xFFB1C0A9L, 0xFF4A5D49L), 22, DesignSurfaceStyle.MATTE),
    FOREST_CANOPY("Forest Canopy", "Глубокий лесной зелёный с тёплыми листовыми оттенками", DesignThemeColors(0xFF14251DL, 0xFF09140FL, 0xFF1D3328L, 0xFF294536L, 0xFF9BCB8CL, 0xFF1B351FL, 0xFFC5E2B8L, 0xFFEAF4E8L, 0xFFA8BCA8L, 0xFF405E4AL), 20, DesignSurfaceStyle.AURORA),
    DEEP_FOREST("Deep Forest", "Плотный хвойный фон и мягкий нефрит", DesignThemeColors(0xFF0B1A16L, 0xFF06100DL, 0xFF12251FL, 0xFF1B332AL, 0xFF4FC49AL, 0xFF062D21L, 0xFFA4E2C8L, 0xFFE5F4ECL, 0xFF8CAFA1L, 0xFF315348L), 18, DesignSurfaceStyle.MATTE),
    SEA_GLASS("Sea Glass", "Морская пена и прохладные бирюзовые поверхности", DesignThemeColors(0xFF10252AL, 0xFF081518L, 0xFF19343AL, 0xFF24464DL, 0xFF80D9D0L, 0xFF103C3AL, 0xFFB0ECE3L, 0xFFE9FAF7L, 0xFFA0C2C0L, 0xFF3C6668L), 22, DesignSurfaceStyle.AURORA),
    OCEAN_DEPTH("Ocean Depth", "Глубокий синий, морская волна и светлый циан", DesignThemeColors(0xFF071B31L, 0xFF040E1BL, 0xFF102A45L, 0xFF193A59L, 0xFF36B8D5L, 0xFF063445L, 0xFF9BE6F4L, 0xFFE9F7FCL, 0xFF91B6C9L, 0xFF31576FL), 22, DesignSurfaceStyle.GRADIENT),
    DESERT_SAGE("Desert Sage", "Песчаник, шалфей и сухая охра", DesignThemeColors(0xFF29251DL, 0xFF15140FL, 0xFF373126L, 0xFF484033L, 0xFFC5A66AL, 0xFF42341CL, 0xFFD9C49AL, 0xFFF4EFE3L, 0xFFC2B7A1L, 0xFF655B48L), 18, DesignSurfaceStyle.PAPER),
    STUDIO_GRAPHITE("Studio Graphite", "Нейтральная студийная поверхность и точные контрасты", DesignThemeColors(0xFF17191CL, 0xFF0B0D10L, 0xFF22262BL, 0xFF2D3339L, 0xFFCAD3DCL, 0xFF252A30L, 0xFF8FA6B5L, 0xFFF2F4F6L, 0xFFA4ADB5L, 0xFF48515AL), 14, DesignSurfaceStyle.INDUSTRIAL),
    HIFI_COPPER("Hi-Fi Copper", "Медная шкала, тёплый металл и чёрный фон", DesignThemeColors(0xFF1D1714L, 0xFF0C0908L, 0xFF2A211DL, 0xFF3B2B24L, 0xFFCF8E5EL, 0xFF442515L, 0xFFE2B18AL, 0xFFF8EEE7L, 0xFFC2AA9CL, 0xFF62483CL), 16, DesignSurfaceStyle.INDUSTRIAL),
    WAVEFORM_AZURE("Waveform Azure", "Синий сигнал, графит и чистая сетка", DesignThemeColors(0xFF101B2AL, 0xFF070E18L, 0xFF18283AL, 0xFF24374EL, 0xFF4DB6FFL, 0xFF082A46L, 0xFF9DDCFFL, 0xFFEAF6FFL, 0xFF9BB9CFL, 0xFF3C5D79L), 18, DesignSurfaceStyle.NEON),
    VINYL_WARM("Vinyl Warm", "Виниловый тёплый чёрный и кремовые надписи", DesignThemeColors(0xFF221C18L, 0xFF0E0B09L, 0xFF302821L, 0xFF40352BL, 0xFFD9C6A0L, 0xFF46351EL, 0xFFE8DCC3L, 0xFFF7F0E4L, 0xFFC0B29AL, 0xFF625746L), 20, DesignSurfaceStyle.MATTE),
    CASSETTE_CHROME("Cassette Chrome", "Холодный хром и кассетный индустриальный акцент", DesignThemeColors(0xFF161B22L, 0xFF080B10L, 0xFF202832L, 0xFF2C3844L, 0xFF9BB7C8L, 0xFF22343FL, 0xFFD1E2E9L, 0xFFF1F6F8L, 0xFFA7BBC4L, 0xFF4C626DL), 16, DesignSurfaceStyle.INDUSTRIAL),
    MIXER_AMBER("Mixer Amber", "Тёмная микшерная панель с янтарными сигналами", DesignThemeColors(0xFF1F1A11L, 0xFF0C0A06L, 0xFF2D2719L, 0xFF403622L, 0xFFFFC45EL, 0xFF4A310AL, 0xFFFFE0A0L, 0xFFFFF7E8L, 0xFFC8B99CL, 0xFF65563BL), 12, DesignSurfaceStyle.INDUSTRIAL),
    PHONO_BURGUNDY("Phono Burgundy", "Бордовый аналоговый зал и кремовые детали", DesignThemeColors(0xFF24131CL, 0xFF0D080DL, 0xFF35202BL, 0xFF472C38L, 0xFFE7A5B7L, 0xFF4A1D30L, 0xFFF0C7C7L, 0xFFF9EDF0L, 0xFFC7AAB4L, 0xFF674653L), 16, DesignSurfaceStyle.INDUSTRIAL),
    CRT_PHOSPHOR("CRT Phosphor", "Фосфорный зелёный и компактная терминальная графика", DesignThemeColors(0xFF07170FL, 0xFF020904L, 0xFF102218L, 0xFF193023L, 0xFF69F49AL, 0xFF073A1DL, 0xFFA9FFC1L, 0xFFE3FBEAL, 0xFF88B797L, 0xFF315841L), 10, DesignSurfaceStyle.PIXEL),
    DOS_AMBER("DOS Amber", "Старый янтарный терминал на угольно-чёрном фоне", DesignThemeColors(0xFF1E1708L, 0xFF080600L, 0xFF2D220CL, 0xFF40300DL, 0xFFFFD166L, 0xFF503300L, 0xFFFFE6A3L, 0xFFFFF5D6L, 0xFFC2A96EL, 0xFF66502AL), 8, DesignSurfaceStyle.PIXEL),
    TERMINAL_VIOLET("Terminal Violet", "Фиолетовая моноширинная ночная тема", DesignThemeColors(0xFF171020L, 0xFF08060EL, 0xFF251A31L, 0xFF332342L, 0xFFC59BFFL, 0xFF351C52L, 0xFFDCC1FFL, 0xFFF6EEFFL, 0xFFBCA8CFL, 0xFF59486AL), 12, DesignSurfaceStyle.PIXEL),
    PIXEL_ARCADE("Pixel Arcade", "Аркадный фиолетовый, синий и яркий лайм", DesignThemeColors(0xFF17102AL, 0xFF080616L, 0xFF241A3DL, 0xFF332451L, 0xFFFF5AC8L, 0xFF4A1244L, 0xFF8DEBFFL, 0xFFF9F2FFL, 0xFFBBAECDL, 0xFF5A4775L), 8, DesignSurfaceStyle.PIXEL),
    SYNTHWAVE("Synthwave", "Ночной синтвейв с розовым и электрическим синим", DesignThemeColors(0xFF1B1030L, 0xFF080817L, 0xFF29193FL, 0xFF392353L, 0xFFFF6AC8L, 0xFF4A1241L, 0xFF69D9FFL, 0xFFF9F0FFL, 0xFFC4A9D1L, 0xFF5B3E6DL), 18, DesignSurfaceStyle.NEON),
    VAPOR_DUSK("Vapor Dusk", "Пыльная сирень и приглушённый неон", DesignThemeColors(0xFF20182AL, 0xFF0D0B16L, 0xFF2D2339L, 0xFF3A2E49L, 0xFFC3A0D8L, 0xFF3D2851L, 0xFFE1C3E9L, 0xFFF6F0F8L, 0xFFBDAEC4L, 0xFF5D4F69L), 22, DesignSurfaceStyle.GRADIENT),
    ELECTRIC_LIME("Electric Lime", "Лаймовый сигнал на тёмной нейтральной сцене", DesignThemeColors(0xFF11170DL, 0xFF060A04L, 0xFF1B2414L, 0xFF29351CL, 0xFFB7F34AL, 0xFF2A4106L, 0xFFD8F7A0L, 0xFFF4F9E9L, 0xFFB1C095L, 0xFF52633CL), 16, DesignSurfaceStyle.NEON),
    RUBY_NIGHT("Ruby Night", "Рубиновый акцент и глубокие тёмные поверхности", DesignThemeColors(0xFF260F19L, 0xFF0C060BL, 0xFF351926L, 0xFF472331L, 0xFFFF6389L, 0xFF4B1426L, 0xFFFFB0C1L, 0xFFFFF0F4L, 0xFFC5A2ADL, 0xFF68404EL), 18, DesignSurfaceStyle.NEON),
    LAVENDER_FOG("Lavender Fog", "Серо-лиловая туманная палитра", DesignThemeColors(0xFF211E2AL, 0xFF0E0D14L, 0xFF2D2938L, 0xFF3B3549L, 0xFFB8A6D9L, 0xFF382B50L, 0xFFD7CBE8L, 0xFFF4F0F7L, 0xFFB8AFBEL, 0xFF5A5367L), 24, DesignSurfaceStyle.MATTE),
    AURORA_POLAR("Aurora Polar", "Холодное северное сияние с зелёно-синими акцентами", DesignThemeColors(0xFF0B1B28L, 0xFF050C14L, 0xFF142A39L, 0xFF1E3A4AL, 0xFF69E0C2L, 0xFF0C3A38L, 0xFF9EDDF0L, 0xFFEAF8F8L, 0xFF91B8C0L, 0xFF315967L), 22, DesignSurfaceStyle.AURORA),
    SUNSET_PEACH("Sunset Peach", "Персиковый закат, коралл и тёплый сливовый", DesignThemeColors(0xFF291820L, 0xFF100B12L, 0xFF38232DL, 0xFF4A3039L, 0xFFFFA77DL, 0xFF4A251CL, 0xFFFFD0A8L, 0xFFFFF3EAL, 0xFFD1B1A5L, 0xFF694A43L), 24, DesignSurfaceStyle.GRADIENT),
    COBALT_NOIR("Cobalt Noir", "Почти чёрный фон и чистый кобальтовый синий", DesignThemeColors(0xFF0B1222L, 0xFF040812L, 0xFF141F33L, 0xFF1F2D45L, 0xFF4D8CFFL, 0xFF102E60L, 0xFF9BBFFFL, 0xFFEDF3FFL, 0xFF9EABC3L, 0xFF394D70L), 18, DesignSurfaceStyle.NEON),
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
