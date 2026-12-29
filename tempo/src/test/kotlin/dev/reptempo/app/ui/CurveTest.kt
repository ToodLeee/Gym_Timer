package dev.reptempo.app.ui

import dev.reptempo.app.domain.*
import dev.reptempo.app.ui.timers.curve
import kotlin.test.*

class CurveTest {
    /** The curve of the timer is the one of the running set, with a hold of 0 added. */
    @Test fun matchesTheSet() = catalog.forEach { e ->
        assertEquals(e.phases().map { listOf(it.lengthMs / 500, it.from, it.to) }, e.curve().filter { it.length > 0 }.map { listOf(it.length, it.from, it.to) }, e.name)
        assertEquals(4, e.curve().size)
    }
}
