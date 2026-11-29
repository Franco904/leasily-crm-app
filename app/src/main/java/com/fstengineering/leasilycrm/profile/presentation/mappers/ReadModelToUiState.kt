package com.fstengineering.leasilycrm.profile.presentation.mappers

import com.fstengineering.leasilycrm.profile.application.models.UserReadModel
import com.fstengineering.leasilycrm.profile.presentation.models.ProfileUiState

fun UserReadModel.toProfileUiState(): ProfileUiState.Loaded = ProfileUiState.Loaded(
    name = name,
    creciNumber = creci,
    profilePictureUrl = profilePictureUrl,
)
