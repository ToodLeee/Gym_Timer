package dev.reptempo.app.ui

import dev.reptempo.app.domain.*

// Sentences that are put together from values. Plain Kotlin, so that they can be tested. Fixed labels are in res/values.

/** Half seconds as "2.5" or "1". */
fun half(halves: Int): String = if (halves % 2 == 0) "${halves / 2}" else "${halves / 2}.5"

/** "48 s", from a minute on "1 min 12 s". */
fun duration(ms: Int): String {
    val halves = ms / 500
    val minutes = halves / 120
    val rest = half(halves % 120) + " s"
    return if (minutes == 0) rest else if (halves % 120 == 0) "$minutes min" else "$minutes min $rest"
}

/** An empty field is on its way to a new name; until then the exercise keeps the one it had [before]. */
fun nameToSave(typed: String, before: String): String = typed.trim().ifEmpty { before }

fun reps(n: Int): String = if (n == 1) "1 rep" else "$n reps"

fun Exercise.wordOf(stage: Stage): Word? = when (stage) {
    Stage.LOWER -> lowerWord
    Stage.HOLD -> holdWord
    Stage.LIFT -> liftWord
    else -> null
}

/** "down 2.5 · rest 1 · press 1.5" */
fun cueLine(e: Exercise): String =
    e.phases(Settings()).filter { it.stage != Stage.COUNT }.joinToString(" · ") { "${e.wordOf(it.stage)!!.small} ${half(it.lengthMs / 500)}" }

/** "8 reps", "6 s per rep", "48 s" */
fun facts(e: Exercise, s: Settings): List<String> =
    listOf(if (e.isEndless(s)) "Endless" else reps(e.repsIn(s)), "${duration(e.repMs)} per rep") + listOfNotNull(setMs(e, s)?.let(::duration))

private val numbers = listOf("One", "Two", "Three", "Four", "Five", "Six", "Seven", "Eight", "Nine", "Ten", "Eleven", "Twelve")

/** "Down in 2.5 s, rest for 1 s, press in 1.5 s. Eight reps take 48 s." */
fun summary(e: Exercise, s: Settings): String {
    val cues = e.phases(s).filter { it.stage != Stage.COUNT }
        .joinToString(", ") { "${e.wordOf(it.stage)!!.small} ${if (it.stage == Stage.HOLD) "for" else "in"} ${duration(it.lengthMs)}" }
        .replaceFirstChar(Char::uppercase)
    val n = e.repsIn(s)
    val end = if (e.isEndless(s)) "One rep takes ${duration(e.repMs)}, until you stop."
        else "${numbers.getOrNull(n - 1) ?: "$n"} ${if (n == 1) "rep takes" else "reps take"} ${duration(setMs(e, s)!!)}."
    return "$cues. $end"
}

/** What the running set shows. [above] and [below] are the lines around the [big] word. */
data class RunText(val above: String?, val big: String, val below: String?, val repLine: String)

fun runText(e: Exercise, s: Settings, ms: Int): RunText {
    val p = progressAt(e, s, ms)
    fun word(stage: Stage?) = when (stage) {
        null, Stage.LEAD_IN, Stage.COUNTDOWN -> "Get ready"
        Stage.COUNT -> "Count"
        Stage.ENDED -> "Done"
        else -> e.wordOf(stage)!!.big
    }
    val repLine = when {
        e.isEndless(s) -> "Endless"
        p.rep != null -> "Rep ${p.rep} of ${e.repsIn(s)}"
        p.stage == Stage.ENDED -> "Rep ${e.repsIn(s)} of ${e.repsIn(s)}"
        else -> "${reps(e.repsIn(s))} · ${duration(setMs(e, s)!!)}"
    }
    val first = e.phases(s).first().stage
    return when (p.stage) {
        Stage.LEAD_IN -> if (e.isEndless(s)) RunText(null, "Ready", "Then: ${word(first).lowercase()}", repLine) else RunText("Get ready", "${s.countdownSec}", "Then: ${word(first).lowercase()}", repLine)
        Stage.COUNTDOWN -> RunText("Get ready", "${(p.leftMs + 999) / 1000}", "Then: ${word(first).lowercase()}", repLine)
        Stage.ENDED -> RunText(null, "Done", null, repLine)
        else -> RunText(null, word(p.stage), "${word(p.next)} in ${half((p.leftMs + 499) / 500)} s", repLine)
    }
}
