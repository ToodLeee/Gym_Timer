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
    e.phases().filter { it.stage != Stage.COUNT }.joinToString(" · ") { "${e.wordOf(it.stage)!!.small} ${half(it.lengthMs / 500)}" }

/** "8 reps", "6 s per rep", "48 s" */
fun facts(e: Exercise): List<String> =
    listOf(if (e.endless) "Endless" else reps(e.reps), "${duration(e.repMs)} per rep") + listOfNotNull(setMs(e)?.let(::duration))

private val numbers = listOf("One", "Two", "Three", "Four", "Five", "Six", "Seven", "Eight", "Nine", "Ten", "Eleven", "Twelve")

/** Not "in in 1 s". */
private fun beforeTime(word: String) = if (word.equals("in", ignoreCase = true)) word + "ward" else word

/** "Down in 2.5 s, rest for 1 s, press in 1.5 s. Eight reps take 48 s." */
fun summary(e: Exercise): String {
    val cues = e.phases().filter { it.stage != Stage.COUNT }
        .joinToString(", ") { "${beforeTime(e.wordOf(it.stage)!!.small)} ${if (it.stage == Stage.HOLD) "for" else "in"} ${duration(it.lengthMs)}" }
        .replaceFirstChar(Char::uppercase)
    val n = e.reps
    val end = if (e.endless) "One rep takes ${duration(e.repMs)}, until you stop."
        else "${numbers.getOrNull(n - 1) ?: "$n"} ${if (n == 1) "rep takes" else "reps take"} ${duration(setMs(e)!!)}."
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
        e.endless -> "Endless"
        p.rep != null -> "Rep ${p.rep} of ${e.reps}"
        p.stage == Stage.ENDED -> "Rep ${e.reps} of ${e.reps}"
        else -> "${reps(e.reps)} · ${duration(setMs(e)!!)}"
    }
    val first = e.phases().first().stage
    return when (p.stage) {
        Stage.LEAD_IN -> if (e.endless) RunText(null, "Ready", "Then: ${word(first).lowercase()}", repLine) else RunText("Get ready", "${s.countdownSec}", "Then: ${word(first).lowercase()}", repLine)
        Stage.COUNTDOWN -> RunText("Get ready", "${(p.leftMs + 999) / 1000}", "Then: ${word(first).lowercase()}", repLine)
        Stage.ENDED -> RunText(null, "Done", null, repLine)
        else -> RunText(null, word(p.stage), "${beforeTime(word(p.next))} in ${half((p.leftMs + 499) / 500)} s", repLine)
    }
}
