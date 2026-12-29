package dev.reptempo.app.domain

import kotlin.test.*

class CatalogTest {
    @Test fun fortyExercises() {
        assertEquals(40, catalog.size); assertEquals(40, catalog.map { it.id }.toSet().size); assertEquals(40, catalog.map { it.name }.toSet().size)
        assertEquals(listOf(8, 5, 7, 13, 4, 3, 0), Group.entries.map { g -> catalog.count { it.group == g } })
    }
    @Test fun everyRepLastsFourToSevenSeconds() = catalog.forEach { assertTrue(it.repMs in 4000..7000, it.name) }
    @Test fun loweringIsNeverFasterThanLifting() = catalog.forEach { assertTrue(it.lower >= it.lift, it.name) }
    @Test fun allRunUntilYouStop() = assertTrue(catalog.all { it.endless })
    @Test fun allCatalogExercisesCanBeSaved() = catalog.forEach { assertEquals(emptyList(), problems(it), it.name) }

    @Test fun benchPress() {
        val b = catalog.first { it.id == "bench-press" }
        assertEquals(listOf(5, 2, 3, 2), listOf(b.lower, b.hold, b.lift, b.count))
        assertEquals(listOf(Word.DOWN, Word.REST, Word.PRESS), listOf(b.lowerWord, b.holdWord, b.liftWord))
        assertEquals(FirstMove.LOWER, b.firstMove); assertEquals(6000, b.repMs)
    }

    @Test fun exercisesThatBeginWithTheLift() {
        val pullUp = catalog.first { it.id == "pull-up" }
        assertEquals(FirstMove.LIFT, pullUp.firstMove)
        assertEquals(listOf(5, 1, 3, 1), listOf(pullUp.lower, pullUp.hold, pullUp.lift, pullUp.count))
        assertEquals(3, catalog.first { it.id == "deadlift" }.count)
    }

    /** Seconds per rep from the tables in docs/tempo-design.md, in their order. */
    @Test fun everyRepIsAsLongAsInTheDesign() = assertEquals(
        listOf(6.0, 6.0, 5.0, 5.0, 5.0, 4.0, 5.0, 5.5, 4.5, 5.0, 4.5, 4.0, 4.5, 5.0, 5.0, 5.0, 4.0, 4.5, 5.0, 4.5,
            5.0, 5.5, 5.0, 5.0, 4.0, 6.0, 5.5, 4.5, 5.0, 5.0, 7.0, 5.0, 5.5, 4.5, 5.0, 4.0, 4.5, 4.5, 5.0, 4.5),
        catalog.map { it.repMs / 1000.0 })
}
