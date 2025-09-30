package com.arman.presidentcardgame.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.arman.presidentcardgame.ai.AIPlayerService
import com.arman.presidentcardgame.models.*
import com.arman.presidentcardgame.repository.SettingsRepository
import com.arman.presidentcardgame.rules.ClassicRuleSet
import com.arman.presidentcardgame.rules.RuleSet
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel for managing game state and business logic.
 */
@HiltViewModel
class GameViewModel @Inject constructor(
    private val ruleSet: RuleSet,
    private val aiPlayerService: AIPlayerService,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val _gameState = MutableStateFlow<GameState?>(null)
    val gameState: StateFlow<GameState?> = _gameState.asStateFlow()
    
    private val _validationError = MutableStateFlow<String?>(null)
    val validationError: StateFlow<String?> = _validationError.asStateFlow()
    
    private val _burnNotification = MutableStateFlow<String?>(null)
    val burnNotification: StateFlow<String?> = _burnNotification.asStateFlow()
    
    private val _runNotification = MutableStateFlow<String?>(null)
    val runNotification: StateFlow<String?> = _runNotification.asStateFlow()
    
    // Player count for the current game (default to 4)
    private var playerCount: Int = 4

    // Track if game has been initialized
    private var gameInitialized = false

    init {
        // Don't auto-start game - wait for player count to be set
    }

    /**
     * Converts GameSettings to GameConfig.
     */
    private fun gameSettingsToConfig(settings: GameSettings): GameConfig {
        return GameConfig(
            allowRuns = settings.allowRuns,
            burns = settings.burns,
            jokersEnabled = settings.jokersEnabled,
            noPassingRule = false, // This setting doesn't exist in GameSettings yet
            pointsMode = settings.pointsMode,
            turbo = settings.turboMode,
            deckCount = 1,
            maxPlayers = 6,
            minPlayers = 3
        )
    }

    /**
     * Sets the player count for the next game.
     */
    fun setPlayerCount(count: Int) {
        playerCount = count.coerceIn(4, 6) // Ensure it's between 4-6 players
        
        // Start the game with the new player count
        if (!gameInitialized) {
            startNewGame()
            gameInitialized = true
        }
    }
    
    /**
     * Ensure game is initialized (fallback for direct navigation)
     */
    fun ensureGameInitialized() {
        if (!gameInitialized) {
            startNewGame()
            gameInitialized = true
        }
    }

    /**
     * Starts a new game using current user settings.
     */
    fun startNewGame() {
        val settings = settingsRepository.settings.value
        val config = gameSettingsToConfig(settings)
        println("DEBUG: Starting new game with config - allowRuns: ${config.allowRuns}, burns: ${config.burns}, jokers: ${config.jokersEnabled}")
        startNewGameWithConfig(config)
    }

    /**
     * Starts a new game with specified configuration.
     */
    fun startNewGameWithConfig(config: GameConfig) {
        viewModelScope.launch {
            val players = createPlayers()
            var deck = Card.createStandardDeck().toMutableList()
            
            // Add Jokers if enabled
            if (config.jokersEnabled) {
                val jokers = Joker.createJokers().map { Card.fromJoker(it) }
                deck.addAll(jokers)
            }
            
            val gameState = GameState(
                gameId = "demo-game-${System.currentTimeMillis()}",
                config = config,
                phase = GamePhase.DEALING,
                players = players,
                deck = deck.shuffled()
            )

            _gameState.value = dealCards(gameState)
        }
    }

    /**
     * Attempts to play a combo of cards.
     */
    fun playCombo(combo: Combo) {
        println("DEBUG: GameViewModel.playCombo called with: $combo")
        val currentState = _gameState.value ?: return
        
        viewModelScope.launch {
            // Check if we're in run discard phase
            if (currentState.runDiscardPhase) {
                handleRunDiscard(currentState, combo)
                return@launch
            }
            
            val validationResult = ruleSet.canPlayCombo(combo, currentState.currentTrick, currentState)
            println("DEBUG: Validation result: isValid=${validationResult.isValid}, reason=${validationResult.reason}")
            println("DEBUG: Is burn play: ${validationResult.isBurn}")
            
            if (!validationResult.isValid) {
                println("DEBUG: Play is not valid: ${validationResult.reason}")
                // Store validation error for UI display
                _validationError.value = validationResult.reason ?: "Invalid play"
                return@launch
            }
            
            // Clear validation error on successful play
            _validationError.value = null

            val currentPlayer = currentState.currentPlayer ?: return@launch
            println("DEBUG: Current player: ${currentPlayer.name}")
            val play = Play.cards(currentPlayer.id, combo)
            
            // Remove cards from player's hand
            val updatedPlayer = currentPlayer.withCardsRemoved(combo.cards, combo.jokers)
            
            // Check if this play contains 3♠ (for first game tracking)
            val containsThreeOfSpades = combo.cards.any { 
                it.rank == Rank.THREE && it.suit == Suit.SPADES 
            }
            
            // Update game state
            var newState = currentState
                .updatePlayer(currentPlayer.id) { updatedPlayer }
                .copy(
                    currentTrick = currentState.currentTrick.withPlay(play, currentState.config),
                    lastPlay = play,
                    threeOfSpadesStarted = currentState.threeOfSpadesStarted || containsThreeOfSpades,
                    playerMustPlay = null // Clear mandatory play after successful play
                )

            // Check if a run was just detected with this play
            if (newState.currentTrick.runDetected && !currentState.currentTrick.runDetected) {
                println("DEBUG: Run just detected! Starting discard phase (keeping trick active)")
                val runParticipants = newState.currentTrick.runParticipants
                
                // DON'T complete the trick - keep it active so it can continue after discard phase
                // Just start the run discard phase with the current trick preserved
                newState = newState.copy(runDiscardParticipants = runParticipants)
                newState = startRunDiscardPhase(newState)
                
                println("DEBUG: Discard phase started - current player: ${newState.currentPlayer?.id}")
                println("DEBUG: Final participants in state: ${newState.runDiscardParticipants}")
                println("DEBUG: Trick preserved with plays: ${newState.currentTrick.plays.map { "${it.playerId}: ${it.combo}" }}")
                _gameState.value = newState
                
                // Trigger AI discard if the first participant is an AI
                newState.currentPlayer?.let { player ->
                    if (player.id.startsWith("bot") && player.id in newState.runDiscardParticipants && 
                        player.id !in newState.runDiscardsCompleted) {
                        handleAIRunDiscard(newState)
                    }
                }
                return@launch
            }

            // Check if player finished
            if (updatedPlayer.isEmpty) {
                println("DEBUG: Player ${updatedPlayer.name} finished with ${updatedPlayer.totalCards} cards")
                newState = handlePlayerFinished(newState, updatedPlayer)
            }

            // Check if trick should end
            if (newState.currentTrick.shouldEnd(newState.activePlayers.size)) {
                // Check if this trick had a run before completing it
                val trickHadRun = newState.currentTrick.runDetected
                val runParticipants = newState.currentTrick.runParticipants
                
                println("DEBUG: Trick ending - runDetected: $trickHadRun, participants: $runParticipants")
                
                newState = newState.completeTrick()
                
                // If the completed trick had a run, start discard phase
                if (trickHadRun && runParticipants.isNotEmpty()) {
                    println("DEBUG: Starting discard phase - participants: $runParticipants")
                    
                    // Ensure the participants are properly set before starting discard phase
                    newState = newState.copy(runDiscardParticipants = runParticipants)
                    newState = startRunDiscardPhase(newState)
                    
                    println("DEBUG: Discard phase started - current player: ${newState.currentPlayer?.id}")
                    println("DEBUG: Final participants in state: ${newState.runDiscardParticipants}")
                    _gameState.value = newState
                    
                    // Trigger AI discard if the first participant is an AI
                    newState.currentPlayer?.let { player ->
                        if (player.id.startsWith("bot") && player.id in newState.runDiscardParticipants && 
                            player.id !in newState.runDiscardsCompleted) {
                            handleAIRunDiscard(newState)
                        }
                    }
                    return@launch
                }
            }

            // Check if burn occurred
            if (validationResult.isBurn) {
                // Check if burn was caused by Joker
                val jokerBurn = combo.cards.any { it.rank == Rank.JOKER } || combo.jokers.isNotEmpty()
                
                // Show burn notification
                _burnNotification.value = "🔥 BURN! 🔥 All cards cleared!"
                
                // Auto-dismiss burn notification after 2 seconds
                viewModelScope.launch {
                    delay(2000) // Show for 2 seconds
                    _burnNotification.value = null
                }
                
                if (jokerBurn) {
                    // For Joker burns, delay the trick completion to keep cards visible
                    // First update the state to show the Joker on the felt table
                    _gameState.value = newState
                    
                    viewModelScope.launch {
                        delay(1500) // Wait 1.5 seconds before completing trick
                        
                        var delayedState = _gameState.value ?: return@launch
                        delayedState = delayedState.completeTrick()
                        
                        // If player finished with the burn, move to next player
                        // Otherwise same player continues and MUST play if they have cards
                        if (updatedPlayer.isEmpty) {
                            if (delayedState.phase == GamePhase.PLAYING) {
                                delayedState = delayedState.nextPlayer().copy(playerMustPlay = null)
                            }
                        } else {
                            // Player still has cards after burn - they must play next
                            delayedState = delayedState.copy(playerMustPlay = updatedPlayer.id)
                        }
                        
                        _gameState.value = delayedState
                        
                        // Handle AI turn if needed after the delay
                        if (!currentState.runDiscardPhase) {
                            handleAITurnIfNeeded(delayedState)
                        }
                    }
                    
                    // Return early to skip the normal state update and AI handling
                    return@launch
                } else {
                    // For non-Joker burns, complete immediately as before
                    newState = newState.completeTrick()
                    // If player finished with the burn, move to next player
                    // Otherwise same player continues and MUST play if they have cards
                    if (updatedPlayer.isEmpty) {
                        if (newState.phase == GamePhase.PLAYING) {
                            newState = newState.nextPlayer().copy(playerMustPlay = null)
                        }
                    } else {
                        // Player still has cards after burn - they must play next
                        newState = newState.copy(playerMustPlay = updatedPlayer.id)
                    }
                }
            } else {
                // Move to next player only if no burn
                if (newState.phase == GamePhase.PLAYING) {
                    newState = newState.nextPlayer().copy(playerMustPlay = null)
                }
            }

            _gameState.value = newState
            
            // Handle AI turn if current player is a bot (but not during run discard phase)
            if (!currentState.runDiscardPhase) {
                handleAITurnIfNeeded(newState)
            }
        }
    }

    /**
     * Current player passes their turn.
     */
    fun pass() {
        val currentState = _gameState.value ?: return
        val currentPlayer = currentState.currentPlayer ?: return
        
        viewModelScope.launch {
            // During run discard phase, allow players to pass
            if (currentState.runDiscardPhase) {
                println("DEBUG: Player ${currentPlayer.name} is passing during run discard phase")
                
                // Handle this player as completed for the run discard phase
                val newCompletedList = currentState.runDiscardsCompleted + currentPlayer.id
                var newState = currentState.copy(runDiscardsCompleted = newCompletedList)
                
                // Check if all participants have completed discarding
                if (newCompletedList.containsAll(currentState.runDiscardParticipants)) {
                    // End run discard phase
                    newState = newState.copy(
                        runDiscardPhase = false,
                        runDiscardParticipants = emptyList(),
                        runDiscardsCompleted = emptyList()
                    )
                    println("DEBUG: All players completed run discard phase, resuming normal play")
                    
                    // Clear the run notification since the run discard phase is over
                    _runNotification.value = null
                    
                    // Move to next player for normal play
                    newState = newState.nextPlayer()
                } else {
                    // Move to next player who needs to discard
                    val remainingParticipants = currentState.runDiscardParticipants.filter { 
                        it !in newCompletedList 
                    }
                    if (remainingParticipants.isNotEmpty()) {
                        val nextPlayerIndex = newState.players.indexOfFirst { it.id == remainingParticipants.first() }
                        if (nextPlayerIndex >= 0) {
                            newState = newState.copy(currentPlayerIndex = nextPlayerIndex)
                        }
                    }
                }
                
                _gameState.value = newState
                
                // Handle AI turn if needed
                handleAITurnIfNeeded(newState)
                return@launch
            }
            
            // Check if player must play (after burn or trick rotation)
            if (currentState.isPlayMandatory()) {
                _validationError.value = "You must play a card! You cannot pass after burning the pile or when the trick returns to you."
                return@launch
            }
            
            if (!ruleSet.canPass(currentPlayer.id, currentState.currentTrick, currentState)) {
                // TODO: Show error message
                return@launch
            }

            val play = Play.pass(currentPlayer.id)
            
            var newState = currentState.copy(
                currentTrick = currentState.currentTrick.withPlay(play, currentState.config),
                lastPlay = play
            )

            // Check if trick should end
            if (newState.currentTrick.shouldEnd(newState.activePlayers.size)) {
                newState = newState.completeTrick()
            }

            // Move to next player
            newState = newState.nextPlayer()

            _gameState.value = newState
            
            // Handle AI turn if current player is a bot
            handleAITurnIfNeeded(newState)
        }
    }

    /**
     * Submit cards for trading phase.
     */
    fun submitTradingCards(cards: List<Card>) {
        println("DEBUG TRADING: submitTradingCards called with ${cards.size} cards: ${cards.map { it.toString() }}")
        
        val currentState = _gameState.value ?: return
        println("DEBUG TRADING: Current game phase: ${currentState.phase}")
        
        viewModelScope.launch {
            when (currentState.phase) {
                GamePhase.TRADING_GIVE -> {
                    println("DEBUG TRADING: Processing trading give")
                    processTradingGive(currentState, cards)
                }
                GamePhase.TRADING_RETURN -> {
                    println("DEBUG TRADING: Processing trading return")
                    processTradingReturn(currentState, cards)
                }
                else -> {
                    println("DEBUG TRADING: Not in trading phase - phase is ${currentState.phase}")
                    // Not in trading phase
                    return@launch
                }
            }
        }
    }

    private fun createPlayers(): List<PlayerState> {
        // Get current leaderboard to initialize players with their accumulated points
        val currentLeaderboard = _gameState.value?.leaderboard ?: Leaderboard()
        
        val players = mutableListOf<PlayerState>()
        
        // Always add the human player first
        players.add(
            PlayerState(
                id = "player1", 
                name = "Arman",
                points = currentLeaderboard.scores["player1"]?.totalPoints ?: 0
            )
        )
        
        // Bot names for different counts
        val botNames = listOf("Alice", "Bob", "Charlie", "Diana", "Eve")
        
        // Add bots based on player count (playerCount - 1 bots since human is already added)
        for (i in 1 until playerCount) {
            val botName = botNames[i - 1]
            val botId = "bot$i"
            players.add(
                PlayerState(
                    id = botId,
                    name = botName,
                    points = currentLeaderboard.scores[botId]?.totalPoints ?: 0
                )
            )
        }
        
        return players
    }

    private fun dealCards(gameState: GameState): GameState {
        val shuffledDeck = gameState.deck.shuffled()
        val playersCount = gameState.players.size
        val cardsPerPlayer = shuffledDeck.size / playersCount
        val extraCards = shuffledDeck.size % playersCount
        
        val updatedPlayers = gameState.players.mapIndexed { index, player ->
            val startIndex = index * cardsPerPlayer + minOf(index, extraCards)
            val cardsForThisPlayer = cardsPerPlayer + if (index < extraCards) 1 else 0
            val endIndex = startIndex + cardsForThisPlayer
            
            val hand = shuffledDeck.subList(startIndex, endIndex).sorted()
            player.copy(hand = hand)
        }

        // Find who has 3♠ and should start
        val threeOfSpadesPlayerIndex = updatedPlayers.indexOfFirst { player ->
            player.hand.any { card -> 
                card.rank == Rank.THREE && card.suit == Suit.SPADES 
            }
        }
        
        val startingPlayerIndex = if (threeOfSpadesPlayerIndex >= 0) threeOfSpadesPlayerIndex else 0

        return gameState.copy(
            players = updatedPlayers,
            phase = GamePhase.PLAYING,
            deck = emptyList(),
            currentPlayerIndex = startingPlayerIndex
        ).also { newState ->
            // Start AI turn handling after dealing
            viewModelScope.launch {
                delay(500) // Small delay for UI
                handleAITurnIfNeeded(newState)
            }
        }
    }

    private fun handlePlayerFinished(gameState: GameState, finishedPlayer: PlayerState): GameState {
        println("DEBUG: handlePlayerFinished called for ${finishedPlayer.name} with ${finishedPlayer.totalCards} cards")
        
        // Add player to finish order if not already there
        val newState = gameState.addPlayerToFinishOrder(finishedPlayer.id)
        
        // Get position (0-based internally, but we'll use finishOrder.size - 1)
        val finishPosition = newState.finishOrder.indexOf(finishedPlayer.id)
        
        println("DEBUG: Player ${finishedPlayer.name} assigned finish position: $finishPosition (0-based)")
        
        val updatedPlayer = finishedPlayer.copy(
            hasFinished = true,
            finishPosition = finishPosition + 1, // 1-based for PlayerState compatibility
            title = PlayerTitle.fromFinishPosition(finishPosition, gameState.players.size)
        )
        
        println("DEBUG: Player ${updatedPlayer.name} assigned title: ${updatedPlayer.title}")

        val updatedState = newState.updatePlayer(finishedPlayer.id) { updatedPlayer }

        // Check if round is over (only 1 or 0 active players remain)
        return if (updatedState.isRoundOver) {
            println("DEBUG: Round is over! Active players: ${updatedState.activePlayers.size}")
            println("DEBUG: Current finish order: ${updatedState.finishOrder}")
            
            // Add the last remaining player to finish order if there is one
            val lastPlayer = updatedState.players.find { !it.hasFinished }
            val finalState = if (lastPlayer != null) {
                println("DEBUG: Adding last player ${lastPlayer.name} with ${lastPlayer.totalCards} cards to finish order")
                val finalUpdatedState = updatedState.addPlayerToFinishOrder(lastPlayer.id)
                val lastPosition = finalUpdatedState.finishOrder.indexOf(lastPlayer.id)
                val finalPlayer = lastPlayer.copy(
                    hasFinished = true,
                    finishPosition = lastPosition + 1,
                    title = PlayerTitle.fromFinishPosition(lastPosition, updatedState.players.size)
                )
                println("DEBUG: Last player ${finalPlayer.name} assigned position: $lastPosition, title: ${finalPlayer.title}")
                finalUpdatedState.updatePlayer(lastPlayer.id) { finalPlayer }
            } else {
                updatedState
            }
            
            // Calculate and award points based on final rankings
            val gameResults = finalState.players.associate { player ->
                player.id to player.title
            }
            
            val updatedLeaderboard = finalState.leaderboard.withGameResults(gameResults)
            
            println("DEBUG: Game completed. Final rankings:")
            finalState.players.sortedBy { it.finishPosition }.forEach { player ->
                val pointsEarned = when (player.title) {
                    PlayerTitle.PRESIDENT -> 2      // +2 points for winning
                    PlayerTitle.VICE_PRESIDENT -> 1 // +1 point for 2nd place
                    PlayerTitle.NEUTRAL -> 0        // 0 points for middle positions
                    PlayerTitle.VICE_ASS -> -1      // -1 point for 2nd to last
                    PlayerTitle.ASS -> -2           // -2 points for last place
                }
                println("DEBUG: ${player.name} - ${player.title} (${pointsEarned} points)")
            }
            
            finalState.copy(
                phase = GamePhase.ROUND_OVER,
                leaderboard = updatedLeaderboard
            )
        } else {
            // If the current player just finished, advance to the next active player
            if (updatedState.currentPlayer?.hasFinished == true) {
                println("DEBUG: Current player ${updatedState.currentPlayer?.name} has finished, advancing to next player")
                updatedState.nextPlayer()
            } else {
                updatedState
            }
        }
    }
    
    /**
     * Handles AI turn if the current player is a bot.
     */
    private fun handleAITurnIfNeeded(gameState: GameState) {
        val currentPlayer = gameState.currentPlayer ?: return
        
        println("DEBUG: handleAITurnIfNeeded called for player: ${currentPlayer.name} (${currentPlayer.id})")
        
        // Skip if it's the human player (player1)
        if (currentPlayer.id == "player1" || gameState.phase != GamePhase.PLAYING) {
            println("DEBUG: Skipping AI turn - human player or not playing phase")
            return
        }
        
        // Skip if player has finished or has no cards, unless it's during run discard phase where they might still participate
        if ((currentPlayer.hasFinished || currentPlayer.isEmpty) && !gameState.runDiscardPhase) {
            println("DEBUG: Skipping AI turn - player has finished or has no cards")
            // Automatically advance to next player when skipping a finished player
            val newState = gameState.nextPlayer()
            _gameState.value = newState
            
            // Continue checking if the next player also needs an AI turn
            handleAITurnIfNeeded(newState)
            return
        }
        
        // During run discard phase, skip if player is not a participant
        if (gameState.runDiscardPhase && !gameState.runDiscardParticipants.contains(currentPlayer.id)) {
            println("DEBUG: Skipping AI turn - player not in run discard participants")
            // Automatically advance to next player when skipping a non-participant
            val newState = gameState.nextPlayer()
            _gameState.value = newState
            
            // Continue checking if the next player also needs an AI turn
            handleAITurnIfNeeded(newState)
            return
        }
        
        println("DEBUG: Starting AI turn for ${currentPlayer.name}")
        
        viewModelScope.launch {
            // Add longer delay during run discard phase to make it visible
            val delay = if (gameState.runDiscardPhase) 3000L else (1000 + (Math.random() * 1000).toLong())
            delay(delay)
            
            val currentState = _gameState.value ?: return@launch
            val player = currentState.currentPlayer ?: return@launch
            
            // Skip if player has finished or it's no longer their turn
            if (player.hasFinished || player.id != currentPlayer.id) {
                println("DEBUG: AI turn cancelled - state changed")
                return@launch
            }

            // Handle run discard phase differently
            if (currentState.runDiscardPhase && currentState.runDiscardParticipants.contains(player.id)) {
                println("DEBUG: Player ${player.name} is in run discard phase - using handleAIRunDiscard")
                handleAIRunDiscard(currentState)
                return@launch
            }
            
            println("DEBUG: Getting AI move for ${player.name} (Run discard phase: ${currentState.runDiscardPhase})")
            val aiMove = aiPlayerService.getBestMove(player, currentState)
            println("DEBUG: AI move: ${if (aiMove.isPass) "PASS" else "PLAY ${aiMove.combo}"}")
            
            if (aiMove.isPass) {
                pass()
            } else {
                aiMove.combo?.let { combo ->
                    playCombo(combo)
                }
            }
        }
    }
    
    /**
     * Starts the run discard phase when a run is detected.
     */
    private fun startRunDiscardPhase(gameState: GameState): GameState {
        println("DEBUG: startRunDiscardPhase - runDiscardParticipants: ${gameState.runDiscardParticipants}")
        println("DEBUG: All players: ${gameState.players.map { "${it.id}:${it.name}" }}")
        
        // Filter out participants who have 0 cards (can't discard)
        val validParticipants = gameState.runDiscardParticipants.filter { participantId ->
            val player = gameState.players.find { it.id == participantId }
            val hasCards = player != null && player.totalCards > 0
            println("DEBUG: Participant $participantId has ${player?.totalCards ?: 0} cards - ${if (hasCards) "VALID" else "SKIPPED"}")
            hasCards
        }
        
        println("DEBUG: Valid participants after filtering: $validParticipants")
        
        // If no valid participants, end run discard phase immediately
        if (validParticipants.isEmpty()) {
            println("DEBUG: No valid participants for run discard - ending phase immediately")
            _runNotification.value = null
            return gameState.copy(
                runDiscardPhase = false,
                runDiscardParticipants = emptyList(),
                runDiscardsCompleted = emptyList(),
                currentTrick = gameState.currentTrick.copy(
                    runDetected = false,
                    runType = null,
                    runParticipants = emptyList(),
                    lastRunEndIndex = gameState.currentTrick.plays.size - 1
                )
            )
        }
        
        // Show compact notification about run discard phase
        val participantNames = validParticipants.mapNotNull { participantId ->
            val player = gameState.players.find { it.id == participantId }
            println("DEBUG: Mapping participant $participantId to player ${player?.name}")
            player?.name
        }
        
        println("DEBUG: participantNames: $participantNames")
        
        // Create a more compact notification message
        val notificationMessage = when {
            participantNames.size <= 2 -> "Run detected! ${participantNames.joinToString(" & ")} can discard"
            else -> "Run detected! ${participantNames.size} players can discard"
        }
        println("DEBUG: Setting run notification: $notificationMessage")
        
        // Force the notification to be visible and persistent for debugging
        _runNotification.value = notificationMessage
        println("DEBUG: Run notification value set to: ${_runNotification.value}")
        
        // Set current player to first valid participant
        val firstParticipantId = validParticipants.firstOrNull()
        val firstParticipantIndex = gameState.players.indexOfFirst { it.id == firstParticipantId }
        
        println("DEBUG: First valid participant: $firstParticipantId")
        println("DEBUG: First participant index: $firstParticipantIndex")
        println("DEBUG: Setting current player index to: $firstParticipantIndex")
        
        return gameState.copy(
            runDiscardPhase = true,
            runDiscardParticipants = validParticipants, // Use filtered list
            runDiscardsCompleted = emptyList(),
            currentPlayerIndex = if (firstParticipantIndex >= 0) firstParticipantIndex else gameState.currentPlayerIndex
        )
    }
    
    /**
     * Handles a card discard during the run discard phase.
     */
    private suspend fun handleRunDiscard(gameState: GameState, combo: Combo) {
        val currentPlayer = gameState.currentPlayer ?: return
        
        println("DEBUG: handleRunDiscard - Current player: ${currentPlayer.id}")
        println("DEBUG: handleRunDiscard - Run participants: ${gameState.runDiscardParticipants}")
        println("DEBUG: handleRunDiscard - Already completed: ${gameState.runDiscardsCompleted}")
        
        // Validate that this player can discard (is a run participant and hasn't already discarded)
        if (currentPlayer.id !in gameState.runDiscardParticipants || 
            currentPlayer.id in gameState.runDiscardsCompleted) {
            _validationError.value = "You cannot discard at this time"
            println("DEBUG: Discard blocked - not in participants or already completed")
            return
        }
        
        // Determine the required number of cards to discard based on run type
        val requiredDiscardCount = when (gameState.currentTrick.runType) {
            ComboType.SINGLE -> 1
            ComboType.PAIR -> 2
            ComboType.TRIPLE -> 3
            ComboType.QUAD -> 4
            else -> 1 // Default to 1 for safety
        }
        
        val runTypeName = when (gameState.currentTrick.runType) {
            ComboType.SINGLE -> "single"
            ComboType.PAIR -> "pair"
            ComboType.TRIPLE -> "triple"
            ComboType.QUAD -> "quad"
            else -> "single"
        }
        
        println("DEBUG: Run type: ${gameState.currentTrick.runType}, required discard count: $requiredDiscardCount")
        
        // Calculate maximum cards the player can discard (must leave at least 1 card)
        val maxDiscardableCards = maxOf(0, currentPlayer.totalCards - 1)
        val effectiveDiscardCount = minOf(requiredDiscardCount, maxDiscardableCards)
        
        println("DEBUG: Player has ${currentPlayer.totalCards} cards, max discardable: $maxDiscardableCards, effective discard count: $effectiveDiscardCount")
        
        // If player cannot discard any cards (has only 1 card), they should automatically be marked as completed
        if (maxDiscardableCards == 0) {
            println("DEBUG: Player ${currentPlayer.name} cannot discard (only 1 card left) - automatically marking as completed")
            
            // Mark this player as completed and move to next participant
            val newCompleted = gameState.runDiscardsCompleted + currentPlayer.id
            val totalParticipants = gameState.runDiscardParticipants.size
            
            println("DEBUG: Adding ${currentPlayer.id} to completed list")
            println("DEBUG: Old completed: ${gameState.runDiscardsCompleted}")
            println("DEBUG: New completed: $newCompleted")
            println("DEBUG: Total participants: $totalParticipants")
            println("DEBUG: Completed count: ${newCompleted.size}")
            
            // Check if all participants have completed
            if (newCompleted.size >= totalParticipants) {
                println("DEBUG: All participants completed - ending run discard phase immediately")
                // Clear run notification
                _runNotification.value = null
                println("DEBUG: Cleared _runNotification.value")
                
                val lastPlay = gameState.currentTrick.plays.lastOrNull()
                val lastPlayerId = lastPlay?.playerId
                val lastPlayer = gameState.players.find { it.id == lastPlayerId }
                val lastPlayerName = lastPlayer?.name ?: "Unknown"
                
                val nextState = endRunDiscardPhase(gameState.copy(runDiscardsCompleted = newCompleted))
                _gameState.value = nextState
                
                println("DEBUG: Run discard phase ended - trick continues with next player: ${nextState.currentPlayer?.name}")
                
                // Continue with AI turn if needed
                handleAITurnIfNeeded(nextState)
            } else {
                // Move to next participant
                moveToNextRunParticipant(gameState.copy(runDiscardsCompleted = newCompleted))
            }
            return
        }
        
        // Validate that the number of cards being discarded is valid
        if (combo.totalCards > effectiveDiscardCount) {
            _validationError.value = "You can discard at most $effectiveDiscardCount card(s) (must keep at least 1 card)"
            return
        }
        
        if (combo.totalCards == 0) {
            _validationError.value = "You must select at least 1 card to discard"
            return
        }
        
        // Clear validation error
        _validationError.value = null
        
        // Remove the card from player's hand
        val updatedPlayer = currentPlayer.withCardsRemoved(combo.cards, combo.jokers)
        
        // Update game state
        val newDiscardsCompleted = gameState.runDiscardsCompleted + currentPlayer.id
        println("DEBUG: Adding ${currentPlayer.id} to completed list")
        println("DEBUG: Old completed: ${gameState.runDiscardsCompleted}")
        println("DEBUG: New completed: $newDiscardsCompleted")
        println("DEBUG: Total participants: ${gameState.runDiscardParticipants.size}")
        println("DEBUG: Completed count: ${newDiscardsCompleted.size}")
        
        var newState = gameState
            .updatePlayer(currentPlayer.id) { updatedPlayer }
            .copy(runDiscardsCompleted = newDiscardsCompleted)
        
        // Check if all participants have discarded
        if (newDiscardsCompleted.size >= gameState.runDiscardParticipants.size) {
            println("DEBUG: All participants completed - ending run discard phase immediately")
            // Clear the run notification since the run discard phase is over
            _runNotification.value = null
            println("DEBUG: Cleared _runNotification.value")
            // End run discard phase and continue the existing trick
            // Find who played the run-completing card and move to next player
            val lastRunPlayer = gameState.runDiscardParticipants.last()
            val lastRunPlayerIndex = gameState.players.indexOfFirst { it.id == lastRunPlayer }
            
            // Move to next player in normal turn order
            val nextPlayerIndex = (lastRunPlayerIndex + 1) % gameState.players.size
            
            newState = newState.copy(
                runDiscardPhase = false,
                runDiscardParticipants = emptyList(),
                runDiscardsCompleted = emptyList(),
                currentPlayerIndex = nextPlayerIndex,
                // Keep the existing trick with run plays - don't clear it
                currentTrick = newState.currentTrick.copy(
                    runDetected = false,
                    runType = null,
                    runParticipants = emptyList(),
                    lastRunEndIndex = newState.currentTrick.plays.size - 1 // Mark where the last run ended
                )
            )
            
            println("DEBUG: Run discard phase ended - trick continues with next player: ${newState.currentPlayer?.name}")
            println("DEBUG: runDetected set to: ${newState.currentTrick.runDetected}")
            println("DEBUG: runDiscardPhase set to: ${newState.runDiscardPhase}")
            println("DEBUG: Current trick plays after run discard: ${newState.currentTrick.plays.map { "${it.playerId}: ${it.combo}" }}")
            println("DEBUG: Last play in trick: ${newState.currentTrick.plays.lastOrNull { !it.isPass }?.combo}")
            
            // Update the game state and trigger AI turn if needed
            _gameState.value = newState
            handleAITurnIfNeeded(newState)
            return
        } else {
            // Move to next participant in run discard sequence
            val currentParticipantIndex = gameState.runDiscardParticipants.indexOf(currentPlayer.id)
            println("DEBUG: Current participant index in run: $currentParticipantIndex")
            println("DEBUG: All participants: ${gameState.runDiscardParticipants}")
            println("DEBUG: Completed discards: $newDiscardsCompleted")
            
            // Find next participant who hasn't discarded yet and has cards
            var nextParticipantFound = false
            for (i in 1 until gameState.runDiscardParticipants.size) {
                val nextIndex = (currentParticipantIndex + i) % gameState.runDiscardParticipants.size
                val candidateParticipantId = gameState.runDiscardParticipants[nextIndex]
                
                println("DEBUG: Checking candidate participant: $candidateParticipantId")
                
                if (candidateParticipantId !in newDiscardsCompleted) {
                    val candidatePlayer = gameState.players.find { it.id == candidateParticipantId }
                    val nextPlayerIndex = gameState.players.indexOfFirst { it.id == candidateParticipantId }
                    
                    // Check if candidate has cards to discard
                    if (nextPlayerIndex >= 0 && candidatePlayer != null && candidatePlayer.totalCards > 0) {
                        println("DEBUG: Moving to next participant: $candidateParticipantId (index $nextPlayerIndex) with ${candidatePlayer.totalCards} cards")
                        newState = newState.copy(currentPlayerIndex = nextPlayerIndex)
                        nextParticipantFound = true
                        break
                    } else {
                        println("DEBUG: Candidate $candidateParticipantId has ${candidatePlayer?.totalCards ?: 0} cards - skipping")
                        // Automatically mark this participant as completed since they can't discard
                        newState = newState.copy(runDiscardsCompleted = newState.runDiscardsCompleted + candidateParticipantId)
                    }
                } else {
                    println("DEBUG: Candidate $candidateParticipantId already completed discard")
                }
            }
            
            if (!nextParticipantFound) {
                println("DEBUG: No more participants to discard, ending run discard phase")
                // All participants have discarded, continue with normal play
                // DON'T clear the trick - it should continue with existing plays
                // Just clear the run discard state and continue from next player
                
                // The trick should continue from the next player after the last participant
                // Find who played the run-completing card and move to next player
                val lastRunPlayer = gameState.runDiscardParticipants.last()
                val lastRunPlayerIndex = gameState.players.indexOfFirst { it.id == lastRunPlayer }
                
                // Move to next player in normal turn order
                val nextPlayerIndex = (lastRunPlayerIndex + 1) % gameState.players.size
                
                newState = newState.copy(
                    runDiscardPhase = false,
                    runDiscardParticipants = emptyList(),
                    runDiscardsCompleted = emptyList(),
                    currentPlayerIndex = nextPlayerIndex,
                    // Keep the existing trick with run plays - don't clear it
                    currentTrick = newState.currentTrick.copy(
                        runDetected = false,
                        runType = null,
                        runParticipants = emptyList(),
                        lastRunEndIndex = newState.currentTrick.plays.size - 1 // Mark where the last run ended
                    )
                )
                
                // Clear the run notification since the run discard phase is over
                _runNotification.value = null
                
                println("DEBUG: Run discard phase ended, trick continues with next player: ${newState.currentPlayer?.name}")
            }
        }
        
        _gameState.value = newState
        
        // Check for AI turn after discard
        if (!newState.runDiscardPhase) {
            handleAITurnIfNeeded(newState)
        } else {
            // Handle AI discard if current player is AI
            newState.currentPlayer?.let { player ->
                if (player.id.startsWith("bot") && player.id in newState.runDiscardParticipants && 
                    player.id !in newState.runDiscardsCompleted) {
                    handleAIRunDiscard(newState)
                }
            }
        }
    }
    
    /**
     * Handles AI discarding during run phase.
     */
    private fun handleAIRunDiscard(gameState: GameState) {
        viewModelScope.launch {
            delay(2000) // Add longer delay during run discard for visibility
            
            val currentState = _gameState.value ?: return@launch
            val currentPlayer = currentState.currentPlayer ?: return@launch
            
            println("DEBUG: handleAIRunDiscard - AI ${currentPlayer.name} attempting discard")
            
            if (!currentPlayer.id.startsWith("bot")) {
                println("DEBUG: handleAIRunDiscard - Not a bot, skipping")
                return@launch
            }
            
            // Verify this player can still discard
            if (currentPlayer.id !in currentState.runDiscardParticipants ||
                currentPlayer.id in currentState.runDiscardsCompleted) {
                println("DEBUG: handleAIRunDiscard - Player can't discard, skipping")
                return@launch
            }
            
            // AI can choose to pass or discard during run phase
            // Strategy: Pass if they have few cards left, otherwise discard lowest cards
            val shouldPass = when {
                currentPlayer.totalCards <= 1 -> true // Must pass if only 1 card left
                currentPlayer.totalCards <= 3 -> Math.random() < 0.6 // 60% chance to pass with few cards
                currentPlayer.totalCards <= 5 -> Math.random() < 0.3 // 30% chance to pass with moderate cards
                else -> Math.random() < 0.1 // 10% chance to pass with many cards
            }
            
            if (shouldPass) {
                println("DEBUG: handleAIRunDiscard - AI ${currentPlayer.name} chooses to pass (${currentPlayer.totalCards} cards)")
                
                // Mark this AI as completed for the run discard phase
                val newCompletedList = currentState.runDiscardsCompleted + currentPlayer.id
                var newState = currentState.copy(runDiscardsCompleted = newCompletedList)
                
                // Check if all participants have completed discarding
                if (newCompletedList.containsAll(currentState.runDiscardParticipants)) {
                    // End run discard phase
                    newState = newState.copy(
                        runDiscardPhase = false,
                        runDiscardParticipants = emptyList(),
                        runDiscardsCompleted = emptyList()
                    )
                    println("DEBUG: All players completed run discard phase, resuming normal play")
                    
                    // Clear the run notification since the run discard phase is over
                    _runNotification.value = null
                    println("DEBUG: Cleared _runNotification.value in AI completion path")
                    
                    // Move to next player for normal play
                    newState = newState.nextPlayer()
                } else {
                    // Move to next player who needs to discard
                    val remainingParticipants = currentState.runDiscardParticipants.filter { 
                        it !in newCompletedList 
                    }
                    if (remainingParticipants.isNotEmpty()) {
                        val nextPlayerIndex = newState.players.indexOfFirst { it.id == remainingParticipants.first() }
                        if (nextPlayerIndex >= 0) {
                            newState = newState.copy(currentPlayerIndex = nextPlayerIndex)
                        }
                    }
                }
                
                _gameState.value = newState
                
                // Handle next AI turn if needed
                handleAITurnIfNeeded(newState)
                return@launch
            }
            
            // Determine how many cards to discard based on run type
            val requiredDiscardCount = when (currentState.currentTrick.runType) {
                ComboType.SINGLE -> 1
                ComboType.PAIR -> 2
                ComboType.TRIPLE -> 3
                ComboType.QUAD -> 4
                else -> 1 // Default to 1 for safety
            }
            
            println("DEBUG: handleAIRunDiscard - Run type: ${currentState.currentTrick.runType}, need to discard $requiredDiscardCount cards")
            
            // AI discards the lowest cards (any cards, not necessarily a valid combo)
            val cardsToDiscard = currentPlayer.hand
                .sortedBy { it.rank.value }
                .take(requiredDiscardCount)
                
            if (cardsToDiscard.size == requiredDiscardCount) {
                // For run discard phase, we don't need to create a valid combo
                // Players can discard any cards of the required count
                val comboType = when (requiredDiscardCount) {
                    1 -> ComboType.SINGLE
                    2 -> ComboType.PAIR
                    3 -> ComboType.TRIPLE
                    4 -> ComboType.QUAD
                    else -> ComboType.SINGLE
                }
                
                val dummyCombo = Combo(
                    cards = cardsToDiscard,
                    type = comboType,
                    rank = cardsToDiscard.first().rank,
                    jokers = emptyList()
                )
                
                println("DEBUG: handleAIRunDiscard - AI discarding ${cardsToDiscard.map { it.toString() }} (any $requiredDiscardCount cards)")
                handleRunDiscard(currentState, dummyCombo)
            } else {
                println("DEBUG: handleAIRunDiscard - Not enough cards to discard (need $requiredDiscardCount, have ${cardsToDiscard.size})")
            }
        }
    }
    
    /**
     * Manual trigger for AI turn (for debugging).
     */
    fun triggerAITurn() {
        val currentState = _gameState.value ?: return
        handleAITurnIfNeeded(currentState)
    }
    
    /**
     * Clear all notifications (for debugging).
     */
    fun clearNotifications() {
        _validationError.value = null
        _burnNotification.value = null
        _runNotification.value = null
    }
    
    /**
     * Starts a continuation game with card trading based on previous round rankings.
     */
    fun startContinuationGame() {
        val currentState = _gameState.value ?: return
        
        // Create fresh deck
        val freshDeck = createDeck()
        
        // Redeal cards to all players
        val redealtState = currentState.copy(
            deck = freshDeck,
            phase = GamePhase.DEALING,
            currentTrick = TrickState(),
            completedTricks = emptyList(),
            lastPlay = null,
            roundNumber = currentState.roundNumber + 1,
            isFirstGame = false,
            threeOfSpadesStarted = false,
            finishOrder = emptyList(), // Reset finish order for new game
            runDiscardPhase = false,
            runDiscardParticipants = emptyList(),
            runDiscardsCompleted = emptyList(),
            // Reset trading fields
            tradingCardsGiven = emptyMap(),
            tradingCardsReceived = emptyMap(),
            tradingCompleted = emptySet(),
            currentTradingPlayer = null
        )
        
        // Reset player hands and clear previous game state
        val resetPlayers = redealtState.players.map { player ->
            player.copy(
                hand = emptyList(),
                hasFinished = false,
                finishPosition = 0 // Reset to default
                // Keep title from previous round for trading purposes
            )
        }
        
        val finalState = dealCards(redealtState.copy(players = resetPlayers))
        
        // Start trading phase
        startTradingPhase(finalState)
    }
    
    /**
     * Creates a fresh deck of cards.
     */
    private fun createDeck(): List<Card> {
        val suits = listOf(Suit.CLUBS, Suit.DIAMONDS, Suit.HEARTS, Suit.SPADES)
        val ranks = listOf(
            Rank.THREE, Rank.FOUR, Rank.FIVE, Rank.SIX, Rank.SEVEN, Rank.EIGHT,
            Rank.NINE, Rank.TEN, Rank.JACK, Rank.QUEEN, Rank.KING, Rank.ACE, Rank.TWO
        )
        
        val standardCards = suits.flatMap { suit ->
            ranks.map { rank -> Card(rank, suit) }
        }
        
        // Add Jokers
        val jokers = listOf(
            Card(Rank.JOKER, Suit.SPADES),
            Card(Rank.JOKER, Suit.HEARTS)
        )
        
        return (standardCards + jokers).shuffled()
    }
    
    /**
     * Starts the card trading phase based on player titles.
     */
    private fun startTradingPhase(gameState: GameState) {
        println("DEBUG: Starting trading phase")
        
        // Clear any run notifications when starting trading phase
        _runNotification.value = null
        
        // Find players by title
        val president = gameState.players.find { it.title == PlayerTitle.PRESIDENT }
        val vicePresident = gameState.players.find { it.title == PlayerTitle.VICE_PRESIDENT }
        val viceAss = gameState.players.find { it.title == PlayerTitle.VICE_ASS }
        val ass = gameState.players.find { it.title == PlayerTitle.ASS }
        
        // Determine who needs to give cards
        val tradingActions = mutableMapOf<String, List<Card>>()
        
        // Ass gives 2 best cards to President
        if (ass != null && president != null) {
            val bestCards = ass.hand.sortedByDescending { it.rank.value }.take(2)
            tradingActions[ass.id] = bestCards
            println("DEBUG: ${ass.name} (Ass) must give 2 best cards to ${president.name} (President): ${bestCards.map { it.toString() }}")
        }
        
        // Vice Ass gives 1 best card to Vice President
        if (viceAss != null && vicePresident != null) {
            val bestCard = viceAss.hand.sortedByDescending { it.rank.value }.take(1)
            tradingActions[viceAss.id] = bestCard
            println("DEBUG: ${viceAss.name} (Vice Ass) must give 1 best card to ${vicePresident.name} (Vice President): ${bestCard.map { it.toString() }}")
        }
        
        // Start with giving phase
        val tradingState = gameState.copy(
            phase = GamePhase.TRADING_GIVE,
            tradingCardsGiven = tradingActions,
            currentTradingPlayer = tradingActions.keys.firstOrNull() // Start with first player who needs to give
        )
        
        _gameState.value = tradingState
        
        // If first trading player is AI, handle it automatically
        tradingState.currentTradingPlayer?.let { playerId ->
            val player = tradingState.players.find { it.id == playerId }
            if (player != null && player.id.startsWith("bot")) {
                handleAITrading(tradingState)
            }
        }
    }
    
    /**
     * Handles AI trading decisions.
     */
    private fun handleAITrading(gameState: GameState) {
        viewModelScope.launch {
            delay(2000) // Add delay for visibility
            
            val currentState = _gameState.value ?: return@launch
            val currentTradingPlayer = currentState.currentTradingPlayer ?: return@launch
            val player = currentState.players.find { it.id == currentTradingPlayer } ?: return@launch
            
            // Get the cards this player needs to give
            val cardsToGive = currentState.tradingCardsGiven[currentTradingPlayer] ?: return@launch
            
            println("DEBUG: AI ${player.name} automatically giving cards: ${cardsToGive.map { it.toString() }}")
            
            // Process the trade
            processTradingGive(currentState, cardsToGive)
        }
    }
    
    /**
     * Processes a player giving cards during the trading phase.
     */
    private fun processTradingGive(gameState: GameState, cardsToGive: List<Card>) {
        println("DEBUG TRADING: processTradingGive called with ${cardsToGive.size} cards: ${cardsToGive.map { it.toString() }}")
        
        val currentTradingPlayer = gameState.currentTradingPlayer ?: return
        println("DEBUG TRADING: currentTradingPlayer: $currentTradingPlayer")
        
        val player = gameState.players.find { it.id == currentTradingPlayer } ?: return
        println("DEBUG TRADING: player found: ${player.name} (${player.title})")
        
        // Validate that Ass and Vice Ass players are giving their highest cards
        if (player.title == PlayerTitle.ASS || player.title == PlayerTitle.VICE_ASS) {
            val requiredCardCount = when (player.title) {
                PlayerTitle.ASS -> 2
                PlayerTitle.VICE_ASS -> 1
                else -> 0
            }
            
            println("DEBUG TRADING: Validating highest cards for ${player.title}, required count: $requiredCardCount")
            
            // Get the highest cards this player should give
            val expectedHighestCards = player.hand.sortedByDescending { it.rank.value }.take(requiredCardCount)
            
            // Check if the submitted cards match the highest cards
            val submittedCardsSorted = cardsToGive.sortedByDescending { it.rank.value }
            val expectedCardsSorted = expectedHighestCards.sortedByDescending { it.rank.value }
            
            println("DEBUG TRADING: Expected highest cards: ${expectedCardsSorted.map { it.toString() }}")
            println("DEBUG TRADING: Submitted cards: ${submittedCardsSorted.map { it.toString() }}")
            
            // Convert to sets for comparison to ignore order differences
            val submittedCardsSet = submittedCardsSorted.toSet()
            val expectedCardsSet = expectedCardsSorted.toSet()
            
            println("DEBUG TRADING: Submitted set: ${submittedCardsSet.map { it.toString() }}")
            println("DEBUG TRADING: Expected set: ${expectedCardsSet.map { it.toString() }}")
            
            // Custom validation that treats jokers as equivalent regardless of suit
            if (!areCardSetsEquivalentForTrading(submittedCardsSet, expectedCardsSet)) {
                val titleName = when (player.title) {
                    PlayerTitle.ASS -> "Ass"
                    PlayerTitle.VICE_ASS -> "Vice Ass"
                    else -> ""
                }
                val cardText = if (requiredCardCount == 1) "highest card" else "highest cards"
                val errorMessage = "As $titleName, you must give your $cardText: ${expectedHighestCards.joinToString(", ") { it.toString() }}"
                println("DEBUG TRADING: Validation failed: $errorMessage")
                _validationError.value = errorMessage
                return
            }
        }
        
        println("DEBUG TRADING: Validation passed, proceeding with card transfer")
        
        // Clear any validation errors
        _validationError.value = null
        
        // Remove cards from giver's hand
        val updatedPlayer = player.withCardsRemoved(cardsToGive, emptyList())
        
        // Determine who receives the cards
        val recipient = when (player.title) {
            PlayerTitle.ASS -> gameState.players.find { it.title == PlayerTitle.PRESIDENT }
            PlayerTitle.VICE_ASS -> gameState.players.find { it.title == PlayerTitle.VICE_PRESIDENT }
            else -> null
        } ?: return
        
        // Add cards to recipient's hand
        val updatedRecipient = recipient.copy(hand = (recipient.hand + cardsToGive).sorted())
        
        // Update players
        val updatedPlayers = gameState.players.map { p ->
            when (p.id) {
                updatedPlayer.id -> updatedPlayer
                updatedRecipient.id -> updatedRecipient
                else -> p
            }
        }
        
        // Mark this player as completed and move to next
        val newTradingCompleted = gameState.tradingCompleted + currentTradingPlayer
        val remainingTraders = gameState.tradingCardsGiven.keys.filter { it !in newTradingCompleted }
        val nextTradingPlayer = remainingTraders.firstOrNull()
        
        // Update received cards tracking
        val newTradingReceived = gameState.tradingCardsReceived.toMutableMap()
        newTradingReceived[recipient.id] = (newTradingReceived[recipient.id] ?: emptyList()) + cardsToGive
        
        val newState = gameState.copy(
            players = updatedPlayers,
            tradingCompleted = newTradingCompleted,
            currentTradingPlayer = nextTradingPlayer,
            tradingCardsReceived = newTradingReceived
        )
        
        println("DEBUG: ${player.name} gave ${cardsToGive.size} cards to ${recipient.name}")
        println("DEBUG: Remaining traders: $remainingTraders")
        
        // Check if giving phase is complete
        if (nextTradingPlayer == null) {
            // Start return phase
            startTradingReturnPhase(newState)
        } else {
            _gameState.value = newState
            
            // Handle next AI trader if needed
            val nextPlayer = newState.players.find { it.id == nextTradingPlayer }
            if (nextPlayer != null && nextPlayer.id.startsWith("bot")) {
                handleAITrading(newState)
            }
        }
    }
    
    /**
     * Starts the card return phase where President/Vice President give cards back.
     */
    private fun startTradingReturnPhase(gameState: GameState) {
        println("DEBUG: Starting trading return phase")
        
        // Clear any run notifications when starting return phase
        _runNotification.value = null
        
        // Determine who needs to return cards
        val returnActions = mutableMapOf<String, Int>()
        
        // President returns 2 cards to Ass
        val president = gameState.players.find { it.title == PlayerTitle.PRESIDENT }
        if (president != null && gameState.tradingCardsReceived.containsKey(president.id)) {
            returnActions[president.id] = 2
        }
        
        // Vice President returns 1 card to Vice Ass
        val vicePresident = gameState.players.find { it.title == PlayerTitle.VICE_PRESIDENT }
        if (vicePresident != null && gameState.tradingCardsReceived.containsKey(vicePresident.id)) {
            returnActions[vicePresident.id] = 1
        }
        
        val returnState = gameState.copy(
            phase = GamePhase.TRADING_RETURN,
            tradingCompleted = emptySet(), // Reset for return phase
            currentTradingPlayer = returnActions.keys.firstOrNull()
        )
        
        _gameState.value = returnState
        
        // If first return player is AI, handle it automatically
        returnState.currentTradingPlayer?.let { playerId ->
            val player = returnState.players.find { it.id == playerId }
            if (player != null && player.id.startsWith("bot")) {
                handleAITradingReturn(returnState, returnActions[playerId] ?: 0)
            }
        }
    }
    
    /**
     * Handles AI decisions for returning cards.
     */
    private fun handleAITradingReturn(gameState: GameState, cardsToReturn: Int) {
        viewModelScope.launch {
            delay(2000) // Add delay for visibility
            
            val currentState = _gameState.value ?: return@launch
            val currentTradingPlayer = currentState.currentTradingPlayer ?: return@launch
            val player = currentState.players.find { it.id == currentTradingPlayer } ?: return@launch
            
            // AI returns lowest cards (typical strategy)
            val cardsToGive = player.hand.sortedBy { it.rank.value }.take(cardsToReturn)
            
            println("DEBUG: AI ${player.name} automatically returning ${cardsToReturn} cards: ${cardsToGive.map { it.toString() }}")
            
            // Process the return
            processTradingReturn(currentState, cardsToGive)
        }
    }
    
    /**
     * Processes a player returning cards during the trading phase.
     */
    private fun processTradingReturn(gameState: GameState, cardsToReturn: List<Card>) {
        val currentTradingPlayer = gameState.currentTradingPlayer ?: return
        val player = gameState.players.find { it.id == currentTradingPlayer } ?: return
        
        // Remove cards from returner's hand
        val updatedPlayer = player.withCardsRemoved(cardsToReturn, emptyList())
        
        // Determine who receives the returned cards
        val recipient = when (player.title) {
            PlayerTitle.PRESIDENT -> gameState.players.find { it.title == PlayerTitle.ASS }
            PlayerTitle.VICE_PRESIDENT -> gameState.players.find { it.title == PlayerTitle.VICE_ASS }
            else -> null
        } ?: return
        
        // Add cards to recipient's hand
        val updatedRecipient = recipient.copy(hand = (recipient.hand + cardsToReturn).sorted())
        
        // Update players
        val updatedPlayers = gameState.players.map { p ->
            when (p.id) {
                updatedPlayer.id -> updatedPlayer
                updatedRecipient.id -> updatedRecipient
                else -> p
            }
        }
        
        // Mark this player as completed and move to next
        val newTradingCompleted = gameState.tradingCompleted + currentTradingPlayer
        val returnActions = mutableMapOf<String, Int>()
        
        // Rebuild return actions
        val president = gameState.players.find { it.title == PlayerTitle.PRESIDENT }
        val vicePresident = gameState.players.find { it.title == PlayerTitle.VICE_PRESIDENT }
        if (president != null && gameState.tradingCardsReceived.containsKey(president.id)) {
            returnActions[president.id] = 2
        }
        if (vicePresident != null && gameState.tradingCardsReceived.containsKey(vicePresident.id)) {
            returnActions[vicePresident.id] = 1
        }
        
        val remainingReturners = returnActions.keys.filter { it !in newTradingCompleted }
        val nextTradingPlayer = remainingReturners.firstOrNull()
        
        val newState = gameState.copy(
            players = updatedPlayers,
            tradingCompleted = newTradingCompleted,
            currentTradingPlayer = nextTradingPlayer
        )
        
        println("DEBUG: ${player.name} returned ${cardsToReturn.size} cards to ${recipient.name}")
        println("DEBUG: Remaining returners: $remainingReturners")
        
        // Check if trading is complete
        if (nextTradingPlayer == null) {
            // Trading complete, start playing phase
            startPlayingPhase(newState)
        } else {
            _gameState.value = newState
            
            // Handle next AI returner if needed
            val nextPlayer = newState.players.find { it.id == nextTradingPlayer }
            if (nextPlayer != null && nextPlayer.id.startsWith("bot")) {
                val cardsToReturn = returnActions[nextTradingPlayer] ?: 0
                handleAITradingReturn(newState, cardsToReturn)
            }
        }
    }
    
    /**
     * Starts the playing phase after trading is complete.
     */
    private fun startPlayingPhase(gameState: GameState) {
        println("DEBUG: Trading complete, starting playing phase")
        
        // Find the Ass to start the round
        val assPlayer = gameState.players.find { it.title == PlayerTitle.ASS }
        val assIndex = assPlayer?.let { gameState.players.indexOf(it) } ?: 0
        
        val playingState = gameState.copy(
            phase = GamePhase.PLAYING,
            currentPlayerIndex = assIndex,
            // Clear trading fields
            tradingCardsGiven = emptyMap(),
            tradingCardsReceived = emptyMap(),
            tradingCompleted = emptySet(),
            currentTradingPlayer = null
        )
        
        _gameState.value = playingState
        
        println("DEBUG: Round starts with ${assPlayer?.name} (Ass)")
        
        // Handle AI turn if the Ass is a bot
        if (assPlayer != null && assPlayer.id.startsWith("bot")) {
            handleAITurnIfNeeded(playingState)
        }
    }
    
    /**
     * Compares two sets of cards for trading validation, treating jokers as equivalent regardless of suit.
     * This allows either joker to be selected when giving away the highest card.
     */
    private fun areCardSetsEquivalentForTrading(set1: Set<Card>, set2: Set<Card>): Boolean {
        if (set1.size != set2.size) return false
        
        // Convert cards to rank-only representation for comparison
        val ranks1 = set1.map { it.rank }.sorted()
        val ranks2 = set2.map { it.rank }.sorted()
        
        return ranks1 == ranks2
    }
    
    /**
     * DEBUG: Set up a test scenario to easily trigger pair runs.
     * This gives players specific cards to make pair runs likely.
     */
    fun setupPairRunTest() {
        val currentState = _gameState.value ?: return
        
        // Create specific hands that will make pair runs easy
        // Each player gets different ranges of pairs to avoid burns
        val testHands = mapOf(
            "player1" to listOf(
                // Give player pairs of 3s, 4s, 5s - lowest range
                Card(Rank.THREE, Suit.HEARTS), Card(Rank.THREE, Suit.SPADES),
                Card(Rank.FOUR, Suit.HEARTS), Card(Rank.FOUR, Suit.SPADES),
                Card(Rank.FIVE, Suit.HEARTS), Card(Rank.FIVE, Suit.SPADES),
                // Add some singles to complete hand
                Card(Rank.TEN, Suit.HEARTS), Card(Rank.JACK, Suit.HEARTS),
                Card(Rank.QUEEN, Suit.HEARTS), Card(Rank.KING, Suit.HEARTS),
                Card(Rank.ACE, Suit.HEARTS), Card(Rank.TWO, Suit.HEARTS),
                Card(Rank.JOKER, Suit.SPADES)
            ),
            "bot1" to listOf(
                // Give bot1 pairs that can continue pair runs (6s, 7s, 8s)
                Card(Rank.SIX, Suit.HEARTS), Card(Rank.SIX, Suit.SPADES),
                Card(Rank.SEVEN, Suit.HEARTS), Card(Rank.SEVEN, Suit.SPADES),
                Card(Rank.EIGHT, Suit.HEARTS), Card(Rank.EIGHT, Suit.SPADES),
                // Add some singles
                Card(Rank.TEN, Suit.CLUBS), Card(Rank.JACK, Suit.CLUBS),
                Card(Rank.QUEEN, Suit.CLUBS), Card(Rank.KING, Suit.CLUBS),
                Card(Rank.ACE, Suit.CLUBS), Card(Rank.TWO, Suit.CLUBS),
                Card(Rank.JOKER, Suit.CLUBS)
            ),
            "bot2" to listOf(
                // Give bot2 pairs that can continue (9s, 10s, Jacks)
                Card(Rank.NINE, Suit.HEARTS), Card(Rank.NINE, Suit.SPADES),
                Card(Rank.TEN, Suit.SPADES), Card(Rank.TEN, Suit.DIAMONDS),
                Card(Rank.JACK, Suit.SPADES), Card(Rank.JACK, Suit.DIAMONDS),
                // Add some singles
                Card(Rank.QUEEN, Suit.SPADES), Card(Rank.KING, Suit.SPADES),
                Card(Rank.ACE, Suit.SPADES), Card(Rank.TWO, Suit.SPADES),
                Card(Rank.THREE, Suit.CLUBS), Card(Rank.FOUR, Suit.CLUBS),
                Card(Rank.FIVE, Suit.CLUBS)
            ),
            "bot3" to listOf(
                // Give bot3 pairs that can continue (Queens, Kings, Aces)
                Card(Rank.QUEEN, Suit.DIAMONDS), Card(Rank.QUEEN, Suit.HEARTS),
                Card(Rank.KING, Suit.DIAMONDS), Card(Rank.KING, Suit.HEARTS),
                Card(Rank.ACE, Suit.DIAMONDS), Card(Rank.ACE, Suit.HEARTS),
                // Add some singles
                Card(Rank.TWO, Suit.DIAMONDS), Card(Rank.TWO, Suit.HEARTS),
                Card(Rank.SIX, Suit.CLUBS), Card(Rank.SEVEN, Suit.CLUBS),
                Card(Rank.EIGHT, Suit.CLUBS), Card(Rank.NINE, Suit.CLUBS),
                Card(Rank.JOKER, Suit.DIAMONDS)
            )
        )
        
        // Update each player's hand
        val updatedPlayers = currentState.players.map { player ->
            val newHand = testHands[player.id] ?: player.hand
            player.copy(hand = newHand)
        }
        
        val newState = currentState.copy(players = updatedPlayers)
        _gameState.value = newState
        
        println("DEBUG: Pair run test setup complete!")
        println("DEBUG: Player1 has pairs: 3s, 4s, 5s")
        println("DEBUG: Bot1 has pairs: 6s, 7s, 8s") 
        println("DEBUG: Bot2 has pairs: 9s, 10s, Jacks")
        println("DEBUG: Bot3 has pairs: Queens, Kings, Aces")
        println("DEBUG: Try starting with Two 3s, then bots should continue with 4s→5s→6s→7s→8s...")
    }

    /**
     * Ends the run discard phase and transitions to the next game state.
     */
    private fun endRunDiscardPhase(gameState: GameState): GameState {
        // Reset run state and continue with normal gameplay
        return gameState.copy(
            currentTrick = gameState.currentTrick.copy(
                runDetected = false,
                runParticipants = emptyList()
            )
        )
    }

    /**
     * Moves to the next participant in a run discard phase.
     */
    private fun moveToNextRunParticipant(gameState: GameState) {
        // Update the state and handle next turn
        _gameState.value = gameState
        handleAITurnIfNeeded(gameState)
    }
}