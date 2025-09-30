package com.arman.presidentcardgame.models

import kotlinx.serialization.Serializable

/**
 * Represents the rank of a playing card with ordering for President game.
 * In President, the typical order is: 3, 4, 5, 6, 7, 8, 9, 10, J, Q, K, A, 2, Joker
 * Where Joker is the highest card, 2 is second highest, and 3 is the lowest.
 */
@Serializable
enum class Rank(val value: Int, val displayName: String) {
    THREE(3, "3"),
    FOUR(4, "4"),
    FIVE(5, "5"),
    SIX(6, "6"),
    SEVEN(7, "7"),
    EIGHT(8, "8"),
    NINE(9, "9"),
    TEN(10, "10"),
    JACK(11, "J"),
    QUEEN(12, "Q"),
    KING(13, "K"),
    ACE(14, "A"),
    TWO(15, "2"), // Second highest in President
    JOKER(16, "🃏"); // Highest in President (auto-bomb)

    companion object {
        /**
         * Get all ranks in ascending order (lowest to highest).
         */
        fun getAllRanksAscending(): List<Rank> = values().toList()

        /**
         * Get all ranks in descending order (highest to lowest).
         */
        fun getAllRanksDescending(): List<Rank> = values().reversed()
    }
}