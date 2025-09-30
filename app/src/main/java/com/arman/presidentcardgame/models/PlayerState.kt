package com.arman.presidentcardgame.models

import kotlinx.serialization.Serializable

/**
 * Represents a player's title/role in the President game.
 */
@Serializable
enum class PlayerTitle(val displayName: String, val cardTradeCount: Int, val emoji: String) {
    PRESIDENT("President", 2, "👑"),
    VICE_PRESIDENT("Vice President", 1, "🥈"),
    NEUTRAL("Neutral", 0, "😐"),
    VICE_ASS("Vice Ass", 1, "💩"),
    ASS("Ass", 2, "🤮");

    companion object {
        /**
         * Gets the title based on finish position (0-based: 0 = first place).
         * For 4 players: President, Vice President, Vice Ass, Ass
         * For 5-6 players: President, Vice President, Neutral(s), Vice Ass, Ass
         */
        fun fromFinishPosition(position: Int, totalPlayers: Int): PlayerTitle {
            return when (totalPlayers) {
                4 -> when (position) {
                    0 -> PRESIDENT
                    1 -> VICE_PRESIDENT
                    2 -> VICE_ASS
                    3 -> ASS
                    else -> NEUTRAL
                }
                5, 6 -> when (position) {
                    0 -> PRESIDENT
                    1 -> VICE_PRESIDENT
                    totalPlayers - 2 -> VICE_ASS
                    totalPlayers - 1 -> ASS
                    else -> NEUTRAL // Middle positions are Neutral
                }
                else -> when (position) {
                    0 -> PRESIDENT
                    totalPlayers - 1 -> ASS
                    else -> NEUTRAL
                }
            }
        }
    }
}

/**
 * Represents the current state of a player in the game.
 */
@Serializable
data class PlayerState(
    val id: String,
    val name: String,
    val isHuman: Boolean = false,
    val hand: List<Card> = emptyList(),
    val jokers: List<Joker> = emptyList(),
    val hasFinished: Boolean = false,
    val finishPosition: Int? = null,
    val title: PlayerTitle = PlayerTitle.NEUTRAL,
    val score: Int = 0,
    val roundScore: Int = 0,
    val points: Int = 0 // For points mode
) {
    /**
     * Get the total number of cards in hand (including jokers)
     */
    val totalCards: Int
        get() = hand.size + jokers.size

    /**
     * Check if the player has no cards left
     */
    val isEmpty: Boolean
        get() = hand.isEmpty() && jokers.isEmpty()

    /**
     * Create a new PlayerState with cards removed from hand
     */
    fun withCardsRemoved(cards: List<Card>, jokersToRemove: List<Joker> = emptyList()): PlayerState {
        val newHand = hand.toMutableList()
        val newJokers = jokers.toMutableList()
        
        cards.forEach { card ->
            newHand.remove(card)
        }
        
        jokersToRemove.forEach { joker ->
            newJokers.remove(joker)
        }
        
        return copy(hand = newHand, jokers = newJokers)
    }

    /**
     * Create a new PlayerState with cards added to hand
     */
    fun withCardsAdded(cards: List<Card>): PlayerState {
        return copy(hand = hand + cards)
    }

    /**
     * Create a new PlayerState with updated title
     */
    fun withTitle(newTitle: PlayerTitle): PlayerState {
        return copy(title = newTitle)
    }

    /**
     * Create a new PlayerState marked as finished
     */
    fun withFinished(position: Int): PlayerState {
        return copy(hasFinished = true, finishPosition = position)
    }
}