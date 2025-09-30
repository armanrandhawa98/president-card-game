package com.arman.presidentcardgame.models

import kotlinx.serialization.Serializable

/**
 * Represents a playing card in the President card game.
 */
@Serializable
data class Card(
    val rank: Rank,
    val suit: Suit
) : Comparable<Card> {

    /**
     * Returns a string representation of the card (e.g., "A♠", "2♥").
     */
    override fun toString(): String = "${rank.displayName}${suit.symbol}"

    /**
     * Compares cards by rank for sorting purposes.
     * Higher rank value means higher card.
     */
    override fun compareTo(other: Card): Int = rank.value.compareTo(other.rank.value)

    companion object {
        /**
         * Creates a standard 52-card deck without jokers.
         */
        fun createStandardDeck(): List<Card> {
            return Suit.values().flatMap { suit ->
                Rank.values().filter { it != Rank.JOKER }.map { rank ->
                    Card(rank, suit)
                }
            }
        }

        /**
         * Creates multiple standard decks.
         */
        fun createMultipleDecks(deckCount: Int): List<Card> {
            return (1..deckCount).flatMap { createStandardDeck() }
        }
        
        /**
         * Converts a Joker to a Card for unified handling.
         */
        fun fromJoker(joker: Joker): Card {
            val suit = if (joker.isRed) Suit.HEARTS else Suit.SPADES
            return Card(Rank.JOKER, suit)
        }
    }
}

/**
 * Represents a joker card in the President card game.
 */
@Serializable
data class Joker(
    val isRed: Boolean = false
) {
    override fun toString(): String = if (isRed) "🃏R" else "🃏B"

    companion object {
        fun createJokers(): List<Joker> = listOf(Joker(false), Joker(true))
    }
}