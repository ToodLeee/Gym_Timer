package dev.reptempo.app.domain

import dev.reptempo.app.domain.Group.*
import dev.reptempo.app.domain.Word.*

/** One line of the tables in docs/tempo-design.md: the cues in the order of a rep, with seconds. */
private fun starts(
    move: FirstMove, id: String, name: String, group: Group,
    first: Pair<Word, Double>, hold: Pair<Word, Double>?, last: Pair<Word, Double>, count: Double,
): Exercise {
    fun half(seconds: Double) = (seconds * 2).toInt()
    val (lower, lift) = if (move == FirstMove.LOWER) first to last else last to first
    return Exercise(id, name, group, move, half(lower.second), half(hold?.second ?: 0.0), half(lift.second), half(count),
        lower.first, hold?.first ?: Word.HOLD, lift.first, endless = true)
}

private fun down(id: String, name: String, group: Group, first: Pair<Word, Double>, hold: Pair<Word, Double>?, last: Pair<Word, Double>, count: Double) =
    starts(FirstMove.LOWER, id, name, group, first, hold, last, count)

private fun lift(id: String, name: String, group: Group, first: Pair<Word, Double>, hold: Pair<Word, Double>?, last: Pair<Word, Double>, count: Double) =
    starts(FirstMove.LIFT, id, name, group, first, hold, last, count)

val catalog: List<Exercise> = listOf(
    down("bench-press", "Bench press", CHEST, DOWN to 2.5, REST to 1.0, PRESS to 1.5, 1.0),
    down("incline-bench-press", "Incline bench press", CHEST, DOWN to 2.5, REST to 1.0, PRESS to 1.5, 1.0),
    down("dumbbell-bench-press", "Dumbbell bench press", CHEST, DOWN to 2.5, Word.HOLD to 0.5, PRESS to 1.5, 0.5),
    down("incline-dumbbell-press", "Incline dumbbell press", CHEST, DOWN to 2.5, Word.HOLD to 0.5, PRESS to 1.5, 0.5),
    lift("chest-press-machine", "Chest press machine", CHEST, PRESS to 1.5, Word.HOLD to 0.5, Word.BACK to 2.5, 0.5),
    down("push-up", "Push-up", CHEST, DOWN to 2.0, Word.HOLD to 0.5, PUSH to 1.0, 0.5),
    down("dip", "Dip", CHEST, DOWN to 2.5, Word.HOLD to 0.5, PUSH to 1.5, 0.5),
    lift("cable-fly", "Cable fly", CHEST, SQUEEZE to 1.5, Word.HOLD to 1.0, OPEN to 2.5, 0.5),

    lift("military-press", "Military press", SHOULDERS, PRESS to 1.5, Word.HOLD to 0.5, DOWN to 2.0, 0.5),
    lift("dumbbell-shoulder-press", "Dumbbell shoulder press", SHOULDERS, PRESS to 1.5, Word.HOLD to 0.5, DOWN to 2.5, 0.5),
    lift("lateral-raise", "Lateral raise", SHOULDERS, RAISE to 1.0, Word.HOLD to 0.5, LOWER to 2.5, 0.5),
    lift("reverse-fly", "Reverse fly", SHOULDERS, OPEN to 1.0, Word.HOLD to 0.5, Word.BACK to 2.0, 0.5),
    lift("face-pull", "Face pull", SHOULDERS, PULL to 1.0, SQUEEZE to 1.0, Word.BACK to 2.0, 0.5),

    lift("pull-up", "Pull-up", Group.BACK, PULL to 1.5, Word.HOLD to 0.5, DOWN to 2.5, 0.5),
    lift("lat-pulldown", "Lat pulldown", Group.BACK, PULL to 1.5, Word.HOLD to 0.5, UP to 2.5, 0.5),
    lift("seated-cable-row", "Seated cable row", Group.BACK, PULL to 1.0, SQUEEZE to 1.0, Word.BACK to 2.5, 0.5),
    lift("barbell-row", "Barbell row", Group.BACK, PULL to 1.0, Word.HOLD to 0.5, DOWN to 2.0, 0.5),
    lift("one-arm-row", "One-arm dumbbell row", Group.BACK, PULL to 1.0, Word.HOLD to 0.5, DOWN to 2.5, 0.5),
    lift("machine-row", "Machine row", Group.BACK, PULL to 1.0, SQUEEZE to 1.0, Word.BACK to 2.5, 0.5),
    lift("shrug", "Shrug", Group.BACK, UP to 1.0, SQUEEZE to 1.0, DOWN to 2.0, 0.5),

    down("back-squat", "Back squat", LEGS, DOWN to 2.5, null, DRIVE to 1.5, 1.0),
    down("goblet-squat", "Goblet squat", LEGS, DOWN to 3.0, Word.HOLD to 0.5, UP to 1.5, 0.5),
    down("leg-press", "Leg press", LEGS, Word.BACK to 2.5, Word.HOLD to 0.5, PUSH to 1.5, 0.5),
    down("bulgarian-split-squat", "Bulgarian split squat", LEGS, DOWN to 2.5, Word.HOLD to 0.5, DRIVE to 1.5, 0.5),
    down("walking-lunge", "Walking lunge", LEGS, DOWN to 2.0, null, UP to 1.0, 1.0),
    lift("deadlift", "Deadlift", LEGS, PULL to 2.0, STAND to 0.5, DOWN to 2.0, 1.5),
    down("romanian-deadlift", "Romanian deadlift", LEGS, DOWN to 3.0, Word.HOLD to 0.5, UP to 1.5, 0.5),
    lift("hip-thrust", "Hip thrust", LEGS, DRIVE to 1.0, SQUEEZE to 1.0, DOWN to 2.0, 0.5),
    lift("leg-extension", "Leg extension", LEGS, UP to 1.0, SQUEEZE to 1.0, DOWN to 2.5, 0.5),
    lift("leg-curl", "Leg curl", LEGS, CURL to 1.0, Word.HOLD to 0.5, Word.BACK to 3.0, 0.5),
    down("nordic-curl", "Nordic curl", LEGS, DOWN to 4.0, null, PUSH to 2.0, 1.0),
    lift("calf-raise", "Calf raise", LEGS, UP to 1.0, SQUEEZE to 1.0, DOWN to 2.0, 1.0),
    lift("back-extension", "Back extension", LEGS, UP to 1.5, Word.HOLD to 1.0, DOWN to 2.5, 0.5),

    lift("biceps-curl", "Biceps curl", ARMS, CURL to 1.0, Word.HOLD to 0.5, DOWN to 2.5, 0.5),
    lift("incline-curl", "Incline or preacher curl", ARMS, CURL to 1.0, Word.HOLD to 0.5, DOWN to 3.0, 0.5),
    lift("triceps-pushdown", "Triceps pushdown", ARMS, PUSH to 1.0, Word.HOLD to 0.5, UP to 2.0, 0.5),
    lift("triceps-extension", "Overhead triceps extension", ARMS, EXTEND to 1.0, Word.HOLD to 0.5, LOWER to 2.5, 0.5),

    lift("hanging-leg-raise", "Hanging leg raise", CORE, UP to 1.0, Word.HOLD to 0.5, DOWN to 2.5, 0.5),
    lift("cable-crunch", "Cable crunch", CORE, CRUNCH to 1.5, SQUEEZE to 1.0, UP to 2.0, 0.5),
    lift("pallof-press", "Pallof press", CORE, PUSH to 1.0, Word.HOLD to 2.0, IN to 1.0, 0.5),
)

/** The full names from docs/tempo-design.md where the list shows a shorter one. */
private val fullNames = mapOf(
    "bench-press" to "Bench press, barbell", "incline-bench-press" to "Incline bench press, barbell",
    "chest-press-machine" to "Chest press machine, flat or incline", "military-press" to "Military press, barbell",
    "lateral-raise" to "Lateral raise, cable or dumbbell", "pull-up" to "Pull-up or chin-up",
    "machine-row" to "Machine or chest-supported row", "biceps-curl" to "Biceps curl, cable, dumbbell or bar",
    "triceps-extension" to "Overhead triceps extension or skull crusher",
)

/** By the shown name or the full one. "pull up" and "pullup" find "Pull-up" too. */
fun Exercise.isFoundBy(text: String): Boolean {
    fun plain(s: String) = s.lowercase().filter(Char::isLetterOrDigit)
    return listOfNotNull(name, fullNames[id]).any { plain(text) in plain(it) }
}
