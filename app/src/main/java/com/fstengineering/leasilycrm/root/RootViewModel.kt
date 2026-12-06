package com.fstengineering.leasilycrm.root

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fstengineering.leasilycrm.core.application.stores.CorretorSessionSharedStore
import com.fstengineering.leasilycrm.core.application.stores.SettingsSharedStore
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

class RootViewModel(
    private val corretorSessionSharedStore: CorretorSessionSharedStore,
    private val settingsSharedStore: SettingsSharedStore,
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
            val isSessionAlive = corretorSessionSharedStore.isSessionAlive()

            _uiEvents.trySend(UiEvent.NavigateToFirstDestination(isSessionAlive))
        }
    }

    fun uncheckAppNotificationSettings() {
        viewModelScope.launch {
            settingsSharedStore
                .setIsTodayCheckInCheckOutNotificationEnabled(isEnabled = false)
        }
    }

    sealed interface UiEvent {
        data class NavigateToFirstDestination(val isSessionAlive: Boolean) : UiEvent
    }
}
