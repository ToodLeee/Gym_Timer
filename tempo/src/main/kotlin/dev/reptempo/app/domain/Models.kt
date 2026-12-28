package dev.reptempo.app.domain

import dev.shared.design.Design
import kotlinx.serialization.Serializable

enum class Group { CHEST, SHOULDERS, BACK, LEGS, ARMS, CORE }
enum class FirstMove { LOWER, LIFT }
/** Without a voice always BEEPS. */
enum class Cues { BEEPS, VOICE, BOTH }
enum class Beat { HALF_SECOND, SECOND, OFF }
enum class Pitch { FOLLOWS_WEIGHT, CLIMBS_TO_TURN, FALLS_TO_TURN, STEADY }
enum class ToneHeight { LOW, MEDIUM, HIGH }
enum class Music { TURNED_DOWN, UNCHANGED }

/** Times are half seconds. A null means: as in Sounds or Settings. */
@Serializable data class Exercise(
    val id: String, val name: String, val group: Group, val firstMove: FirstMove,
    val lower: Int, val hold: Int, val lift: Int, val count: Int,
    val lowerWord: Word, val holdWord: Word, val liftWord: Word,
    val endless: Boolean? = null, val reps: Int? = null,
    /** 0, 1 or 2 half seconds more for the lift in the last three reps. */
    val extraLift: Int = 0,
    val pitch: Pitch? = null, val beat: Beat? = null,
    val cues: Cues? = null, val voice: String? = null,
)

@Serializable data class Settings(
    val pitch: Pitch = Pitch.FOLLOWS_WEIGHT, val toneHeight: ToneHeight = ToneHeight.MEDIUM,
    val beat: Beat = Beat.HALF_SECOND, val lastRepBells: Boolean = true,
    /** Percent, 10 to 100. */
    val beatVolume: Int = 50, val signalVolume: Int = 100,
    val countdownSec: Int = 10, val newEndless: Boolean = false, val newReps: Int = 8,
    /** Null: never. */
    val endlessLimitMin: Int? = 60, val music: Music = Music.TURNED_DOWN,
    val screenOn: Boolean = true, val headphoneButton: Boolean = true, val stopWhenUnplugged: Boolean = true,
    val design: Design = Design.NIGHT, val lastExerciseId: String? = null,
    // Used only once a voice exists.
    val cues: Cues = Cues.BEEPS, val voice: String? = null, val sayNumbers: Boolean = true, val voiceVolume: Int = 100,
)

val PHASE = 1..20
val HOLD = 0..20
val REPS = 1..30
const val NAME_MAX = 40

val Exercise.repMs: Int get() = (lower + hold + lift + count) * 500
fun Exercise.isEndless(s: Settings): Boolean = endless ?: s.newEndless
fun Exercise.repsIn(s: Settings): Int = reps ?: s.newReps

/** Empty when it can be saved. */
fun problems(e: Exercise): List<String> = buildList {
    if (e.name.isBlank()) add("Give it a name.")
    if (e.name.length > NAME_MAX) add("Name: $NAME_MAX characters at most.")
    if (listOf(e.lower, e.lift, e.count).any { it !in PHASE } || e.hold !in HOLD || e.extraLift !in 0..2) add("A phase needs 0.5 to 10 seconds.")
    if (e.reps != null && e.reps !in REPS) add("Reps: 1 to 30.")
}
