package com.glitchik.app.assistant

/**
 * Типизированные команды, которыми Glitchik AI может управлять приложением.
 *
 * Модель никогда не выполняет произвольный код и не получает доступ
 * к файловой системе: она лишь выбирает одну из заранее описанных команд
 * и её параметры. Изменения, которые могут привести к потере данных,
 * требуют подтверждения пользователя.
 */
sealed interface AssistantAction {

    data object Play : AssistantAction
    data object Pause : AssistantAction
    data object TogglePlay : AssistantAction
    data object NextTrack : AssistantAction
    data object PreviousTrack : AssistantAction
    data object Stop : AssistantAction

    data class Seek(val positionMs: Long) : AssistantAction
    data class SetVolume(val volume: Float) : AssistantAction
    data class SetRepeat(val mode: RepeatMode) : AssistantAction
    data class SetShuffle(val enabled: Boolean) : AssistantAction

    data class SetTheme(val presetId: String) : AssistantAction
    data class RestoreTheme(val presetId: String) : AssistantAction
    data class SetAccent(val accentId: String) : AssistantAction
    data class UpdateComponent(val componentId: String, val style: String, val value: String) : AssistantAction
    data class SetGlassParameters(
        val transparencyPercent: Int?,
        val blurDp: Int?,
        val saturationPercent: Int?
    ) : AssistantAction

    data class SetMascotStyle(val style: String) : AssistantAction
    data class SetMascotVoice(val presetId: String, val volume: Float?) : AssistantAction
    data class SetMascotMood(val mood: String) : AssistantAction
    data class SetMascotHabitat(val habitat: String) : AssistantAction

    data class SetSleepTimer(val minutes: Int?) : AssistantAction
    data class CreatePlaylist(val name: String) : AssistantAction
    data class SearchLibrary(val query: String) : AssistantAction

    data class Unknown(val raw: String) : AssistantAction
}

enum class RepeatMode { OFF, ONE, ALL }

object ActionRegistry {

    /** Команды, после которых интерфейс обязан показать подтверждение. */
    fun requiresConfirmation(action: AssistantAction): Boolean = when (action) {
        is AssistantAction.SetSleepTimer -> true
        is AssistantAction.CreatePlaylist -> true
        is AssistantAction.RestoreTheme -> true
        is AssistantAction.UpdateComponent -> true
        else -> false
    }

    fun commandName(action: AssistantAction): String = when (action) {
        is AssistantAction.Play -> "play"
        is AssistantAction.Pause -> "pause"
        is AssistantAction.TogglePlay -> "toggle_play"
        is AssistantAction.NextTrack -> "next_track"
        is AssistantAction.PreviousTrack -> "previous_track"
        is AssistantAction.Stop -> "stop"
        is AssistantAction.Seek -> "seek"
        is AssistantAction.SetVolume -> "set_volume"
        is AssistantAction.SetRepeat -> "set_repeat"
        is AssistantAction.SetShuffle -> "set_shuffle"
        is AssistantAction.SetTheme -> "set_theme"
        is AssistantAction.RestoreTheme -> "restore_theme"
        is AssistantAction.SetAccent -> "set_accent"
        is AssistantAction.UpdateComponent -> "update_component"
        is AssistantAction.SetGlassParameters -> "set_glass_parameters"
        is AssistantAction.SetMascotStyle -> "set_mascot_style"
        is AssistantAction.SetMascotVoice -> "set_mascot_voice"
        is AssistantAction.SetMascotMood -> "set_mascot_mood"
        is AssistantAction.SetMascotHabitat -> "set_mascot_habitat"
        is AssistantAction.SetSleepTimer -> "set_sleep_timer"
        is AssistantAction.CreatePlaylist -> "create_playlist"
        is AssistantAction.SearchLibrary -> "search_library"
        is AssistantAction.Unknown -> "unknown"
    }

    fun describe(action: AssistantAction): String = when (action) {
        is AssistantAction.Play -> "Включить воспроизведение"
        is AssistantAction.Pause -> "Поставить на паузу"
        is AssistantAction.TogglePlay -> "Переключить воспроизведение"
        is AssistantAction.NextTrack -> "Следующий трек"
        is AssistantAction.PreviousTrack -> "Предыдущий трек"
        is AssistantAction.Stop -> "Остановить воспроизведение"
        is AssistantAction.Seek -> "Перемотать на ${formatDuration(action.positionMs)}"
        is AssistantAction.SetVolume -> "Установить громкость ${(action.volume * 100).toInt()}%"
        is AssistantAction.SetRepeat -> "Повтор: ${repeatTitle(action.mode)}"
        is AssistantAction.SetShuffle -> if (action.enabled) "Включить перемешивание" else "Выключить перемешивание"
        is AssistantAction.SetTheme -> "Сменить тему на ${action.presetId}"
        is AssistantAction.RestoreTheme -> "Вернуть тему ${action.presetId}"
        is AssistantAction.SetAccent -> "Сменить акцент на ${action.accentId}"
        is AssistantAction.UpdateComponent -> "Изменить компонент ${action.componentId}"
        is AssistantAction.SetGlassParameters -> "Изменить параметры стекла"
        is AssistantAction.SetMascotStyle -> "Сменить стиль Глитчика на ${action.style}"
        is AssistantAction.SetMascotVoice -> "Сменить голос Глитчика на ${action.presetId}"
        is AssistantAction.SetMascotMood -> "Задать настроение Глитчика: ${action.mood}"
        is AssistantAction.SetMascotHabitat -> "Переселить Глитчика: ${action.habitat}"
        is AssistantAction.SetSleepTimer -> action.minutes?.let { "Таймер сна на $it мин" } ?: "Выключить таймер сна"
        is AssistantAction.CreatePlaylist -> "Создать плейлист «${action.name}»"
        is AssistantAction.SearchLibrary -> "Найти в медиатеке: ${action.query}"
        is AssistantAction.Unknown -> "Не распознано: ${action.raw}"
    }

    /**
     * Разбор коротких команд. Поддерживаются русские и латинские формулировки.
     * Возвращает пустой список, если команда не распознана.
     */
    fun parse(raw: String): List<AssistantAction> {
        val text = normalize(raw)
        if (text.isBlank()) return emptyList()
        val actions = mutableListOf<AssistantAction>()

        if (matchesAny(text, PLAY_WORDS)) actions += AssistantAction.Play
        if (matchesAny(text, PAUSE_WORDS)) actions += AssistantAction.Pause
        if (matchesAny(text, NEXT_WORDS)) actions += AssistantAction.NextTrack
        if (matchesAny(text, PREVIOUS_WORDS)) actions += AssistantAction.PreviousTrack
        if (matchesAny(text, STOP_WORDS)) actions += AssistantAction.Stop

        findNumberBefore(text, SEEK_WORDS, "мин", "сек")?.let { actions += AssistantAction.Seek(it) }
        findVolume(text)?.let { actions += AssistantAction.SetVolume(it) }

        if (matchesAny(text, SHUFFLE_ON_WORDS)) actions += AssistantAction.SetShuffle(true)
        if (matchesAny(text, SHUFFLE_OFF_WORDS)) actions += AssistantAction.SetShuffle(false)

        REPEAT_ONE_WORDS.firstOrNull { text.contains(it) }?.let { actions += AssistantAction.SetRepeat(RepeatMode.ONE) }
        REPEAT_ALL_WORDS.firstOrNull { text.contains(it) }?.let { actions += AssistantAction.SetRepeat(RepeatMode.ALL) }
        REPEAT_OFF_WORDS.firstOrNull { text.contains(it) }?.let { actions += AssistantAction.SetRepeat(RepeatMode.OFF) }

        findTheme(text)?.let { actions += AssistantAction.SetTheme(it) }
        findAccent(text)?.let { actions += AssistantAction.SetAccent(it) }
        findPlaylistName(raw)?.let { actions += AssistantAction.CreatePlaylist(it) }
        findSearchQuery(raw)?.let { actions += AssistantAction.SearchLibrary(it) }
        if (matchesAny(text, SLEEP_WORDS)) {
            actions += AssistantAction.SetSleepTimer(findSleepTimer(text))
        }

        if (matchesAny(text, REDUCE_MOTION_WORDS)) {
            actions += AssistantAction.UpdateComponent("animations", "style", "off")
        }

        return actions.ifEmpty { listOf(AssistantAction.Unknown(raw.trim())) }
    }

    /** Безопасно применяет простые команды плеера без участия сети. */
    fun isLocalOnly(action: AssistantAction): Boolean = when (action) {
        is AssistantAction.SetTheme,
        is AssistantAction.RestoreTheme,
        is AssistantAction.SetAccent,
        is AssistantAction.UpdateComponent,
        is AssistantAction.SetGlassParameters,
        is AssistantAction.SetMascotStyle,
        is AssistantAction.SetMascotVoice,
        is AssistantAction.SetMascotMood,
        is AssistantAction.SetMascotHabitat,
        is AssistantAction.CreatePlaylist,
        is AssistantAction.SearchLibrary -> false
        else -> true
    }

    private fun normalize(raw: String): String =
        raw.trim().lowercase().replace(Regex("\\s+"), " ")

    private fun matchesAny(text: String, words: List<String>): Boolean =
        words.any { text.contains(it) }

    private fun repeatTitle(mode: RepeatMode): String = when (mode) {
        RepeatMode.OFF -> "выключен"
        RepeatMode.ONE -> "одна композиция"
        RepeatMode.ALL -> "вся очередь"
    }

    private fun formatDuration(positionMs: Long): String {
        val totalSeconds = (positionMs / 1000).coerceAtLeast(0)
        return "${totalSeconds / 60}:${(totalSeconds % 60).toString().padStart(2, '0')}"
    }

    private fun findNumberBefore(text: String, words: List<String>, vararg units: String): Long? {
        if (words.none { text.contains(it) }) return null
        val number = Regex("(\\d{1,4})").find(text)?.groupValues?.get(1)?.toInt() ?: return null
        return if (units.any { text.contains(it) } && text.contains("сек")) {
            number * 1_000L
        } else {
            number * 60_000L
        }
    }

    private fun findVolume(text: String): Float? {
        val percent = Regex("(\\d{1,3})\\s*%").find(text)?.groupValues?.get(1)?.toInt()
        if (percent != null) return (percent.coerceIn(0, 100) / 100f)
        val word = Regex("громкост(?:ь|ью|и)?\\s+(?:на)?\\s*(низк|средн|высок)").find(text)?.groupValues?.get(1)
        return when (word) {
            "низк" -> 0.2f
            "средн" -> 0.5f
            "высок" -> 0.85f
            else -> null
        }
    }

    private fun findTheme(text: String): String? {
        val themes = mapOf(
            "glitch original" to "glitch.original",
            "glitch" to "glitch.original",
            "emerald" to "emerald",
            "изумруд" to "emerald",
            "cinema" to "cinema",
            "кино" to "cinema",
            "wave" to "wave",
            "волн" to "wave",
            "material 2" to "material2",
            "material2" to "material2",
            "material 3" to "material3",
            "material3" to "material3",
            "material you" to "material_you",
            "monet" to "material_you",
            "expressive" to "material3_expressive",
            "liquid glass" to "liquid_glass",
            "стекл" to "liquid_glass",
            "frosted" to "frosted_glass",
            "amoled" to "amoled",
            "minimal" to "minimal",
            "пиксель" to "pixel",
            "pixel" to "pixel",
            "retro" to "retro",
            "неон" to "neon",
            "neon" to "neon"
        )
        return themes.entries.firstOrNull { text.contains(it.key) }?.value
    }

    private fun findAccent(text: String): String? {
        val accents = mapOf(
            "розов" to "rose",
            "фиолет" to "violet",
            "мятн" to "mint",
            "янтар" to "amber",
            "син" to "blue"
        )
        return accents.entries.firstOrNull { text.contains(it.key) }?.value
    }

    private fun findPlaylistName(raw: String): String? {
        val lower = raw.lowercase()
        val marker = listOf("плейлист", "playlist").firstOrNull { lower.contains(it) } ?: return null
        val index = lower.indexOf(marker)
        val after = raw.substring(index + marker.length).trim()
        val cleaned = after.trimStart('«', '"', '\'', ' ').trimEnd('»', '"', '\'', ' ')
        return cleaned.takeIf { it.length in 1..60 }
    }

    private fun findSearchQuery(raw: String): String? {
        val lower = raw.lowercase()
        val marker = listOf("найди", "найти", "ищи", "искать", "search").firstOrNull { lower.contains(it) }
            ?: return null
        val index = lower.indexOf(marker)
        return raw.substring(index + marker.length).trim().takeIf { it.length in 1..120 }
    }

    private fun findSleepTimer(text: String): Int? {
        if (!matchesAny(text, SLEEP_WORDS)) return null
        if (matchesAny(text, SLEEP_OFF_WORDS)) return null
        val number = Regex("(\\d{1,3})").find(text)?.groupValues?.get(1)?.toInt() ?: return 30
        return number.coerceIn(1, 180)
    }

    private val PLAY_WORDS = listOf("включ", "игра", "play", "запусти", "продолжи воспроизведение")
    private val PAUSE_WORDS = listOf("пауз", "pause", "приостанов")
    private val NEXT_WORDS = listOf("следующ", "next", "дальше")
    private val PREVIOUS_WORDS = listOf("предыдущ", "previous", "назад трек", "верни трек")
    private val STOP_WORDS = listOf("стоп", "stop", "останови воспроизведение", "выключи звук")
    private val SHUFFLE_ON_WORDS = listOf("включи перемешивание", "перемешай", "включи случайно", "shuffle")
    private val SHUFFLE_OFF_WORDS = listOf("выключи перемешивание", "убери перемешивание", "без перемешивания")
    private val REPEAT_ONE_WORDS = listOf("повтор трека", "повторять трек", "repeat one", "повторяй одну")
    private val REPEAT_ALL_WORDS = listOf("повтор очереди", "повторять очередь", "repeat all", "повторяй всё")
    private val REPEAT_OFF_WORDS = listOf("выключи повтор", "без повтора", "repeat off")
    private val SEEK_WORDS = listOf("перемотай", "перемотать", "seek", "поставь на")
    private val SLEEP_WORDS = listOf("таймер сна", "таймер на сон", "sleep timer", "заснуть через")
    private val SLEEP_OFF_WORDS = listOf("выключи таймер", "отмени таймер", "без таймера")
    private val REDUCE_MOTION_WORDS = listOf("убери все анимации", "отключи анимации", "без анимаций", "уменьши движение")
}
