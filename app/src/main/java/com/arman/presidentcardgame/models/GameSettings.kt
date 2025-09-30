package com.arman.presidentcardgame.models

import kotlinx.serialization.Serializable

/**
 * Data class representing game settings for the President card game.
 */
@Serializable
data class GameSettings(
    val allowRuns: Boolean = true,
    val burns: Boolean = true,
    val jokersEnabled: Boolean = true,
    val pointsMode: Boolean = false,
    val turboMode: Boolean = false
) {
    companion object {
        /**
         * Default settings for the game.
         */
        val DEFAULT = GameSettings()
    }
}