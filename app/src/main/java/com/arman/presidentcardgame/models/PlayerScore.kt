package com.arman.presidentcardgame.models

import kotlinx.serialization.Serializable

/**
 * Represents a player's accumulated score across multiple games.
 */
@Serializable
data class PlayerScore(
    val playerId: String,
    val playerName: String,
    val totalPoints: Int = 0,
    val gamesPlayed: Int = 0,
    val presidencies: Int = 0,
    val vicePresidencies: Int = 0,
    val viceAsses: Int = 0,
    val asses: Int = 0
) {
    /**
     * Calculates the average points per game.
     */
    val averagePoints: Double
        get() = if (gamesPlayed > 0) totalPoints.toDouble() / gamesPlayed else 0.0
    
    /**
     * Returns a new PlayerScore with updated statistics after a game.
     */
    fun withGameResult(title: PlayerTitle): PlayerScore {
        val pointsEarned = when (title) {
            PlayerTitle.PRESIDENT -> 2      // +2 points for winning
            PlayerTitle.VICE_PRESIDENT -> 1 // +1 point for 2nd place
            PlayerTitle.NEUTRAL -> 0        // 0 points for middle positions
            PlayerTitle.VICE_ASS -> -1      // -1 point for 2nd to last
            PlayerTitle.ASS -> -2           // -2 points for last place
        }
        
        return copy(
            totalPoints = totalPoints + pointsEarned,
            gamesPlayed = gamesPlayed + 1,
            presidencies = presidencies + if (title == PlayerTitle.PRESIDENT) 1 else 0,
            vicePresidencies = vicePresidencies + if (title == PlayerTitle.VICE_PRESIDENT) 1 else 0,
            viceAsses = viceAsses + if (title == PlayerTitle.VICE_ASS) 1 else 0,
            asses = asses + if (title == PlayerTitle.ASS) 1 else 0
        )
    }
}

/**
 * Manages the leaderboard of player scores.
 */
@Serializable
data class Leaderboard(
    val scores: Map<String, PlayerScore> = emptyMap()
) {
    /**
     * Updates the leaderboard with the results from a completed game.
     */
    fun withGameResults(gameResults: Map<String, PlayerTitle>): Leaderboard {
        val updatedScores = scores.toMutableMap()
        
        gameResults.forEach { (playerId, title) ->
            val currentScore = updatedScores[playerId] ?: PlayerScore(
                playerId = playerId,
                playerName = getPlayerDisplayName(playerId)
            )
            updatedScores[playerId] = currentScore.withGameResult(title)
        }
        
        return copy(scores = updatedScores)
    }
    
    /**
     * Returns scores sorted by total points (descending).
     */
    fun getSortedScores(): List<PlayerScore> {
        return scores.values.sortedByDescending { it.totalPoints }
    }
    
    private fun getPlayerDisplayName(playerId: String): String {
        return when (playerId) {
            "player1" -> "Arman"
            "bot1" -> "Alice"
            "bot2" -> "Bob"
            "bot3" -> "Charlie"
            "bot4" -> "Diana"
            "bot5" -> "Eve"
            else -> playerId
        }
    }
}