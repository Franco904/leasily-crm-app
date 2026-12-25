package com.fstengineering.leasilycrm.root

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fstengineering.leasilycrm.core.infra.localStorage.CorretorLocalStorage
import com.fstengineering.leasilycrm.core.infra.localStorage.SettingsLocalStorage
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

/**
 * Escolhe a primeira tela ao abrir o app. Com [isSignInEnabled] falso, abre sempre a Home, sem
 * olhar a sessão.
 */
class RootViewModel(
    private val isSignInEnabled: Boolean,
    private val corretorLocalStorage: CorretorLocalStorage,
    private val settingsLocalStorage: SettingsLocalStorage,
) : ViewModel() {
    private var isInitialized = false

    private val _uiEvents = Channel<UiEvent>(Channel.BUFFERED)
    val uiEvents = _uiEvents.receiveAsFlow()

    fun init() {
        if (isInitialized) return

        isInitialized = true

        checkIsCorretorSignedIn()
    }

    private fun checkIsCorretorSignedIn() {
        viewModelScope.launch {
            val shouldSignIn = isSignInEnabled && !corretorLocalStorage.getIsSessionAlive()

            _uiEvents.trySend(UiEvent.NavigateToFirstDestination(shouldSignIn))
        }
    }

    fun uncheckAppNotificationSettings() {
        viewModelScope.launch {
            settingsLocalStorage
                .setIsTodayCheckInCheckOutNotificationEnabled(isEnabled = false)
        }
    }

    sealed interface UiEvent {
        data class NavigateToFirstDestination(val shouldSignIn: Boolean) : UiEvent
    }
}
