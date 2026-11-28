package com.fstengineering.leasilycrm.settings.mappers

import com.fstengineering.leasilycrm.core.application.models.SettingsSharedReadModel
import com.fstengineering.leasilycrm.settings.models.SettingsUiState

fun SettingsSharedReadModel.toSettingsUiState(): SettingsUiState.Loaded = SettingsUiState.Loaded(
    isTodayCheckInCheckOutNotificationEnabled = isTodayCheckInCheckOutNotificationEnabled,
)
