package dev.reptempo.app.domain

import dev.reptempo.app.counted
import dev.reptempo.app.domain.Sound.*
import kotlin.test.*

class TimelineTest {
    private val clip = { say: Say -> if (say is Say.Cue) 450 else 700 }
    private val bench = counted.first { it.id == "bench-press" }
    private val pullUp = counted.first { it.id == "pull-up" }
    private val pushUp = counted.first { it.id == "push-up" }
    private val squat = counted.first { it.id == "back-squat" }
    private val voice = Settings(cues = Cues.BOTH, voice = "test")

    private fun sections(e: Exercise, s: Settings = Settings()) = setSections(e, s, clip).toList()
    private fun rep(n: Int, e: Exercise, s: Settings = Settings()) = setSections(e, s, clip).elementAt(n + 1)
    private fun turns(sec: Section) = sec.events.mapNotNull { e -> (e.sound as? Turn)?.let { Triple(e.atMs, it.move, it.hz) } }
    private fun beatHz(sec: Section) = sec.events.mapNotNull { (it.sound as? Sound.Beat)?.hz }
    private fun ends(e: Exercise, s: Settings = Settings()) = sections(e, s).drop(2).map { sec -> sec.events.first { it.sound is RepDone || it.sound is Bells || it.sound is SetDone }.sound }

    @Test fun benchPressRep() {
        val r = rep(1, bench)
        assertEquals(6000, r.lengthMs)
        assertEquals((0..5500 step 500).toList(), r.events.map { it.atMs })
        assertEquals(listOf(Triple(0, Move.LOWER, 660.0), Triple(2500, Move.HOLD, 990.0), Triple(3500, Move.LIFT, 1320.0)), turns(r))
        assertIs<RepDone>(r.events.first { it.atMs == 5000 }.sound)
    }

    @Test fun beatPitches() {
        val follows = listOf(1149.1, 1000.4, 870.9, 758.1, 660.0, 831.5, 1047.7, 1320.0)
        // Without any setting: down with the weight and up again.
        beatHz(rep(1, bench)).zip(follows).forEach { (a, b) -> assertEquals(b, a, 0.1) }
        val climbs = beatHz(rep(1, bench, Settings(pitch = Pitch.CLIMBS_TO_TURN)))
        assertTrue(climbs.take(4).zipWithNext().all { (a, b) -> b > a }); assertTrue(climbs[4] < climbs[3] || climbs[5] < climbs[3])
        val falls = beatHz(rep(1, bench, Settings(pitch = Pitch.FALLS_TO_TURN)))
        assertTrue(falls.take(4).zipWithNext().all { (a, b) -> b < a }); assertTrue(falls.slice(5..6).zipWithNext().all { (a, b) -> b < a }); assertTrue(falls[5] > falls[3])
        assertEquals(List(8) { 990.0 }, beatHz(rep(1, bench, Settings(pitch = Pitch.STEADY))))
    }

    /** What makes the sounds clean: apart from the melody at the end, each one keeps its pitch. */
    @Test fun noSoundChangesItsPitch() = sections(bench).flatMap { it.events }.map { it.sound }.filter { it !is SetDone }
        .forEach { assertEquals(1, it.notes().map(Note::hz).toSet().size, "$it") }

    /** One clear beep to lower, one to hold, one to lift, and the same three in every exercise. */
    @Test fun oneBeepPerMotion() {
        val beeps = listOf(Meaning.LOWER, Meaning.HOLD, Meaning.LIFT).associate { m -> (soundsOf(m, Settings()).single().sound as Turn).let { it.move to it } }
        beeps.values.forEach { assertEquals(1, it.notes().size, "$it") }
        assertEquals(3, beeps.values.map { it.hz }.toSet().size)
        assertTrue(beeps.values.all { it.lengthMs(clip) >= 4 * Sound.Beat(660.0).lengthMs(clip) })
        counted.forEach { e -> turns(rep(1, e)).forEach { (_, move, hz) -> assertEquals(beeps[move]!!.hz, hz, e.name) } }
    }

    @Test fun allMeaningsSoundDifferent() {
        val sounds = Meaning.entries.map { m -> soundsOf(m, Settings()).map { it.sound.notes() } }
        assertEquals(sounds.size, sounds.toSet().size)
    }

    /** Not by a few milliseconds only: another number of tones, another pitch, or at least twice as long. */
    @Test fun allMeaningsAreEasyToTellApart() {
        val sounds = Meaning.entries.associateWith { m -> soundsOf(m, Settings()).map { it.sound }.last().notes() }
        for ((a, x) in sounds) for ((b, y) in sounds) if (a < b) {
            val (short, long) = listOf(x, y).map { n -> n.maxOf { it.lengthMs } }.sorted()
            assertTrue(x.size != y.size || x.map { it.hz } != y.map { it.hz } || long >= 2 * short, "$a sounds like $b")
        }
    }

    @Test fun bellsCountTheRepsLeft() {
        val e = ends(bench)
        assertEquals(8, e.size); assertTrue(e.take(5).all { it is RepDone })
        assertEquals(2, (e[5] as Bells).count); assertEquals(1, (e[6] as Bells).count); assertIs<SetDone>(e[7])
        assertEquals(1, (ends(bench.copy(reps = 2))[0] as Bells).count)
        assertIs<SetDone>(ends(bench.copy(reps = 1)).single())
        val off = ends(bench, Settings(lastRepBells = false))
        assertTrue(off.take(7).all { it is RepDone }); assertIs<SetDone>(off[7])
    }

    @Test fun lastRepHasAClosingPart() {
        val r = rep(8, bench)
        assertEquals(6500, r.lengthMs)
        assertEquals(5000, r.events.last().atMs); assertIs<SetDone>(r.events.last().sound)
    }

    @Test fun version1NeverSpeaks() = counted.forEach { e ->
        assertTrue(setSections(e, Settings(cues = Cues.BOTH), clip).none { sec -> sec.events.any { it.sound is Spoken } }) }

    @Test fun endlessNeverCounts() {
        val s = setSections(bench.copy(endless = true), Settings(), clip).take(50).toList()
        assertTrue(s.all { sec -> sec.events.none { it.sound is Bells } })
        assertEquals(listOf(500, 10_000, 6000, 6000), s.take(4).map { it.lengthMs })
        assertEquals(sections(bench).take(2), s.take(2))   // the same countdown as in a counted set
    }

    @Test fun endlessLimit() {
        val s = sections(bench.copy(endless = true), Settings(endlessLimitMin = 15))
        assertEquals(2 + 150 + 1, s.size); assertEquals(1500, s.last().lengthMs); assertIs<SetDone>(s.last().events.single().sound)
        assertEquals(1000, setSections(bench.copy(endless = true), Settings(endlessLimitMin = null), clip).take(1000).count())
    }

    @Test fun noSignalIsEverLost() = counted.forEach { e ->
        for (p in Pitch.entries) for (b in Beat.entries) for (hold in listOf(e.hold, 0, 1)) {
            val changed = e.copy(hold = hold, lower = if (hold == 1) 1 else e.lower, lift = if (hold == 1) 1 else e.lift)
            sections(changed, Settings(pitch = p, beat = b)).drop(2).forEach { sec ->
                assertNoOverlap(sec)
                assertEquals(if (hold == 0) 2 else 3, turns(sec).size, e.name)
                assertEquals(1, sec.events.count { it.sound is RepDone || it.sound is Bells || it.sound is SetDone }, e.name)
            }
        }
    }

    private fun assertNoOverlap(sec: Section) {
        sec.events.zipWithNext().forEach { (a, b) -> assertTrue(a.atMs + a.sound.lengthMs(clip) <= b.atMs, "$a $b") }
        sec.events.forEach { assertTrue(it.atMs >= 0 && it.atMs + it.sound.lengthMs(clip) <= sec.lengthMs, "$it") }
    }

    @Test fun pullUpStartsWithTheLift() =
        assertEquals(listOf(0 to Move.LIFT, 1500 to Move.HOLD, 2000 to Move.LOWER), turns(rep(1, pullUp)).map { it.first to it.second })

    @Test fun squatHasNoHold() = assertEquals(listOf(0 to Move.LOWER, 2500 to Move.LIFT), turns(rep(1, squat)).map { it.first to it.second })

    @Test fun extraPushTime() {
        val e = bench.copy(extraLift = 1)
        assertEquals(listOf(6000, 6000, 6000, 6000, 6000, 6500, 6500, 7000), sections(e).drop(2).map { it.lengthMs })
        assertEquals(49_500, setMs(e)); assertEquals(48_000, setMs(bench))
        assertNull(setMs(bench.copy(endless = true)))
    }

    @Test fun countdown() {
        fun parts(sec: Int) = sections(bench, Settings(countdownSec = sec))[1].let { c ->
            c.events.filter { (it.sound as? Sound.Beat)?.quiet == true }.map { it.atMs } to c.events.filter { it.sound is CountIn }.map { it.atMs } }
        assertEquals((0..6000 step 1000).toList() to listOf(7000, 8000, 9000), parts(10))
        assertEquals(listOf(0, 1000) to listOf(2000, 3000, 4000), parts(5))
    }

    @Test fun preview() {
        val p = previewSection(bench, Settings(), clip)
        assertEquals(6500, p.lengthMs); assertEquals(500, p.events.first().atMs); assertEquals(1, p.events.count { it.sound is RepDone })
    }

    @Test fun withAVoice() {
        val said = sections(bench, voice).drop(2).flatMap { it.events }.mapNotNull { (it.sound as? Spoken)?.say }.filter { it !is Say.Cue }
        assertEquals((1..5).map { Say.Number(it) } + listOf(Say.TwoMore, Say.LastOne, Say.Done), said)
        assertEquals(listOf(Say.GetReady, Say.Number(3), Say.Number(2), Say.Number(1)), sections(bench, voice)[1].events.mapNotNull { (it.sound as? Spoken)?.say })
        assertTrue(sections(bench, voice).flatMap { it.events }.none { it.sound is Turn || it.sound is Bells })
        assertTrue(sections(bench, voice.copy(cues = Cues.VOICE)).drop(2).flatMap { it.events }.none { it.sound is Sound.Beat || it.sound is RepDone })
        sections(bench, voice).forEach(::assertNoOverlap)
        assertEquals(5750, rep(8, bench, voice).events.last().atMs)
    }

    @Test fun withVoiceALongWordStartsEarlier() {   // count phase 3500 to 4000
        val r = rep(7, pushUp, voice)
        assertEquals(3300, r.events.first { it.sound == Spoken(Say.LastOne) }.atMs)
        assertTrue(r.events.none { it.atMs in 3301..3999 })
    }
}
