package dev.reptempo.app.play

import dev.reptempo.app.domain.Note
import dev.reptempo.app.domain.Sound
import dev.reptempo.app.domain.lengthMs
import dev.reptempo.app.domain.notes
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin

const val RATE = 48_000
const val PER_MS = RATE / 1000

/** The highest value of each sound, from 0 to 1. */
internal fun levelOf(sound: Sound): Float = when (sound) {
    is Sound.Beat -> if (sound.quiet) 0.25f else 0.5f
    is Sound.CountIn -> 0.5f
    is Sound.Turn -> 0.6f
    is Sound.RepDone -> 0.4f
    is Sound.Bells -> 0.7f
    is Sound.SetDone -> 0.6f
    is Sound.Spoken -> error("A voice comes from its files.")
}

/** The samples of a sound, from −1 to 1. Plain sines with soft edges: nothing rough, no clicks. Not for Spoken. */
fun tone(sound: Sound): FloatArray {
    val out = FloatArray(sound.lengthMs { 0 } * PER_MS)
    val level = levelOf(sound)
    for (note in sound.notes()) {
        val samples = if (sound is Sound.Bells) chime(note) else sine(note)
        samples.forEachIndexed { i, v -> out[note.atMs * PER_MS + i] = v * level }
    }
    return out
}

private fun sine(note: Note): FloatArray {
    val fade = min(15, note.lengthMs / 5)
    return FloatArray(note.lengthMs * PER_MS) { i -> (sin(2 * PI * note.hz * i / RATE) * edge(i, note.lengthMs * PER_MS, fade, fade)).toFloat() }
}

/** Struck once and ringing out: a sine and its octave, which fades sooner. */
private fun chime(note: Note): FloatArray {
    val ring = 4.0 / (note.lengthMs / 1000.0)
    val raw = FloatArray(note.lengthMs * PER_MS) { i ->
        val t = i / RATE.toDouble()
        val wave = sin(2 * PI * note.hz * t) * exp(-ring * t) + 0.2 * sin(4 * PI * note.hz * t) * exp(-2.5 * ring * t)
        (wave * edge(i, note.lengthMs * PER_MS, 4, 30)).toFloat()
    }
    val peak = raw.maxOf { kotlin.math.abs(it) }
    return FloatArray(raw.size) { raw[it] / peak }
}

/** Rises from 0 at the first sample and falls to 0 at the last one, along half a cosine wave. */
private fun edge(i: Int, size: Int, inMs: Int, outMs: Int): Double {
    val part = min(i / (inMs * PER_MS).toDouble(), (size - 1 - i) / (outMs * PER_MS).toDouble()).coerceAtMost(1.0)
    return (1 - cos(PI * part)) / 2
}
