package com.arman.presidentcardgame.ai

import com.arman.presidentcardgame.models.*
import com.arman.presidentcardgame.rules.RuleSet
import com.arman.presidentcardgame.rules.ClassicRuleSet
import javax.inject.Inject
import javax.inject.Singleton

/**
 * AI difficulty levels for bot players.
 */
enum class AIDifficulty {
    EASY,    // Random but valid plays
    MEDIUM,  // Basic strategy
    HARD     // Advanced strategy with card counting
}

/**
 * Service for handling AI player decisions and moves.
 */
@Singleton
class AIPlayerService @Inject constructor(
    private val ruleSet: RuleSet
) {
    
    /**
     * Determines the best move for an AI player.
     */
    fun getBestMove(
        player: PlayerState,
        gameState: GameState,
        difficulty: AIDifficulty = AIDifficulty.MEDIUM
    ): AIMove {
        return when {
            // Handle 3♠ opening rule
            gameState.mustPlayThreeOfSpades(player.id) -> handleThreeOfSpadesOpening(player, gameState)
            
            // Handle regular gameplay
            else -> when (difficulty) {
                AIDifficulty.EASY -> getRandomMove(player, gameState)
                AIDifficulty.MEDIUM -> getMediumMove(player, gameState)
                AIDifficulty.HARD -> getHardMove(player, gameState)
            }
        }
    }
    
    /**
     * Handles the opening move when the AI must play 3♠.
     * Tries to find the best combo that includes 3♠.
     */
    private fun handleThreeOfSpadesOpening(
        player: PlayerState,
        gameState: GameState
    ): AIMove {
        val threeOfSpades = player.hand.find { 
            it.rank == Rank.THREE && it.suit == Suit.SPADES 
        } ?: return AIMove.pass() // Shouldn't happen
        
        // Get all valid combos that include 3♠
        val validCombos = ruleSet.getValidCombos(player, gameState.currentTrick, gameState)
            .filter { combo -> 
                combo.cards.contains(threeOfSpades)
            }
        
        if (validCombos.isEmpty()) {
            // Play just the 3♠ as a single
            val singleCombo = Combo.fromCards(listOf(threeOfSpades), emptyList())
            return if (singleCombo != null) {
                AIMove.play(singleCombo, "Opening with 3♠")
            } else {
                AIMove.pass()
            }
        }
        
        // Choose the best combo with 3♠
        val bestCombo = chooseBestOpeningCombo(validCombos, player)
        return AIMove.play(bestCombo, "Strategic opening with 3♠")
    }
    
    /**
     * Chooses the best opening combo that includes 3♠.
     * Priority: Pairs > Triples > Runs > Singles
     */
    private fun chooseBestOpeningCombo(
        validCombos: List<Combo>,
        player: PlayerState
    ): Combo {
        // Prioritize by combo type (better to get rid of more cards)
        val priorities = listOf(
            ComboType.TRIPLE,  // Best: get rid of 3 cards
            ComboType.PAIR,    // Good: get rid of 2 cards
            ComboType.RUN,     // Decent: usually 3+ cards
            ComboType.SINGLE   // Last resort
        )
        
        for (comboType in priorities) {
            val combosOfType = validCombos.filter { it.type == comboType }
            if (combosOfType.isNotEmpty()) {
                // For same type, choose the one with lowest rank to save higher cards
                return combosOfType.minByOrNull { it.rank.value } ?: combosOfType.first()
            }
        }
        
        return validCombos.first()
    }
    
    /**
     * Random valid move selection for easy difficulty.
     */
    private fun getRandomMove(
        player: PlayerState,
        gameState: GameState
    ): AIMove {
        val validCombos = ruleSet.getValidCombos(player, gameState.currentTrick, gameState)
        
        if (validCombos.isEmpty()) {
            return AIMove.pass("No valid moves")
        }
        
        // Check for Jokers (auto-bombs) - even easy AI should use them strategically
        val jokerCombos = validCombos.filter { combo ->
            combo.cards.any { it.rank == Rank.JOKER }
        }
        
        if (jokerCombos.isNotEmpty() && Math.random() < 0.8) {
            // 80% chance to use Joker if available
            val jokerCombo = jokerCombos.random()
            return AIMove.play(jokerCombo, "Playing Joker auto-bomb")
        }
        
        return if (Math.random() < 0.3) {
            AIMove.pass("Random pass")
        } else {
            val randomCombo = validCombos.random()
            AIMove.play(randomCombo, "Random play")
        }
    }
    
    /**
     * Basic strategy for medium difficulty.
     */
    private fun getMediumMove(
        player: PlayerState,
        gameState: GameState
    ): AIMove {
        val validCombos = ruleSet.getValidCombos(player, gameState.currentTrick, gameState)
        
        if (validCombos.isEmpty()) {
            return AIMove.pass("No valid plays")
        }
        
        // Check for Jokers (auto-bombs) - prioritize using them strategically
        val jokerCombos = validCombos.filter { combo ->
            combo.cards.any { it.rank == Rank.JOKER }
        }
        
        // Use Jokers more strategically than easy AI
        if (jokerCombos.isNotEmpty()) {
            val currentTrick = gameState.currentTrick
            val currentHighest = currentTrick.currentHighestCombo
            
            // Use Joker if trick is competitive or we're trying to go out
            if (currentHighest != null && 
                (currentHighest.rank.value >= 12 || player.hand.size <= 3)) {
                val jokerCombo = jokerCombos.minByOrNull { it.cards.size } ?: jokerCombos.first()
                return AIMove.play(jokerCombo, "Strategic Joker auto-bomb")
            }
        }
        
        val currentTrick = gameState.currentTrick
        val currentHighest = currentTrick.currentHighestCombo
        
        return when {
            // If first play of trick, play lowest combo to test waters
            currentHighest == null -> {
                val bestCombo = validCombos.minWith(compareBy<Combo> { it.totalCards }.thenBy { it.rank.value })
                AIMove.play(bestCombo, "Leading with low cards")
            }
            
            // If current trick has potential for runs, prioritize continuing them
            else -> {
                // Check if we can continue a potential run sequence
                val runContinuationCombos = findRunContinuationCombos(validCombos, currentTrick)
                
                if (runContinuationCombos.isNotEmpty()) {
                    // Prioritize continuing runs - this creates more strategic gameplay
                    val bestRunCombo = runContinuationCombos.minByOrNull { it.rank.value }
                    if (bestRunCombo != null) {
                        return AIMove.play(bestRunCombo, "Continuing run sequence")
                    }
                }
                
                // If can beat easily with low card, do it
                val lowBeatCombos = validCombos.filter { 
                    it.rank.value <= currentHighest.rank.value + 2 
                }
                
                if (lowBeatCombos.isNotEmpty()) {
                    // Prefer using fewer cards first, then lower rank
                    val bestCombo = lowBeatCombos.minWith(compareBy<Combo> { it.totalCards }.thenBy { it.rank.value })
                    AIMove.play(bestCombo, "Beating with low card")
                } else if (Math.random() < 0.7) {
                    // 70% chance to pass if would need high card
                    AIMove.pass("Saving high cards")
                } else {
                    val bestCombo = validCombos.minWith(compareBy<Combo> { it.totalCards }.thenBy { it.rank.value })
                    AIMove.play(bestCombo, "Forced to play high card")
                }
            }
        }
    }
    
    /**
     * Finds combos that could continue a run sequence in the current trick.
     * This helps AI prioritize plays that create runs rather than just random valid plays.
     */
    private fun findRunContinuationCombos(validCombos: List<Combo>, currentTrick: TrickState): List<Combo> {
        // Get the last few plays to see if there's a run pattern
        val recentPlays = currentTrick.plays.filter { !it.isPass }.takeLast(3)
        
        if (recentPlays.size < 2) return emptyList()
        
        // Check if the last two plays could form a run pattern
        val lastPlay = recentPlays.lastOrNull()?.combo ?: return emptyList()
        val secondLastPlay = recentPlays.dropLast(1).lastOrNull()?.combo ?: return emptyList()
        
        // Only consider same combo types
        if (lastPlay.type != secondLastPlay.type) return emptyList()
        
        // Check if ranks are consecutive
        val rankDifference = lastPlay.rank.value - secondLastPlay.rank.value
        if (rankDifference != 1) return emptyList()
        
        // Find combos that could continue this pattern
        val nextExpectedRank = Rank.values().find { it.value == lastPlay.rank.value + 1 }
            ?: return emptyList()
        
        return validCombos.filter { combo ->
            combo.type == lastPlay.type && combo.rank == nextExpectedRank
        }
    }
    
    /**
     * Advanced strategy for hard difficulty.
     */
    private fun getHardMove(
        player: PlayerState,
        gameState: GameState
    ): AIMove {
        // For now, use medium strategy
        // TODO: Implement card counting and advanced tactics
        return getMediumMove(player, gameState)
    }
}

/**
 * Represents an AI player's decision.
 */
data class AIMove(
    val combo: Combo?,
    val isPass: Boolean,
    val reasoning: String
) {
    companion object {
        fun play(combo: Combo, reasoning: String) = AIMove(combo, false, reasoning)
        fun pass(reasoning: String = "Strategic pass") = AIMove(null, true, reasoning)
    }
}