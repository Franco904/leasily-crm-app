package com.fstengineering.leasilycrm.root

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fstengineering.leasilycrm.core.infra.localStorage.CorretorLocalStorage
import com.fstengineering.leasilycrm.core.infra.localStorage.SettingsLocalStorage
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

class RootViewModel(
    private val corretorLocalStorage: CorretorLocalStorage,
    private val settingsLocalStorage: SettingsLocalStorage,
) : ViewModel() {
    private var isInitialized = false

    private val _uiEvents = Channel<UiEvent>(Channel.BUFFERED)
    val uiEvents = _uiEvents.receiveAsFlow()

    fun init() {
        if (isInitialized) return

        checkIsCorretorSignedIn()

        isInitialized = true
    }

    private fun checkIsCorretorSignedIn() {
        viewModelScope.launch {
            val isSessionAlive = corretorLocalStorage.getIsSessionAlive()

            _uiEvents.trySend(UiEvent.NavigateToFirstDestination(isSessionAlive))
        }
    }

    fun uncheckAppNotificationSettings() {
        viewModelScope.launch {
            settingsLocalStorage
                .setIsTodayCheckInCheckOutNotificationEnabled(isEnabled = false)
        }
    }

    sealed interface UiEvent {
        data class NavigateToFirstDestination(val isSessionAlive: Boolean) : UiEvent
    }
}
