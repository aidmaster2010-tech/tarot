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
        assertEquals(22, TarotDeck.imageFileNames.size)
        assertTrue(TarotDeck.majorArcana.all { it.imageUrl.startsWith("https://commons.wikimedia.org/wiki/Special:FilePath/") })
    }

    @Test
    fun offlineInterpretationUsesQuestionPositionOrientationAndMeaning() {
        val cards = TarotDeck.majorArcana.take(3).mapIndexed { index, card ->
            DrawnCard(card, isReversed = index == 1, position = TarotDeck.positions[index])
        }

        val interpretation = OfflineTarotInterpreter.interpret("Что важно сейчас?", cards)

        assertTrue(interpretation.contains("Что важно сейчас?"))
        assertTrue(interpretation.contains("Прошлое"))
        assertTrue(interpretation.contains("Маг» в перевёрнутом положении"))
        assertTrue(interpretation.contains(TarotDeck.majorArcana[1].reversed))
        assertTrue(interpretation.contains("Будущее"))
        assertEquals(3, interpretation.count { it == '.' })
    }
}
