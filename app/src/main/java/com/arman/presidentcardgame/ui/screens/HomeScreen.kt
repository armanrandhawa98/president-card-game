package com.arman.presidentcardgame.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Home screen with casino card table themed design.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onCreateGame: (playerCount: Int) -> Unit,
    onSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Casino color palette
    val casinoGreen = Color(0xFF1B4B3A) // Dark green felt
    val casinoGreenLight = Color(0xFF2E7D5A) // Lighter green for center
    val casinoGreenDark = Color(0xFF0F2A1D) // Darker green for edges
    val goldAccent = Color(0xFFFFC107) // Consistent gold color
    val lightBackground = Color(0xFFFAFAFA) // Softer background
    
    // Animation states
    var visible by remember { mutableStateOf(false) }
    var gearRotation by remember { mutableStateOf(0f) }
    
    // Bottom sheet state
    var showPlayerCountSheet by remember { mutableStateOf(false) }
    
    LaunchedEffect(Unit) {
        visible = true
    }
    
    // Animations
    val logoScale by animateFloatAsState(
        targetValue = if (visible) 1f else 0.8f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ), label = "logoScale"
    )
    
    val buttonScale by animateFloatAsState(
        targetValue = if (visible) 1f else 0.9f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ), label = "buttonScale"
    )
    
    val gearRotationAnim by animateFloatAsState(
        targetValue = gearRotation,
        animationSpec = tween(300), label = "gearRotation"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                // Enhanced radial gradient vignette
                brush = Brush.radialGradient(
                    colors = listOf(casinoGreenLight, casinoGreen, casinoGreenDark),
                    center = androidx.compose.ui.geometry.Offset(0.5f, 0.4f),
                    radius = 800f
                )
            )
    ) {
        // Enhanced settings gear icon
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(16.dp)
                .size(48.dp)
                .background(
                    color = goldAccent.copy(alpha = 0.15f),
                    shape = CircleShape
                )
                .shadow(8.dp, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            IconButton(
                onClick = {
                    gearRotation += 360f
                    onSettings()
                },
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = "Settings",
                    tint = goldAccent,
                    modifier = Modifier
                        .size(28.dp)
                        .rotate(gearRotationAnim)
                )
            }
        }
        
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Enhanced logo card with crown repositioned
            Card(
                modifier = Modifier
                    .padding(bottom = 32.dp)
                    .scale(logoScale)
                    .shadow(20.dp, RoundedCornerShape(24.dp)), // Increased shadow
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color.White.copy(alpha = 0.95f)
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .padding(40.dp), // Increased padding
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Crown above the text
                    Text(
                        text = "♔",
                        fontSize = 56.sp, // Larger crown
                        color = goldAccent,
                        textAlign = TextAlign.Center
                    )
                    
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    Text(
                        text = "PRESIDENT",
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold,
                        color = casinoGreen,
                        textAlign = TextAlign.Center,
                        letterSpacing = 3.sp
                    )
                    
                    Text(
                        text = "Card Game",
                        fontSize = 18.sp,
                        color = Color.Gray,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 8.dp, bottom = 16.dp)
                    )
                    
                    // Enlarged four suits below
                    Text(
                        text = "♠ ♥ ♦ ♣",
                        fontSize = 40.sp, // Enlarged suits
                        fontWeight = FontWeight.Bold,
                        color = casinoGreen,
                        textAlign = TextAlign.Center,
                        letterSpacing = 6.sp
                    )
                }
            }

            // Enhanced description card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 40.dp)
                    .shadow(12.dp, RoundedCornerShape(20.dp)),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = lightBackground // Softer background
                )
            ) {
                Text(
                    text = "A classic card game where players try to get rid of all their cards. " +
                            "The first player to finish becomes the President, and the last becomes the Scum!",
                    fontSize = 16.sp,
                    textAlign = TextAlign.Start, // Left-aligned text
                    color = casinoGreen,
                    lineHeight = 24.sp,
                    modifier = Modifier.padding(32.dp) // Increased padding for breathing room
                )
            }

            // Enhanced casino-styled buttons with icons
            CasinoButton(
                text = "CREATE GAME",
                icon = Icons.Default.Add,
                onClick = { showPlayerCountSheet = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 20.dp)
                    .scale(buttonScale)
            )

            CasinoButton(
                text = "JOIN GAME",
                icon = Icons.Default.Person,
                onClick = { /* TODO: Implement join game */ },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 32.dp)
                    .scale(buttonScale)
            )

            // Enhanced footer with divider
            Divider(
                modifier = Modifier
                    .fillMaxWidth(0.6f)
                    .padding(bottom = 16.dp),
                thickness = 1.dp,
                color = Color(0xFFCCCCCC).copy(alpha = 0.5f)
            )
            
            // Version info with improved styling
            Text(
                text = "Version 1.0.0 • Classic Rules",
                fontSize = 12.sp, // Slightly smaller
                color = Color(0xFFCCCCCC), // Dimmed color
                textAlign = TextAlign.Center,
                fontWeight = FontWeight.Normal
            )
        }
    }
    
    // Show player count bottom sheet
    if (showPlayerCountSheet) {
        PlayerCountBottomSheet(
            onDismiss = { showPlayerCountSheet = false },
            onContinue = { playerCount ->
                showPlayerCountSheet = false
                onCreateGame(playerCount)
            }
        )
    }
}

@Composable
private fun CasinoButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null
) {
    val goldAccent = Color(0xFFFFC107)
    var isPressed by remember { mutableStateOf(false) }
    
    // Scale animation for text
    val textScale by animateFloatAsState(
        targetValue = if (isPressed) 1.05f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessHigh
        ), label = "textScale"
    )
    
    // Button color animation
    val buttonColor by animateColorAsState(
        targetValue = if (isPressed) goldAccent.copy(alpha = 0.8f) else goldAccent,
        animationSpec = tween(150), label = "buttonColor"
    )
    
    Button(
        onClick = {
            isPressed = true
            onClick()
        },
        modifier = modifier
            .height(56.dp)
            .shadow(12.dp, RoundedCornerShape(28.dp)),
        shape = RoundedCornerShape(28.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = buttonColor
        ),
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = 8.dp,
            pressedElevation = 4.dp
        )
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            icon?.let {
                Icon(
                    imageVector = it,
                    contentDescription = null,
                    tint = Color.Black,
                    modifier = Modifier
                        .size(20.dp)
                        .scale(textScale)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            
            Text(
                text = text,
                color = Color.Black, // Bold dark text on gold
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                modifier = Modifier.scale(textScale)
            )
        }
    }
    
    // Reset pressed state after animation
    LaunchedEffect(isPressed) {
        if (isPressed) {
            kotlinx.coroutines.delay(150)
            isPressed = false
        }
    }
}

@Composable
fun PlayerCountBottomSheet(
    onDismiss: () -> Unit,
    onContinue: (playerCount: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    // Theme colors per UI brief
    val deepGreen = Color(0xFF0F2F25) // Background with 95% opacity
    val cardSurface = Color(0xFF10352A) // Very dark green
    val goldAccent = Color(0xFFFFC107) // Title + accents
    val primaryText = Color(0xFFE8F0EC) // Off-white
    val secondaryText = Color(0xFF9AB1A7) // Muted green-gray
    val buttonText = Color(0xFF10261F) // Dark text for gold buttons
    
    // State management
    var selectedPlayerCount by remember { mutableStateOf(4) } // Default preselection
    val playerOptions = listOf(
        Pair(4, "3 bots + you"),
        Pair(5, "4 bots + you"), 
        Pair(6, "5 bots + you")
    )
    
    // Use AlertDialog as a simpler alternative to ModalBottomSheet
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        title = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "👥 Select Number of Players",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.Bold,
                        color = goldAccent
                    ),
                    textAlign = TextAlign.Center
                )
                
                Text(
                    text = "You can play with 4–6 players.",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = secondaryText
                    ),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(vertical = 16.dp)
            ) {
                playerOptions.forEach { (count, caption) ->
                    PlayerCountOption(
                        playerCount = count,
                        caption = caption,
                        isSelected = selectedPlayerCount == count,
                        onClick = { selectedPlayerCount = count },
                        goldAccent = goldAccent,
                        primaryText = primaryText,
                        secondaryText = secondaryText,
                        cardSurface = cardSurface
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onContinue(selectedPlayerCount) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = goldAccent,
                    contentColor = buttonText
                ),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.height(48.dp)
            ) {
                Text(
                    text = "Continue",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss
            ) {
                Text(
                    text = "Cancel",
                    color = goldAccent.copy(alpha = 0.8f),
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlayerCountOption(
    playerCount: Int,
    caption: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    goldAccent: Color,
    primaryText: Color,
    secondaryText: Color,
    cardSurface: Color
) {
    // Selection animation
    val scale by animateFloatAsState(
        targetValue = if (isSelected) 1.03f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessHigh
        ),
        label = "selection_scale"
    )
    
    val borderColor by animateColorAsState(
        targetValue = if (isSelected) goldAccent else cardSurface,
        animationSpec = tween(200),
        label = "border_color"
    )
    
    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(72.dp)
            .scale(scale),
        colors = CardDefaults.cardColors(
            containerColor = cardSurface
        ),
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = borderColor
        ),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(
            defaultElevation = if (isSelected) 6.dp else 2.dp
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Left side: Player count number
            Text(
                text = playerCount.toString(),
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    color = if (isSelected) goldAccent else primaryText
                ),
                modifier = Modifier.padding(end = 16.dp)
            )
            
            // Center: Avatars hint
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                // Human player
                Text(
                    text = "👤", 
                    fontSize = 16.sp,
                    modifier = Modifier.padding(end = 4.dp)
                )
                
                // Bot players
                repeat(playerCount - 1) {
                    Text(
                        text = "🤖",
                        fontSize = 14.sp
                    )
                }
            }
            
            // Right side: Caption
            Text(
                text = caption,
                style = MaterialTheme.typography.bodySmall.copy(
                    color = secondaryText
                ),
                textAlign = TextAlign.End
            )
        }
    }
}