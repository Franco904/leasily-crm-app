package com.fstengineering.leasilycrm.profile.presentation.mappers

import com.fstengineering.leasilycrm.profile.application.models.CorretorReadModel
import com.fstengineering.leasilycrm.profile.presentation.models.ProfileUiState

fun CorretorReadModel.toProfileUiState(): ProfileUiState.Loaded = ProfileUiState.Loaded(
    name = name,
    creciNumber = creci,
    profilePictureUrl = profilePictureUrl,
)
