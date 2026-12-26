package com.fstengineering.leasilycrm.profile.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fstengineering.leasilycrm.R
import com.fstengineering.leasilycrm.core.application.services.CorretorSessionService
import com.fstengineering.leasilycrm.core.domain.utils.BaseError
import com.fstengineering.leasilycrm.core.domain.utils.onError
import com.fstengineering.leasilycrm.core.domain.utils.onSuccess
import com.fstengineering.leasilycrm.core.infra.adapters.CredentialManagerAdapter
import com.fstengineering.leasilycrm.core.infra.localStorage.CorretorLocalStorage
import com.fstengineering.leasilycrm.profile.presentation.mappers.toProfileUiState
import com.fstengineering.leasilycrm.profile.presentation.models.ProfileUiState
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ProfileViewModel(
    private val credentialManager: CredentialManagerAdapter,
    private val corretorSessionService: CorretorSessionService,
    private val corretorLocalStorage: CorretorLocalStorage,
) : ViewModel() {
    private var isInitialized = false

    private val _uiEvents = Channel<UiEvent>(Channel.BUFFERED)
    val uiEvents = _uiEvents.receiveAsFlow()

    private val _uiState = MutableStateFlow<ProfileUiState>(ProfileUiState.Loading)
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    fun init() {
        if (isInitialized) return

        isInitialized = true

        watchCorretor()
    }

    private fun watchCorretor() {
        viewModelScope.launch {
            corretorLocalStorage.watchProfile().collectLatest { result ->
                result
                    .onError { e -> _uiEvents.trySend(UiEvent.ShowError(e)) }
                    .onSuccess { corretor -> _uiState.update { corretor.toProfileUiState() } }
            }
        }
    }

    fun editCorretor(editedUiState: ProfileUiState.Loaded) {
        if (editedUiState == uiState.value) {
            _uiEvents.trySend(
                UiEvent.ShowEditSuccessSnackbar(messageId = R.string.no_data_changed_success_message)
            )

            return
        }

        viewModelScope.launch {
            corretorLocalStorage.saveProfile(
                name = editedUiState.name,
                creciNumber = editedUiState.creciNumber,
            )
                .onError { error -> _uiEvents.trySend(UiEvent.ShowError(error)) }
                .onSuccess {
                    _uiEvents.trySend(
                        UiEvent.ShowEditSuccessSnackbar(messageId = R.string.edit_corretor_success_message)
                    )
                }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            credentialManager.clearGoogleCredentialState()
                .onError { error ->
                    _uiEvents.trySend(UiEvent.ShowSignOutError(error))

                    return@launch
                }

            corretorSessionService.onCorretorInitiatedSignOut()

            _uiEvents.trySend(UiEvent.FinishSignOut)
        }
    }

    sealed interface UiEvent {
        data class ShowError(val error: BaseError) : UiEvent
        data class ShowEditSuccessSnackbar(val messageId: Int) : UiEvent
        data class ShowSignOutError(val error: BaseError) : UiEvent
        data object FinishSignOut : UiEvent
    }
}
