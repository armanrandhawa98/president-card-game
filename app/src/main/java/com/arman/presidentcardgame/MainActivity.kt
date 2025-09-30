package com.arman.presidentcardgame

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import com.arman.presidentcardgame.ui.PresidentCardGameApp
import com.arman.presidentcardgame.ui.theme.PresidentCardGameTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PresidentCardGameTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    PresidentCardGameApp(
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}