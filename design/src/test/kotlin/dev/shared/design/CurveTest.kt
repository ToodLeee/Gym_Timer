package dev.shared.design

import kotlin.test.*

class CurveTest {
    private val parts = listOf(5 to 1..20, 2 to 0..20, 3 to 1..20, 2 to 1..20).mapIndexed { i, (n, range) -> CurvePart(i, n, range, 0f, 1f) }

    @Test fun aPointMovesOnlyItsOwnPart() { assertEquals(7, dragged(parts, 0, 5, 2, 14)); assertEquals(1, dragged(parts, 1, 2, -1, 14)) }
    @Test fun nothingBelowTheShortestTime() { assertEquals(1, dragged(parts, 0, 5, -9, 14)); assertEquals(0, dragged(parts, 1, 2, -9, 14)) }
    @Test fun nothingBeyondTheEdge() = assertEquals(7, dragged(parts, 0, 5, 9, 14))
    @Test fun thereIsAlwaysRoomToDrag() = (4..80).forEach { assertTrue(curveSteps(it) >= it + 6) }
    @Test fun nothingBeyondTheLongestTime() = assertEquals(20, dragged(parts, 0, 19, 5, 40))
}
