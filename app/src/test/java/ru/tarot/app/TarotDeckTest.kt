package ru.tarot.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TarotDeckTest {
    @Test
    fun majorArcanaContainsTwentyTwoUniqueCardsAndThreePositions() {
        assertEquals(22, TarotDeck.majorArcana.size)
        assertEquals(22, TarotDeck.majorArcana.map { it.name }.distinct().size)
        assertEquals(3, TarotDeck.positions.size)
        assertTrue(TarotDeck.majorArcana.all { it.upright.isNotBlank() && it.reversed.isNotBlank() })
    }
}
