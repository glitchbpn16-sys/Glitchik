package com.glitchik.app.mascot

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.sin

/**
 * Живой маскот Глитчик: рендерер поверх Жизненного движка.
 * Стиль отрисовки оригинальный (капля звука с наушниками) и не копирует
 * чужих персонажей. Цвета и поза зависят от реального состояния движка.
 */
@Composable
fun GlitchikMascot(
    engine: GlitchikLifeEngine,
    modifier: Modifier = Modifier,
    size: Dp = 64.dp,
    speaking: Boolean = false,
    onInteract: (InteractionKind) -> Unit = {}
) {
    val state = engine.state
    val activity = engine.activity
    // Естественное моргание: короткое закрытие глаз через случайные промежутки.
    var blinking by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        val random = kotlin.random.Random.Default
        while (true) {
            kotlinx.coroutines.delay(2400L + random.nextLong(2800L))
            blinking = true
            kotlinx.coroutines.delay(140L)
            blinking = false
        }
    }
    val transition = rememberInfiniteTransition(label = "glitchik-life")
    val time by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1200), RepeatMode.Reverse),
        label = "glitchik-time"
    )

    val jump by animateFloatAsState(
        targetValue = if (activity == MascotActivity.JUMPING) -size.value * 0.22f else 0f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 320f),
        label = "glitchik-jump"
    )
    val spin by animateFloatAsState(
        targetValue = when (activity) {
            MascotActivity.DANCING, MascotActivity.HEADBANGING -> 8f
            MascotActivity.SLIDING -> -12f
            MascotActivity.GLITCHING -> 20f
            else -> 0f
        },
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 260f),
        label = "glitchik-spin"
    )
    val scale by animateFloatAsState(
        targetValue = when {
            activity == MascotActivity.SLEEPING -> 0.94f
            activity == MascotActivity.REASSEMBLING -> 1.08f
            else -> 1f + state.energy * 0.03f
        },
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 240f),
        label = "glitchik-scale"
    )

    val bodyTop = moodColor(state.moodKind, bright = true)
    val bodyBottom = moodColor(state.moodKind, bright = false)
    val eyeColor = if (state.sleepiness > 0.7f) Color(0xFF6B4A63) else Color(0xFF3A2140)
    val awake = state.sleepiness < 0.7f
    // Пока маскот говорит, рот и отростки-аудиограмма пульсируют в такт речи.
    val talkPulse = if (speaking) abs(sin(time * Math.PI.toFloat() * 3f)) else 0f

    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                translationY = jump + sin(time * 2f) * size.value * 0.012f - talkPulse * size.value * 0.025f
                rotationZ = spin
                scaleX = scale
                scaleY = scale + talkPulse * 0.03f
            }
            .clip(MascotDropShape)
            .background(Brush.verticalGradient(listOf(bodyTop, bodyBottom)))
            .border(1.dp, Color.White.copy(alpha = 0.55f), MascotDropShape)
            .pointerInput(engine) {
                detectTapGestures(
                    onTap = { onInteract(InteractionKind.TAP) },
                    onDoubleTap = { onInteract(InteractionKind.DOUBLE_TAP) },
                    onLongPress = { onInteract(InteractionKind.LONG_PRESS) }
                )
            }
            .semantics { contentDescription = "Глитчик, маскот приложения" },
        contentAlignment = Alignment.Center
    ) {
        // Отростки-аудиограмма сверху.
        Row(
            modifier = Modifier.align(Alignment.TopCenter).padding(top = size * 0.06f),
            horizontalArrangement = Arrangement.spacedBy(size * 0.045f)
        ) {
            listOf(0.35f, 0.6f, 0.45f, 0.75f).forEach { factor ->
                Box(
                    Modifier
                        .width(size * 0.035f)
                        .height(size * 0.16f * factor * (0.7f + state.energy * 0.6f + talkPulse * 0.5f))
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.7f))
                )
            }
        }

        Row(
            modifier = Modifier.offset(y = size * 0.02f),
            horizontalArrangement = Arrangement.spacedBy(size * 0.18f)
        ) {
            MascotEye(size = size * 0.085f, color = eyeColor, closed = !awake || blinking)
            MascotEye(size = size * 0.085f, color = eyeColor, closed = !awake || blinking)
        }

        Box(
            Modifier
                .offset(y = size * 0.17f)
                .size(
                    width = size * (0.16f + talkPulse * 0.04f),
                    height = size * (0.07f + talkPulse * 0.07f)
                )
                .clip(RoundedCornerShape(50))
                .background(mouthColor(state.moodKind))
        )

        // Маленькие наушники.
        Box(
            Modifier
                .align(Alignment.TopStart)
                .padding(start = size * 0.12f, top = size * 0.24f)
                .size(size * 0.1f)
                .clip(CircleShape)
                .background(Color(0xFF22D3EE).copy(alpha = 0.85f))
        )
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .padding(end = size * 0.12f, top = size * 0.24f)
                .size(size * 0.1f)
                .clip(CircleShape)
                .background(Color(0xFF22D3EE).copy(alpha = 0.85f))
        )
    }
}

@Composable
private fun MascotEye(size: Dp, color: Color, closed: Boolean) {
    if (closed) {
        Box(
            Modifier
                .size(width = size, height = size * 0.28f)
                .clip(RoundedCornerShape(50))
                .background(color)
        )
    } else {
        Box(Modifier.size(size).clip(CircleShape).background(color))
    }
}

private val MascotDropShape = RoundedCornerShape(50.dp, 50.dp, 50.dp, 12.dp)

private fun moodColor(mood: MascotMood, bright: Boolean): Color {
    val pair = when (mood) {
        MascotMood.JOYFUL, MascotMood.EXCITED -> Color(0xFFFFC6E8) to Color(0xFFD96BA8)
        MascotMood.CURIOUS -> Color(0xFFD7F5FF) to Color(0xFF7FB6D9)
        MascotMood.SLEEPY, MascotMood.CALM -> Color(0xFFE4DEFF) to Color(0xFF9B8BD0)
        MascotMood.PLAYFUL -> Color(0xFFFFE3C2) to Color(0xFFE08A5A)
        MascotMood.SURPRISED -> Color(0xFFD9FFE6) to Color(0xFF56C98A)
        MascotMood.THOUGHTFUL -> Color(0xFFDCE6FF) to Color(0xFF6C86C8)
        MascotMood.NEUTRAL -> Color(0xFFFFE6F3) to Color(0xFFD96BA8)
    }
    return if (bright) pair.first else pair.second
}

private fun mouthColor(mood: MascotMood): Color = when (mood) {
    MascotMood.JOYFUL, MascotMood.EXCITED, MascotMood.PLAYFUL -> Color(0xFFB23A68)
    MascotMood.SLEEPY, MascotMood.CALM -> Color(0xFF6E5A86)
    else -> Color(0xFF8B385D)
}

/**
 * Хост маскота: держит движок, применяет реальные аудиохарактеристики
 * и озвучивает реакции. Несколько копий не создаётся — движок один.
 */
@Composable
fun GlitchikMascotHost(
    modifier: Modifier = Modifier,
    size: Dp = 64.dp,
    voice: GlitchikVoiceEngine = remember { GlitchikVoiceEngine() },
    voicePreset: VoicePreset = VoicePreset.GLITCH,
    voiceVolume: Float = GlitchikVoiceEngine.DEFAULT_VOLUME,
    audio: AudioFeatures = AudioFeatures(),
    habitat: MascotHabitat = MascotHabitat.HOME,
    onActivity: (MascotActivity) -> Unit = {},
    // Возвращает true, если фразу озвучил внешний TTS; false или null — включается процедурный голос.
    onSpeak: ((String) -> Boolean)? = null
) {
    val engine = remember { GlitchikLifeEngine() }
    var lastActivity by remember { mutableStateOf(MascotActivity.IDLE) }
    var currentAudio by remember { mutableStateOf(audio) }
    var speaking by remember { mutableStateOf(false) }
    var speakToken by remember { mutableIntStateOf(0) }
    var speakDurationMs by remember { mutableStateOf(0L) }

    LaunchedEffect(speakToken) {
        if (!speaking) return@LaunchedEffect
        kotlinx.coroutines.delay(speakDurationMs)
        speaking = false
    }

    LaunchedEffect(audio) {
        currentAudio = audio
    }

    LaunchedEffect(habitat) {
        engine.moveTo(habitat)
    }

    // Жизненный цикл маскота идёт своим таймером и не зависит от частоты
    // приходящих аудиосэмплов: движения остаются плавными.
    LaunchedEffect(Unit) {
        var last = System.currentTimeMillis()
        while (true) {
            kotlinx.coroutines.delay(100L)
            val now = System.currentTimeMillis()
            engine.update(now, (now - last).coerceIn(0L, 250L), currentAudio)
            last = now
            if (engine.activity != lastActivity) {
                lastActivity = engine.activity
                onActivity(engine.activity)
            }
        }
    }

    GlitchikMascot(
        engine = engine,
        modifier = modifier,
        size = size,
        speaking = speaking,
        onInteract = { kind ->
            engine.onInteraction(kind)
            if (kind == InteractionKind.TAP || kind == InteractionKind.DOUBLE_TAP) {
                // Сначала пробуем Android TextToSpeech на русском; если он не озвучил — говорит процедурный голос.
                val phrase = engine.suggestedUtterance()
                val spokenByTts = onSpeak?.invoke(phrase) == true
                val durationMs = when {
                    spokenByTts -> phrase.length * 80L + 350L
                    engine.shouldSpeak() && voicePreset != VoicePreset.SILENT -> {
                        voice.speak(utterance = phrase, preset = voicePreset, volume = voiceVolume)
                        voice.speechDurationMs(phrase)
                    }
                    else -> 0L
                }
                if (durationMs > 0L) {
                    speakDurationMs = durationMs
                    speaking = true
                    speakToken += 1
                }
            }
        }
    )
}

/** Короткая строка состояния — используется в отладочных панелях и тестах. */
fun describeMascotState(engine: GlitchikLifeEngine): String =
    "настроение=${engine.state.moodKind.name.lowercase()} " +
        "энергия=${(engine.state.energy * 100).toInt()}% " +
        "среда=${engine.habitat.title.lowercase()} " +
        "активность=${engine.activity.name.lowercase()}"

/** Плавное затухание интенсивности для отрисовки. */
fun mascotPulse(engine: GlitchikLifeEngine, timeFraction: Float): Float =
    1f + abs(sin(timeFraction * Math.PI.toFloat())) * engine.state.energy * 0.06f

/** Расписание редких реакций: чтобы маскот не реагировал на каждый кадр. */
fun mascotReactionIntervalMs(engine: GlitchikLifeEngine): Long =
    (2500.0 - engine.state.energy * 1200.0).toLong().coerceAtLeast(700L)
