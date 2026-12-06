package com.fstengineering.leasilycrm.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fstengineering.leasilycrm.core.domain.utils.BaseError
import com.fstengineering.leasilycrm.core.infra.localStorage.SettingsLocalStorage
import com.fstengineering.leasilycrm.settings.mappers.toSettingsUiState
import com.fstengineering.leasilycrm.settings.models.SettingsUiState
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val settingsLocalStorage: SettingsLocalStorage,
) : ViewModel() {
    private var isInitialized = false

    private val _uiEvents = Channel<UiEvent>(Channel.BUFFERED)
    val uiEvents = _uiEvents.receiveAsFlow()

    private val _settingsUiState = MutableStateFlow<SettingsUiState>(SettingsUiState.Loading)
    val settingsUiState = _settingsUiState.asStateFlow()

    fun init() {
        if (isInitialized) return

        watchSettings()

        isInitialized = true
    }

    private fun watchSettings() {
        viewModelScope.launch {
            settingsLocalStorage.watchSettings().collectLatest { settings ->
                _settingsUiState.update { settings.toSettingsUiState() }
            }
        }
    }

    fun onIsTodayCheckInCheckOutNotificationEnabledChange(isEnabled: Boolean) {
        viewModelScope.launch {
            settingsLocalStorage.setIsTodayCheckInCheckOutNotificationEnabled(isEnabled = isEnabled)
        }
    }

    sealed interface UiEvent {
        data class ShowError(val error: BaseError) : UiEvent
    }
}
