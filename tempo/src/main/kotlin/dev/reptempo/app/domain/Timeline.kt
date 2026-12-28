package dev.reptempo.app.domain

import kotlin.math.pow

/** A sound and its place in a section. */
data class Event(val atMs: Int, val sound: Sound)

/** A piece of a set that is mixed at once. [events] are sorted by time. */
data class Section(val lengthMs: Int, val events: List<Event>)

enum class Stage { LEAD_IN, COUNTDOWN, LOWER, HOLD, LIFT, COUNT, ENDED }

/** A part of a rep. Height: 1 is the top, 0 the bottom. */
data class Phase(val stage: Stage, val lengthMs: Int, val from: Float, val to: Float)

/** Silence at the start of the stream, so that wireless headphones don't swallow the first sound. */
const val LEAD_IN_MS = 500
const val CLOSING_MS = 1500

/** Without a null in pitch, beat, endless, reps and cues. Without a voice the cues are beeps. */
fun Exercise.withOptions(s: Settings): Exercise {
    val voice = voice ?: s.voice
    return copy(
        pitch = pitch ?: s.pitch, beat = beat ?: s.beat, endless = isEndless(s), reps = repsIn(s),
        voice = voice, cues = if (voice == null) Cues.BEEPS else cues ?: s.cues)
}

/** The phases of rep [rep], counted from 1, or of any rep without the extra push time. */
fun Exercise.phases(s: Settings, rep: Int? = null): List<Phase> {
    val extra = if (rep != null && !isEndless(s) && rep > repsIn(s) - 3) extraLift else 0
    val lowering = Phase(Stage.LOWER, lower * 500, 1f, 0f)
    val lifting = Phase(Stage.LIFT, (lift + extra) * 500, 0f, 1f)
    val (first, last) = if (firstMove == FirstMove.LOWER) lowering to lifting else lifting to lowering
    return listOfNotNull(first, Phase(Stage.HOLD, hold * 500, first.to, first.to).takeIf { hold > 0 }, last,
        Phase(Stage.COUNT, count * 500, last.to, last.to))
}

/** All reps without the countdown. Null for endless. */
fun setMs(e: Exercise, s: Settings): Int? =
    if (e.isEndless(s)) null else (1..e.repsIn(s)).sumOf { rep -> e.phases(s, rep).sumOf { it.lengthMs } }

fun setSections(exercise: Exercise, s: Settings, clipMs: (Say) -> Int): Sequence<Section> {
    val e = exercise.withOptions(s)
    val write = Writer(e, s, clipMs)
    return sequence {
        yield(Section(LEAD_IN_MS, emptyList()))
        if (e.endless!!) {
            val reps = endlessReps(e, s)
            var n = 0L
            while (reps == null || n++ < reps) yield(write.rep(null))
            yield(write.closing())
        } else {
            yield(write.countdown())
            for (n in 1..e.reps!!) yield(write.rep(n))
        }
    }
}

/** One rep to listen to. */
fun previewSection(exercise: Exercise, s: Settings, clipMs: (Say) -> Int): Section {
    val e = exercise.withOptions(s).copy(endless = true)
    val rep = Writer(e, s, clipMs).rep(null)
    return Section(LEAD_IN_MS + rep.lengthMs, rep.events.map { it.copy(atMs = it.atMs + LEAD_IN_MS) })
}

/** How many reps fit until the time limit, the last one finished. */
private fun endlessReps(e: Exercise, s: Settings): Long? = s.endlessLimitMin?.let { (it * 60_000L + e.repMs - 1) / e.repMs }

// The notes. All signals are the lowest note, its fifth or its octave, so nothing clashes.

/** The lowest note. The highest beat is one octave above. */
val Settings.lowHz: Double get() = when (toneHeight) {
    ToneHeight.LOW -> 440.0
    ToneHeight.MEDIUM -> 660.0
    ToneHeight.HIGH -> 880.0
}
private const val FIFTH = 1.5

private fun Settings.turn(move: Move) = Sound.Turn(move, lowHz * when (move) { Move.LOWER -> 1.0; Move.HOLD -> FIFTH; Move.LIFT -> 2.0 })
private fun Settings.countIn() = Sound.CountIn(lowHz * FIFTH)
private fun Settings.repDone() = Sound.RepDone(lowHz * 2)
private fun Settings.bells(n: Int) = Sound.Bells(n, lowHz * 3)
private fun Settings.setDone() = Sound.SetDone(listOf(lowHz, lowHz * FIFTH, lowHz * 2))

/** What a sound can mean, for the buttons in the Sounds tab. */
enum class Meaning { GET_READY, LOWER, HOLD, LIFT, REP_DONE, TWO_LEFT, LAST_ONE, SET_DONE }

fun soundsOf(meaning: Meaning, s: Settings): List<Event> = when (meaning) {
    Meaning.GET_READY -> listOf(Event(0, Sound.Beat(s.lowHz, quiet = true))) + (1..3).map { Event(it * 1000, s.countIn()) }
    Meaning.LOWER -> listOf(Event(0, s.turn(Move.LOWER)))
    Meaning.HOLD -> listOf(Event(0, s.turn(Move.HOLD)))
    Meaning.LIFT -> listOf(Event(0, s.turn(Move.LIFT)))
    Meaning.REP_DONE -> listOf(Event(0, s.repDone()))
    Meaning.TWO_LEFT -> listOf(Event(0, s.bells(2)))
    Meaning.LAST_ONE -> listOf(Event(0, s.bells(1)))
    Meaning.SET_DONE -> listOf(Event(0, s.setDone()))
}

private class Writer(val e: Exercise, val s: Settings, val clipMs: (Say) -> Int) {
    private val speaks = e.cues != Cues.BEEPS
    private val beeps = e.cues != Cues.VOICE

    fun countdown(): Section {
        val events = (0 until s.countdownSec).map { sec ->
            val left = s.countdownSec - sec
            Event(sec * 1000, when {
                left > 3 -> Sound.Beat(s.lowHz, quiet = true)
                speaks -> Sound.Spoken(Say.Number(left))
                else -> s.countIn()
            })
        }
        val ready = if (speaks) listOf(Event(0, Sound.Spoken(Say.GetReady))) else emptyList()
        return section(s.countdownSec * 1000, ready + events)
    }

    /** [n]: counted from 1, null in an endless set. */
    fun rep(n: Int?): Section {
        val left = n?.let { e.reps!! - it }
        val events = mutableListOf<Event>()
        var at = 0
        for (phase in e.phases(s, n)) {
            val closing = phase.stage == Stage.COUNT && left == 0
            if (phase.stage == Stage.COUNT) events += endOfRep(at, phase.lengthMs, n, left) else events += Event(at, cue(phase.stage))
            if (beeps && !closing) events += beats(phase, at)
            at += if (closing) CLOSING_MS else phase.lengthMs
        }
        return section(at, events)
    }

    fun closing() = section(CLOSING_MS, done(0))

    private fun cue(stage: Stage): Sound {
        val (move, word) = when (stage) {
            Stage.LOWER -> Move.LOWER to e.lowerWord
            Stage.HOLD -> Move.HOLD to e.holdWord
            else -> Move.LIFT to e.liftWord
        }
        return if (speaks) Sound.Spoken(Say.Cue(word)) else s.turn(move)
    }

    private fun endOfRep(at: Int, lengthMs: Int, n: Int?, left: Int?): List<Event> {
        if (left == 0) return done(at)
        val bells = left.takeIf { s.lastRepBells && (it == 1 || it == 2) }
        val say = when {
            !speaks || n == null -> null
            bells == 2 -> Say.TwoMore
            bells == 1 -> Say.LastOne
            s.sayNumbers -> Say.Number(n)
            else -> null
        }
        return when {
            // A long word starts earlier, so that it ends with the phase.
            say != null -> listOf(Event(at - (clipMs(say) - lengthMs).coerceAtLeast(0), Sound.Spoken(say)))
            bells != null -> listOf(Event(at, s.bells(bells)))
            beeps -> listOf(Event(at, s.repDone()))
            else -> emptyList()
        }
    }

    private fun done(at: Int): List<Event> =
        if (!speaks) listOf(Event(at, s.setDone()))
        else listOf(Event(at, Sound.Spoken(Say.Done)), Event(at + clipMs(Say.Done) + 50, s.setDone()))

    private fun beats(phase: Phase, start: Int): List<Event> {
        val every = when (e.beat!!) { Beat.HALF_SECOND -> 500; Beat.SECOND -> 1000; Beat.OFF -> return emptyList() }
        return (every until phase.lengthMs step every).map { t ->
            val part = t / phase.lengthMs.toDouble()
            Event(start + t, Sound.Beat(when (e.pitch!!) {
                Pitch.FOLLOWS_WEIGHT -> s.lowHz * 2.0.pow(phase.from + (phase.to - phase.from) * part)
                Pitch.CLIMBS_TO_TURN -> s.lowHz * 2.0.pow(part)
                Pitch.FALLS_TO_TURN -> s.lowHz * 2.0.pow(1 - part)
                Pitch.STEADY -> s.lowHz * FIFTH
            }))
        }
    }

    /** Leaves out every sound that would overlap a more important one. */
    private fun section(lengthMs: Int, events: List<Event>): Section {
        val kept = mutableListOf<Event>()
        for (event in events.sortedBy { importance(it.sound) }) {
            val end = event.atMs + event.sound.lengthMs(clipMs)
            if (kept.none { event.atMs < it.atMs + it.sound.lengthMs(clipMs) && it.atMs < end }) kept += event
        }
        return Section(lengthMs, kept.sortedBy { it.atMs })
    }

    private fun importance(sound: Sound) = when (sound) {
        is Sound.Spoken -> if (sound.say is Say.Cue || sound.say == Say.GetReady) 3 else 0
        is Sound.SetDone -> 1
        is Sound.Bells -> 2
        is Sound.Turn -> 4
        is Sound.CountIn -> 5
        is Sound.RepDone -> 6
        is Sound.Beat -> 7
    }
}

/**
 * Where a set is. [rep] is null in an endless set, before the first rep and after the last one.
 * [repMs] is the time since the start of the rep, [height] the height of the weight from 0 to 1.
 */
data class Progress(val stage: Stage, val leftMs: Int, val next: Stage?, val rep: Int?, val repMs: Int, val height: Float)

fun progressAt(e: Exercise, s: Settings, ms: Int): Progress {
    val endless = e.isEndless(s)
    val first = e.phases(s).first()
    var at = ms - LEAD_IN_MS
    if (at < 0) return Progress(Stage.LEAD_IN, -at, if (endless) first.stage else Stage.COUNTDOWN, null, 0, first.from)
    if (endless) {
        val limit = endlessReps(e, s)
        return if (limit != null && at / e.repMs >= limit) ended(e, s) else inRep(e.phases(s), at % e.repMs, null, last = false)
    }
    val countdown = s.countdownSec * 1000
    if (at < countdown) return Progress(Stage.COUNTDOWN, countdown - at, first.stage, null, 0, first.from)
    at -= countdown
    for (rep in 1..e.repsIn(s)) {
        val phases = e.phases(s, rep)
        val length = phases.sumOf { it.lengthMs }
        val last = rep == e.repsIn(s)
        if (at < length - if (last) phases.last().lengthMs else 0) return inRep(phases, at, rep, last)
        at -= length
    }
    return ended(e, s)
}

private fun inRep(phases: List<Phase>, at: Int, rep: Int?, last: Boolean): Progress {
    var start = 0
    phases.forEachIndexed { i, phase ->
        val into = at - start
        if (into < phase.lengthMs) {
            val next = phases.getOrNull(i + 1)?.stage ?: phases.first().stage
            return Progress(phase.stage, phase.lengthMs - into, if (last && next == Stage.COUNT) Stage.ENDED else next, rep, at,
                phase.from + (phase.to - phase.from) * into / phase.lengthMs)
        }
        start += phase.lengthMs
    }
    error("$at ms is after the rep")
}

private fun ended(e: Exercise, s: Settings) = Progress(Stage.ENDED, 0, null, null, e.repMs, e.phases(s).last().to)

/** Reps finished after [ms] of a counted set. A rep counts once its last movement is over. */
fun repsDone(e: Exercise, s: Settings, ms: Int): Int {
    val p = progressAt(e, s, ms)
    return when {
        p.stage == Stage.ENDED -> e.repsIn(s)
        p.rep == null -> 0
        p.stage == Stage.COUNT -> p.rep
        else -> p.rep - 1
    }
}
