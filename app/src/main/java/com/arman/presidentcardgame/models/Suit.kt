package com.arman.presidentcardgame.models

import kotlinx.serialization.Serializable

/**
 * Represents the suit of a playing card.
 */
@Serializable
enum class Suit(val symbol: String, val color: CardColor) {
    SPADES("♠", CardColor.BLACK),
    HEARTS("♥", CardColor.RED),
    DIAMONDS("♦", CardColor.RED),
    CLUBS("♣", CardColor.BLACK)
}

/**
 * Represents the color of a playing card.
 */
@Serializable
enum class CardColor {
    RED, BLACK
}