package com.arman.presidentcardgame.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Close
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import com.arman.presidentcardgame.models.*
import com.arman.presidentcardgame.ui.theme.CardBackground
import com.arman.presidentcardgame.ui.theme.CardBorder
import com.arman.presidentcardgame.ui.theme.CardRed
import com.arman.presidentcardgame.ui.theme.CardBlack
import com.arman.presidentcardgame.viewmodels.GameViewModel
import com.arman.presidentcardgame.models.*

/**
 * Main game screen showing the table, players, and game state.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameScreen(
    viewModel: GameViewModel,
    onBackToHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    val gameState by viewModel.gameState.collectAsState()
    val validationError by viewModel.validationError.collectAsState()
    val burnNotification by viewModel.burnNotification.collectAsState()
    val runNotification by viewModel.runNotification.collectAsState()

    // Casino color palette
    val casinoFeltGreen = Color(0xFF1B4B3A)
    val casinoLightFelt = Color(0xFF2E6B4E)
    val casinoGold = Color(0xFFF1C40F)
    val casinoIndigo = Color(0xFF395185)
    val casinoIndigoLight = Color(0xFF5A7BB8)
    
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(
                brush = Brush.radialGradient(
                    colors = listOf(casinoLightFelt, casinoFeltGreen),
                    radius = 800f
                )
            )
    ) {
        // Enhanced top bar with divider
        Column {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = casinoFeltGreen.copy(alpha = 0.95f)
                ),
                shape = RoundedCornerShape(topStart = 0.dp, topEnd = 0.dp, bottomStart = 16.dp, bottomEnd = 16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "President",
                        style = MaterialTheme.typography.headlineMedium, // Larger
                        color = casinoGold,
                        fontWeight = FontWeight.ExtraBold, // Bolder
                        letterSpacing = 1.5.sp
                    )
                    
                    // Enhanced Exit button - smaller, cleaner pill with solid gold fill
                    Button(
                        onClick = onBackToHome,
                        modifier = Modifier
                            .height(36.dp)
                            .shadow(6.dp, RoundedCornerShape(18.dp)),
                        shape = RoundedCornerShape(18.dp), // Smaller pill shape
                        colors = ButtonDefaults.buttonColors(
                            containerColor = casinoGold // Solid gold fill
                        ),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp)
                    ) {
                        Text(
                            text = "Exit",
                            color = Color.Black, // Dark text on gold
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            
            // Thin divider line
            Divider(
                modifier = Modifier.fillMaxWidth(),
                thickness = 1.dp,
                color = casinoGold.copy(alpha = 0.3f)
            )
            
            Spacer(modifier = Modifier.height(8.dp))
        }

        if (gameState == null) {
            // Loading or initial state
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator()
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Starting new game...",
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }
        } else {
            // Game content
            gameState?.let { currentGameState ->
                GameContent(
                    gameState = currentGameState,
                    onPlayCards = viewModel::playCombo,
                    onPass = viewModel::pass,
                    viewModel = viewModel,
                    validationError = validationError,
                    burnNotification = burnNotification,
                    runNotification = runNotification,
                    onBackToHome = onBackToHome,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun GameContent(
    gameState: GameState,
    onPlayCards: (Combo) -> Unit,
    onPass: () -> Unit,
    viewModel: GameViewModel,
    validationError: String?,
    burnNotification: String?,
    runNotification: String?,
    onBackToHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Casino color palette
    val casinoFeltGreen = Color(0xFF1B4B3A)
    val casinoLightFelt = Color(0xFF2E6B4E)
    val casinoGold = Color(0xFFF1C40F)
    val casinoIndigo = Color(0xFF395185)
    val casinoIndigoLight = Color(0xFF5A7BB8)
    
    Column(
        modifier = modifier.fillMaxSize()
    ) {
        // Player status panels with enhanced design
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            colors = CardDefaults.cardColors(
                containerColor = Color.Transparent
            ),
            shape = RoundedCornerShape(16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = when (gameState.players.size) {
                        4 -> 12.dp  // Adequate padding to prevent edge cutoff
                        5 -> 8.dp   // Medium padding for 5 players  
                        6 -> 6.dp   // Minimal padding for 6 players
                        else -> 16.dp // Default padding
                    }),
                horizontalArrangement = when (gameState.players.size) {
                    4 -> Arrangement.SpaceEvenly  // Even distribution for 4 players
                    5 -> Arrangement.SpaceEvenly  // Even distribution for 5 players
                    6 -> Arrangement.SpaceEvenly  // Even distribution for 6 players too
                    else -> Arrangement.SpaceEvenly
                }
            ) {
                val cardWidth = when (gameState.players.size) {
                    4 -> 85.dp   // Reduced to ensure all 4 cards fit on screen
                    5 -> 75.dp   // Slightly reduced for 5 players
                    6 -> 62.dp   // Slightly reduced for 6 players
                    else -> 100.dp // Default size
                }
                
                gameState.players.forEach { player ->
                    val isActive = player.id == gameState.currentPlayer?.id
                    PlayerStatusPanel(
                        player = player,
                        isActivePlayer = isActive,
                        gamePhase = gameState.phase,
                        playerCount = gameState.players.size, // Pass player count for layout adjustments
                        modifier = Modifier
                            .width(cardWidth) // Responsive width based on player count
                            .height(140.dp) // Fixed height to ensure uniformity
                    )
                }
            }
        }

        // Center table area
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(bottom = 8.dp),
            colors = CardDefaults.cardColors(
                containerColor = casinoFeltGreen.copy(alpha = 0.9f)
            ),
            shape = RoundedCornerShape(16.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                // Current trick display with card tiles on felt table - only show during actual gameplay
                if (gameState.phase == GamePhase.PLAYING) {
                    Box(
                        modifier = Modifier.padding(bottom = 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        // Felt table in background
                        TrickTableView(
                            gameState = gameState
                        )
                        
                        // Enhanced Burn Notification System
                        burnNotification?.let { message ->
                            EnhancedBurnNotification(
                                message = message,
                                modifier = Modifier.align(Alignment.Center)
                            )
                        }
                        
                        // Enhanced Run Notification System (overlay)
                        runNotification?.let { message ->
                            println("DEBUG UI: Displaying unified run notification: $message")
                            EnhancedRunNotification(
                                message = message,
                                gameState = gameState,
                                modifier = Modifier.align(Alignment.Center)
                            )
                        }
                    }
                }
                
                // Current player turn indicator banner
                if (gameState.phase == GamePhase.PLAYING) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth(0.7f)
                            .padding(vertical = 8.dp),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = Color(0xFF8D6E63) // Wood tone to match table
                        ),
                        border = BorderStroke(2.dp, Color(0xFFFFD700)), // Gold border
                        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            Color(0xFFFFD700).copy(alpha = 0.2f),
                                            Color(0xFFFFA000).copy(alpha = 0.3f),
                                            Color(0xFFFFD700).copy(alpha = 0.2f)
                                        )
                                    )
                                )
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = "Current turn",
                                tint = Color(0xFFFFD700),
                                modifier = Modifier
                                    .size(20.dp)
                                    .padding(end = 8.dp)
                            )
                            Text(
                                text = "${getPlayerDisplayName(gameState.currentPlayer?.id ?: "")}'s Turn",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                ),
                                textAlign = TextAlign.Center
                            )
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = "Current turn",
                                tint = Color(0xFFFFD700),
                                modifier = Modifier
                                    .size(20.dp)
                                    .padding(start = 8.dp)
                            )
                        }
                    }
                }
                
                // Game status (simplified since run info is now in banner)
                when (gameState.phase) {
                    GamePhase.DEALING -> Text("Dealing cards...")
                    GamePhase.TRADING_GIVE -> {
                        TradingPhaseContent(
                            gameState = gameState,
                            gameViewModel = viewModel,
                            isGivingPhase = true
                        )
                    }
                    GamePhase.TRADING_RETURN -> {
                        TradingPhaseContent(
                            gameState = gameState,
                            gameViewModel = viewModel,
                            isGivingPhase = false
                        )
                    }
                    GamePhase.PLAYING -> {
                        // Turn info is already displayed in the banner above
                        // No additional text needed here
                    }
                    GamePhase.ROUND_OVER -> {
                        GameOverResults(
                            rankings = gameState.getFinalRankings(),
                            leaderboard = gameState.leaderboard,
                            onNewGame = { viewModel.startContinuationGame() },
                            onBackToHome = onBackToHome
                        )
                    }
                    GamePhase.MATCH_OVER -> Text("Game Complete!")
                    else -> Text("Setting up...")
                }
            }
        }

        // Human player's hand and controls (only show for player1)
        val humanPlayer = gameState.players.find { it.id == "player1" }
        humanPlayer?.let { player ->
            PlayerHandSection(
                player = player,
                gameState = gameState,
                onPlayCards = onPlayCards,
                onPass = onPass,
                isPlayerTurn = gameState.currentPlayer?.id == "player1" && !player.hasFinished,
                gameViewModel = viewModel,
                validationError = validationError
            )
        }
    }
}

@Composable
private fun PlayerHandSection(
    player: PlayerState,
    gameState: GameState,
    onPlayCards: (Combo) -> Unit,
    onPass: () -> Unit,
    isPlayerTurn: Boolean = true,
    gameViewModel: GameViewModel,
    validationError: String? = null,
    modifier: Modifier = Modifier
) {
    // Casino color palette
    val casinoFeltGreen = Color(0xFF1B4B3A)
    val casinoGold = Color(0xFFF1C40F)
    val casinoIndigo = Color(0xFF395185)
    
    var selectedCards by remember { mutableStateOf(setOf<Card>()) }
    var debugMessage by remember { mutableStateOf("") }
    
    // Clear selection when it's not player's turn
    LaunchedEffect(isPlayerTurn) {
        if (!isPlayerTurn) {
            selectedCards = emptySet()
        }
    }
    
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = casinoFeltGreen.copy(alpha = 0.9f)
        ),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // Player info
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = player.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = player.title.displayName,
                    style = MaterialTheme.typography.bodyMedium,
                    color = casinoGold
                )
            }
            
            // Debug: Show selected cards - with fixed height to prevent layout shift
            Box(
                modifier = Modifier.height(20.dp), // Fixed height to prevent table shifting
                contentAlignment = Alignment.CenterStart
            ) {
                if (selectedCards.isNotEmpty()) {
                    Text(
                        text = "Selected: ${selectedCards.joinToString(", ") { it.toString() }}",
                        style = MaterialTheme.typography.bodySmall,
                        color = casinoGold
                    )
                }
            }
            
            // Show validation errors - with fixed height to prevent layout shift
            Box(
                modifier = Modifier.height(20.dp), // Fixed height to prevent table shifting
                contentAlignment = Alignment.CenterStart
            ) {
                if (validationError != null) {
                    Text(
                        text = "Error: $validationError",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Hand display
            if (player.hand.isNotEmpty()) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(vertical = 8.dp)
                ) {
                    items(player.hand.sorted()) { card ->
                        CardView(
                            card = card,
                            isSelected = selectedCards.contains(card),
                            isDisabled = gameState.runDiscardPhase && player.totalCards <= 1,
                            onCardClick = if (isPlayerTurn) { clickedCard ->
                                selectedCards = if (selectedCards.contains(clickedCard)) {
                                    selectedCards - clickedCard
                                } else {
                                    selectedCards + clickedCard
                                }
                            } else null
                        )
                    }
                }
            }

            // Enhanced action buttons with icons
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Pass Button with close icon
                    EnhancedActionButton(
                        text = "Pass",
                        icon = Icons.Filled.Close,
                        onClick = onPass,
                        backgroundColor = Color.Transparent,
                        textColor = Color(0xFFFFD700),
                        borderColor = Color(0xFFFFD700),
                        enabled = gameState.phase == GamePhase.PLAYING && isPlayerTurn && !gameState.isPlayMandatory(),
                        modifier = Modifier.weight(1f)
                    )

                    // Play/Discard Button with play icon
                    EnhancedActionButton(
                        text = if (gameState.runDiscardPhase) "Discard" else "Play",
                        icon = Icons.Filled.PlayArrow,
                        onClick = {
                            debugMessage = "Button clicked!"
                            if (selectedCards.isNotEmpty()) {
                                debugMessage = "Attempting to ${if (gameState.runDiscardPhase) "discard" else "play"}: ${selectedCards.joinToString(", ")}"
                                
                                if (gameState.runDiscardPhase) {
                                    // During run discard phase, create a dummy combo for any selected cards
                                    val cardsList = selectedCards.toList()
                                    val comboType = when (cardsList.size) {
                                        1 -> ComboType.SINGLE
                                        2 -> ComboType.PAIR
                                        3 -> ComboType.TRIPLE
                                        4 -> ComboType.QUAD
                                        else -> ComboType.SINGLE
                                    }
                                    
                                    val discardCombo = Combo(
                                        cards = cardsList,
                                        type = comboType,
                                        rank = cardsList.first().rank,
                                        jokers = emptyList()
                                    )
                                    
                                    debugMessage = "Created discard combo: ${cardsList.size} cards"
                                    onPlayCards(discardCombo)
                                    selectedCards = emptySet() // Clear selection after discard
                                } else {
                                    // Normal play phase - require valid combo
                                    val combo = Combo.fromCards(selectedCards.toList())
                                    if (combo != null) {
                                        debugMessage = "Created combo: ${combo.type} of ${combo.rank.displayName}"
                                        onPlayCards(combo)
                                        selectedCards = emptySet() // Clear selection after play
                                    } else {
                                        debugMessage = "Failed to create combo from selected cards"
                                    }
                                }
                            } else {
                                debugMessage = "No cards selected"
                            }
                        },
                        backgroundColor = Color(0xFFFFD700),
                        textColor = Color.Black,
                        borderColor = Color(0xFFFFD700),
                        enabled = gameState.phase == GamePhase.PLAYING && isPlayerTurn && selectedCards.isNotEmpty(),
                        modifier = Modifier.weight(1f)
                    )
                    
                    // Hint Button with info icon
                    EnhancedActionButton(
                        text = if (isPlayerTurn) "Hint" else "AI Turn",
                        icon = Icons.Filled.Info,
                        onClick = { 
                            // Debug: Trigger AI turn manually
                            if (!isPlayerTurn) {
                                gameViewModel.triggerAITurn()
                            } else {
                                debugMessage = "Hint: Try selecting cards of the same rank or a sequence!"
                            }
                        },
                        backgroundColor = Color.Transparent,
                        textColor = Color(0xFFFFD700),
                        borderColor = Color(0xFFFFD700),
                        enabled = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                
            }
        }
    }
}

@Composable
private fun CardView(
    card: Card,
    modifier: Modifier = Modifier,
    isSelected: Boolean = false,
    isDisabled: Boolean = false,
    onCardClick: ((Card) -> Unit)? = null
) {
    val cardColor = when (card.suit.color) {
        CardColor.RED -> CardRed
        CardColor.BLACK -> CardBlack
    }

    // Apply the offset to the entire card container so everything moves together
    Box(
        modifier = modifier
            .width(48.dp)
            .height(64.dp)
            .offset(y = if (isSelected) (-8).dp else 0.dp) // Move entire card up when selected
    ) {
        Card(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (onCardClick != null && !isDisabled) {
                        Modifier.clickable { onCardClick(card) }
                    } else Modifier
                )
                .then(
                    if (isSelected) {
                        Modifier.border(3.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(8.dp))
                    } else if (isDisabled) {
                        Modifier.border(1.dp, Color.Gray.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                    } else {
                        Modifier.border(1.dp, CardBorder, RoundedCornerShape(8.dp))
                    }
                ),
            colors = CardDefaults.cardColors(
                containerColor = if (isSelected) 
                    MaterialTheme.colorScheme.primaryContainer 
                else if (isDisabled)
                    CardBackground.copy(alpha = 0.5f)
                else CardBackground
            ),
            shape = RoundedCornerShape(8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = card.rank.displayName,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isDisabled) cardColor.copy(alpha = 0.5f) else cardColor,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = card.suit.symbol,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isDisabled) cardColor.copy(alpha = 0.5f) else cardColor,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun GameOverResults(
    rankings: List<PlayerRanking>,
    leaderboard: Leaderboard,
    onNewGame: () -> Unit,
    onBackToHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Casino color palette
    val casinoFeltGreen = Color(0xFF1B4B3A)
    val casinoLightFelt = Color(0xFF2E6B4E)
    val casinoGold = Color(0xFFF1C40F)
    val casinoIndigo = Color(0xFF395185)
    
    // Animation states
    val infiniteTransition = rememberInfiniteTransition(label = "game_over_animations")
    
    // Confetti burst animation (short burst when screen appears)
    val confettiBurst by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = EaseOutCubic),
            repeatMode = RepeatMode.Restart
        ),
        label = "confetti_burst"
    )
    
    // Emoji pulse animation
    val emojiPulse by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "emoji_pulse"
    )
    
    // Emoji rotation animation
    val emojiRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 15f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "emoji_rotation"
    )
    
    Box(
        modifier = modifier.fillMaxSize()
    ) {
        // Enhanced background with vignette effect
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(casinoLightFelt, casinoFeltGreen),
                        radius = 800f
                    )
                )
                // Add subtle vignette overlay for card prominence
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.1f),
                            Color.Black.copy(alpha = 0.2f)
                        ),
                        radius = 600f
                    )
                )
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
        // Enhanced Game Over Header with animations
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(bottom = 32.dp)
        ) {
            // Animated party emojis
            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "🎉",
                    style = MaterialTheme.typography.headlineLarge,
                    modifier = Modifier
                        .scale(emojiPulse)
                        .rotate(emojiRotation)
                )
                
                // Main Game Over text with felt green for contrast
                Text(
                    text = "Game Over!",
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontSize = 36.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 2.sp
                    ),
                    color = Color(0xFF2E7D32), // Felt green color
                    modifier = Modifier
                        .background(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color(0xFFFFD700), // Gold
                                    Color(0xFFF1C40F), // Medium gold
                                    Color(0xFFB8860B)  // Dark gold
                                )
                            ),
                            shape = RoundedCornerShape(8.dp)
                        )
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .drawWithContent {
                            // Gold gradient text effect
                            drawContent()
                        }
                )
                
                Text(
                    text = "🎉",
                    style = MaterialTheme.typography.headlineLarge,
                    modifier = Modifier
                        .scale(emojiPulse)
                        .rotate(-emojiRotation)
                )
            }
            
            // Confetti effect indicators (subtle sparkles)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 16.dp)
            ) {
                repeat(5) { index ->
                    Text(
                        text = "✨",
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier
                            .scale(0.8f + (confettiBurst * 0.4f))
                            .alpha(0.6f + (confettiBurst * 0.4f))
                            .offset(
                                x = (sin(confettiBurst * PI * 2 + index * 0.8) * 10).dp,
                                y = (cos(confettiBurst * PI * 2 + index * 0.6) * 5).dp
                            )
                    )
                }
            }
        }

        // Enhanced Game Results Card with wood grain panel
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            // Wood grain background panel
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .offset(y = 4.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color(0xFF8D6E63) // Wood tone
                ),
                shape = RoundedCornerShape(20.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Spacer(modifier = Modifier.height(200.dp))
            }
            
            // Main results card with shadow and gold accents
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(12.dp, RoundedCornerShape(20.dp)),
                colors = CardDefaults.cardColors(
                    containerColor = casinoFeltGreen.copy(alpha = 0.95f)
                ),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(2.dp, casinoGold),
                elevation = CardDefaults.cardElevation(defaultElevation = 12.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp)
                ) {
                    // Enhanced title with icon
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(bottom = 20.dp)
                    ) {
                        Text(
                            text = "🏆",
                            style = MaterialTheme.typography.headlineMedium,
                            modifier = Modifier.padding(end = 12.dp)
                        )
                        Text(
                            text = "Game Results",
                            style = MaterialTheme.typography.headlineSmall,
                            color = casinoGold,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.sp
                        )
                    }

                    // Enhanced ranking items with staggered slide-in animations
                    rankings.forEachIndexed { index, ranking ->
                        AnimatedRankingItem(
                            ranking = ranking, 
                            leaderboard = leaderboard,
                            isWinner = index == 0,
                            animationDelay = index * 150, // Staggered 150ms delay
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                        
                        if (ranking != rankings.last()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(1.dp)
                                    .background(
                                        brush = Brush.horizontalGradient(
                                            colors = listOf(
                                                Color.Transparent,
                                                casinoGold.copy(alpha = 0.5f),
                                                Color.Transparent
                                            )
                                        )
                                    )
                                    .padding(vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }
        
        Spacer(modifier = Modifier.height(20.dp))
        
        // Enhanced Overall Leaderboard Card with fade-in animation
        AnimatedLeaderboardSection(
            rankings = rankings,
            leaderboard = leaderboard,
            casinoFeltGreen = casinoFeltGreen,
            casinoGold = casinoGold,
            animationDelay = rankings.size * 150 + 500 // Fade in after results reveal
        )
        
        Spacer(modifier = Modifier.height(32.dp))

        // Enhanced Premium Action Buttons
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            EnhancedActionButton(
                text = "🏠 Back to Home",
                onClick = onBackToHome,
                isPrimary = true, // Made primary for uniform styling
                modifier = Modifier.weight(1f)
            )
            
            EnhancedActionButton(
                text = "🔄 Play Again",
                onClick = onNewGame,
                isPrimary = true,
                modifier = Modifier.weight(1f)
            )
        }
        } // Close Column
    } // Close Box
}

@Composable
private fun RankingItem(
    ranking: PlayerRanking,
    leaderboard: Leaderboard,
    modifier: Modifier = Modifier
) {
    // Casino color palette
    val casinoGold = Color(0xFFF1C40F)
    val casinoIndigoLight = Color(0xFF5A7BB8)
    
    val pointsEarned = when (ranking.title) {
        PlayerTitle.PRESIDENT -> 2      // +2 points for winning
        PlayerTitle.VICE_PRESIDENT -> 1 // +1 point for 2nd place
        PlayerTitle.NEUTRAL -> 0        // 0 points for middle positions
        PlayerTitle.VICE_ASS -> -1      // -1 point for 2nd to last
        PlayerTitle.ASS -> -2           // -2 points for last place
    }
    
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = "${ranking.playerName} (${ranking.position}${getPositionSuffix(ranking.position)})",
                style = MaterialTheme.typography.bodyLarge,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "+$pointsEarned points",
                style = MaterialTheme.typography.bodySmall,
                color = casinoGold
            )
        }
        
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = ranking.title.emoji,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(end = 8.dp)
            )
            
            Text(
                text = ranking.title.displayName,
                style = MaterialTheme.typography.bodyMedium,
                color = when (ranking.title) {
                    PlayerTitle.PRESIDENT -> casinoGold
                    PlayerTitle.VICE_PRESIDENT -> casinoIndigoLight
                    PlayerTitle.VICE_ASS -> Color(0xFFE74C3C)
                    PlayerTitle.ASS -> Color(0xFFE74C3C)
                    else -> Color.White
                },
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun EnhancedRankingItem(
    ranking: PlayerRanking,
    leaderboard: Leaderboard,
    isWinner: Boolean = false,
    modifier: Modifier = Modifier
) {
    // Casino color palette
    val casinoGold = Color(0xFFF1C40F)
    val silverColor = Color(0xFFC0C0C0)
    val bronzeColor = Color(0xFFCD7F32)
    val redColor = Color(0xFFE74C3C)
    
    val pointsEarned = when (ranking.title) {
        PlayerTitle.PRESIDENT -> 2      // +2 points for winning
        PlayerTitle.VICE_PRESIDENT -> 1 // +1 point for 2nd place
        PlayerTitle.NEUTRAL -> 0        // 0 points for middle positions
        PlayerTitle.VICE_ASS -> -1      // -1 point for 2nd to last
        PlayerTitle.ASS -> -2           // -2 points for last place
    }
    
    // Medal icons and colors based on ranking
    val (medalIcon, titleColor, backgroundTint) = when (ranking.title) {
        PlayerTitle.PRESIDENT -> Triple(ranking.title.emoji, casinoGold, casinoGold.copy(alpha = 0.1f))
        PlayerTitle.VICE_PRESIDENT -> Triple(ranking.title.emoji, silverColor, silverColor.copy(alpha = 0.1f))
        PlayerTitle.NEUTRAL -> Triple(ranking.title.emoji, Color.White, Color.White.copy(alpha = 0.1f))
        PlayerTitle.VICE_ASS -> Triple(ranking.title.emoji, bronzeColor, bronzeColor.copy(alpha = 0.1f))
        PlayerTitle.ASS -> Triple(ranking.title.emoji, redColor, redColor.copy(alpha = 0.1f))
    }
    
    Card(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (isWinner) {
                    Modifier
                        .shadow(8.dp, RoundedCornerShape(12.dp))
                        .background(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    casinoGold.copy(alpha = 0.2f),
                                    casinoGold.copy(alpha = 0.1f),
                                    casinoGold.copy(alpha = 0.2f)
                                )
                            ),
                            shape = RoundedCornerShape(12.dp)
                        )
                } else Modifier
            ),
        colors = CardDefaults.cardColors(
            containerColor = backgroundTint
        ),
        shape = RoundedCornerShape(12.dp),
        border = if (isWinner) BorderStroke(2.dp, casinoGold) else null,
        elevation = CardDefaults.cardElevation(defaultElevation = if (isWinner) 6.dp else 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left side - Player info with winner crown
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                if (isWinner) {
                    Text(
                        text = "👑",
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.padding(end = 8.dp)
                    )
                }
                
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = ranking.playerName,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = " (${ranking.position}${getPositionSuffix(ranking.position)})",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                    }
                    Text(
                        text = "+$pointsEarned points",
                        style = MaterialTheme.typography.bodyMedium,
                        color = casinoGold,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            
            // Right side - Medal and title with clean alignment
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = medalIcon,
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.scale(1.2f)
                )
                
                Text(
                    text = ranking.title.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    color = titleColor,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                )
            }
        }
    }
}

@Composable
private fun LeaderboardItem(
    rank: Int,
    playerScore: PlayerScore,
    modifier: Modifier = Modifier
) {
    // Casino color palette
    val casinoGold = Color(0xFFF1C40F)
    
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = "#$rank",
                style = MaterialTheme.typography.titleMedium,
                color = when (rank) {
                    1 -> casinoGold
                    2 -> Color(0xFFC0C0C0) // Silver
                    3 -> Color(0xFFCD7F32) // Bronze
                    else -> Color.White
                },
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(end = 12.dp)
            )
            
            Column {
                Text(
                    text = playerScore.playerName,
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${playerScore.gamesPlayed} games played",
                    style = MaterialTheme.typography.bodySmall,
                    color = casinoGold.copy(alpha = 0.8f)
                )
            }
        }
        
        Column(
            horizontalAlignment = Alignment.End
        ) {
            Text(
                text = "${playerScore.totalPoints} pts",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = casinoGold
            )
        }
    }
}

@Composable
private fun EnhancedLeaderboardItem(
    rank: Int,
    playerScore: PlayerScore,
    isCurrentPlayer: Boolean = false,
    modifier: Modifier = Modifier
) {
    // Casino color palette
    val casinoGold = Color(0xFFF1C40F)
    val silverColor = Color(0xFFC0C0C0)
    val bronzeColor = Color(0xFFCD7F32)
    
    // Rank colors and icons
    val (rankColor, rankIcon) = when (rank) {
        1 -> Pair(casinoGold, "🥇")
        2 -> Pair(silverColor, "🥈") 
        3 -> Pair(bronzeColor, "🥉")
        else -> Pair(Color.White, "#$rank")
    }
    
    Card(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (isCurrentPlayer) {
                    Modifier
                        .background(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    casinoGold.copy(alpha = 0.15f),
                                    casinoGold.copy(alpha = 0.08f),
                                    casinoGold.copy(alpha = 0.15f)
                                )
                            ),
                            shape = RoundedCornerShape(12.dp)
                        )
                        .border(
                            1.dp,
                            casinoGold.copy(alpha = 0.5f),
                            RoundedCornerShape(12.dp)
                        )
                } else Modifier
            ),
        colors = CardDefaults.cardColors(
            containerColor = if (isCurrentPlayer) 
                casinoGold.copy(alpha = 0.05f) 
            else Color.Transparent
        ),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isCurrentPlayer) 4.dp else 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left side - Rank and player info
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                // Rank indicator
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(
                            color = rankColor.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(20.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (rank <= 3) {
                        Text(
                            text = rankIcon,
                            style = MaterialTheme.typography.titleMedium
                        )
                    } else {
                        Text(
                            text = "#$rank",
                            style = MaterialTheme.typography.titleSmall,
                            color = rankColor,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                
                Spacer(modifier = Modifier.width(16.dp))
                
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = playerScore.playerName,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = if (isCurrentPlayer) FontWeight.ExtraBold else FontWeight.Bold
                        )
                        if (isCurrentPlayer) {
                            Text(
                                text = " (You)",
                                style = MaterialTheme.typography.bodyMedium,
                                color = casinoGold,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Text(
                        text = "${playerScore.gamesPlayed} games played",
                        style = MaterialTheme.typography.bodySmall,
                        color = casinoGold.copy(alpha = 0.8f)
                    )
                }
            }
            
            // Right side - Points with enhanced styling
            Column(
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = "${playerScore.totalPoints} pts",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = casinoGold,
                    letterSpacing = 0.5.sp
                )
            }
        }
    }
}

@Composable
private fun EnhancedActionButton(
    text: String,
    onClick: () -> Unit,
    isPrimary: Boolean = true,
    modifier: Modifier = Modifier
) {
    // Casino color palette
    val casinoGold = Color(0xFFF1C40F)
    val casinoGoldDark = Color(0xFFB8860B)
    
    // Animation states for interactions
    var isPressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.95f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessHigh
        ),
        label = "button_scale"
    )
    
    val shadowElevation by animateFloatAsState(
        targetValue = if (isPressed) 4f else 8f,
        animationSpec = tween(150),
        label = "shadow_elevation"
    )
    
    // Colors based on button type
    val (backgroundColor, textColor, borderColor) = if (isPrimary) {
        Triple(casinoGold, Color.Black, casinoGoldDark)
    } else {
        Triple(Color.Transparent, casinoGold, casinoGold)
    }
    
    Card(
        modifier = modifier
            .scale(scale)
            .shadow(shadowElevation.dp, RoundedCornerShape(16.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                onClick()
            },
        colors = CardDefaults.cardColors(
            containerColor = backgroundColor
        ),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(2.dp, borderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = shadowElevation.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    brush = if (isPrimary) {
                        Brush.verticalGradient(
                            colors = listOf(
                                casinoGold,
                                casinoGoldDark
                            )
                        )
                    } else {
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.Transparent
                            )
                        )
                    }
                )
                .padding(vertical = 16.dp, horizontal = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.titleMedium,
                color = textColor,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                textAlign = TextAlign.Center
            )
        }
    }
    
    // Handle press state
    LaunchedEffect(key1 = Unit) {
        // This will be used for tap animations if needed
    }
}

@Composable
private fun AnimatedRankingItem(
    ranking: PlayerRanking,
    leaderboard: Leaderboard,
    isWinner: Boolean = false,
    animationDelay: Int = 0,
    modifier: Modifier = Modifier
) {
    // Slide-in animation with staggered delay
    var visible by remember { mutableStateOf(false) }
    val offsetX by animateFloatAsState(
        targetValue = if (visible) 0f else 300f,
        animationSpec = tween(
            durationMillis = 500,
            delayMillis = animationDelay,
            easing = EaseOutCubic
        ),
        label = "slide_in_x"
    )
    
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(
            durationMillis = 500,
            delayMillis = animationDelay,
            easing = EaseOutCubic
        ),
        label = "fade_in"
    )
    
    // Winner crown drop animation
    val crownOffset by animateFloatAsState(
        targetValue = if (visible && isWinner) 0f else -50f,
        animationSpec = tween(
            durationMillis = 800,
            delayMillis = animationDelay + 300,
            easing = EaseOutBounce
        ),
        label = "crown_drop"
    )
    
    LaunchedEffect(key1 = Unit) {
        delay(50) // Small initial delay
        visible = true
    }
    
    Box(
        modifier = modifier
            .offset(x = offsetX.dp)
            .alpha(alpha)
    ) {
        EnhancedRankingItem(
            ranking = ranking,
            leaderboard = leaderboard,
            isWinner = isWinner
        )
        
        // Animated crown for winner
        if (isWinner && visible) {
            Text(
                text = "👑",
                style = MaterialTheme.typography.headlineLarge,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset(x = (-10).dp, y = crownOffset.dp)
                    .scale(1.2f)
            )
        }
    }
}

@Composable
private fun AnimatedLeaderboardSection(
    rankings: List<PlayerRanking>,
    leaderboard: Leaderboard,
    casinoFeltGreen: Color,
    casinoGold: Color,
    animationDelay: Int = 0
) {
    // Fade-in animation for entire leaderboard
    var visible by remember { mutableStateOf(false) }
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(
            durationMillis = 800,
            delayMillis = animationDelay,
            easing = EaseInOutCubic
        ),
        label = "leaderboard_fade_in"
    )
    
    val scale by animateFloatAsState(
        targetValue = if (visible) 1f else 0.8f,
        animationSpec = tween(
            durationMillis = 800,
            delayMillis = animationDelay,
            easing = EaseOutCubic
        ),
        label = "leaderboard_scale"
    )
    
    LaunchedEffect(key1 = Unit) {
        visible = true
    }
    
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .alpha(alpha)
            .scale(scale)
    ) {
        // Wood grain background panel
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .offset(y = 4.dp),
            colors = CardDefaults.cardColors(
                containerColor = Color(0xFF8D6E63) // Wood tone
            ),
            shape = RoundedCornerShape(20.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
        ) {
            Spacer(modifier = Modifier.height(150.dp))
        }
        
        // Main leaderboard card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(12.dp, RoundedCornerShape(20.dp)),
            colors = CardDefaults.cardColors(
                containerColor = casinoFeltGreen.copy(alpha = 0.95f)
            ),
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(2.dp, casinoGold),
            elevation = CardDefaults.cardElevation(defaultElevation = 12.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp)
            ) {
                // Enhanced title with icon
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(bottom = 20.dp)
                ) {
                    Text(
                        text = "📊",
                        style = MaterialTheme.typography.headlineMedium,
                        modifier = Modifier.padding(end = 12.dp)
                    )
                    Text(
                        text = "Overall Leaderboard",
                        style = MaterialTheme.typography.headlineSmall,
                        color = casinoGold,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp
                    )
                }

                // Create complete leaderboard including all players from current game
                val allPlayerIds = rankings.map { it.playerId }.toSet()
                val completeScores = mutableMapOf<String, PlayerScore>()
                
                // Add existing scores
                completeScores.putAll(leaderboard.scores)
                
                // Add any missing players with default scores
                allPlayerIds.forEach { playerId ->
                    if (!completeScores.containsKey(playerId)) {
                        completeScores[playerId] = PlayerScore(
                            playerId = playerId,
                            playerName = getPlayerDisplayNameFromRankings(playerId, rankings)
                        )
                    }
                }
                
                val sortedScores = completeScores.values.sortedByDescending { it.totalPoints }
                sortedScores.forEachIndexed { index, playerScore ->
                    EnhancedLeaderboardItem(
                        rank = index + 1,
                        playerScore = playerScore,
                        isCurrentPlayer = playerScore.playerId == "player1", // Assuming player1 is current player
                        modifier = Modifier.padding(vertical = 6.dp)
                    )
                    if (index < sortedScores.size - 1) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(
                                    brush = Brush.horizontalGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            casinoGold.copy(alpha = 0.3f),
                                            Color.Transparent
                                        )
                                    )
                                )
                                .padding(vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EnhancedRunNotification(
    message: String,
    gameState: GameState,
    modifier: Modifier = Modifier
) {
    // Animation states for the enhanced run notification
    var visible by remember { mutableStateOf(false) }
    val infiniteTransition = rememberInfiniteTransition(label = "run_effects")
    
    // Slide-in and fade animations
    val slideOffset by animateFloatAsState(
        targetValue = if (visible) 0f else -100f,
        animationSpec = tween(
            durationMillis = 500,
            easing = EaseOutBounce
        ),
        label = "slide_in"
    )
    
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(
            durationMillis = 400,
            easing = EaseOutCubic
        ),
        label = "fade_in"
    )
    
    // Lightning pulse animation (more dramatic than flame flicker)
    val lightningPulse by infiniteTransition.animateFloat(
        initialValue = 0.8f,
        targetValue = 1.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(300, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "lightning_pulse"
    )
    
    // Glow pulse animation for outer shadow
    val glowIntensity by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 0.8f,
        animationSpec = infiniteRepeatable(
            animation = tween(600, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_pulse"
    )
    
    // Sparkle particles fade effect
    val particleAlpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(
            durationMillis = 800,
            delayMillis = if (visible) 300 else 0,
            easing = EaseOutCubic
        ),
        label = "particle_fade"
    )
    
    // Smart duration: stay visible until run discard phase ends
    LaunchedEffect(key1 = message, key2 = gameState.runDiscardPhase) {
        visible = true
        
        // Stay visible as long as we're in run discard phase
        // When phase ends, wait a bit then fade out
        if (!gameState.runDiscardPhase) {
            delay(1500) // Show for 1.5s after discard phase ends
            visible = false
        }
    }
    
    // Auto-hide when run phase ends
    LaunchedEffect(key1 = gameState.runDiscardPhase) {
        if (!gameState.runDiscardPhase && visible) {
            delay(1500)
            visible = false
        }
    }
    
    // Centered pill banner with proper sizing
    Box(
        modifier = modifier
            .offset(y = slideOffset.dp)
            .alpha(alpha)
            .fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        // Outer glow effect (purple/indigo theme)
        Card(
            modifier = Modifier
                .fillMaxWidth(0.75f) // Same width as burn banner
                .shadow(
                    elevation = 24.dp,
                    shape = RoundedCornerShape(25.dp),
                    ambientColor = Color(0xFF8E44AD).copy(alpha = glowIntensity),
                    spotColor = Color(0xFF3F51B5).copy(alpha = glowIntensity)
                ),
            colors = CardDefaults.cardColors(containerColor = Color.Transparent),
            shape = RoundedCornerShape(25.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            // Main banner with gradient background
            Box(
                modifier = Modifier
                    .background(
                        // Purple/indigo gradient for run theme
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xFF6A0080), // Deep purple
                                Color(0xFF8E44AD), // Medium purple
                                Color(0xFF3F51B5), // Indigo
                                Color(0xFF7B1FA2)  // Purple accent
                            )
                        ),
                        shape = RoundedCornerShape(25.dp)
                    )
                    .border(
                        width = 2.dp,
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xFFFFD700).copy(alpha = 0.8f),
                                Color(0xFFFFFFFF).copy(alpha = 0.6f),
                                Color(0xFFFFD700).copy(alpha = 0.8f)
                            )
                        ),
                        shape = RoundedCornerShape(25.dp)
                    )
                    .padding(horizontal = 20.dp, vertical = 16.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    // Line 1: Lightning with "Run Detected!"
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Animated lightning bolt
                        Text(
                            text = "⚡",
                            fontSize = 18.sp,
                            modifier = Modifier
                                .scale(lightningPulse)
                                .padding(end = 6.dp)
                        )
                        
                        // Main "Run Detected!" text
                        Text(
                            text = "Run Detected!",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.5.sp,
                                shadow = Shadow(
                                    color = Color.Black.copy(alpha = 0.7f),
                                    offset = Offset(2f, 2f),
                                    blurRadius = 4f
                                )
                            ),
                            fontSize = 20.sp,
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )
                        
                        // Second lightning bolt
                        Text(
                            text = "⚡",
                            fontSize = 18.sp,
                            modifier = Modifier
                                .scale(lightningPulse)
                                .padding(start = 6.dp)
                        )
                    }
                    
                    // Line 2: Player names who are in the run
                    if (gameState.runDiscardParticipants.isNotEmpty()) {
                        val playerNames = gameState.runDiscardParticipants.mapNotNull { playerId ->
                            gameState.players.find { it.id == playerId }?.name
                        }
                        
                        if (playerNames.isNotEmpty()) {
                            Text(
                                text = "Players: ${playerNames.joinToString(", ")}",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 0.5.sp,
                                    shadow = Shadow(
                                        color = Color.Black.copy(alpha = 0.5f),
                                        offset = Offset(1f, 1f),
                                        blurRadius = 2f
                                    )
                                ),
                                fontSize = 13.sp,
                                color = Color.White.copy(alpha = 0.95f),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                    }
                    
                    // Line 3: Discard instruction
                    Text(
                        text = "Discard your run cards!",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 0.3.sp,
                            shadow = Shadow(
                                color = Color.Black.copy(alpha = 0.5f),
                                offset = Offset(1f, 1f),
                                blurRadius = 2f
                            )
                        ),
                        fontSize = 12.sp,
                        color = Color.White.copy(alpha = 0.9f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
        }
        
        // Electric particles around the banner
        if (visible) {
            repeat(6) { index ->
                Box(
                    modifier = Modifier
                        .offset(
                            x = (30 + index * 20).dp * (if (index % 2 == 0) 1 else -1),
                            y = (-15 + sin(index * 0.8) * 8).dp
                        )
                        .alpha(particleAlpha * 0.8f)
                ) {
                    Text(
                        text = if (index % 3 == 0) "⚡" else if (index % 3 == 1) "💫" else "✨",
                        fontSize = (10 + index % 3 * 2).sp,
                        modifier = Modifier.scale(0.7f + lightningPulse * 0.2f)
                    )
                }
            }
        }
    }
}

@Composable
private fun EnhancedBurnNotification(
    message: String,
    modifier: Modifier = Modifier
) {
    // Animation states for the enhanced burn notification
    var visible by remember { mutableStateOf(false) }
    val infiniteTransition = rememberInfiniteTransition(label = "burn_effects")
    
    // Slide-in and fade animations
    val slideOffset by animateFloatAsState(
        targetValue = if (visible) 0f else -100f,
        animationSpec = tween(
            durationMillis = 500,
            easing = EaseOutBounce
        ),
        label = "slide_in"
    )
    
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(
            durationMillis = 400,
            easing = EaseOutCubic
        ),
        label = "fade_in"
    )
    
    // Flame flicker animation (more subtle)
    val flameFlicker by infiniteTransition.animateFloat(
        initialValue = 0.9f,
        targetValue = 1.1f,
        animationSpec = infiniteRepeatable(
            animation = tween(400, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "flame_flicker"
    )
    
    // Glow pulse animation for outer shadow
    val glowIntensity by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 0.7f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_pulse"
    )
    
    // Sparkle particles fade out animation
    val particleAlpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(
            durationMillis = 1000,
            delayMillis = if (visible) 200 else 0,
            easing = EaseOutCubic
        ),
        label = "particle_fade"
    )
    
    // Auto-dismiss after 2.5 seconds
    LaunchedEffect(key1 = message) {
        visible = true
        delay(2500)
        visible = false
    }
    
    // Centered pill banner with proper sizing
    Box(
        modifier = modifier
            .offset(y = slideOffset.dp)
            .alpha(alpha)
            .fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        // Outer glow effect
        Card(
            modifier = Modifier
                .fillMaxWidth(0.75f) // 75% width as requested
                .shadow(
                    elevation = 24.dp,
                    shape = RoundedCornerShape(25.dp),
                    ambientColor = Color(0xFFFF6D00).copy(alpha = glowIntensity),
                    spotColor = Color(0xFFFF3D00).copy(alpha = glowIntensity)
                ),
            colors = CardDefaults.cardColors(containerColor = Color.Transparent),
            shape = RoundedCornerShape(25.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            // Main banner with gradient background
            Box(
                modifier = Modifier
                    .background(
                        // Enhanced gradient: deep red → orange → gold
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xFF8B0000), // Deep red
                                Color(0xFFFF4500), // Orange red  
                                Color(0xFFFF8C00), // Dark orange
                                Color(0xFFFFD700)  // Gold
                            )
                        ),
                        shape = RoundedCornerShape(25.dp)
                    )
                    .border(
                        width = 2.dp,
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xFFFFD700).copy(alpha = 0.8f),
                                Color(0xFFFFFFFF).copy(alpha = 0.6f),
                                Color(0xFFFFD700).copy(alpha = 0.8f)
                            )
                        ),
                        shape = RoundedCornerShape(25.dp)
                    )
                    .padding(horizontal = 20.dp, vertical = 18.dp) // Slightly taller for three lines
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    // Line 1: Big bold with animated flames
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Smaller animated flame
                        Text(
                            text = "🔥",
                            fontSize = 18.sp, // Smaller as requested
                            modifier = Modifier
                                .scale(flameFlicker)
                                .padding(end = 6.dp)
                        )
                        
                        // Main "Burn!" text
                        Text(
                            text = "Burn!",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.5.sp,
                                shadow = Shadow(
                                    color = Color.Black.copy(alpha = 0.7f),
                                    offset = Offset(2f, 2f),
                                    blurRadius = 4f
                                )
                            ),
                            fontSize = 22.sp,
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )
                        
                        // Second smaller animated flame
                        Text(
                            text = "🔥",
                            fontSize = 18.sp,
                            modifier = Modifier
                                .scale(flameFlicker)
                                .padding(start = 6.dp)
                        )
                    }
                    
                    // Line 2: Smaller subtitle
                    Text(
                        text = "All cards cleared!",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.5.sp,
                            shadow = Shadow(
                                color = Color.Black.copy(alpha = 0.5f),
                                offset = Offset(1f, 1f),
                                blurRadius = 2f
                            )
                        ),
                        fontSize = 14.sp,
                        color = Color.White.copy(alpha = 0.95f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
        }
        
        // Sparkle/confetti particles that fade out after 1s
        if (visible) {
            repeat(6) { index ->
                Box(
                    modifier = Modifier
                        .offset(
                            x = (30 + index * 20).dp * (if (index % 2 == 0) 1 else -1),
                            y = (-15 + sin(index * 0.8) * 8).dp
                        )
                        .alpha(particleAlpha * 0.8f)
                ) {
                    Text(
                        text = if (index % 3 == 0) "✨" else if (index % 3 == 1) "💫" else "⭐",
                        fontSize = (10 + index % 3 * 2).sp,
                        modifier = Modifier.scale(0.7f + flameFlicker * 0.3f)
                    )
                }
            }
        }
    }
}

/**
 * Helper function to get proper player display name
 */
private fun getPlayerDisplayName(playerId: String, players: List<PlayerState>): String {
    val player = players.find { it.id == playerId }
    return player?.name ?: playerId
}

/**
 * Helper function to get proper player display name from rankings
 */
private fun getPlayerDisplayNameFromRankings(playerId: String, rankings: List<PlayerRanking>): String {
    val ranking = rankings.find { it.playerId == playerId }
    return ranking?.playerName ?: when (playerId) {
        "player1" -> "Arman"
        "bot1" -> "Alice"
        "bot2" -> "Bob"
        "bot3" -> "Charlie"
        else -> playerId
    }
}

/**
 * Helper function to format combo display with full card details
 */
private fun formatComboDisplay(combo: Combo?): String {
    return when {
        combo == null -> "null"
        combo.cards.isEmpty() && combo.jokers.isEmpty() -> "Empty combo"
        else -> {
            val cardStrings = mutableListOf<String>()
            
            // Add regular cards
            combo.cards.forEach { card ->
                cardStrings.add("${card.rank.displayName}${card.suit.symbol}")
            }
            
            // Add jokers
            combo.jokers.forEach { _ ->
                cardStrings.add("🃏")
            }
            
            cardStrings.joinToString(" ")
        }
    }
}

/**
 * Helper function to get position suffix (1st, 2nd, 3rd, 4th, etc.)
 */
private fun getPositionSuffix(position: Int): String {
    return when (position % 10) {
        1 -> if (position % 100 == 11) "th" else "st"
        2 -> if (position % 100 == 12) "th" else "nd"
        3 -> if (position % 100 == 13) "th" else "rd"
        else -> "th"
    }
}

@Composable
private fun TradingPhaseContent(
    gameState: GameState,
    gameViewModel: GameViewModel,
    isGivingPhase: Boolean,
    modifier: Modifier = Modifier
) {
    val currentTradingPlayer = gameState.currentTradingPlayer
    val currentPlayer = gameState.players.find { it.id == currentTradingPlayer }
    val isHumanPlayer = currentTradingPlayer == "player1"
    
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Phase title
        Text(
            text = if (isGivingPhase) "Card Trading - Giving Phase" else "Card Trading - Return Phase",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        // Current player info
        if (currentPlayer != null) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (isHumanPlayer) "Your turn!" else "${currentPlayer.name}'s turn",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    val tradingInfo = getTradingInfo(currentPlayer, gameState, isGivingPhase)
                    Text(
                        text = tradingInfo,
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center
                    )
                    
                    if (!isHumanPlayer) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "AI is making decision...",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
        
        Spacer(modifier = Modifier.height(24.dp))
        
        // Show human player's hand if it's their turn
        if (isHumanPlayer && currentPlayer != null) {
            Spacer(modifier = Modifier.height(16.dp))
            
            // Card selection UI
            val currentPlayer = gameState.players.find { it.id == "player1" }
            if (currentPlayer != null && gameState.currentTradingPlayer == "player1") {
                val requiredCount = when (currentPlayer.title) {
                    PlayerTitle.ASS -> 2
                    PlayerTitle.VICE_ASS -> 1
                    PlayerTitle.PRESIDENT -> gameState.tradingCardsReceived["player1"]?.size ?: 0
                    PlayerTitle.VICE_PRESIDENT -> gameState.tradingCardsReceived["player1"]?.size ?: 0
                    else -> 0
                }
                
                if (requiredCount > 0) {
                    TradingCardSelection(
                        cards = currentPlayer.hand,
                        requiredCount = requiredCount,
                        onCardsSelected = { selectedCards ->
                            gameViewModel.submitTradingCards(selectedCards)
                        },
                        isGivingPhase = gameState.phase == GamePhase.TRADING_GIVE
                    )
                } else {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(100.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Waiting for other players...",
                                style = MaterialTheme.typography.bodyLarge,
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(100.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Waiting for your turn...",
                            style = MaterialTheme.typography.bodyLarge,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        // Trading progress
        Text(
            text = "Trading Progress: ${gameState.tradingCompleted.size} completed",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun getTradingInfo(player: PlayerState, gameState: GameState, isGivingPhase: Boolean): String {
    return if (isGivingPhase) {
        when (player.title) {
            PlayerTitle.ASS -> "Must give 2 best cards to President"
            PlayerTitle.VICE_ASS -> "Must give 1 best card to Vice President"
            else -> "Waiting for others to trade"
        }
    } else {
        when (player.title) {
            PlayerTitle.PRESIDENT -> "Return 2 cards to Ass"
            PlayerTitle.VICE_PRESIDENT -> "Return 1 card to Vice Ass"
            else -> "Waiting for others to return cards"
        }
    }
}

@Composable
private fun TradingCardSelection(
    cards: List<Card>,
    requiredCount: Int,
    onCardsSelected: (List<Card>) -> Unit,
    isGivingPhase: Boolean
) {
    // Casino color palette
    val casinoGold = Color(0xFFF1C40F)
    val casinoIndigo = Color(0xFF395185)
    
    var selectedCards by remember { mutableStateOf(setOf<Card>()) }
    
    Column {
        Text(
            text = "Select cards to ${if (isGivingPhase) "give" else "return"}:",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        
        // Cards grid
        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            contentPadding = PaddingValues(4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.height(120.dp)
        ) {
            items(cards.sorted()) { card ->
                val isSelected = card in selectedCards
                Card(
                    modifier = Modifier
                        .aspectRatio(0.7f)
                        .clickable {
                            selectedCards = if (isSelected) {
                                selectedCards - card
                            } else if (selectedCards.size < requiredCount) {
                                selectedCards + card
                            } else {
                                selectedCards
                            }
                        },
                    colors = CardDefaults.cardColors(
                        containerColor = if (isSelected) 
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
                        else 
                            MaterialTheme.colorScheme.surface
                    ),
                    border = if (isSelected) 
                        BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
                    else null
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = card.rank.displayName,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (card.suit == Suit.HEARTS || card.suit == Suit.DIAMONDS) 
                                Color.Red else Color.Black
                        )
                        Text(
                            text = card.suit.symbol,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (card.suit == Suit.HEARTS || card.suit == Suit.DIAMONDS) 
                                Color.Red else Color.Black
                        )
                    }
                }
            }
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        // Selection info
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Color(0xFF1B4B3A).copy(alpha = 0.8f),
                    shape = RoundedCornerShape(8.dp)
                )
                .padding(16.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Selected: ${selectedCards.size}/$requiredCount",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = casinoGold
            )
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        // Submit button completely separate from other containers
        val isEnabled = selectedCards.size == requiredCount
        println("DEBUG BUTTON: requiredCount=$requiredCount, selectedSize=${selectedCards.size}, isEnabled=$isEnabled")
        
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 32.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .width(160.dp)
                    .height(60.dp)
                    .background(
                        color = if (isEnabled) Color(0xFF1B4B3A) else Color(0xFF1B4B3A).copy(alpha = 0.5f),
                        shape = RoundedCornerShape(30.dp)
                    )
                    .border(
                        BorderStroke(
                            3.dp, 
                            if (isEnabled) casinoGold else casinoGold.copy(alpha = 0.5f)
                        ),
                        shape = RoundedCornerShape(30.dp)
                    )
                    .clickable(enabled = isEnabled) {
                        println("DEBUG BUTTON: Submit button clicked with ${selectedCards.size} cards")
                        onCardsSelected(selectedCards.toList())
                    }
                    .shadow(12.dp, RoundedCornerShape(30.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "SUBMIT",
                    color = if (isEnabled) casinoGold else casinoGold.copy(alpha = 0.5f),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp
                )
            }
        }
        
        // Add bottom padding to ensure button is fully visible
        Spacer(modifier = Modifier.height(32.dp))
    }
}

@Composable
private fun CasinoButton(
    text: String,
    onClick: () -> Unit,
    backgroundColor: Color,
    textColor: Color,
    modifier: Modifier = Modifier,
    borderColor: Color? = null,
    enabled: Boolean = true
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .heightIn(min = 56.dp) // Ensure minimum height
            .shadow(8.dp, RoundedCornerShape(28.dp)),
        shape = RoundedCornerShape(28.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = backgroundColor,
            disabledContainerColor = backgroundColor.copy(alpha = 0.5f),
            contentColor = if (enabled) textColor else textColor.copy(alpha = 0.5f),
            disabledContentColor = textColor.copy(alpha = 0.5f)
        ),
        border = if (enabled) {
            borderColor?.let { androidx.compose.foundation.BorderStroke(2.dp, it) }
        } else {
            borderColor?.let { androidx.compose.foundation.BorderStroke(2.dp, it.copy(alpha = 0.5f)) }
        },
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = 8.dp,
            pressedElevation = 4.dp,
            disabledElevation = 4.dp
        ),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Text(
            text = text,
            color = if (enabled) textColor else textColor.copy(alpha = 0.5f),
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp
        )
    }
}

@Composable
fun TrickTableView(
    gameState: GameState,
    modifier: Modifier = Modifier
) {
    // Enhanced wooden table colors - lighter, warmer tones
    val woodLight = Color(0xFFD7CCC8)      // Light cream wood for main surface  
    val woodMedium = Color(0xFFBCAAA4)     // Medium brown for transitions
    val woodDark = Color(0xFF8D6E63)       // Darker brown for depth
    val woodAccent = Color(0xFFA1887F)     // Accent color for grain
    
    Card(
        modifier = modifier.size(400.dp, 300.dp),
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 16.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    // Enhanced wooden surface with lighter base
                    Brush.radialGradient(
                        colors = listOf(
                            woodLight,
                            woodMedium,
                            woodDark
                        ),
                        radius = 300f,
                        center = Offset(200f, 150f)
                    )
                )
                .padding(32.dp),
            contentAlignment = Alignment.Center
        ) {
            // Inner shadow effect for depth
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.1f)
                            ),
                            radius = 200f,
                            center = Offset(200f, 150f)
                        )
                    )
            )
            
            // Enhanced wood grain effect
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                woodAccent.copy(alpha = 0.2f),
                                Color.Transparent,
                                woodAccent.copy(alpha = 0.15f),
                                Color.Transparent,
                                woodAccent.copy(alpha = 0.25f),
                                Color.Transparent
                            )
                        )
                    )
            )
            
            // Content area
            val currentTrickPlays = gameState.currentTrick.plays.filter { !it.isPass }
            val mostRecentPlay = currentTrickPlays.lastOrNull()
            
            if (mostRecentPlay != null) {
                // Display only the most recent play on the table
                TrickCardGroup(
                    play = mostRecentPlay,
                    playerName = getPlayerDisplayName(mostRecentPlay.playerId, gameState.players)
                )
            } else {
                // No cards played yet
                Text(
                    text = "Play your cards!",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color(0xFFFFE0B2), // Warm cream color that works well on wood
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun TrickCardGroup(
    play: Play,
    playerName: String
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // Player name label
        Text(
            text = playerName,
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xFFF1C40F),
            fontWeight = FontWeight.Bold
        )
        
        // Card tiles arranged based on combo type
        val cards = play.combo?.cards ?: return
        when {
            cards.size == 1 -> {
                // Single card
                AnimatedVisibility(
                    visible = true,
                    enter = slideInVertically(
                        initialOffsetY = { -40 },
                        animationSpec = tween(250)
                    ) + fadeIn(animationSpec = tween(200))
                ) {
                    CardTile(card = cards[0])
                }
            }
            cards.size == 2 && cards[0].rank == cards[1].rank -> {
                // Pair - side by side
                AnimatedVisibility(
                    visible = true,
                    enter = slideInVertically(
                        initialOffsetY = { -40 },
                        animationSpec = tween(250)
                    ) + fadeIn(animationSpec = tween(200))
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy((-40).dp)
                    ) {
                        cards.forEach { card ->
                            CardTile(card = card)
                        }
                    }
                }
            }
            cards.size >= 3 -> {
                // Run or higher multiple - overlapped arrangement
                AnimatedVisibility(
                    visible = true,
                    enter = slideInVertically(
                        initialOffsetY = { -40 },
                        animationSpec = tween(250)
                    ) + fadeIn(animationSpec = tween(200))
                ) {
                    Box {
                        cards.forEachIndexed { index, card ->
                            CardTile(
                                card = card,
                                modifier = Modifier.offset(x = (index * 30).dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CardTile(
    card: Card,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.size(100.dp, 140.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
    ) {
        Box(
            modifier = Modifier.fillMaxSize()
        ) {
            val cardColor = if (card.suit == Suit.HEARTS || card.suit == Suit.DIAMONDS) Color.Red else Color.Black
            
            // Top-left corner: Rank
            Text(
                text = card.rank.displayName,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp),
                color = cardColor,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp)
            )
            
            // Center: Card-specific suit pattern
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 24.dp)
            ) {
                CardSuitPattern(
                    rank = card.rank,
                    suit = card.suit,
                    color = cardColor
                )
            }
            
            // Bottom-right corner: Rank (rotated 180 degrees)
            Text(
                text = card.rank.displayName,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp),
                color = cardColor,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(8.dp)
                    .graphicsLayer {
                        rotationZ = 180f
                    }
            )
        }
    }
}

@Composable
fun CardSuitPattern(
    rank: Rank,
    suit: Suit,
    color: Color
) {
    val symbol = suit.symbol
    val fontSize = 16.sp
    
    when (rank) {
        Rank.ACE -> {
            // Single large suit in center
            Text(
                text = symbol,
                fontSize = 32.sp,
                color = color,
                modifier = Modifier.fillMaxSize(),
                textAlign = TextAlign.Center
            )
        }
        Rank.TWO -> {
            // Two suits vertically aligned
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(text = symbol, fontSize = fontSize, color = color)
                Text(
                    text = symbol, 
                    fontSize = fontSize, 
                    color = color,
                    modifier = Modifier.graphicsLayer { rotationZ = 180f }
                )
            }
        }
        Rank.THREE -> {
            // Three suits vertically
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(text = symbol, fontSize = fontSize, color = color)
                Text(text = symbol, fontSize = fontSize, color = color)
                Text(
                    text = symbol, 
                    fontSize = fontSize, 
                    color = color,
                    modifier = Modifier.graphicsLayer { rotationZ = 180f }
                )
            }
        }
        Rank.FOUR -> {
            // Four suits in corners
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(text = symbol, fontSize = fontSize, color = color)
                    Text(text = symbol, fontSize = fontSize, color = color)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = symbol, 
                        fontSize = fontSize, 
                        color = color,
                        modifier = Modifier.graphicsLayer { rotationZ = 180f }
                    )
                    Text(
                        text = symbol, 
                        fontSize = fontSize, 
                        color = color,
                        modifier = Modifier.graphicsLayer { rotationZ = 180f }
                    )
                }
            }
        }
        Rank.FIVE -> {
            // Five suits: four corners + center
            Box(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = symbol, fontSize = fontSize, color = color)
                        Text(text = symbol, fontSize = fontSize, color = color)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = symbol, 
                            fontSize = fontSize, 
                            color = color,
                            modifier = Modifier.graphicsLayer { rotationZ = 180f }
                        )
                        Text(
                            text = symbol, 
                            fontSize = fontSize, 
                            color = color,
                            modifier = Modifier.graphicsLayer { rotationZ = 180f }
                        )
                    }
                }
                Text(
                    text = symbol,
                    fontSize = fontSize,
                    color = color,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
        }
        Rank.SIX -> {
            // Six suits in two columns
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    verticalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxHeight()
                ) {
                    Text(text = symbol, fontSize = fontSize, color = color)
                    Text(text = symbol, fontSize = fontSize, color = color)
                    Text(
                        text = symbol, 
                        fontSize = fontSize, 
                        color = color,
                        modifier = Modifier.graphicsLayer { rotationZ = 180f }
                    )
                }
                Column(
                    verticalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxHeight()
                ) {
                    Text(text = symbol, fontSize = fontSize, color = color)
                    Text(text = symbol, fontSize = fontSize, color = color)
                    Text(
                        text = symbol, 
                        fontSize = fontSize, 
                        color = color,
                        modifier = Modifier.graphicsLayer { rotationZ = 180f }
                    )
                }
            }
        }
        Rank.SEVEN -> {
            // Seven suits: six in columns + one center top
            Box(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        verticalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Text(text = symbol, fontSize = fontSize, color = color)
                        Text(text = symbol, fontSize = fontSize, color = color)
                        Text(
                            text = symbol, 
                            fontSize = fontSize, 
                            color = color,
                            modifier = Modifier.graphicsLayer { rotationZ = 180f }
                        )
                    }
                    Column(
                        verticalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Text(text = symbol, fontSize = fontSize, color = color)
                        Text(text = symbol, fontSize = fontSize, color = color)
                        Text(
                            text = symbol, 
                            fontSize = fontSize, 
                            color = color,
                            modifier = Modifier.graphicsLayer { rotationZ = 180f }
                        )
                    }
                }
                Text(
                    text = symbol,
                    fontSize = fontSize,
                    color = color,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .offset(y = 16.dp)
                )
            }
        }
        Rank.EIGHT -> {
            // Eight suits: six in columns + two center
            Box(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        verticalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Text(text = symbol, fontSize = fontSize, color = color)
                        Text(text = symbol, fontSize = fontSize, color = color)
                        Text(
                            text = symbol, 
                            fontSize = fontSize, 
                            color = color,
                            modifier = Modifier.graphicsLayer { rotationZ = 180f }
                        )
                    }
                    Column(
                        verticalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Text(text = symbol, fontSize = fontSize, color = color)
                        Text(text = symbol, fontSize = fontSize, color = color)
                        Text(
                            text = symbol, 
                            fontSize = fontSize, 
                            color = color,
                            modifier = Modifier.graphicsLayer { rotationZ = 180f }
                        )
                    }
                }
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(text = symbol, fontSize = fontSize, color = color)
                    Text(
                        text = symbol, 
                        fontSize = fontSize, 
                        color = color,
                        modifier = Modifier.graphicsLayer { rotationZ = 180f }
                    )
                }
            }
        }
        Rank.NINE -> {
            // Nine suits: eight in columns + one center
            Box(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        verticalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Text(text = symbol, fontSize = fontSize, color = color)
                        Text(text = symbol, fontSize = fontSize, color = color)
                        Text(text = symbol, fontSize = fontSize, color = color)
                        Text(
                            text = symbol, 
                            fontSize = fontSize, 
                            color = color,
                            modifier = Modifier.graphicsLayer { rotationZ = 180f }
                        )
                    }
                    Column(
                        verticalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Text(text = symbol, fontSize = fontSize, color = color)
                        Text(text = symbol, fontSize = fontSize, color = color)
                        Text(text = symbol, fontSize = fontSize, color = color)
                        Text(
                            text = symbol, 
                            fontSize = fontSize, 
                            color = color,
                            modifier = Modifier.graphicsLayer { rotationZ = 180f }
                        )
                    }
                }
                Text(
                    text = symbol,
                    fontSize = fontSize,
                    color = color,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
        }
        Rank.TEN -> {
            // Ten suits: eight in columns + two center
            Box(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        verticalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Text(text = symbol, fontSize = fontSize, color = color)
                        Text(text = symbol, fontSize = fontSize, color = color)
                        Text(text = symbol, fontSize = fontSize, color = color)
                        Text(
                            text = symbol, 
                            fontSize = fontSize, 
                            color = color,
                            modifier = Modifier.graphicsLayer { rotationZ = 180f }
                        )
                    }
                    Column(
                        verticalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Text(text = symbol, fontSize = fontSize, color = color)
                        Text(text = symbol, fontSize = fontSize, color = color)
                        Text(text = symbol, fontSize = fontSize, color = color)
                        Text(
                            text = symbol, 
                            fontSize = fontSize, 
                            color = color,
                            modifier = Modifier.graphicsLayer { rotationZ = 180f }
                        )
                    }
                }
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = symbol, 
                        fontSize = fontSize, 
                        color = color,
                        modifier = Modifier.offset(y = (-8).dp)
                    )
                    Text(
                        text = symbol, 
                        fontSize = fontSize, 
                        color = color,
                        modifier = Modifier
                            .graphicsLayer { rotationZ = 180f }
                            .offset(y = 8.dp)
                    )
                }
            }
        }
        Rank.JACK -> {
            // Jack: Show 'J' with suit symbols like traditional playing cards
            Box(modifier = Modifier.fillMaxSize()) {
                // Top-left corner: small rank and suit
                Column(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .offset(x = 4.dp, y = 4.dp)
                ) {
                    Text(
                        text = "J",
                        fontSize = 8.sp,
                        color = color,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = symbol,
                        fontSize = 8.sp,
                        color = color
                    )
                }
                
                // Bottom-right corner: small rank and suit (rotated)
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = (-4).dp, y = (-4).dp)
                        .graphicsLayer { rotationZ = 180f }
                ) {
                    Text(
                        text = "J",
                        fontSize = 8.sp,
                        color = color,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = symbol,
                        fontSize = 8.sp,
                        color = color
                    )
                }
                
                // Large central figure representation
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = symbol,
                        fontSize = 16.sp,
                        color = color
                    )
                    Text(
                        text = "J",
                        fontSize = 20.sp,
                        color = color,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = symbol,
                        fontSize = 16.sp,
                        color = color,
                        modifier = Modifier.graphicsLayer { rotationZ = 180f }
                    )
                }
            }
        }
        Rank.QUEEN -> {
            // Queen: Show 'Q' with suit symbols like traditional playing cards
            Box(modifier = Modifier.fillMaxSize()) {
                // Top-left corner: small rank and suit
                Column(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .offset(x = 4.dp, y = 4.dp)
                ) {
                    Text(
                        text = "Q",
                        fontSize = 8.sp,
                        color = color,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = symbol,
                        fontSize = 8.sp,
                        color = color
                    )
                }
                
                // Bottom-right corner: small rank and suit (rotated)
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = (-4).dp, y = (-4).dp)
                        .graphicsLayer { rotationZ = 180f }
                ) {
                    Text(
                        text = "Q",
                        fontSize = 8.sp,
                        color = color,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = symbol,
                        fontSize = 8.sp,
                        color = color
                    )
                }
                
                // Large central figure representation
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = symbol,
                        fontSize = 16.sp,
                        color = color
                    )
                    Text(
                        text = "Q",
                        fontSize = 20.sp,
                        color = color,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = symbol,
                        fontSize = 16.sp,
                        color = color,
                        modifier = Modifier.graphicsLayer { rotationZ = 180f }
                    )
                }
            }
        }
        Rank.KING -> {
            // King: Show 'K' with suit symbols like traditional playing cards
            Box(modifier = Modifier.fillMaxSize()) {
                // Top-left corner: small rank and suit
                Column(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .offset(x = 4.dp, y = 4.dp)
                ) {
                    Text(
                        text = "K",
                        fontSize = 8.sp,
                        color = color,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = symbol,
                        fontSize = 8.sp,
                        color = color
                    )
                }
                
                // Bottom-right corner: small rank and suit (rotated)
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = (-4).dp, y = (-4).dp)
                        .graphicsLayer { rotationZ = 180f }
                ) {
                    Text(
                        text = "K",
                        fontSize = 8.sp,
                        color = color,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = symbol,
                        fontSize = 8.sp,
                        color = color
                    )
                }
                
                // Large central figure representation
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = symbol,
                        fontSize = 16.sp,
                        color = color
                    )
                    Text(
                        text = "K",
                        fontSize = 20.sp,
                        color = color,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = symbol,
                        fontSize = 16.sp,
                        color = color,
                        modifier = Modifier.graphicsLayer { rotationZ = 180f }
                    )
                }
            }
        }
        // Other special cards (Joker, etc.) show single large symbol
        else -> {
            Text(
                text = symbol,
                fontSize = 32.sp,
                color = color,
                modifier = Modifier.fillMaxSize(),
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun PlayerStatusPanel(
    player: PlayerState,
    isActivePlayer: Boolean,
    gamePhase: GamePhase,
    playerCount: Int = 4, // Add player count parameter
    modifier: Modifier = Modifier
) {
    // Enhanced role-based background tints and visual elements
    val (roleIcon, roleTint, roleGradient) = when (player.title) {
        PlayerTitle.PRESIDENT -> Triple(
            player.title.emoji, // Use PlayerTitle.emoji instead of hardcoded 👑
            Color(0xFFFFD700), // Gold
            listOf(Color(0xFFFFD700).copy(alpha = 0.3f), Color(0xFFF1C40F).copy(alpha = 0.2f))
        )
        PlayerTitle.VICE_PRESIDENT -> Triple(
            player.title.emoji, // Use PlayerTitle.emoji instead of hardcoded 🥈
            Color(0xFFC0C0C0), // Silver
            listOf(Color(0xFFC0C0C0).copy(alpha = 0.3f), Color(0xFFB0B0B0).copy(alpha = 0.2f))
        )
        PlayerTitle.NEUTRAL -> Triple(
            player.title.emoji, // Use PlayerTitle.emoji instead of empty string
            Color(0xFF757575), // Gray
            listOf(Color(0xFF757575).copy(alpha = 0.2f), Color(0xFF616161).copy(alpha = 0.1f))
        )
        PlayerTitle.VICE_ASS -> Triple(
            player.title.emoji, // Use PlayerTitle.emoji instead of hardcoded 🥉
            Color(0xFFCD853F), // Bronze
            listOf(Color(0xFFCD853F).copy(alpha = 0.3f), Color(0xFFB8860B).copy(alpha = 0.2f))
        )
        PlayerTitle.ASS -> Triple(
            player.title.emoji, // Use PlayerTitle.emoji instead of hardcoded 😞
            Color(0xFFE74C3C), // Red
            listOf(Color(0xFFE74C3C).copy(alpha = 0.3f), Color(0xFFC0392B).copy(alpha = 0.2f))
        )
    }

    Card(
        modifier = modifier
            .padding(horizontal = when (playerCount) {
                6 -> 1.dp   // Minimal horizontal padding for 6 players
                5 -> 2.dp   // Small padding for 5 players
                else -> 4.dp // Normal padding for 4 or fewer players
            })
            .shadow(
                elevation = 6.dp, // Fixed elevation for all cards
                shape = RoundedCornerShape(16.dp)
            ),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent)
    ) {
        Box(
            modifier = Modifier
                .background(
                    brush = Brush.verticalGradient(
                        colors = roleGradient + listOf(
                            Color(0xFF8D6E63).copy(alpha = 0.9f),
                            Color(0xFF6D4C41).copy(alpha = 0.9f),
                            Color(0xFF5D4037).copy(alpha = 0.9f)
                        )
                    ),
                    shape = RoundedCornerShape(16.dp)
                )
                .border(
                    width = 2.dp, // Consistent border width for all players
                    color = roleTint.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(16.dp)
                )
                .padding(when (playerCount) {
                    6 -> 8.dp   // Less padding for 6 players
                    5 -> 10.dp  // Medium padding for 5 players
                    else -> 12.dp // Normal padding for 4 or fewer players
                })
                .fillMaxSize() // Fill the fixed dimensions from parent
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = when (playerCount) {
                    6 -> Arrangement.spacedBy(3.dp)   // Tighter spacing for 6 players
                    5 -> Arrangement.spacedBy(4.dp)   // Medium spacing for 5 players
                    4 -> Arrangement.Center           // Centered for 4 players
                    else -> Arrangement.spacedBy(6.dp) // Default spacing
                },
                modifier = if (playerCount == 4) Modifier.fillMaxSize() else Modifier
            ) {
                // Player name and enhanced role badge
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(when (playerCount) {
                        6 -> 2.dp   // Tighter spacing for 6 players
                        5 -> 3.dp   // Medium spacing for 5 players
                        else -> 4.dp // Normal spacing
                    })
                ) {
                    Text(
                        text = getPlayerDisplayName(player.id),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Medium,
                            color = Color.White,
                            fontSize = when (playerCount) {
                                6 -> 11.sp  // Smaller font for 6 players
                                5 -> 12.sp  // Medium font for 5 players
                                else -> 13.sp // Normal font for 4 or fewer players
                            }
                        ),
                        textAlign = TextAlign.Center,
                        maxLines = 1 // Ensure name stays on one line
                    )
                    
                    // Enhanced visual role badge with icons (more space to prevent clipping)
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = roleTint
                        ),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, roleTint.copy(alpha = 0.8f)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                        modifier = Modifier
                            .padding(when (playerCount) {
                                4 -> 3.dp   // Reduced padding for 4 players
                                5 -> 2.dp   // Reduced padding for 5 players
                                6 -> 2.dp   // Minimal padding for 6 players
                                else -> 3.dp // Default padding
                            })
                            // Remove height constraint - let it size naturally
                            .wrapContentHeight()
                            .widthIn(min = when (playerCount) {
                                4 -> 55.dp  // Reduced minimum for 4 players
                                5 -> 50.dp  // Reasonable minimum for 5 players
                                6 -> 45.dp  // Compact minimum for 6 players
                                else -> 50.dp // Default minimum
                            })
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            // Visual icon based on role - simple display without constraints
                            Text(
                                text = roleIcon,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = 16.sp // Simple uniform size
                                ),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                // Active player indicator with enhanced styling - consistent height for all players
                Box(
                    modifier = Modifier.height(24.dp), // Fixed height to maintain uniformity
                    contentAlignment = Alignment.Center
                ) {
                    if (isActivePlayer && gamePhase == GamePhase.PLAYING) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = "Active player",
                                tint = Color(0xFFFFD700),
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "▶",  // Use arrow symbol instead of "TURN" to save space
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFFFD700),
                                    fontSize = 14.sp
                                )
                            )
                        }
                    }
                }

                // Cards count with enhanced styling
                Text(
                    text = "🃏: ${player.totalCards}",
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = Color.White,
                        fontWeight = FontWeight.Medium,
                        fontSize = when (playerCount) {
                            6 -> 10.sp  // Smaller font for 6 players
                            5 -> 11.sp  // Medium font for 5 players
                            else -> 12.sp // Normal font for 4 or fewer players
                        }
                    ),
                    maxLines = 1, // Ensure it stays on one line
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

// Helper function for display names - now dynamic based on actual player data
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

@Composable
fun EnhancedActionButton(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    backgroundColor: Color,
    textColor: Color,
    borderColor: Color,
    enabled: Boolean,
    modifier: Modifier = Modifier
) {
    val animatedScale by animateFloatAsState(
        targetValue = if (enabled) 1f else 0.95f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy)
    )
    
    val animatedAlpha by animateFloatAsState(
        targetValue = if (enabled) 1f else 0.6f,
        animationSpec = tween(200)
    )

    Card(
        modifier = modifier
            .height(56.dp)
            .graphicsLayer {
                scaleX = animatedScale
                scaleY = animatedScale
                alpha = animatedAlpha
            }
            .clickable(enabled = enabled) { onClick() }
            .shadow(
                elevation = if (enabled) 6.dp else 2.dp,
                shape = RoundedCornerShape(28.dp)
            ),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = backgroundColor),
        border = BorderStroke(2.dp, borderColor)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    if (backgroundColor != Color.Transparent) {
                        Brush.horizontalGradient(
                            colors = listOf(
                                backgroundColor,
                                backgroundColor.copy(alpha = 0.8f),
                                backgroundColor
                            )
                        )
                    } else {
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                borderColor.copy(alpha = 0.1f),
                                Color.Transparent
                            )
                        )
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = text,
                    tint = textColor,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = text,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = textColor
                    )
                )
            }
        }
    }
}