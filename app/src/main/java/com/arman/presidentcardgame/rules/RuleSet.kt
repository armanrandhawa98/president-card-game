package com.arman.presidentcardgame.rules

import com.arman.presidentcardgame.models.*

/**
 * Interface for implementing different rule sets in President.
 * Uses Strategy pattern to allow different game variants.
 */
interface RuleSet {
    
    /**
     * Validates if a combo can be played given the current game state.
     */
    fun canPlayCombo(
        combo: Combo,
        currentTrick: TrickState,
        gameState: GameState
    ): PlayValidationResult

    /**
     * Checks if playing a combo would trigger a burn (clear the pile).
     */
    fun isBurnPlay(
        combo: Combo,
        currentTrick: TrickState,
        gameState: GameState
    ): Boolean

    /**
     * Determines who wins a trick given all plays.
     */
    fun determineTrickWinner(
        trick: TrickState,
        gameState: GameState
    ): String?

    /**
     * Calculates points for a player when round ends (if points mode enabled).
     */
    fun calculateRoundPoints(
        player: PlayerState,
        gameState: GameState
    ): Int

    /**
     * Validates if a player can pass in the current situation.
     */
    fun canPass(
        playerId: String,
        currentTrick: TrickState,
        gameState: GameState
    ): Boolean

    /**
     * Gets all valid combos a player can make from their current hand.
     */
    fun getValidCombos(
        player: PlayerState,
        currentTrick: TrickState,
        gameState: GameState
    ): List<Combo>
}

/**
 * Result of validating a combo play.
 */
data class PlayValidationResult(
    val isValid: Boolean,
    val reason: String = "",
    val isBurn: Boolean = false
) {
    companion object {
        fun valid(isBurn: Boolean = false): PlayValidationResult =
            PlayValidationResult(true, "", isBurn)
        
        fun invalid(reason: String): PlayValidationResult =
            PlayValidationResult(false, reason)
    }
}