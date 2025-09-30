package com.arman.presidentcardgame.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.arman.presidentcardgame.viewmodels.SettingsViewModel

/**
 * Settings screen with casino card table themed design.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    var currentSettings by remember { mutableStateOf(viewModel.currentSettings.value) }
    
    LaunchedEffect(viewModel) {
        viewModel.currentSettings.collect { settings ->
            currentSettings = settings
        }
    }

    // Enhanced casino color palette
    val casinoGreen = Color(0xFF1B4B3A) // Dark green felt
    val indigoButton = Color(0xFF395185) // Indigo buttons
    val goldAccent = Color(0xFFF1C40F) // Gold accents
    val lightGreen = Color(0xFF2E7D5A) // Lighter green for gradient
    val vignetteDark = Color(0xFF0F2F1F) // Darker green for vignette

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                brush = Brush.radialGradient(
                    colors = listOf(
                        lightGreen,
                        casinoGreen,
                        vignetteDark
                    ),
                    radius = 1200f
                )
            )
    ) {
        // Subtle vignette overlay for better card contrast
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.1f)
                        ),
                        radius = 800f
                    )
                )
        )
        // Back arrow in top left
        IconButton(
            onClick = onBack,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(12.dp)
                .size(56.dp)
        ) {
            Icon(
                imageVector = Icons.Default.ArrowBack,
                contentDescription = "Back",
                tint = goldAccent,
                modifier = Modifier.size(28.dp)
            )
        }
        
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(28.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Enhanced header card with gold theming
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 36.dp)
                    .shadow(16.dp, RoundedCornerShape(20.dp)),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = Color.White.copy(alpha = 0.95f)
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Gold gear icon
                    Text(
                        text = "⚙️",
                        fontSize = 40.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                    
                    // Enhanced title
                    Text(
                        text = "Game Settings",
                        fontSize = 28.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = goldAccent,
                        textAlign = TextAlign.Center,
                        letterSpacing = 0.5.sp
                    )
                    
                    // Improved subtitle
                    Text(
                        text = "Configure your President game rules",
                        fontSize = 15.sp,
                        color = Color.Gray.copy(alpha = 0.8f),
                        textAlign = TextAlign.Center,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                    
                    // Thin divider line with shadow
                    Box(
                        modifier = Modifier
                            .width(120.dp)
                            .height(2.dp)
                            .padding(top = 16.dp)
                            .shadow(2.dp)
                            .background(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        goldAccent,
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                }
            }

            // Enhanced Game Rules Section with individual cards
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // Section title
                Text(
                    text = "Game Rules",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = goldAccent,
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                // Individual rule cards
                EnhancedSettingCard(
                    title = "Allow Runs",
                    description = "Enable consecutive card sequences (5,6,7,8)",
                    icon = "🔗",
                    checked = currentSettings.allowRuns,
                    onCheckedChange = viewModel::setAllowRuns
                )

                EnhancedSettingCard(
                    title = "Burns",
                    description = "Same rank and combo type clears the pile",
                    icon = "🔥",
                    checked = currentSettings.burns,
                    onCheckedChange = viewModel::setBurns
                )

                EnhancedSettingCard(
                    title = "Jokers",
                    description = "Include jokers as auto-bombs (clear pile)",
                    icon = "🃏",
                    checked = currentSettings.jokersEnabled,
                    onCheckedChange = viewModel::setJokersEnabled
                )
            }

            // Enhanced action buttons with icons
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                EnhancedActionButton(
                    text = "BACK",
                    icon = "⬅️",
                    onClick = {
                        viewModel.resetSettings()
                        onBack()
                    },
                    backgroundColor = Color.Transparent,
                    textColor = goldAccent,
                    borderColor = goldAccent,
                    modifier = Modifier.weight(1f)
                )

                EnhancedActionButton(
                    text = "SAVE",
                    icon = "✔️",
                    onClick = {
                        viewModel.saveSettings()
                        onBack()
                    },
                    backgroundColor = goldAccent,
                    textColor = Color.Black,
                    borderColor = goldAccent,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun EnhancedSettingCard(
    title: String,
    description: String,
    icon: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val goldAccent = Color(0xFFF1C40F)
    val softerGold = Color(0xFFFFC107)
    
    Card(
        modifier = modifier
            .fillMaxWidth()
            .shadow(8.dp, RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.White.copy(alpha = 0.95f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Rule icon
            Text(
                text = icon,
                fontSize = 28.sp,
                modifier = Modifier.padding(end = 16.dp)
            )
            
            // Rule content
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = title,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = description,
                    fontSize = 14.sp,
                    color = Color.Gray.copy(alpha = 0.8f),
                    lineHeight = 18.sp
                )
            }
            
            Spacer(modifier = Modifier.width(16.dp))
            
            // Enhanced toggle switch
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = softerGold,
                    checkedTrackColor = softerGold.copy(alpha = 0.3f),
                    uncheckedThumbColor = Color.Gray,
                    uncheckedTrackColor = Color.Gray.copy(alpha = 0.3f)
                )
            )
        }
    }
}

@Composable
private fun CasinoSettingItem(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val casinoGreen = Color(0xFF1B4B3A)
    val goldAccent = Color(0xFFF1C40F)
    
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = title,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                color = casinoGreen
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = description,
                fontSize = 14.sp,
                color = Color.Gray,
                lineHeight = 18.sp
            )
        }
        
        Spacer(modifier = Modifier.width(16.dp))
        
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = goldAccent,
                checkedTrackColor = goldAccent.copy(alpha = 0.3f),
                uncheckedThumbColor = Color.Gray,
                uncheckedTrackColor = Color.Gray.copy(alpha = 0.3f)
            )
        )
    }
}

@Composable
private fun EnhancedActionButton(
    text: String,
    icon: String,
    onClick: () -> Unit,
    backgroundColor: Color,
    textColor: Color,
    borderColor: Color,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        modifier = modifier
            .height(56.dp)
            .shadow(12.dp, RoundedCornerShape(28.dp)),
        shape = RoundedCornerShape(28.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = backgroundColor
        ),
        border = androidx.compose.foundation.BorderStroke(2.dp, borderColor),
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = 12.dp,
            pressedElevation = 6.dp
        )
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = icon,
                fontSize = 16.sp
            )
            Text(
                text = text,
                color = textColor,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
        }
    }
}

@Composable
private fun CasinoActionButton(
    text: String,
    onClick: () -> Unit,
    backgroundColor: Color,
    textColor: Color,
    modifier: Modifier = Modifier,
    borderColor: Color? = null
) {
    Button(
        onClick = onClick,
        modifier = modifier
            .height(52.dp)
            .shadow(8.dp, RoundedCornerShape(26.dp)),
        shape = RoundedCornerShape(26.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = backgroundColor
        ),
        border = borderColor?.let { 
            androidx.compose.foundation.BorderStroke(2.dp, it) 
        },
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = 8.dp,
            pressedElevation = 4.dp
        )
    ) {
        Text(
            text = text,
            color = textColor,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp
        )
    }
}