package dev.reptempo.app.domain

import dev.shared.design.Design
import kotlinx.serialization.Serializable

enum class Group { CHEST, SHOULDERS, BACK, LEGS, ARMS, CORE, OTHER }
/** How the lists show the exercises. */
enum class ExerciseView { TILES, LIST }
/** The four parts of the Timers tab. */
enum class Mode { CUSTOM, ROUTINES, FAVORITES, ALL }
enum class FirstMove { LOWER, LIFT }
/** Without a voice always BEEPS. */
enum class Cues { BEEPS, VOICE, BOTH }
enum class Beat { HALF_SECOND, SECOND, OFF }
enum class Pitch { FOLLOWS_WEIGHT, CLIMBS_TO_TURN, FALLS_TO_TURN, STEADY }
enum class ToneHeight { LOW, MEDIUM, HIGH }
enum class Music { TURNED_DOWN, UNCHANGED }

/** Times are half seconds. A null means: as in Sounds. */
@Serializable data class Exercise(
    val id: String, val name: String, val group: Group, val firstMove: FirstMove,
    val lower: Int, val hold: Int, val lift: Int, val count: Int,
    val lowerWord: Word, val holdWord: Word, val liftWord: Word,
    val endless: Boolean = false, val reps: Int = 8,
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
    val countdownSec: Int = 10,
    /** Null: never. */
    val endlessLimitMin: Int? = 60, val music: Music = Music.TURNED_DOWN,
    val screenOn: Boolean = true, val headphoneButton: Boolean = true, val stopWhenUnplugged: Boolean = true,
    val design: Design = Design.NIGHT, val exerciseView: ExerciseView = ExerciseView.TILES, val lastExerciseId: String? = null,
    // Used only once a voice exists.
    val cues: Cues = Cues.BEEPS, val voice: String? = null, val sayNumbers: Boolean = true, val voiceVolume: Int = 100,
)

/** The timer without an exercise. A set runs it like any other one. */
const val CUSTOM_ID = "custom"
val CUSTOM = Exercise(CUSTOM_ID, "Custom", Group.OTHER, FirstMove.LOWER, 6, 2, 4, 2, Word.DOWN, Word.HOLD, Word.UP, endless = true)

@Serializable data class Routine(val id: String, val name: String, val exerciseIds: List<String> = emptyList())

@Serializable data class Lists(
    val favorites: List<String> = emptyList(), val routines: List<Routine> = emptyList(),
    val custom: Exercise = CUSTOM, val mode: Mode = Mode.CUSTOM, val routineId: String? = null,
) {
    /** The one used last, or the first one. */
    val shownRoutine: Routine? get() = routines.find { it.id == routineId } ?: routines.firstOrNull()
}

val PHASE = 1..20
val HOLD = 0..20
val REPS = 1..30
const val NAME_MAX = 40

val Exercise.repMs: Int get() = (lower + hold + lift + count) * 500

/** The four phases as they come in a rep, also a hold of 0. */
val Exercise.order: List<Stage> get() =
    if (firstMove == FirstMove.LOWER) listOf(Stage.LOWER, Stage.HOLD, Stage.LIFT, Stage.COUNT) else listOf(Stage.LIFT, Stage.HOLD, Stage.LOWER, Stage.COUNT)
fun rangeOf(stage: Stage): IntRange = if (stage == Stage.HOLD) HOLD else PHASE
fun Exercise.time(stage: Stage): Int = when (stage) { Stage.LOWER -> lower; Stage.HOLD -> hold; Stage.LIFT -> lift; else -> count }
fun Exercise.with(stage: Stage, time: Int): Exercise = when (stage) { Stage.LOWER -> copy(lower = time); Stage.HOLD -> copy(hold = time); Stage.LIFT -> copy(lift = time); else -> copy(count = time) }

/** Touching the counter of an endless exercise first only turns counting on, with the number it shows. */
fun Exercise.stepReps(by: Int): Exercise = if (endless) copy(endless = false) else copy(reps = (reps + by).coerceIn(REPS))

/** Empty when it can be saved. */
fun problems(e: Exercise): List<String> = buildList {
    if (e.name.isBlank()) add("Give it a name.")
    if (e.name.length > NAME_MAX) add("Name: $NAME_MAX characters at most.")
    if (listOf(e.lower, e.lift, e.count).any { it !in PHASE } || e.hold !in HOLD || e.extraLift !in 0..2) add("A phase needs 0.5 to 10 seconds.")
    if (e.reps !in REPS) add("Reps: 1 to 30.")
}
