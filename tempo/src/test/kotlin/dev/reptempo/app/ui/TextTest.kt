package dev.reptempo.app.ui

import dev.reptempo.app.counted
import dev.reptempo.app.domain.*
import kotlin.test.*

class TextTest {
    private val s = Settings()
    private fun e(id: String) = counted.first { it.id == id }
    private val bench = e("bench-press")

    @Test fun summaries() {
        assertEquals("Down in 2.5 s, rest for 1 s, press in 1.5 s. Eight reps take 48 s.", summary(bench))
        assertEquals("Down in 2.5 s, drive in 1.5 s. Eight reps take 40 s.", summary(e("back-squat")))
        assertEquals("Pull in 1.5 s, hold for 0.5 s, down in 2.5 s. One rep takes 5 s, until you stop.", summary(e("pull-up").copy(endless = true)))
        assertTrue(summary(bench.copy(reps = 1)).endsWith("One rep takes 6 s.")); assertTrue(summary(bench.copy(reps = 20)).endsWith("20 reps take 2 min."))
    }
    @Test fun neverInIn() {
        assertTrue(summary(e("pallof-press")).startsWith("Push in 1 s, hold for 2 s, inward in 1 s."))
        assertEquals("Inward in 2 s", runText(e("pallof-press"), s, 500 + 10_000 + 1000).below)
    }
    @Test fun namesWhileTyping() {
        assertEquals("Leg press", nameToSave(" Leg press ", "Leg day"))
        // Cleared with backspace: not "L", the last letter that was left.
        assertEquals("Leg day", nameToSave("  ", "Leg day"))
    }
    @Test fun lines() {
        assertEquals("down 2.5 · rest 1 · press 1.5", cueLine(bench)); assertEquals(listOf("8 reps", "6 s per rep", "48 s"), facts(bench))
        assertEquals(listOf("Endless", "6 s per rep"), facts(bench.copy(endless = true))); assertEquals("1 min 12.5 s", duration(72_500))
    }
    @Test fun countdown() = assertEquals(RunText("Get ready", "7", "Then: down", "8 reps · 48 s"), runText(bench, s, 3500))
    @Test fun running() {
        assertEquals(RunText(null, "Down", "Rest in 1 s", "Rep 3 of 8"), runText(bench, s, 10_500 + 12_000 + 1500))
        assertEquals("Drive in 0.5 s", runText(e("back-squat"), s, 10_500 + 2000).below)
        assertEquals("Done in 0.5 s", runText(bench, s, 10_500 + 42_000 + 4900).below)
        assertEquals(RunText(null, "Done", null, "Rep 8 of 8"), runText(bench, s, 10_500 + 42_000 + 5000))
    }
    @Test fun endless() = assertEquals("Endless", runText(bench.copy(endless = true), s, 500 + 7000).repLine)

    /** Every moment of every exercise has a text. */
    @Test fun neverFails() = counted.forEach { e -> for (endless in listOf(true, false)) for (ms in 0..70_000 step 250) runText(e.copy(endless = endless), s, ms) }
}
