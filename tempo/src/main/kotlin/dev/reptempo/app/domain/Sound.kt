package dev.reptempo.app.domain

/** What a voice can say. Unused as long as there is no voice. */
sealed interface Say {
    data class Cue(val word: Word) : Say
    /** 1 to 30 */
    data class Number(val n: Int) : Say
    data object GetReady : Say
    data object TwoMore : Say
    data object LastOne : Say
    data object Done : Say
}

enum class Move { LOWER, HOLD, LIFT }

/**
 * Every kind of sound. No tone changes its pitch while it sounds. One beep per motion, the same in every exercise:
 * long and low is lower, short and in the middle is hold, long and high is lift. Three quick ticks end a rep.
 */
sealed interface Sound {
    /** [quiet]: during the countdown */
    data class Beat(val hz: Double, val quiet: Boolean = false) : Sound
    /** The last three seconds of the countdown. Two short tones, so that it isn't taken for a hold. */
    data class CountIn(val hz: Double) : Sound
    data class Turn(val move: Move, val hz: Double) : Sound
    data class RepDone(val hz: Double) : Sound
    /** 2: two reps left, 1: last rep */
    data class Bells(val count: Int, val hz: Double) : Sound
    data class SetDone(val hz: List<Double>) : Sound
    data class Spoken(val say: Say) : Sound
}

/** One tone of a sound, in milliseconds from its start. */
data class Note(val atMs: Int, val lengthMs: Int, val hz: Double)

/** The tones a sound consists of. Change how something sounds here, and its level and colour in play/Tones.kt. */
fun Sound.notes(): List<Note> = when (this) {
    is Sound.Beat -> listOf(Note(0, 50, hz))
    is Sound.CountIn -> List(2) { Note(it * 110, 70, hz) }
    is Sound.Turn -> when (move) {
        Move.LOWER, Move.LIFT -> listOf(Note(0, 400, hz))
        Move.HOLD -> listOf(Note(0, 200, hz))
    }
    is Sound.RepDone -> List(3) { Note(it * 85, 45, hz) }
    is Sound.Bells -> if (count == 1) listOf(Note(0, 440, hz)) else List(count) { Note(it * 220, 220, hz) }
    is Sound.SetDone -> hz.mapIndexed { i, note -> Note(i * 150, if (i == hz.lastIndex) 350 else 130, note) }
    is Sound.Spoken -> emptyList()
}

fun Sound.lengthMs(clipMs: (Say) -> Int): Int =
    if (this is Sound.Spoken) clipMs(say) else notes().maxOf { it.atMs + it.lengthMs }

/** [id]: folder name. [name]: from its voice.json. */
data class VoiceInfo(val id: String, val name: String)
