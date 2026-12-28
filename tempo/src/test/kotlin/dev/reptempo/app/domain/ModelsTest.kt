package dev.reptempo.app.domain

import kotlinx.serialization.json.Json
import kotlin.test.*

class ModelsTest {
    private val bench = catalog.first()

    @Test fun emptyJsonIsTheDefault() = assertEquals(Settings(), Json.decodeFromString<Settings>("{}"))
    @Test fun searchFindsEveryNameOfAnExercise() {
        fun found(text: String) = catalog.filter { it.isFoundBy(text) }.map { it.id }
        assertEquals(listOf("pull-up"), found("chin-up")); assertEquals(listOf("triceps-extension"), found(" Skull ")); assertEquals(listOf("machine-row"), found("chest-supported"))
        assertEquals(40, found("").size); assertEquals(emptyList(), found("xyz"))
    }
    @Test fun oneProblemEach() {
        listOf(bench.copy(lower = 0), bench.copy(lift = 21), bench.copy(reps = 31), bench.copy(name = " "), bench.copy(name = "x".repeat(41)))
            .forEach { assertEquals(1, problems(it).size, "$it") }
        assertEquals(emptyList(), problems(bench.copy(hold = 0)))
    }
}
