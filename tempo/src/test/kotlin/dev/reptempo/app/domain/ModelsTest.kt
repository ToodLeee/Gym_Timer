package dev.reptempo.app.domain

import kotlinx.serialization.json.Json
import kotlin.test.*

class ModelsTest {
    private val bench = catalog.first()

    @Test fun theCounterFirstTurnsCountingOn() {
        val e = bench.stepReps(1); assertFalse(e.endless); assertEquals(8, e.reps)
        assertEquals(9, e.stepReps(1).reps); assertEquals(1, e.copy(reps = 1).stepReps(-1).reps); assertEquals(30, e.copy(reps = 30).stepReps(1).reps)
    }
    @Test fun orderAndTimes() = catalog.forEach { e ->
        assertEquals(e.phases().map { it.stage }, e.order.filter { e.time(it) > 0 }, e.name)
        e.order.forEach { assertEquals(7, e.with(it, 7).time(it)); assertEquals(e, e.with(it, e.time(it))) }
    }

    @Test fun emptyJsonIsTheDefault() = assertEquals(Settings(), Json.decodeFromString<Settings>("{}"))
    @Test fun searchFindsEveryNameOfAnExercise() {
        fun found(text: String) = catalog.filter { it.isFoundBy(text) }.map { it.id }
        assertEquals(listOf("pull-up"), found("chin-up")); assertEquals(listOf("triceps-extension"), found(" Skull ")); assertEquals(listOf("machine-row"), found("chest-supported"))
        for (text in listOf("pull up", "pullup", "Pull-Up", "chin up")) assertEquals(listOf("pull-up"), found(text), text)
        assertEquals(listOf("one-arm-row"), found("one arm"))
        assertEquals(40, found("").size); assertEquals(emptyList(), found("xyz"))
    }
    @Test fun oneProblemEach() {
        listOf(bench.copy(lower = 0), bench.copy(lift = 21), bench.copy(reps = 31), bench.copy(name = " "), bench.copy(name = "x".repeat(41)))
            .forEach { assertEquals(1, problems(it).size, "$it") }
        assertEquals(emptyList(), problems(bench.copy(hold = 0)))
    }
}
