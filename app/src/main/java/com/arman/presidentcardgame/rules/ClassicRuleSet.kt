package com.arman.presidentcardgame.rules

import com.arman.presidentcardgame.models.*
import javax.inject.Inject

/**
 * Classic President rules implementation.
 * - Standard card hierarchy (2 highest, 3 lowest)
 * - Basic combo types (single, pair, triple, quad)
 * - Optional burns based on config
 */
class ClassicRuleSet @Inject constructor() : RuleSet {

    override fun canPlayCombo(
        combo: Combo,
        currentTrick: TrickState,
        gameState: GameState
    ): PlayValidationResult {
        
        // Check if this is the very first play of the entire game and must include 3♠
        if (gameState.isFirstGame && !gameState.threeOfSpadesStarted) {
            val hasThreeOfSpades = combo.cards.any { card ->
                card.rank == Rank.THREE && card.suit == Suit.SPADES
            }
            if (!hasThreeOfSpades) {
                return PlayValidationResult.invalid("First play must include 3♠")
            }
        }
        
        // First play of trick can be anything
        val currentHighest = currentTrick.currentHighestCombo
        if (currentHighest == null) {
            val isBurn = isBurnPlay(combo, currentTrick, gameState)
            return PlayValidationResult.valid(isBurn)
        }

        // Check for Jokers (auto-bombs) - they can be played on anything
        val hasJoker = combo.cards.any { it.rank == Rank.JOKER } || combo.jokers.isNotEmpty()
        if (hasJoker && gameState.config.jokersEnabled) {
            // Jokers always burn and can be played on any combo
            return PlayValidationResult.valid(true)
        }
        
        // Must match combo type and card count, with special rules for 2s
        if (!canPlayComboType(combo, currentHighest, gameState)) {
            return PlayValidationResult.invalid("Must play same combo type and count")
        }

        // Check for burns first (burns are allowed even if they don't beat the highest combo)
        val isBurn = isBurnPlay(combo, currentTrick, gameState)
        if (isBurn) {
            return PlayValidationResult.valid(isBurn)
        }

        // Check if combo beats current highest (only if not a burn)
        if (!canBeatCombo(combo, currentHighest)) {
            return PlayValidationResult.invalid("Must play higher rank")
        }
        
        return PlayValidationResult.valid(false)
    }

    override fun isBurnPlay(
        combo: Combo,
        currentTrick: TrickState,
        gameState: GameState
    ): Boolean {
        if (!gameState.config.burns) return false
        
        // Jokers are auto-bombs - they always burn regardless of what's on the table
        val hasJoker = combo.cards.any { it.rank == Rank.JOKER } || combo.jokers.isNotEmpty()
        if (hasJoker) return true
        
        // Get the previous play in the current trick
        val previousPlay = currentTrick.plays.lastOrNull { !it.isPass }?.combo
        if (previousPlay == null) return false
        
        // Burns occur when the rank matches the previous play
        // For runs, check if all ranks in the combo match the previous run ranks
        return when {
            combo.type == ComboType.RUN && previousPlay.type == ComboType.RUN -> {
                combo.cards.zip(previousPlay.cards).all { (current, previous) ->
                    current.rank == previous.rank
                }
            }
            else -> {
                // For singles, pairs, triples, quads - check if BOTH rank AND combo type match
                // A pair can only burn another pair, a triple can only burn another triple, etc.
                combo.rank == previousPlay.rank && combo.type == previousPlay.type
            }
        }
    }

    override fun determineTrickWinner(
        trick: TrickState,
        gameState: GameState
    ): String? {
        // Winner is the player who played the last non-pass combo
        return trick.plays.lastOrNull { !it.isPass }?.playerId
    }

    override fun calculateRoundPoints(
        player: PlayerState,
        gameState: GameState
    ): Int {
        if (!gameState.config.pointsMode) return 0
        
        // Points based on finish position
        val totalPlayers = gameState.players.size
        return when (player.finishPosition) {
            1 -> totalPlayers * 2 // President gets most points
            2 -> totalPlayers
            totalPlayers -> -totalPlayers // Scum loses points
            totalPlayers - 1 -> -1
            else -> 0
        }
    }

    override fun canPass(
        playerId: String,
        currentTrick: TrickState,
        gameState: GameState
    ): Boolean {
        // In no-passing rule variant, first player of trick cannot pass
        if (gameState.config.noPassingRule && currentTrick.plays.isEmpty()) {
            return false
        }
        
        return true
    }
    
    /**
     * Checks if the combo type can be played against the current highest combo.
     * Handles special rules for 2s where you need one less 2 to match.
     */
    private fun canPlayComboType(
        combo: Combo,
        currentHighest: Combo,
        gameState: GameState
    ): Boolean {
        // Standard rule: must match exactly
        if (combo.type == currentHighest.type && combo.totalCards == currentHighest.totalCards) {
            return true
        }
        
        // Special 2s rule: You need one less 2 to match OTHER RANKS (not other 2s)
        val has2s = combo.cards.any { it.rank == Rank.TWO }
        val currentHas2s = currentHighest.cards.any { it.rank == Rank.TWO }
        
        if (has2s && !currentHas2s) {
            // Playing 2s on non-2s: You need one less 2 to match the combo
            // E.g., one 2 beats a pair, two 2s beat a triple, etc.
            val expectedCount = currentHighest.totalCards
            val actualCount = combo.totalCards
            
            // The combo type must match what the count would imply
            val expectedType = when (actualCount) {
                1 -> ComboType.SINGLE
                2 -> ComboType.PAIR 
                3 -> ComboType.TRIPLE
                4 -> ComboType.QUAD
                else -> combo.type
            }
            
            return actualCount == expectedCount - 1 && combo.type == expectedType
        }
        
        // If current highest has 2s, or if playing 2s on 2s, follow normal rules
        if (currentHas2s) {
            // Playing on 2s follows normal combo type matching rules
            return combo.type == currentHighest.type && combo.totalCards == currentHighest.totalCards
        }
        
        return false
    }

    /**
     * Checks if a combo can beat another combo, including special 2s rules.
     */
    private fun canBeatCombo(
        combo: Combo,
        currentHighest: Combo
    ): Boolean {
        // For regular matches (same type and count), use standard ranking
        if (combo.type == currentHighest.type && combo.totalCards == currentHighest.totalCards) {
            return combo.rank.value > currentHighest.rank.value
        }
        
        // Special 2s rule: fewer 2s can beat more of other ranks
        val has2s = combo.cards.any { it.rank == Rank.TWO }
        if (has2s) {
            val expectedCount = currentHighest.totalCards
            val actualCount = combo.totalCards
            
            // For 2s, you need one less card to match the combo, and 2s are highest rank
            // The combo type must match what the count would imply
            val expectedType = when (actualCount) {
                1 -> ComboType.SINGLE
                2 -> ComboType.PAIR 
                3 -> ComboType.TRIPLE
                4 -> ComboType.QUAD
                else -> combo.type
            }
            
            if (actualCount == expectedCount - 1 && combo.type == expectedType) {
                return true // 2s automatically beat anything when using special rule
            }
        }
        
        return false
    }

    override fun getValidCombos(
        player: PlayerState,
        currentTrick: TrickState,
        gameState: GameState
    ): List<Combo> {
        val validCombos = mutableListOf<Combo>()
        val allCards = player.hand
        val allJokers = player.jokers
        
        // Generate all possible combinations
        validCombos.addAll(generateSingles(allCards, allJokers))
        validCombos.addAll(generatePairs(allCards, allJokers))
        validCombos.addAll(generateTriples(allCards, allJokers))
        validCombos.addAll(generateQuads(allCards, allJokers))
        
        // Note: Runs are NOT generated as playable combos
        // Runs are detected after 3 consecutive single cards are played by different players
        
        // Filter based on current trick requirements
        return validCombos.filter { combo ->
            canPlayCombo(combo, currentTrick, gameState).isValid
        }
    }

    private fun generateSingles(cards: List<Card>, jokers: List<Joker>): List<Combo> {
        val combos = mutableListOf<Combo>()
        
        // Single cards
        cards.forEach { card ->
            Combo.fromCards(listOf(card))?.let { combos.add(it) }
        }
        
        // Single jokers
        jokers.forEach { joker ->
            Combo.fromCards(emptyList(), listOf(joker))?.let { combos.add(it) }
        }
        
        return combos
    }

    private fun generatePairs(cards: List<Card>, jokers: List<Joker>): List<Combo> {
        val combos = mutableListOf<Combo>()
        val cardsByRank = cards.groupBy { it.rank }
        
        // Natural pairs
        cardsByRank.values.forEach { cardsOfRank ->
            if (cardsOfRank.size >= 2) {
                cardsOfRank.take(2).let { pair ->
                    Combo.fromCards(pair)?.let { combos.add(it) }
                }
            }
        }
        
        // Pairs with jokers
        if (jokers.isNotEmpty()) {
            cards.forEach { card ->
                Combo.fromCards(listOf(card), listOf(jokers.first()))?.let { combos.add(it) }
            }
            
            if (jokers.size >= 2) {
                Combo.fromCards(emptyList(), jokers.take(2))?.let { combos.add(it) }
            }
        }
        
        return combos
    }

    private fun generateTriples(cards: List<Card>, jokers: List<Joker>): List<Combo> {
        val combos = mutableListOf<Combo>()
        val cardsByRank = cards.groupBy { it.rank }
        
        // Natural triples
        cardsByRank.values.forEach { cardsOfRank ->
            if (cardsOfRank.size >= 3) {
                cardsOfRank.take(3).let { triple ->
                    Combo.fromCards(triple)?.let { combos.add(it) }
                }
            }
        }
        
        // Triples with jokers
        if (jokers.isNotEmpty()) {
            cardsByRank.values.forEach { cardsOfRank ->
                if (cardsOfRank.size >= 2) {
                    val combo = Combo.fromCards(cardsOfRank.take(2), listOf(jokers.first()))
                    combo?.let { combos.add(it) }
                }
            }
        }
        
        return combos
    }

    private fun generateQuads(cards: List<Card>, jokers: List<Joker>): List<Combo> {
        val combos = mutableListOf<Combo>()
        val cardsByRank = cards.groupBy { it.rank }
        
        // Natural quads
        cardsByRank.values.forEach { cardsOfRank ->
            if (cardsOfRank.size >= 4) {
                cardsOfRank.take(4).let { quad ->
                    Combo.fromCards(quad)?.let { combos.add(it) }
                }
            }
        }
        
        // Quads with jokers
        if (jokers.isNotEmpty()) {
            cardsByRank.values.forEach { cardsOfRank ->
                when {
                    cardsOfRank.size >= 3 && jokers.isNotEmpty() -> {
                        val combo = Combo.fromCards(cardsOfRank.take(3), listOf(jokers.first()))
                        combo?.let { combos.add(it) }
                    }
                    cardsOfRank.size >= 2 && jokers.size >= 2 -> {
                        val combo = Combo.fromCards(cardsOfRank.take(2), jokers.take(2))
                        combo?.let { combos.add(it) }
                    }
                }
            }
        }
        
        return combos
    }

    private fun generateRuns(cards: List<Card>, jokers: List<Joker>): List<Combo> {
        val combos = mutableListOf<Combo>()
        
        if (cards.size + jokers.size < 3) return combos
        
        val cardsByRank = cards.groupBy { it.rank }
        
        // Try different run lengths (3 to max 7 cards)
        val maxRunLength = minOf(7, cards.size + jokers.size)
        for (runLength in 3..maxRunLength) {
            // Try different starting ranks
            for (startRank in Rank.entries) {
                if (startRank.value + runLength - 1 > Rank.TWO.value) continue
                
                val requiredRanks = (0 until runLength).map { offset ->
                    Rank.entries.find { it.value == startRank.value + offset }
                }.filterNotNull()
                
                if (requiredRanks.size != runLength) continue
                
                val runCards = mutableListOf<Card>()
                var jokersNeeded = 0
                
                for (rank in requiredRanks) {
                    val cardsOfRank = cardsByRank[rank] ?: emptyList()
                    if (cardsOfRank.isNotEmpty()) {
                        runCards.add(cardsOfRank.first()) // Take one card of this rank
                    } else {
                        jokersNeeded++ // Need a joker for this rank
                    }
                }
                
                // Only create the combo if we have enough jokers and the run is valid
                if (jokersNeeded <= jokers.size) {
                    val jokersToUse = jokers.take(jokersNeeded)
                    Combo.fromCards(runCards, jokersToUse)?.let { combo ->
                        // Double-check it's a valid run
                        if (combo.type == ComboType.RUN) {
                            combos.add(combo)
                        }
                    }
                }
            }
        }
        
        return combos.distinctBy { "${it.cards.sortedBy { card -> card.rank.value }}${it.jokers}" }
    }

    /**
     * Generates double runs (e.g., 5-5 6-6 7-7).
     */
    private fun generateDoubleRuns(cards: List<Card>, jokers: List<Joker>): List<Combo> {
        val combos = mutableListOf<Combo>()
        val cardsByRank = cards.groupBy { it.rank }
        
        // Need at least 3 consecutive ranks with 2+ cards each
        for (runLength in 3..6) {
            for (startRank in Rank.entries.dropLast(runLength - 1)) {
                val requiredRanks = (0 until runLength).map { 
                    Rank.entries[startRank.ordinal + it] 
                }
                
                val runCards = mutableListOf<Card>()
                var jokersNeeded = 0
                
                for (rank in requiredRanks) {
                    val availableCards = cardsByRank[rank] ?: emptyList()
                    when {
                        availableCards.size >= 2 -> runCards.addAll(availableCards.take(2))
                        availableCards.size == 1 -> {
                            runCards.add(availableCards.first())
                            jokersNeeded += 1
                        }
                        else -> jokersNeeded += 2
                    }
                }
                
                if (jokersNeeded <= jokers.size) {
                    val jokersToUse = jokers.take(jokersNeeded)
                    Combo.fromCards(runCards, jokersToUse)?.let { combos.add(it) }
                }
            }
        }
        
        return combos
    }

    /**
     * Generates triple runs (e.g., 5-5-5 6-6-6 7-7-7).
     */
    private fun generateTripleRuns(cards: List<Card>, jokers: List<Joker>): List<Combo> {
        val combos = mutableListOf<Combo>()
        val cardsByRank = cards.groupBy { it.rank }
        
        // Need at least 3 consecutive ranks with 3+ cards each
        for (runLength in 3..5) {
            for (startRank in Rank.entries.dropLast(runLength - 1)) {
                val requiredRanks = (0 until runLength).map { 
                    Rank.entries[startRank.ordinal + it] 
                }
                
                val runCards = mutableListOf<Card>()
                var jokersNeeded = 0
                
                for (rank in requiredRanks) {
                    val availableCards = cardsByRank[rank] ?: emptyList()
                    when {
                        availableCards.size >= 3 -> runCards.addAll(availableCards.take(3))
                        availableCards.size == 2 -> {
                            runCards.addAll(availableCards)
                            jokersNeeded += 1
                        }
                        availableCards.size == 1 -> {
                            runCards.add(availableCards.first())
                            jokersNeeded += 2
                        }
                        else -> jokersNeeded += 3
                    }
                }
                
                if (jokersNeeded <= jokers.size) {
                    val jokersToUse = jokers.take(jokersNeeded)
                    Combo.fromCards(runCards, jokersToUse)?.let { combos.add(it) }
                }
            }
        }
        
        return combos
    }
}