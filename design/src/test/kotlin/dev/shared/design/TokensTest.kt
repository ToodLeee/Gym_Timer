package dev.shared.design

import kotlin.test.*

class TokensTest {
    @Test fun contrastOfBlackAndWhite() = assertEquals(21.0, contrast(0xFFFFFFFF, 0xFF000000), 0.01)

    @Test fun everythingCanBeRead() = Design.entries.forEach { design ->
        val t = tokensFor(design)
        val pairs = listOf(t.text to t.background, t.text to t.card, t.quietText to t.background, t.quietText to t.card,
            t.group1 to t.card, t.group2 to t.card, t.group3 to t.card, t.danger to t.background, t.onMain to t.main,
            t.activeText to t.activeBackground, t.activeQuiet to t.activeBackground, t.onAction to t.action) + t.onPhases.zip(t.phases) + t.phases.take(3).map { it to t.card }
        pairs.forEachIndexed { i, (a, b) -> assertTrue(contrast(a, b) >= 4.5, "$design pair $i: ${contrast(a, b)}") }
    }
}
