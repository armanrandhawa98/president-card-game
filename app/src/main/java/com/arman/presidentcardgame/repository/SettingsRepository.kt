package com.arman.presidentcardgame.repository

import android.content.Context
import android.content.SharedPreferences
import com.arman.presidentcardgame.models.GameSettings
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Repository for managing game settings persistence.
 */
@Singleton
class SettingsRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    
    private val _settings = MutableStateFlow(GameSettings.DEFAULT)
    val settings: StateFlow<GameSettings> = _settings.asStateFlow()
    
    /**
     * Save settings to SharedPreferences.
     */
    fun saveSettings(settings: GameSettings) {
        // Temporary implementation - just update the state flow
        _settings.value = settings
    }
    
    /**
     * Load settings from SharedPreferences.
     */
    private fun loadSettings(): GameSettings {
        // Temporary implementation - return default settings
        return GameSettings.DEFAULT
    }
    
    companion object {
        private const val PREFS_NAME = "president_game_settings"
        private const val SETTINGS_KEY = "game_settings_json"
        
        // Individual keys for fallback
        private const val KEY_ALLOW_RUNS = "allow_runs"
        private const val KEY_BURNS = "burns"
        private const val KEY_JOKERS = "jokers_enabled"
        private const val KEY_POINTS_MODE = "points_mode"
        private const val KEY_TURBO_MODE = "turbo_mode"
    }
}