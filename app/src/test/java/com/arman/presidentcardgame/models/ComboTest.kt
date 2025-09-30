package com.arman.presidentcardgame.models

import org.junit.jupiter.api.Test
import org.junit.jupiter.api.Assertions.*

/**
 * Unit tests for Combo model and validation.
 */
class ComboTest {

    @Test
    fun `single card should create valid combo`() {
        val card = Card(Rank.SEVEN, Suit.HEARTS)
        val combo = Combo.fromCards(listOf(card))

        assertNotNull(combo)
        assertEquals(ComboType.SINGLE, combo!!.type)
        assertEquals(Rank.SEVEN, combo.rank)
        assertEquals(1, combo.totalCards)
    }

    @Test
    fun `pair should create valid combo`() {
        val cards = listOf(
            Card(Rank.SEVEN, Suit.HEARTS),
            Card(Rank.SEVEN, Suit.SPADES)
        )
        val combo = Combo.fromCards(cards)

        assertNotNull(combo)
        assertEquals(ComboType.PAIR, combo!!.type)
        assertEquals(Rank.SEVEN, combo.rank)
        assertEquals(2, combo.totalCards)
    }

    @Test
    fun `triple should create valid combo`() {
        val cards = listOf(
            Card(Rank.SEVEN, Suit.HEARTS),
            Card(Rank.SEVEN, Suit.SPADES),
            Card(Rank.SEVEN, Suit.DIAMONDS)
        )
        val combo = Combo.fromCards(cards)

        assertNotNull(combo)
        assertEquals(ComboType.TRIPLE, combo!!.type)
        assertEquals(Rank.SEVEN, combo.rank)
        assertEquals(3, combo.totalCards)
    }

    @Test
    fun `quad should create valid combo`() {
        val cards = listOf(
            Card(Rank.SEVEN, Suit.HEARTS),
            Card(Rank.SEVEN, Suit.SPADES),
            Card(Rank.SEVEN, Suit.DIAMONDS),
            Card(Rank.SEVEN, Suit.CLUBS)
        )
        val combo = Combo.fromCards(cards)

        assertNotNull(combo)
        assertEquals(ComboType.QUAD, combo!!.type)
        assertEquals(Rank.SEVEN, combo.rank)
        assertEquals(4, combo.totalCards)
    }

    @Test
    fun `run should create valid combo`() {
        val cards = listOf(
            Card(Rank.FIVE, Suit.HEARTS),
            Card(Rank.SIX, Suit.SPADES),
            Card(Rank.SEVEN, Suit.DIAMONDS)
        )
        val combo = Combo.fromCards(cards)

        assertNotNull(combo)
        assertEquals(ComboType.RUN, combo!!.type)
        assertEquals(Rank.FIVE, combo.rank) // Lowest card in run
        assertEquals(3, combo.totalCards)
    }

    @Test
    fun `mixed ranks should not create valid pair`() {
        val cards = listOf(
            Card(Rank.SEVEN, Suit.HEARTS),
            Card(Rank.EIGHT, Suit.SPADES)
        )
        val combo = Combo.fromCards(cards)

        assertNull(combo)
    }

    @Test
    fun `higher combo should beat lower combo`() {
        val lowerCards = listOf(Card(Rank.SEVEN, Suit.HEARTS))
        val higherCards = listOf(Card(Rank.EIGHT, Suit.SPADES))
        
        val lowerCombo = Combo.fromCards(lowerCards)!!
        val higherCombo = Combo.fromCards(higherCards)!!

        assertTrue(higherCombo.canBeat(lowerCombo))
        assertFalse(lowerCombo.canBeat(higherCombo))
    }

    @Test
    fun `combo with joker should be valid`() {
        val cards = listOf(Card(Rank.SEVEN, Suit.HEARTS))
        val jokers = listOf(Joker())
        val combo = Combo.fromCards(cards, jokers)

        assertNotNull(combo)
        assertEquals(ComboType.PAIR, combo!!.type)
        assertEquals(2, combo.totalCards)
    }
}