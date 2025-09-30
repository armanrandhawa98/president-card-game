package com.arman.presidentcardgame.models

import kotlinx.serialization.Serializable

/**
 * Configuration options for the President game.
 */
@Serializable
data class GameConfig(
    val allowRuns: Boolean = true,
    val burns: Boolean = true,
    val jokersEnabled: Boolean = true,
    val noPassingRule: Boolean = false, // If true, players cannot pass on first turn of trick
    val pointsMode: Boolean = false,
    val turbo: Boolean = false, // Faster gameplay with reduced thinking time
    val deckCount: Int = 1, // Number of standard decks to use
    val maxPlayers: Int = 6,
    val minPlayers: Int = 3
) {
    companion object {
        /**
         * Default classic President rules.
         */
        fun classic(): GameConfig = GameConfig(
            allowRuns = false,
            burns = false,
            jokersEnabled = false,
            noPassingRule = false,
            pointsMode = false,
            turbo = false
        )

        /**
         * Modern variant with all features enabled.
         */
        fun modern(): GameConfig = GameConfig(
            allowRuns = true,
            burns = true,
            jokersEnabled = true,
            noPassingRule = false,
            pointsMode = false,
            turbo = false
        )
    }
}