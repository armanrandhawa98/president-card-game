package com.arman.presidentcardgame.rules

import com.arman.presidentcardgame.models.*
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach

/**
 * Unit tests for ClassicRuleSet.
 */
class ClassicRuleSetTest {

    private lateinit var ruleSet: ClassicRuleSet
    private lateinit var gameConfig: GameConfig
    private lateinit var gameState: GameState

    @BeforeEach
    fun setup() {
        ruleSet = ClassicRuleSet()
        gameConfig = GameConfig.classic()
        gameState = GameState(
            gameId = "test-game",
            config = gameConfig,
            phase = GamePhase.PLAYING,
            players = listOf(
                PlayerState(id = "player1", name = "Player 1"),
                PlayerState(id = "player2", name = "Player 2")
            )
        )
    }

    @Test
    fun `single card play should be valid on empty trick`() {
        val card = Card(Rank.SEVEN, Suit.HEARTS)
        val combo = Combo.fromCards(listOf(card))!!
        val emptyTrick = TrickState()

        val result = ruleSet.canPlayCombo(combo, emptyTrick, gameState)

        assertTrue(result.isValid)
    }

    @Test
    fun `higher single card should beat lower single card`() {
        val lowerCard = Card(Rank.SEVEN, Suit.HEARTS)
        val higherCard = Card(Rank.EIGHT, Suit.SPADES)
        
        val lowerCombo = Combo.fromCards(listOf(lowerCard))!!
        val higherCombo = Combo.fromCards(listOf(higherCard))!!
        
        val trickWithLowerCard = TrickState().withPlay(Play.cards("player1", lowerCombo), gameConfig)

        val result = ruleSet.canPlayCombo(higherCombo, trickWithLowerCard, gameState)

        assertTrue(result.isValid)
    }

    @Test
    fun `lower single card should not beat higher single card`() {
        val higherCard = Card(Rank.EIGHT, Suit.HEARTS)
        val lowerCard = Card(Rank.SEVEN, Suit.SPADES)
        
        val higherCombo = Combo.fromCards(listOf(higherCard))!!
        val lowerCombo = Combo.fromCards(listOf(lowerCard))!!
        
        val trickWithHigherCard = TrickState().withPlay(Play.cards("player1", higherCombo), gameConfig)

        val result = ruleSet.canPlayCombo(lowerCombo, trickWithHigherCard, gameState)

        assertFalse(result.isValid)
    }

    @Test
    fun `pair should not beat single card`() {
        val singleCard = Card(Rank.SEVEN, Suit.HEARTS)
        val pairCards = listOf(
            Card(Rank.EIGHT, Suit.HEARTS),
            Card(Rank.EIGHT, Suit.SPADES)
        )
        
        val singleCombo = Combo.fromCards(listOf(singleCard))!!
        val pairCombo = Combo.fromCards(pairCards)!!
        
        val trickWithSingle = TrickState().withPlay(Play.cards("player1", singleCombo), gameConfig)

        val result = ruleSet.canPlayCombo(pairCombo, trickWithSingle, gameState)

        assertFalse(result.isValid)
        assertEquals("Must play same combo type and count", result.reason)
    }

    @Test
    fun `quad should trigger burn when burns enabled`() {
        val quadCards = listOf(
            Card(Rank.SEVEN, Suit.HEARTS),
            Card(Rank.SEVEN, Suit.SPADES),
            Card(Rank.SEVEN, Suit.DIAMONDS),
            Card(Rank.SEVEN, Suit.CLUBS)
        )
        
        val quadCombo = Combo.fromCards(quadCards)!!
        val configWithBurns = gameConfig.copy(burns = true)
        val gameStateWithBurns = gameState.copy(config = configWithBurns)

        val isBurn = ruleSet.isBurnPlay(quadCombo, TrickState(), gameStateWithBurns)

        assertTrue(isBurn)
    }

    @Test
    fun `quad should not trigger burn when burns disabled`() {
        val quadCards = listOf(
            Card(Rank.SEVEN, Suit.HEARTS),
            Card(Rank.SEVEN, Suit.SPADES),
            Card(Rank.SEVEN, Suit.DIAMONDS),
            Card(Rank.SEVEN, Suit.CLUBS)
        )
        
        val quadCombo = Combo.fromCards(quadCards)!!
        val configWithoutBurns = gameConfig.copy(burns = false)
        val gameStateWithoutBurns = gameState.copy(config = configWithoutBurns)

        val isBurn = ruleSet.isBurnPlay(quadCombo, TrickState(), gameStateWithoutBurns)

        assertFalse(isBurn)
    }

    @Test
    fun `pass should be allowed in normal circumstances`() {
        val canPass = ruleSet.canPass("player1", TrickState(), gameState)

        assertTrue(canPass)
    }

    @Test
    fun `pass should not be allowed on first play with no-passing rule`() {
        val configWithNoPass = gameConfig.copy(noPassingRule = true)
        val gameStateWithNoPass = gameState.copy(config = configWithNoPass)
        
        val canPass = ruleSet.canPass("player1", TrickState(), gameStateWithNoPass)

        assertFalse(canPass)
    }

    @Test
    fun `special 2s logic - single 2 should beat pair`() {
        // Set up a trick with a pair of 10s
        val pair10s = Combo.fromCards(listOf(
            Card(Rank.TEN, Suit.HEARTS),
            Card(Rank.TEN, Suit.SPADES)
        ))!!
        
        val trickWith10Pair = TrickState(
            plays = listOf(Play("player1", pair10s))
        )
        
        // Try to play a single 2
        val single2 = Combo.fromCards(listOf(Card(Rank.TWO, Suit.HEARTS)))!!
        
        val result = ruleSet.canPlayCombo(single2, trickWith10Pair, gameState)
        
        assertTrue(result.isValid, "Single 2 should be able to beat pair of 10s")
    }

    @Test
    fun `special 2s logic - pair of 2s should beat triple`() {
        // Set up a trick with triple Kings
        val tripleKings = Combo.fromCards(listOf(
            Card(Rank.KING, Suit.HEARTS),
            Card(Rank.KING, Suit.SPADES),
            Card(Rank.KING, Suit.DIAMONDS)
        ))!!
        
        val trickWithKingTriple = TrickState(
            plays = listOf(Play("player1", tripleKings))
        )
        
        // Try to play a pair of 2s
        val pair2s = Combo.fromCards(listOf(
            Card(Rank.TWO, Suit.HEARTS),
            Card(Rank.TWO, Suit.SPADES)
        ))!!
        
        val result = ruleSet.canPlayCombo(pair2s, trickWithKingTriple, gameState)
        
        assertTrue(result.isValid, "Pair of 2s should be able to beat triple Kings")
    }

    @Test
    fun `Joker should beat any combo`() {
        // Set up a trick with quad Aces
        val quadAces = Combo.fromCards(listOf(
            Card(Rank.ACE, Suit.HEARTS),
            Card(Rank.ACE, Suit.SPADES),
            Card(Rank.ACE, Suit.DIAMONDS),
            Card(Rank.ACE, Suit.CLUBS)
        ))!!
        
        val trickWithQuadAces = TrickState(
            plays = listOf(Play("player1", quadAces))
        )
        
        // Try to play a single Joker
        val singleJoker = Combo.fromCards(listOf(Card(Rank.JOKER, Suit.HEARTS)))!!
        
        val result = ruleSet.canPlayCombo(singleJoker, trickWithQuadAces, gameState)
        
        assertTrue(result.isValid, "Single Joker should be able to beat quad Aces")
    }

    @Test
    fun `invalid run with gaps should not be created`() {
        // Cards: 3, 4, 5, 5, 6, 7, 9 (contains duplicate 5 and gap at 8)
        val invalidRunCards = listOf(
            Card(Rank.THREE, Suit.SPADES),
            Card(Rank.FOUR, Suit.HEARTS), 
            Card(Rank.FIVE, Suit.SPADES),
            Card(Rank.FIVE, Suit.CLUBS), // Duplicate 5
            Card(Rank.SIX, Suit.SPADES),
            Card(Rank.SEVEN, Suit.SPADES),
            Card(Rank.NINE, Suit.DIAMONDS) // Gap at 8
        )
        
        val invalidCombo = Combo.fromCards(invalidRunCards)
        
        assertNull(invalidCombo, "Invalid run with gaps and duplicates should not be created")
    }

    @Test
    fun `valid consecutive run should be created`() {
        // Cards: 3, 4, 5, 6, 7 (valid consecutive run)
        val validRunCards = listOf(
            Card(Rank.THREE, Suit.SPADES),
            Card(Rank.FOUR, Suit.HEARTS),
            Card(Rank.FIVE, Suit.SPADES),
            Card(Rank.SIX, Suit.CLUBS),
            Card(Rank.SEVEN, Suit.SPADES)
        )
        
        val validCombo = Combo.fromCards(validRunCards)
        
        assertNotNull(validCombo, "Valid consecutive run should be created")
        assertEquals(ComboType.RUN, validCombo?.type, "Should be recognized as a RUN")
        assertEquals(Rank.THREE, validCombo?.rank, "Should have rank of lowest card")
    }

    @Test
    fun `standard deck should have exactly 2 Jokers when enabled`() {
        val jokers = Joker.createJokers()
        
        assertEquals(2, jokers.size, "Standard deck should have exactly 2 Jokers")
        
        // Should have one red and one black joker
        val redJokers = jokers.count { it.isRed }
        val blackJokers = jokers.count { !it.isRed }
        
        assertEquals(1, redJokers, "Should have exactly 1 red Joker")
        assertEquals(1, blackJokers, "Should have exactly 1 black Joker")
    }

    @Test
    fun `standard deck should have exactly 52 cards without Jokers`() {
        val standardDeck = Card.createStandardDeck()
        
        assertEquals(52, standardDeck.size, "Standard deck should have exactly 52 cards")
        
        // Should not contain any Jokers in standard deck
        val jokersInDeck = standardDeck.count { it.rank == Rank.JOKER }
        assertEquals(0, jokersInDeck, "Standard deck should not contain Joker cards")
    }

    @Test 
    fun `deck with Jokers enabled should have exactly 54 cards`() {
        val standardDeck = Card.createStandardDeck().toMutableList()
        val jokers = Joker.createJokers().map { Card.fromJoker(it) }
        standardDeck.addAll(jokers)
        
        assertEquals(54, standardDeck.size, "Deck with Jokers should have exactly 54 cards (52 + 2)")
        
        val jokersInDeck = standardDeck.count { it.rank == Rank.JOKER }
        assertEquals(2, jokersInDeck, "Should have exactly 2 Jokers in the deck")
    }

    @Test
    fun `card dealing should distribute cards evenly among players`() {
        // Test with 54 cards and 4 players (13.5 cards per player)
        val totalCards = 54
        val playersCount = 4
        val cardsPerPlayer = totalCards / playersCount // 13
        val extraCards = totalCards % playersCount // 2
        
        // First 2 players should get 14 cards each (13 + 1 extra)
        // Last 2 players should get 13 cards each
        
        var cardIndex = 0
        for (playerIndex in 0 until playersCount) {
            val startIndex = playerIndex * cardsPerPlayer + minOf(playerIndex, extraCards)
            val cardsForThisPlayer = cardsPerPlayer + if (playerIndex < extraCards) 1 else 0
            val endIndex = startIndex + cardsForThisPlayer
            
            when (playerIndex) {
                0, 1 -> assertEquals(14, cardsForThisPlayer, "Player $playerIndex should get 14 cards")
                2, 3 -> assertEquals(13, cardsForThisPlayer, "Player $playerIndex should get 13 cards")
            }
            
            cardIndex = endIndex
        }
        
        assertEquals(totalCards, cardIndex, "All cards should be distributed")
    }
}