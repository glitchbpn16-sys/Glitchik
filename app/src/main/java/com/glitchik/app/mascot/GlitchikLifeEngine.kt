package com.glitchik.app.mascot

import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

/**
 * Черты характера Глитчика. Значения 0..1 влияют на частоту и выбор реакций,
 * позы, голос и перемещение между средами обитания.
 */
data class PersonalityTraits(
    val friendliness: Float = 0.95f,
    val curiosity: Float = 0.90f,
    val energy: Float = 0.75f,
    val playfulness: Float = 0.85f,
    val emotionality: Float = 0.80f,
    val shyness: Float = 0.25f,
    val independence: Float = 0.65f,
    val talkativeness: Float = 0.25f,
    val mischief: Float = 0.45f
) {
    fun clamped(): PersonalityTraits = copy(
        friendliness = friendliness.coerceIn(0f, 1f),
        curiosity = curiosity.coerceIn(0f, 1f),
        energy = energy.coerceIn(0f, 1f),
        playfulness = playfulness.coerceIn(0f, 1f),
        emotionality = emotionality.coerceIn(0f, 1f),
        shyness = shyness.coerceIn(0f, 1f),
        independence = independence.coerceIn(0f, 1f),
        talkativeness = talkativeness.coerceIn(0f, 1f),
        mischief = mischief.coerceIn(0f, 1f)
    )
}

/** Предустановленные характеры. */
enum class PersonalityPreset(val title: String, val traits: PersonalityTraits) {
    CLASSIC("Классический", PersonalityTraits()),
    SONYA("Соня", PersonalityTraits(energy = 0.30f, playfulness = 0.45f, talkativeness = 0.15f, curiosity = 0.55f)),
    ENERGETIC("Энерджайзер", PersonalityTraits(energy = 0.98f, playfulness = 0.95f, talkativeness = 0.55f, shyness = 0.05f)),
    MELOMAN("Меломан", PersonalityTraits(curiosity = 0.80f, energy = 0.55f, talkativeness = 0.35f, playfulness = 0.60f)),
    SHY("Застенчивый", PersonalityTraits(shyness = 0.85f, friendliness = 0.70f, talkativeness = 0.10f, independence = 0.40f)),
    HOOLIGAN("Хулиган", PersonalityTraits(mischief = 0.95f, energy = 0.90f, playfulness = 0.90f, shyness = 0.05f)),
    DJ("DJ", PersonalityTraits(energy = 0.88f, talkativeness = 0.40f, playfulness = 0.75f, curiosity = 0.70f)),
    CALM("Спокойный", PersonalityTraits(energy = 0.25f, emotionality = 0.45f, shyness = 0.40f, talkativeness = 0.20f)),
    COMPANION("Компаньон", PersonalityTraits(friendliness = 1.0f, talkativeness = 0.60f, curiosity = 0.85f, independence = 0.45f)),
    KITTY("Котик", PersonalityTraits(playfulness = 0.80f, curiosity = 0.95f, independence = 0.80f, energy = 0.55f)),
    SILENT("Немой", PersonalityTraits(talkativeness = 0.0f, shyness = 0.35f, independence = 0.75f)),
    CUSTOM("Пользовательский", PersonalityTraits());

    companion object {
        fun byId(id: String?): PersonalityPreset? =
            entries.firstOrNull { it.name.equals(id, ignoreCase = true) }
    }
}

enum class MascotMood {
    NEUTRAL, JOYFUL, EXCITED, CURIOUS, SLEEPY, CALM, PLAYFUL, SURPRISED, THOUGHTFUL
}

enum class MascotActivity {
    IDLE,
    BREATHING,
    BLINKING,
    LOOKING_AROUND,
    WALKING,
    RUNNING,
    JUMPING,
    LANDING,
    FLOATING,
    SLIDING,
    DANCING,
    HEADBANGING,
    DJ,
    CONDUCTING,
    PLAYING_KEYS,
    PLAYING_DRUMS,
    SLEEPING,
    WAKING_UP,
    WAVING,
    GLITCHING,
    REASSEMBLING
}

/** Места, где Глитчик может находиться. */
enum class MascotHabitat(val title: String) {
    ALBUM_COVER("На обложке"),
    MINI_PLAYER("В мини-плеере"),
    LIBRARY("В медиатеке"),
    EQUALIZER("В эквалайзере"),
    PLAYER("В плеере"),
    QUEUE("В очереди"),
    SETTINGS("В настройках"),
    AI_CHAT("В AI-чате"),
    HOME("На главной"),
    LYRICS("В тексте песни")
}

/** Реальные характеристики аудиопотока, а не случайные числа. */
data class AudioFeatures(
    val amplitude: Float = 0f,
    val rms: Float = 0f,
    val bass: Float = 0f,
    val mid: Float = 0f,
    val treble: Float = 0f,
    val beat: Boolean = false,
    val bpm: Float = 0f,
    val playing: Boolean = false
) {
    val energy: Float get() = (bass * 0.45f + mid * 0.35f + treble * 0.20f).coerceIn(0f, 1f)
}

data class MascotState(
    val energy: Float = 0.6f,
    val mood: Float = 0.6f,
    val curiosity: Float = 0.5f,
    val activityLevel: Float = 0.4f,
    val sleepiness: Float = 0.1f,
    val interest: Float = 0.4f,
    val interactionIntensity: Float = 0f,
    val moodKind: MascotMood = MascotMood.NEUTRAL
) {
    fun withClamping(): MascotState = copy(
        energy = energy.coerceIn(0f, 1f),
        mood = mood.coerceIn(0f, 1f),
        curiosity = curiosity.coerceIn(0f, 1f),
        activityLevel = activityLevel.coerceIn(0f, 1f),
        sleepiness = sleepiness.coerceIn(0f, 1f),
        interest = interest.coerceIn(0f, 1f),
        interactionIntensity = interactionIntensity.coerceIn(0f, 1f)
    )
}

enum class InteractionKind {
    TAP,
    DOUBLE_TAP,
    LONG_PRESS,
    DRAG,
    RELEASE,
    STROKE,
    TICKLE,
    FAVORITE,
    SEEK,
    SEEK_BACK,
    PAUSE,
    RESUME,
    VOLUME_CHANGE,
    OPEN_EQUALIZER,
    PLAYBACK_ERROR,
    SLEEP_TIMER
}

/**
 * Жизненный движок маскота: конечный автомат поверх черт характера.
 * Работает полностью офлайн, без нейросети.
 */
class GlitchikLifeEngine(
    var personality: PersonalityTraits = PersonalityTraits(),
    private val random: Random = Random.Default
) {

    var state: MascotState = MascotState()
        private set

    var habitat: MascotHabitat = MascotHabitat.HOME
        private set

    var activity: MascotActivity = MascotActivity.IDLE
        private set

    private var lastReactionAtMs: Long = 0L
    private var lastInteractionAtMs: Long = 0L
    private var activityStartedAtMs: Long = 0L
    private var pausedSinceMs: Long = 0L

    private val reactionCooldownMs: Long
        get() = (1200L + (1f - personality.energy) * 2500L).toLong()

    fun update(nowMs: Long, deltaMs: Long, audio: AudioFeatures) {
        val traits = personality.clamped()
        val current = state

        var energy = current.energy
        var mood = current.mood
        var curiosity = current.curiosity
        var activityLevel = current.activityLevel
        var sleepiness = current.sleepiness
        var interest = current.interest
        var interactionIntensity = current.interactionIntensity

        if (audio.playing) {
            pausedSinceMs = 0L
            activityLevel += (audio.energy - activityLevel) * 0.08f
            interest += (audio.energy - interest) * 0.05f
            energy = min(1f, energy + 0.0025f * deltaMs / 1000f * traits.energy)
            sleepiness = max(0f, sleepiness - 0.01f * deltaMs / 1000f)
        } else {
            interest = max(0f, interest - 0.004f * deltaMs / 1000f)
            energy = max(0.15f, energy - 0.0015f * deltaMs / 1000f)
            if (pausedSinceMs == 0L) pausedSinceMs = nowMs
            if (nowMs - pausedSinceMs > PAUSE_SLEEP_MS) {
                sleepiness = min(1f, sleepiness + 0.01f * deltaMs / 1000f)
            }
        }

        curiosity += ((if (audio.playing) audio.energy else 0.25f) - curiosity) * 0.02f
        curiosity *= (0.6f + 0.4f * traits.curiosity)
        interactionIntensity = max(0f, interactionIntensity - 0.03f * deltaMs / 1000f)

        val moodTarget = when {
            sleepiness > 0.75f -> MascotMood.SLEEPY
            interactionIntensity > 0.8f -> MascotMood.EXCITED
            audio.beat && activityLevel > 0.6f -> MascotMood.JOYFUL
            interest > 0.75f -> MascotMood.CURIOUS
            !audio.playing && energy < 0.3f -> MascotMood.CALM
            activityLevel > 0.7f -> MascotMood.PLAYFUL
            else -> MascotMood.NEUTRAL
        }
        mood = (mood + (if (moodTarget == MascotMood.SLEEPY) 0.1f else 0.7f) * 0.05f).coerceIn(0f, 1f)

        chooseActivity(nowMs, audio, traits, sleepiness)

        state = MascotState(
            energy = energy,
            mood = mood,
            curiosity = curiosity,
            activityLevel = activityLevel,
            sleepiness = sleepiness,
            interest = interest,
            interactionIntensity = interactionIntensity,
            moodKind = moodTarget
        ).withClamping()
    }

    fun onInteraction(kind: InteractionKind, nowMs: Long = System.currentTimeMillis()) {
        lastInteractionAtMs = nowMs
        val traits = personality.clamped()
        val current = state

        val interactionIntensity = min(1f, current.interactionIntensity + 0.6f)
        val sleepiness = max(0f, current.sleepiness - 0.4f)
        val interest = min(1f, current.interest + 0.25f)

        if (nowMs - lastReactionAtMs >= reactionCooldownMs) {
            lastReactionAtMs = nowMs
            activity = activityFor(kind, traits)
            activityStartedAtMs = nowMs
        }

        state = current.copy(
            interactionIntensity = interactionIntensity,
            sleepiness = sleepiness,
            interest = interest
        ).withClamping()
    }

    fun moveTo(newHabitat: MascotHabitat) {
        if (newHabitat == habitat) return
        habitat = newHabitat
        activity = when (newHabitat) {
            MascotHabitat.PLAYER, MascotHabitat.ALBUM_COVER -> MascotActivity.FLOATING
            MascotHabitat.LIBRARY, MascotHabitat.QUEUE -> MascotActivity.WALKING
            MascotHabitat.EQUALIZER -> MascotActivity.DJ
            MascotHabitat.SETTINGS -> MascotActivity.LOOKING_AROUND
            MascotHabitat.AI_CHAT -> MascotActivity.WAVING
            else -> MascotActivity.GLITCHING
        }
    }

    private fun activityFor(kind: InteractionKind, traits: PersonalityTraits): MascotActivity =
        when (kind) {
            InteractionKind.TAP -> if (random.nextFloat() < traits.playfulness) {
                MascotActivity.WAVING
            } else {
                MascotActivity.BLINKING
            }
            InteractionKind.DOUBLE_TAP -> MascotActivity.JUMPING
            InteractionKind.LONG_PRESS -> MascotActivity.LOOKING_AROUND
            InteractionKind.DRAG -> MascotActivity.FLOATING
            InteractionKind.RELEASE -> MascotActivity.LANDING
            InteractionKind.STROKE -> MascotActivity.BREATHING
            InteractionKind.TICKLE -> MascotActivity.DANCING
            InteractionKind.FAVORITE -> MascotActivity.JUMPING
            InteractionKind.SEEK -> MascotActivity.LOOKING_AROUND
            InteractionKind.SEEK_BACK -> MascotActivity.SLIDING
            InteractionKind.PAUSE -> MascotActivity.BREATHING
            InteractionKind.RESUME -> MascotActivity.WAKING_UP
            InteractionKind.VOLUME_CHANGE -> MascotActivity.DJ
            InteractionKind.OPEN_EQUALIZER -> MascotActivity.DJ
            InteractionKind.PLAYBACK_ERROR -> MascotActivity.GLITCHING
            InteractionKind.SLEEP_TIMER -> MascotActivity.SLEEPING
        }

    private fun chooseActivity(
        nowMs: Long,
        audio: AudioFeatures,
        traits: PersonalityTraits,
        sleepiness: Float
    ) {
        if (nowMs - activityStartedAtMs <= ACTIVITY_DURATION_MS) return
        val previous = activity
        activity = when {
            sleepiness > 0.8f -> MascotActivity.SLEEPING
            !audio.playing -> if (random.nextFloat() < traits.energy * 0.2f) {
                MascotActivity.WALKING
            } else {
                MascotActivity.IDLE
            }
            audio.beat && audio.bass > 0.55f ->
                if (traits.energy > 0.6f) MascotActivity.HEADBANGING else MascotActivity.DANCING
            audio.energy > 0.7f -> MascotActivity.DANCING
            audio.energy > 0.45f -> MascotActivity.FLOATING
            else -> MascotActivity.BREATHING
        }
        activityStartedAtMs = nowMs
        if (previous != activity) lastReactionAtMs = nowMs
    }

    /** Подписывает, должен ли маскот сейчас говорить (учитывает разговорчивость). */
    fun shouldSpeak(): Boolean {
        if (personality.talkativeness <= 0.01f) return false
        return random.nextFloat() < personality.talkativeness
    }

    /** Рекомендует фразу Glitchish под текущее состояние. */
    fun suggestedUtterance(): String = when (activity) {
        MascotActivity.SLEEPING -> "Нииим..."
        MascotActivity.JUMPING, MascotActivity.LANDING -> "Плюм!"
        MascotActivity.DJ, MascotActivity.PLAYING_KEYS -> "Три-ли-ли!"
        MascotActivity.GLITCHING, MascotActivity.REASSEMBLING -> "Бзз-уп!"
        MascotActivity.WAVING, MascotActivity.WAKING_UP -> "Гличи!"
        MascotActivity.DANCING -> "Вии-у!"
        MascotActivity.FLOATING -> "Фьюм!"
        else -> "Мип!"
    }

    companion object {
        const val PAUSE_SLEEP_MS = 120_000L
        const val ACTIVITY_DURATION_MS = 3_500L
    }
}

/**
 * Управляет средами обитания: какие области разрешены, какие запрещены,
 * и как маскот перемещается между реальными координатами компонентов.
 */
class HabitatManager(
    private val allowed: MutableSet<MascotHabitat> = defaultAllowed()
) {

    private val forbiddenZones = mutableListOf<ForbiddenZone>()

    data class ForbiddenZone(
        val leftFraction: Float,
        val topFraction: Float,
        val rightFraction: Float,
        val bottomFraction: Float
    )

    fun allow(habitat: MascotHabitat) {
        allowed += habitat
    }

    fun disallow(habitat: MascotHabitat) {
        allowed -= habitat
    }

    fun isAllowed(habitat: MascotHabitat): Boolean = habitat in allowed

    fun addForbiddenZone(zone: ForbiddenZone) {
        forbiddenZones += zone
    }

    fun clearForbiddenZones() = forbiddenZones.clear()

    fun isInsideForbidden(xFraction: Float, yFraction: Float): Boolean =
        forbiddenZones.any { zone ->
            xFraction in zone.leftFraction..zone.rightFraction &&
                yFraction in zone.topFraction..zone.bottomFraction
        }

    fun fallback(): MascotHabitat = allowed.firstOrNull() ?: MascotHabitat.HOME

    fun selectHabitat(preferred: MascotHabitat): MascotHabitat =
        if (preferred in allowed) preferred else fallback()

    companion object {
        fun defaultAllowed(): MutableSet<MascotHabitat> =
            mutableSetOf(
                MascotHabitat.HOME,
                MascotHabitat.ALBUM_COVER,
                MascotHabitat.MINI_PLAYER,
                MascotHabitat.LIBRARY,
                MascotHabitat.EQUALIZER,
                MascotHabitat.PLAYER,
                MascotHabitat.AI_CHAT
            )
    }
}
