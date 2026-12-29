package dev.reptempo.app.play

import dev.reptempo.app.counted
import dev.reptempo.app.domain.*
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.test.*

class TonesTest {
    private val s = Settings()
    private val all = Meaning.entries.flatMap { soundsOf(it, s) }.map { it.sound } + Sound.Beat(990.0)

    @Test fun lengthPeakAndEdges() = all.forEach { sound ->
        val t = tone(sound)
        assertEquals(sound.lengthMs { 0 } * 48, t.size, "$sound")
        val peak = t.maxOf { abs(it) }
        assertTrue(peak <= levelOf(sound) + 1e-6 && peak > levelOf(sound) * 0.9, "$sound: $peak")
        assertEquals(0f, t.first(), 1e-6f); assertEquals(0f, t.last(), 1e-6f)
    }

    /** From the places where the wave crosses zero. */
    private fun hz(t: FloatArray, fromMs: Int, toMs: Int): Double {
        val ups = (fromMs * 48 + 1 until toMs * 48).filter { t[it - 1] < 0 && t[it] >= 0 }
        return (ups.size - 1) * 48_000.0 / (ups.last() - ups.first())
    }

    @Test fun pitches() {
        assertEquals(1000.0, hz(tone(Sound.Beat(1000.0)), 0, 50), 10.0)
        val long = tone(Sound.Turn(Move.LOWER, 660.0))
        // The same pitch at its start and at its end: nothing slides.
        assertEquals(660.0, hz(long, 0, 100), 7.0); assertEquals(660.0, hz(long, 300, 400), 7.0)
    }

    /** A click is a jump. The steepest a wave of this pitch and level gets is 2π × pitch × level. */
    @Test fun noClicks() = all.forEach { sound ->
        val limit = 2 * Math.PI * sound.notes().maxOf { it.hz } * levelOf(sound) / 48_000 * 1.6
        tone(sound).toList().zipWithNext().forEach { (a, b) -> assertTrue(abs(b - a) <= limit, "$sound") }
    }

    /** For listening: build/sounds/ holds each sound and whole sets as WAV files. */
    @Test fun soundSheet() {
        val dir = File("build/sounds").apply { mkdirs() }
        fun write(name: String, section: Section) = File(dir, "$name.wav").writeBytes(wav(mix(section, s, null)))
        Meaning.entries.forEachIndexed { i, m -> soundsOf(m, s).let { e -> write("${i + 1} ${m.name.lowercase()}", Section(e.last().atMs + 900, e)) } }
        for (id in listOf("bench-press", "pull-up")) {
            val sections = setSections(counted.first { it.id == id }.copy(reps = 4), s.copy(countdownSec = 5)) { 0 }.toList()
            var at = 0
            val events = sections.flatMap { sec -> sec.events.map { it.copy(atMs = it.atMs + at) }.also { at += sec.lengthMs } }
            write("set $id", Section(at, events))
        }
    }
}

internal fun wav(samples: ShortArray, channels: Int = 1): ByteArray = ByteArrayOutputStream().apply {
    val b = ByteBuffer.allocate(44 + samples.size * 2).order(ByteOrder.LITTLE_ENDIAN)
    b.put("RIFF".toByteArray()).putInt(36 + samples.size * 2).put("WAVEfmt ".toByteArray()).putInt(16).putShort(1).putShort(channels.toShort())
        .putInt(48_000).putInt(96_000 * channels).putShort((2 * channels).toShort()).putShort(16).put("data".toByteArray()).putInt(samples.size * 2)
    samples.forEach(b::putShort)
    write(b.array())
}.toByteArray()
