package com.arman.presidentcardgame.models

import kotlinx.serialization.Serializable

/**
 * Represents different types of card combinations in President.
 */
@Serializable
enum class ComboType {
    SINGLE,
    PAIR,
    TRIPLE,
    QUAD,
    RUN // Consecutive cards like 5,6,7,8
}

/**
 * Represents a combination of cards that can be played in President.
 */
@Serializable
data class Combo(
    val cards: List<Card>,
    val type: ComboType,
    val rank: Rank, // The primary rank of the combo
    val jokers: List<Joker> = emptyList()
) {
    
    /**
     * Total number of cards including jokers.
     */
    val totalCards: Int get() = cards.size + jokers.size

    /**
     * Returns true if this combo can beat another combo.
     * Rules:
     * - Same type and count
     * - Higher rank
     */
    fun canBeat(other: Combo): Boolean {
        if (type != other.type || totalCards != other.totalCards) {
            return false
        }

        // Higher ranks beat lower ranks
        return rank.value > other.rank.value
    }

    override fun toString(): String {
        val cardStr = cards.joinToString("") { it.toString() }
        val jokerStr = if (jokers.isNotEmpty()) jokers.joinToString("") { it.toString() } else ""
        return "$cardStr$jokerStr"
    }

    companion object {
        /**
         * Creates a combo from a list of cards.
         * Returns null if the cards don't form a valid combo.
         */
        fun fromCards(cards: List<Card>, jokers: List<Joker> = emptyList()): Combo? {
            if (cards.isEmpty()) return null
            
            val sortedCards = cards.sorted()
            val totalCards = cards.size + jokers.size
            
            return when {
                totalCards == 1 -> Combo(cards, ComboType.SINGLE, sortedCards.first().rank, jokers)
                totalCards == 2 && isValidPair(sortedCards, jokers) -> {
                    Combo(cards, ComboType.PAIR, sortedCards.first().rank, jokers)
                }
                totalCards == 3 && isValidTriple(sortedCards, jokers) -> {
                    Combo(cards, ComboType.TRIPLE, sortedCards.first().rank, jokers)
                }
                totalCards == 4 && isValidQuad(sortedCards, jokers) -> {
                    Combo(cards, ComboType.QUAD, sortedCards.first().rank, jokers)
                }
                isValidRun(sortedCards, jokers) -> {
                    Combo(cards, ComboType.RUN, sortedCards.first().rank, jokers)
                }
                else -> null
            }
        }

        private fun isValidPair(cards: List<Card>, jokers: List<Joker>): Boolean {
            val totalJokers = jokers.size
            val uniqueRanks = cards.map { it.rank }.distinct()
            
            return when (totalJokers) {
                0 -> uniqueRanks.size == 1
                1 -> cards.size == 1  // 1 card + 1 joker = pair
                2 -> cards.isEmpty() // 2 jokers = pair
                else -> false
            }
        }

        private fun isValidTriple(cards: List<Card>, jokers: List<Joker>): Boolean {
            val totalJokers = jokers.size
            val uniqueRanks = cards.map { it.rank }.distinct()
            
            return when (totalJokers) {
                0 -> uniqueRanks.size == 1
                1 -> cards.size == 2 && uniqueRanks.size == 1
                2 -> cards.size == 1
                3 -> cards.isEmpty()
                else -> false
            }
        }

        private fun isValidQuad(cards: List<Card>, jokers: List<Joker>): Boolean {
            val totalJokers = jokers.size
            val uniqueRanks = cards.map { it.rank }.distinct()
            
            return when (totalJokers) {
                0 -> uniqueRanks.size == 1
                1 -> cards.size == 3 && uniqueRanks.size == 1
                2 -> cards.size == 2 && uniqueRanks.size == 1
                3 -> cards.size == 1
                4 -> cards.isEmpty()
                else -> false
            }
        }

        private fun isValidRun(cards: List<Card>, jokers: List<Joker>): Boolean {
            val totalCards = cards.size + jokers.size
            if (totalCards < 3) return false // Runs must be at least 3 cards
            if (totalCards > 7) return false // Runs should not exceed 7 cards for balance
            
            if (cards.isEmpty()) return jokers.size >= 3 && jokers.size <= 7
            
            val sortedCards = cards.sortedBy { it.rank.value }
            val ranks = sortedCards.map { it.rank.value }.distinct().sorted()
            
            // Check if ranks form a consecutive sequence
            val minRank = ranks.first()
            val maxRank = ranks.last()
            val expectedLength = maxRank - minRank + 1
            
            // The total cards must equal the expected consecutive length
            if (totalCards != expectedLength) return false
            
            // Check that we have exactly one card for each rank in the sequence
            // (jokers can fill gaps)
            val rankCounts = mutableMapOf<Int, Int>()
            for (card in sortedCards) {
                rankCounts[card.rank.value] = rankCounts.getOrDefault(card.rank.value, 0) + 1
            }
            
            // Each rank in the sequence should appear exactly once
            for (rank in minRank..maxRank) {
                val countForRank = rankCounts.getOrDefault(rank, 0)
                if (countForRank > 1) return false // No duplicates allowed in runs
                if (countForRank == 0) {
                    // This rank is missing, needs to be filled by a joker
                    if (jokers.isEmpty()) return false
                }
            }
            
            // Count how many gaps need to be filled by jokers
            val gapsToFill = expectedLength - ranks.size
            return jokers.size == gapsToFill
        }
    }
}