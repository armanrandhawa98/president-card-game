package com.arman.presidentcardgame.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.arman.presidentcardgame.models.GameSettings
import com.arman.presidentcardgame.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel for managing settings screen state and operations.
 */
@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository
) : ViewModel() {
    
    private val _currentSettings = MutableStateFlow(GameSettings.DEFAULT)
    val currentSettings: StateFlow<GameSettings> = _currentSettings.asStateFlow()
    
    init {
        // Load settings when ViewModel is created
        viewModelScope.launch {
            settingsRepository.settings.collect { settings ->
                _currentSettings.value = settings
            }
        }
    }
    
    /**
     * Update a specific setting without saving.
     */
    fun updateSetting(update: (GameSettings) -> GameSettings) {
        _currentSettings.value = update(_currentSettings.value)
    }
    
    /**
     * Save current settings to repository.
     */
    fun saveSettings() {
        viewModelScope.launch {
            settingsRepository.saveSettings(_currentSettings.value)
        }
    }
    
    /**
     * Reset settings to their last saved state.
     */
    fun resetSettings() {
        _currentSettings.value = settingsRepository.settings.value
    }
    
    // Convenience methods for updating individual settings
    fun setAllowRuns(enabled: Boolean) {
        updateSetting { it.copy(allowRuns = enabled) }
    }
    
    fun setBurns(enabled: Boolean) {
        updateSetting { it.copy(burns = enabled) }
    }
    
    fun setJokersEnabled(enabled: Boolean) {
        updateSetting { it.copy(jokersEnabled = enabled) }
    }
    
    fun setPointsMode(enabled: Boolean) {
        updateSetting { it.copy(pointsMode = enabled) }
    }
    
    fun setTurboMode(enabled: Boolean) {
        updateSetting { it.copy(turboMode = enabled) }
    }
}