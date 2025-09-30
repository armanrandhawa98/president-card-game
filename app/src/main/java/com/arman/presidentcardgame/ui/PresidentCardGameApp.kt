package com.arman.presidentcardgame.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.arman.presidentcardgame.ui.screens.GameScreen
import com.arman.presidentcardgame.ui.screens.HomeScreen
import com.arman.presidentcardgame.ui.screens.SettingsScreen
import com.arman.presidentcardgame.viewmodels.GameViewModel

/**
 * Main navigation destinations.
 */
sealed class Screen(val route: String) {
    object Home : Screen("home")
    object Game : Screen("game/{playerCount}") {
        fun createRoute(playerCount: Int) = "game/$playerCount"
    }
    object Settings : Screen("settings")
}

/**
 * Main app composable that handles navigation.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PresidentCardGameApp(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController()
) {
    NavHost(
        navController = navController,
        startDestination = Screen.Home.route,
        modifier = modifier
    ) {
        composable(Screen.Home.route) {
            HomeScreen(
                onCreateGame = { playerCount -> 
                    navController.navigate(Screen.Game.createRoute(playerCount)) 
                },
                onSettings = { navController.navigate(Screen.Settings.route) }
            )
        }
        
        composable(
            route = Screen.Game.route,
            arguments = listOf(navArgument("playerCount") { type = NavType.IntType })
        ) { backStackEntry ->
            val playerCount = backStackEntry.arguments?.getInt("playerCount") ?: 4
            val gameViewModel: GameViewModel = hiltViewModel()
            
            // Set player count and start game
            LaunchedEffect(playerCount) {
                gameViewModel.setPlayerCount(playerCount)
            }
            
            // Fallback initialization
            LaunchedEffect(Unit) {
                gameViewModel.ensureGameInitialized()
            }
            
            GameScreen(
                viewModel = gameViewModel,
                onBackToHome = { navController.popBackStack() }
            )
        }
        
        composable(Screen.Settings.route) {
            SettingsScreen(
                onBack = { navController.popBackStack() }
            )
        }
    }
}