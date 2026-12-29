package dev.reptempo.app.play

import dev.reptempo.app.counted
import dev.reptempo.app.domain.*
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileNotFoundException
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.test.*

/** 56 short hums of different pitch. */
internal class TestVoice(val changes: Map<String, ByteArray?> = emptyMap()) : VoiceFiles {
    override fun folders() = listOf("test")
    override fun open(path: String) = ByteArrayInputStream(bytes(path.substringAfter('/')) ?: throw FileNotFoundException(path))
    private fun bytes(file: String): ByteArray? = when {
        file in changes -> changes[file]
        file == "voice.json" -> """{"name": "Test"}""".toByteArray()
        else -> everySay.indexOfFirst { fileName(it) + ".wav" == file }.takeIf { it >= 0 }?.let { i -> wav(hum(200 + 10 * i, if (i < 22) 300 else 600)) }
    }
    companion object { fun hum(hz: Int, ms: Int) = ShortArray(ms * 48) { (8000 * sin(2 * PI * hz * it / 48_000)).toInt().toShort() } }
}

class MixerTest {
    private val s = Settings()
    private fun peak(sound: Sound, s: Settings) = mix(Section(1000, listOf(Event(0, sound))), s, null).maxOf { abs(it.toInt()) }

    @Test fun placeAndLength() {
        assertTrue(mix(Section(700, emptyList()), s, null).let { it.size == 700 * 48 && it.all { v -> v == 0.toShort() } })
        val m = mix(Section(1000, listOf(Event(500, Sound.Beat(660.0)))), s, null)
        assertTrue(m.take(24_000).all { it == 0.toShort() }); assertTrue(m.slice(24_000 until 26_400).any { it != 0.toShort() }); assertTrue(m.drop(26_400).all { it == 0.toShort() })
    }

    @Test fun volumes() {
        val (beat, turn) = Sound.Beat(660.0) to Sound.Turn(Move.LIFT, 660.0)
        val (low, high) = s.copy(beatVolume = 10, signalVolume = 10) to s.copy(beatVolume = 100, signalVolume = 100)
        for (sound in listOf(beat, turn)) assertEquals(0.1, peak(sound, low) / peak(sound, high).toDouble(), 0.002)
        assertEquals(peak(turn, s), peak(turn, s.copy(beatVolume = 10))); assertEquals(peak(beat, s), peak(beat, s.copy(signalVolume = 10)))
    }

    @Test fun everyExerciseMixes() = counted.forEach { e ->
        setSections(e.copy(reps = 3), s.copy(countdownSec = 5)) { 0 }.forEach { sec -> assertTrue(mix(sec, s, null).all { abs(it.toInt()) < 32_000 }, e.name) } }

    @Test fun findsTheTestVoice() {
        assertEquals(56, everySay.size)
        assertEquals(listOf(VoiceInfo("test", "Test")), findVoices(TestVoice()))
        val clips = VoiceClips(TestVoice(), "test")
        val m = mix(Section(3000, listOf(Event(2500, Sound.Spoken(Say.Cue(Word.DOWN))))), s, clips)
        assertContentEquals(clips[Say.Cue(Word.DOWN)], m.sliceArray(120_000 until 120_000 + 300 * 48)); assertEquals(300, clips.ms(Say.Cue(Word.DOWN)))
    }

    @Test fun namesWhatIsWrong() {
        val broken = TestVoice(mapOf("n17.wav" to null, "down.wav" to wav(TestVoice.hum(300, 300), channels = 2), "up.wav" to wav(TestVoice.hum(300, 600)), "in.wav" to "xx".toByteArray()))
        assertEquals(emptyList(), findVoices(broken))
        val problems = problemsOf(broken, "test")
        assertEquals(4, problems.size, "$problems"); listOf("n17", "down", "up", "in").forEach { f -> assertTrue(problems.any { it.startsWith("$f.wav") }, f) }
    }

    /** Protects every voice added later. */
    @Test fun voicesInTheAppAreComplete() {
        val root = File("src/main/assets/voice")
        val files = object : VoiceFiles {
            override fun folders() = root.list()?.toList().orEmpty()
            override fun open(path: String) = File(root, path).inputStream()
        }
        files.folders().forEach { assertEquals(emptyList(), problemsOf(files, it), it) }
    }
}
