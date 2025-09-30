package com.arman.presidentcardgame.models

import kotlinx.serialization.Serializable

/**
 * Represents the current phase of the game.
 */
@Serializable
enum class GamePhase {
    SETUP,              // Creating game, waiting for players
    DEALING,            // Cards being dealt
    TRADING_GIVE,       // Ass/Vice Ass giving cards to President/Vice President
    TRADING_RETURN,     // President/Vice President returning cards
    PLAYING,            // Main gameplay phase
    ROUND_OVER,         // Round finished, calculating scores/titles
    MATCH_OVER          // Entire match finished
}

/**
 * Represents a player's final ranking in the game.
 */
@Serializable
data class PlayerRanking(
    val playerId: String,
    val playerName: String,
    val position: Int,
    val title: PlayerTitle
)

/**
 * Represents a single play made by a player.
 */
@Serializable
data class Play(
    val playerId: String,
    val combo: Combo?,
    val isPass: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
) {
    companion object {
        fun pass(playerId: String): Play = Play(playerId, null, true)
        fun cards(playerId: String, combo: Combo): Play = Play(playerId, combo, false)
    }
}

/**
 * Represents the current state of a trick (sequence of plays).
 */
@Serializable
data class TrickState(
    val plays: List<Play> = emptyList(),
    val leadPlayerId: String? = null,
    val requiredComboType: ComboType? = null,
    val requiredCardCount: Int = 0,
    val consecutivePasses: Int = 0,
    val isComplete: Boolean = false,
    val winnerPlayerId: String? = null,
    val runDetected: Boolean = false,
    val runType: ComboType? = null, // Type of run detected (SINGLE, PAIR, TRIPLE, QUAD)
    val runParticipants: List<String> = emptyList(), // Players who participated in the run
    val lastRunEndIndex: Int = -1 // Index of the last play that was part of a run (to avoid overlapping detections)
) {
    /**
     * The current highest combo in this trick.
     */
    val currentHighestCombo: Combo? get() = plays.lastOrNull { !it.isPass }?.combo

    /**
     * Returns true if all players have passed (trick should end).
     */
    fun shouldEnd(totalActivePlayers: Int): Boolean {
        return consecutivePasses >= (totalActivePlayers - 1) && plays.isNotEmpty()
    }

    /**
     * Adds a new play to this trick.
     */
    fun withPlay(play: Play, config: GameConfig): TrickState {
        val newPlays = plays + play
        val newConsecutivePasses = if (play.isPass) consecutivePasses + 1 else 0
        
        // Check for run detection after adding the new play
        val (runDetected, runParticipants, runType) = detectRun(newPlays, config)
        
        // If a run is detected, update the lastRunEndIndex to the current play index
        val newLastRunEndIndex = if (runDetected) {
            newPlays.size - 1 // Index of the current (last) play that completed the run
        } else {
            lastRunEndIndex
        }
        
        return copy(
            plays = newPlays,
            consecutivePasses = newConsecutivePasses,
            leadPlayerId = leadPlayerId ?: play.playerId,
            requiredComboType = requiredComboType ?: play.combo?.type,
            requiredCardCount = if (requiredCardCount == 0) play.combo?.totalCards ?: 0 else requiredCardCount,
            runDetected = runDetected,
            runType = runType,
            runParticipants = runParticipants,
            lastRunEndIndex = newLastRunEndIndex
        )
    }
    
    /**
     * Detects if the last 3 non-pass plays form a consecutive run.
     * Only considers plays that occurred after the last detected run to avoid overlapping detections.
     * Returns a triple of (runDetected: Boolean, participants: List<String>, runType: ComboType?)
     */
    private fun detectRun(allPlays: List<Play>, config: GameConfig): Triple<Boolean, List<String>, ComboType?> {
        // Check if runs are enabled in the game configuration
        println("DEBUG: detectRun called - allowRuns: ${config.allowRuns}")
        if (!config.allowRuns) {
            println("DEBUG: Runs disabled in config - skipping detection")
            return Triple(false, emptyList(), null)
        }
        
        // Only consider plays that occurred after the last detected run
        val playsToAnalyze = if (lastRunEndIndex >= 0) {
            allPlays.drop(lastRunEndIndex + 1) // Skip plays that were part of previous runs
        } else {
            allPlays // No previous run, analyze all plays
        }
        
        // Get the last 3 non-pass plays from the filtered set
        val nonPassPlays = playsToAnalyze.filter { !it.isPass }
        if (nonPassPlays.size < 3) return Triple(false, emptyList(), null)
        
        val lastThreePlays = nonPassPlays.takeLast(3)
        
        // Check if all are the same combo type (all singles, all pairs, all triples, or all quads)
        val firstComboType = lastThreePlays.firstOrNull()?.combo?.type
        val allSameType = lastThreePlays.all { play ->
            play.combo?.type == firstComboType
        }
        
        // Only check for runs on valid combo types (not RUN itself)
        if (!allSameType || firstComboType == null || firstComboType == ComboType.RUN) {
            return Triple(false, emptyList(), null)
        }
        
        // Get the ranks of the last 3 plays
        val ranks = lastThreePlays.mapNotNull { play ->
            play.combo?.rank?.value
        }
        
        if (ranks.size != 3) return Triple(false, emptyList(), null)
        
        // Check if any of the plays involve 2s or Jokers - runs cannot occur with these special cards
        val hasSpecialCards = lastThreePlays.any { play ->
            val combo = play.combo
            combo?.rank == Rank.TWO || // Contains 2s
            combo?.cards?.any { it.rank == Rank.JOKER } == true || // Contains Jokers
            combo?.jokers?.isNotEmpty() == true // Contains Jokers
        }
        
        if (hasSpecialCards) {
            return Triple(false, emptyList(), null)
        }
        
        // Check if they form a consecutive sequence
        val sortedRanks = ranks.sorted()
        val isConsecutive = (sortedRanks[1] == sortedRanks[0] + 1) && 
                           (sortedRanks[2] == sortedRanks[1] + 1)
        
        return if (isConsecutive) {
            val participants = lastThreePlays.map { it.playerId }.distinct() // Remove duplicates while preserving order
            val comboTypeNames = mapOf(
                ComboType.SINGLE to "singles",
                ComboType.PAIR to "pairs", 
                ComboType.TRIPLE to "triples",
                ComboType.QUAD to "quads"
            )
            println("DEBUG: ${comboTypeNames[firstComboType]} run detected! Participants: $participants")
            println("DEBUG: Last three plays: ${lastThreePlays.map { "${it.playerId}: ${it.combo?.rank?.displayName} ${comboTypeNames[firstComboType]}" }}")
            println("DEBUG: Analyzed plays after index $lastRunEndIndex to avoid overlapping run detection")
            Triple(true, participants, firstComboType)
        } else {
            Triple(false, emptyList(), null)
        }
    }
}

/**
 * Represents the complete state of a President game.
 */
@Serializable
data class GameState(
    val gameId: String,
    val config: GameConfig,
    val phase: GamePhase = GamePhase.SETUP,
    val players: List<PlayerState> = emptyList(),
    val currentPlayerIndex: Int = 0,
    val currentTrick: TrickState = TrickState(),
    val completedTricks: List<TrickState> = emptyList(),
    val roundNumber: Int = 1,
    val deck: List<Card> = emptyList(),
    val discardPile: List<Card> = emptyList(),
    val lastPlay: Play? = null,
    val winner: PlayerState? = null,
    val isFirstGame: Boolean = true,
    val threeOfSpadesStarted: Boolean = false,
    val finishOrder: List<String> = emptyList(), // Player IDs in order of finishing
    val runDiscardPhase: Boolean = false, // True when players are discarding after a run
    val runDiscardParticipants: List<String> = emptyList(), // Players who can discard
    val runDiscardsCompleted: List<String> = emptyList(), // Players who have already discarded
    // Trading phase fields
    val tradingCardsGiven: Map<String, List<Card>> = emptyMap(), // Player ID -> cards they must give
    val tradingCardsReceived: Map<String, List<Card>> = emptyMap(), // Player ID -> cards they received
    val tradingCompleted: Set<String> = emptySet(), // Players who have completed their trading
    val currentTradingPlayer: String? = null, // Current player doing trading
    // Mandatory play tracking
    val playerMustPlay: String? = null, // Player ID who must play (after burn or trick rotation)
    // Point system
    val leaderboard: Leaderboard = Leaderboard()
) {
    /**
     * Gets the current player whose turn it is.
     */
    val currentPlayer: PlayerState? get() = players.getOrNull(currentPlayerIndex)

    /**
     * Gets all players who haven't finished yet and still have cards.
     */
    val activePlayers: List<PlayerState> get() = players.filter { !it.hasFinished && !it.isEmpty }

    /**
     * Returns true if the round is over (only 1 or 0 players remain).
     */
    val isRoundOver: Boolean get() = activePlayers.size <= 1

    /**
     * Returns true if the entire match is over.
     */
    val isMatchOver: Boolean get() = config.pointsMode && players.any { it.points >= 100 } || !config.pointsMode && roundNumber > 1

    /**
     * Advances to the next player who hasn't finished.
     */
    fun nextPlayer(): GameState {
        val playersWithCards = players.filter { !it.hasFinished && !it.isEmpty }
        
        // If no players have cards left, the round should be over
        if (playersWithCards.isEmpty()) {
            return this // Return current state, should trigger round over logic
        }
        
        // Find next player with cards
        var nextIndex = (currentPlayerIndex + 1) % players.size
        var attempts = 0
        
        // Skip players who have finished or have no cards left
        while (attempts < players.size && (players[nextIndex].hasFinished || players[nextIndex].isEmpty)) {
            nextIndex = (nextIndex + 1) % players.size
            attempts++
        }
        
        // If we couldn't find a valid next player, something is wrong
        if (attempts >= players.size) {
            println("DEBUG: Could not find valid next player, staying with current")
            return this
        }
        
        return copy(currentPlayerIndex = nextIndex)
    }

    /**
     * Updates a specific player's state.
     */
    fun updatePlayer(playerId: String, updater: (PlayerState) -> PlayerState): GameState {
        val newPlayers = players.map { player ->
            if (player.id == playerId) updater(player) else player
        }
        return copy(players = newPlayers)
    }

    /**
     * Adds a new trick to completed tricks and resets current trick.
     */
    fun completeTrick(): GameState {
        return copy(
            completedTricks = completedTricks + currentTrick.copy(isComplete = true),
            currentTrick = TrickState()
        )
    }

    /**
     * Gets the player who should start the next round based on President rules.
     * First game: Player with 3♠ starts
     * Later games: The Ass (last place finisher) starts each round
     */
    fun getNextRoundStarter(): PlayerState? {
        return when {
            isFirstGame && !threeOfSpadesStarted -> {
                // Find player with 3 of Spades
                players.find { player ->
                    player.hand.any { card -> 
                        card.rank == Rank.THREE && card.suit == Suit.SPADES 
                    }
                }
            }
            else -> {
                // Find the Ass (player with ASS title)
                players.find { it.title == PlayerTitle.ASS }
                    ?: players.find { it.title == PlayerTitle.VICE_ASS } // Fallback to Vice Ass
                    ?: players.first() // Ultimate fallback
            }
        }
    }

    /**
     * Determines if a player must start with the 3♠ on their first play of the game.
     */
    fun mustPlayThreeOfSpades(playerId: String): Boolean {
        if (!isFirstGame || threeOfSpadesStarted) return false
        
        val player = players.find { it.id == playerId } ?: return false
        return player.hand.any { card -> 
            card.rank == Rank.THREE && card.suit == Suit.SPADES 
        } && currentTrick.plays.isEmpty()
    }

    /**
     * Checks if the current player is required to play and cannot pass.
     * Returns true if:
     * 1. Player just burned the pile, OR
     * 2. Trick has completed a full rotation back to the original player
     */
    fun isPlayMandatory(): Boolean {
        val current = currentPlayer ?: return false
        
        // Check if this player is explicitly marked as must play (after a burn)
        if (playerMustPlay == current.id && !current.isEmpty) {
            return true
        }
        
        // Check if trick has completed a full rotation back to the lead player
        if (currentTrick.leadPlayerId == current.id && currentTrick.plays.isNotEmpty()) {
            // Count consecutive passes since this player's last play
            val activePlayers = activePlayers.size
            if (currentTrick.consecutivePasses >= (activePlayers - 1)) {
                return !current.isEmpty
            }
        }
        
        return false
    }

    /**
     * Gets the final rankings when the game is over.
     */
    fun getFinalRankings(): List<PlayerRanking> {
        val rankings = mutableListOf<PlayerRanking>()
        
        // Add finished players in their finish order
        finishOrder.forEachIndexed { index, playerId ->
            val player = players.find { it.id == playerId }!!
            val title = PlayerTitle.fromFinishPosition(index, players.size)
            rankings.add(PlayerRanking(
                playerId = playerId,
                playerName = player.name,
                position = index + 1, // 1-based for display
                title = title
            ))
        }
        
        // Add any remaining players who haven't finished yet (they get last place)
        val remainingPlayers = players.filter { it.id !in finishOrder }
        remainingPlayers.forEachIndexed { index, player ->
            val position = finishOrder.size + index + 1
            val title = PlayerTitle.fromFinishPosition(position - 1, players.size) // 0-based for title calculation
            rankings.add(PlayerRanking(
                playerId = player.id,
                playerName = player.name,
                position = position,
                title = title
            ))
        }
        
        return rankings
    }

    /**
     * Adds a player to the finish order when they run out of cards.
     */
    fun addPlayerToFinishOrder(playerId: String): GameState {
        return if (playerId !in finishOrder) {
            copy(finishOrder = finishOrder + playerId)
        } else {
            this
        }
    }
}