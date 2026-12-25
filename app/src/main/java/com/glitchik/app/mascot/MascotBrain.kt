package com.glitchik.app.mascot

/** Moments the mascot can react to. */
enum class MascotEvent {
    GREETING,
    TAP,
    PLAY,
    PAUSE,
    TRACK_CHANGE,
    DOWNLOAD_START,
    DOWNLOAD_DONE,
    SEARCH,
    SEARCH_EMPTY,
    ERROR
}

/** Visual mood of the mascot avatar (drives animation speed/expression). */
enum class MascotMood {
    HAPPY,
    DANCING,
    SLEEPY,
    EXCITED,
    THINKING
}

/**
 * Personality of Блобби — an original round pink blob mascot.
 *
 * Character: cheerful, a little sleepy on pause, gets excited about new
 * downloads, dances (bounces faster) while music plays and thinks while
 * searching. All phrases are original Russian lines written for Glitchik.
 *
 * Pure logic: the UI layer feeds events and a chattiness setting (0..1);
 * speech itself is Android TextToSpeech in MainActivity.
 */
object MascotBrain {
    const val NAME = "Блобби"

    private val phrases: Map<MascotEvent, List<String>> = mapOf(
        MascotEvent.GREETING to listOf(
            "Привет! Я Блобби! Давай включим что-нибудь классное!",
            "Ура, ты здесь! Какую музыку послушаем?",
            "Привет-привет! Мой любимый круг — это ты и хорошая песня!"
        ),
        MascotEvent.TAP to listOf(
            "Хи-хи! Щекотно!",
            "Бублик на месте! Готов слушать музыку!",
            "Ты меня ткнул? Я как раз напевал припев!"
        ),
        MascotEvent.PLAY to listOf(
            "Музыка! Качаемся!",
            "Включаем! Ножки сами просятся в пляс!",
            "Отличный выбор! Погнали!"
        ),
        MascotEvent.PAUSE to listOf(
            "Пауза… я немного вздремну.",
            "Тишина. Посплю в обложке, разбуди меня музыкой!",
            "Отдохнём минутку. Я тут рядом."
        ),
        MascotEvent.TRACK_CHANGE to listOf(
            "О, новая песня! Слушаем!",
            "Следующий трек! Обожаю сюрпризы!",
            "А вот и она — новая мелодия!"
        ),
        MascotEvent.DOWNLOAD_START to listOf(
            "Скачиваем! Слежу, чтобы ничего не потерялось!",
            "Качаем трек! Скоро он будет наш навсегда!"
        ),
        MascotEvent.DOWNLOAD_DONE to listOf(
            "Готово! Трек у нас в коллекции!",
            "Ура! Скачивание завершено, можно слушать офлайн!"
        ),
        MascotEvent.SEARCH to listOf(
            "Ищу-ищу! Где-то тут прячется отличный трек!",
            "Рыщу по каталогам! Сейчас найдём!"
        ),
        MascotEvent.SEARCH_EMPTY to listOf(
            "Хм, ничего не нашлось. Попробуем по-другому?",
            "Пусто… Может, опечатка? Я умею их замечать!"
        ),
        MascotEvent.ERROR to listOf(
            "Ой! Что-то пошло не так. Попробуем ещё раз?",
            "Не беда! Иногда музыка прячется. Поищем снова!"
        )
    )

    fun phrase(event: MascotEvent, seed: Int): String {
        val options = phrases[event].orEmpty()
        if (options.isEmpty()) return "Я Блобби!"
        val safeSeed = ((seed % options.size) + options.size) % options.size
        return options[safeSeed]
    }

    /**
     * Decides whether to actually speak. Greetings and direct taps always
     * speak (when chattiness > 0); other events use a per-event base rate
     * scaled by the user's chattiness slider.
     */
    fun shouldSpeak(event: MascotEvent, chattiness: Float, seed: Int): Boolean {
        val level = chattiness.coerceIn(0f, 1f)
        if (level <= 0f) return false
        val baseRate = when (event) {
            MascotEvent.GREETING, MascotEvent.TAP -> 1f
            MascotEvent.PLAY, MascotEvent.PAUSE -> 0.45f
            MascotEvent.TRACK_CHANGE -> 0.3f
            MascotEvent.DOWNLOAD_START, MascotEvent.DOWNLOAD_DONE -> 0.8f
            MascotEvent.SEARCH, MascotEvent.SEARCH_EMPTY -> 0.55f
            MascotEvent.ERROR -> 0.9f
        }
        val roll = (((seed * 31) + event.ordinal * 7919) % 100).let { if (it < 0) it + 100 else it }
        return roll < (baseRate * level * 100f).toInt()
    }

    fun moodFor(isPlaying: Boolean, isSearching: Boolean = false, isDownloading: Boolean = false): MascotMood = when {
        isDownloading -> MascotMood.EXCITED
        isSearching -> MascotMood.THINKING
        isPlaying -> MascotMood.DANCING
        else -> MascotMood.SLEEPY
    }
}
