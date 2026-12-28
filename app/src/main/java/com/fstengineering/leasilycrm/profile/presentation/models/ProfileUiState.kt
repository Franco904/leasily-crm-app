package com.fstengineering.leasilycrm.profile.presentation.models

sealed interface ProfileUiState {
    data object Loading : ProfileUiState

    data class Loaded(
        val name: String?,
        val creciNumber: String?,
        val profilePictureUrl: String?,
    ) : ProfileUiState
}
