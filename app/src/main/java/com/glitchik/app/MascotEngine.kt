package com.glitchik.app

/** Local companion reactions; no microphone capture or cloud audio upload. */
enum class MascotCharacter(val title:String,val description:String,val mainColor:Long,val shadowColor:Long,val highlightColor:Long) {
    BLOBBY("Блобби","Розовый желейный компаньон",0xFFFF77C8L,0xFF8F2F9FL,0xFFFFD9F0L),
    BLOOP("Блуп","Сине-голубой мальчик-компаньон",0xFF76C9FFL,0xFF3751AFL,0xFFE0F6FFL),
    NOX("Нокс","Фиолетовый мальчик-компаньон с более спокойным характером",0xFF9A8BFFL,0xFF413177L,0xFFE5DFFFL)
}
enum class MascotScene { SUNRISE, DAY, SUNSET, TWILIGHT, NIGHT }
enum class MascotPose { IDLE, WALK, BICYCLE, DANCE, SLEEP, POUT, ROCK }
enum class MascotMood { CALM, HAPPY, MELANCHOLIC, CAPRICIOUS, EXCITED, SLEEPY }

data class MascotBehavior(
    val scene:MascotScene,
    val pose:MascotPose,
    val mood:MascotMood,
    val scarVisible:Boolean=false,
    val scarGlowing:Boolean=false,
    val isPlaying:Boolean=false
) {
    companion object { fun preview()=MascotBehavior(MascotScene.SUNSET,MascotPose.IDLE,MascotMood.HAPPY) }
}

/** Optional values for a future opt-in on-device signal analyser. */
data class AudioMoodFeatures(
    val tempoBpm:Float?=null,
    val rmsEnergy:Float?=null,
    val spectralCentroidHz:Float?=null,
    val vocalPresence:Float?=null,
    val capturedAtMs:Long=System.currentTimeMillis()
)

fun moodFromAudioFeatures(features:AudioMoodFeatures):MascotMood {
    val bpm=features.tempoBpm
    val energy=features.rmsEnergy ?: 0f
    val brightness=features.spectralCentroidHz ?: 0f
    return when {
        bpm != null && bpm >= 118f && energy >= 0.18f -> MascotMood.EXCITED
        bpm != null && bpm <= 72f && energy <= 0.12f -> MascotMood.SLEEPY
        energy >= 0.28f && brightness >= 2_600f -> MascotMood.EXCITED
        energy >= 0.18f -> MascotMood.HAPPY
        energy <= 0.06f -> MascotMood.SLEEPY
        energy <= 0.14f && brightness <= 1_600f -> MascotMood.MELANCHOLIC
        else -> MascotMood.CALM
    }
}

object AudioMoodMonitor {
    private val latest = java.util.concurrent.atomic.AtomicReference<AudioMoodFeatures?>(null)
    fun publish(features: AudioMoodFeatures) { latest.set(features) }
    fun current(): AudioMoodFeatures? {
        val value = latest.get() ?: return null
        return value.takeIf { System.currentTimeMillis() - it.capturedAtMs <= 2_000L }
    }
    fun clear() { latest.set(null) }
}

fun resolveMascotBehavior(
    title:String,
    artist:String,
    isPlaying:Boolean,
    localHour:Int,
    audioFeatures:AudioMoodFeatures?=null
):MascotBehavior {
    val scene=when(localHour.coerceIn(0,23)) {
        in 5..7 -> MascotScene.SUNRISE
        in 8..16 -> MascotScene.DAY
        in 17..19 -> MascotScene.SUNSET
        in 20..21 -> MascotScene.TWILIGHT
        else -> MascotScene.NIGHT
    }
    if(!isPlaying) return MascotBehavior(
        scene,
        if(scene==MascotScene.NIGHT) MascotPose.SLEEP else MascotPose.IDLE,
        if(scene==MascotScene.NIGHT) MascotMood.SLEEPY else MascotMood.CALM
    )

    val t=title.lowercase().replace('ё','е').trim()
    val a=artist.lowercase().replace('ё','е').trim()
    val rainArtist=a.contains("три дня дождя") || a.contains("three days rain")
    val scarSong=t.contains("nonstop obsession") || t.contains("не смотри наверх")
    val glowSong=t.contains("гитары") || t.contains("криптонайт") || t.contains("cryptonite")
    val peopleSong=t.contains("люди") && (a.contains("дайте танк") || a.contains("daite tank"))

    if(peopleSong) return MascotBehavior(scene,MascotPose.DANCE,MascotMood.EXCITED,isPlaying=true)
    if(rainArtist && glowSong) return MascotBehavior(scene,MascotPose.ROCK,MascotMood.CAPRICIOUS,true,true,true)
    if(rainArtist && scarSong) return MascotBehavior(scene,MascotPose.POUT,MascotMood.MELANCHOLIC,true,false,true)

    val audioMood = audioFeatures?.let(::moodFromAudioFeatures)
    if (audioMood != null) {
        when (audioMood) {
            MascotMood.EXCITED -> return MascotBehavior(scene, MascotPose.DANCE, audioMood, isPlaying=true)
            MascotMood.HAPPY -> return MascotBehavior(scene, MascotPose.WALK, audioMood, isPlaying=true)
            MascotMood.MELANCHOLIC -> return MascotBehavior(scene, MascotPose.POUT, audioMood, isPlaying=true)
            MascotMood.SLEEPY -> return MascotBehavior(scene, MascotPose.SLEEP, audioMood, isPlaying=true)
            MascotMood.CAPRICIOUS -> return MascotBehavior(scene, MascotPose.ROCK, audioMood, isPlaying=true)
            MascotMood.CALM -> return MascotBehavior(scene, MascotPose.IDLE, audioMood, isPlaying=true)
        }
    }
    return when(scene) {
        MascotScene.SUNRISE, MascotScene.SUNSET -> MascotBehavior(scene,MascotPose.BICYCLE,MascotMood.HAPPY,isPlaying=true)
        MascotScene.DAY -> MascotBehavior(scene,MascotPose.WALK,MascotMood.HAPPY,isPlaying=true)
        MascotScene.TWILIGHT -> MascotBehavior(scene,MascotPose.IDLE,MascotMood.MELANCHOLIC,isPlaying=true)
        MascotScene.NIGHT -> MascotBehavior(scene,MascotPose.ROCK,MascotMood.EXCITED,isPlaying=true)
    }
}
