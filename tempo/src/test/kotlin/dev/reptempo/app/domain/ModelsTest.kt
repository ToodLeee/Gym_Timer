package dev.reptempo.app.domain

import kotlinx.serialization.json.Json
import kotlin.test.*

class ModelsTest {
    private val bench = catalog.first()

    @Test fun emptyJsonIsTheDefault() = assertEquals(Settings(), Json.decodeFromString<Settings>("{}"))
    @Test fun repsComeFromSettingsUntilSet() {
        assertEquals(8, bench.repsIn(Settings())); assertEquals(12, bench.repsIn(Settings(newReps = 12)))
        assertEquals(5, bench.copy(reps = 5).repsIn(Settings(newReps = 12)))
    }
    @Test fun oneProblemEach() {
        listOf(bench.copy(lower = 0), bench.copy(lift = 21), bench.copy(reps = 31), bench.copy(name = " "), bench.copy(name = "x".repeat(41)))
            .forEach { assertEquals(1, problems(it).size, "$it") }
        assertEquals(emptyList(), problems(bench.copy(hold = 0)))
    }
}
