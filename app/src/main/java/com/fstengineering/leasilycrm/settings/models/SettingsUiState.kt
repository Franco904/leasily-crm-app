package com.fstengineering.leasilycrm.settings.models

sealed interface SettingsUiState {
    data object Loading : SettingsUiState

    data class Loaded(
        val isTodayCheckInCheckOutNotificationEnabled: Boolean,
    ) : SettingsUiState
}
