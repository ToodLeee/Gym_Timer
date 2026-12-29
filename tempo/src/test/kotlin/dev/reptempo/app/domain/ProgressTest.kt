package dev.reptempo.app.domain

import dev.reptempo.app.counted
import kotlin.test.*

class ProgressTest {
    private val bench = counted.first()
    private val s = Settings()
    private fun inRep(rep: Int, ms: Int) = 10_500 + (rep - 1) * 6000 + ms

    @Test fun middleOfARep() {
        val p = progressAt(bench, s, inRep(3, 1500))
        assertEquals(Stage.LOWER, p.stage); assertEquals(1000, p.leftMs); assertEquals(Stage.HOLD, p.next); assertEquals(3, p.rep)
        assertEquals(0.4f, p.height, 0.001f); assertEquals(1500, p.repMs)
    }
    @Test fun countdownAndLeadIn() {
        assertEquals(Stage.LEAD_IN, progressAt(bench, s, 0).stage)
        val p = progressAt(bench, s, 3500)
        assertEquals(Stage.COUNTDOWN, p.stage); assertEquals(7000, p.leftMs); assertEquals(Stage.LOWER, p.next); assertNull(p.rep)
    }
    @Test fun endOfTheSet() {
        assertEquals(Stage.ENDED, progressAt(bench, s, inRep(8, 4999)).next)
        assertEquals(Stage.ENDED, progressAt(bench, s, inRep(8, 5000)).stage)
        assertEquals(Stage.ENDED, progressAt(bench, s, 1_000_000).stage)
    }
    @Test fun endless() {
        val e = bench.copy(endless = true)
        val p = progressAt(e, s, inRep(2, 2600))
        assertEquals(Stage.HOLD, p.stage); assertNull(p.rep)
        assertEquals(Stage.ENDED, progressAt(e, s.copy(endlessLimitMin = 15), 10_500 + 900_000).stage)
        assertNotEquals(Stage.ENDED, progressAt(e, s.copy(endlessLimitMin = 15), 10_500 + 899_999).stage)   // the limit counts from the first rep
        for (ms in listOf(0, 3500, 10_499)) assertEquals(progressAt(bench, s, ms), progressAt(e, s, ms))
    }
    @Test fun finishedReps() {
        assertEquals(0, repsDone(bench, s, 4000)); assertEquals(0, repsDone(bench, s, inRep(1, 4900)))
        assertEquals(1, repsDone(bench, s, inRep(1, 5100))); assertEquals(1, repsDone(bench, s, inRep(2, 100)))
        assertEquals(8, repsDone(bench, s, inRep(8, 5200)))
    }

    /** The picture and the sound come from the same phases: every signal lies exactly where the stage changes. */
    @Test fun pictureMatchesTheSound() = counted.map { it.copy(extraLift = 1) }.forEach { e ->
        var start = 0
        setSections(e, s) { 0 }.forEachIndexed { i, sec ->
            if (i >= 2) sec.events.filter { it.sound is Sound.Turn }.forEach {
                val p = progressAt(e, s, start + it.atMs)
                assertEquals((it.sound as Sound.Turn).move.name, p.stage.name, e.name)
                assertNotEquals(p.stage, progressAt(e, s, start + it.atMs - 1).stage, e.name)
            }
            start += sec.lengthMs
        }
    }
}
