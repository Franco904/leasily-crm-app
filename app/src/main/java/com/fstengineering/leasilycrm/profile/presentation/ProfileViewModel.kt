package com.fstengineering.leasilycrm.profile.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fstengineering.leasilycrm.R
import com.fstengineering.leasilycrm.core.application.services.UserSessionService
import com.fstengineering.leasilycrm.core.domain.utils.ApplicationError
import com.fstengineering.leasilycrm.core.domain.utils.BaseError
import com.fstengineering.leasilycrm.core.domain.utils.DomainError
import com.fstengineering.leasilycrm.core.domain.utils.ValidationErrors
import com.fstengineering.leasilycrm.core.domain.utils.onError
import com.fstengineering.leasilycrm.core.domain.utils.onSuccess
import com.fstengineering.leasilycrm.core.domain.utils.toDomainErrors
import com.fstengineering.leasilycrm.core.presentation.utils.uiMappers.toInlineMessage
import com.fstengineering.leasilycrm.profile.application.models.commands.UserCommandModel
import com.fstengineering.leasilycrm.profile.application.repositories.UserQueryRepository
import com.fstengineering.leasilycrm.profile.application.useCases.ClearGoogleCredentialStateUseCase
import com.fstengineering.leasilycrm.profile.application.useCases.WriteUserUseCase
import com.fstengineering.leasilycrm.profile.domain.valueObjects.Creci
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
    private val writeUser: WriteUserUseCase,
    private val clearGoogleCredentialState: ClearGoogleCredentialStateUseCase,
    private val userSessionService: UserSessionService,
    private val userQueryRepository: UserQueryRepository,
) : ViewModel() {
    private var isInitialized = false

    private val _uiEvents = Channel<UiEvent>(Channel.BUFFERED)
    val uiEvents = _uiEvents.receiveAsFlow()

    private val _uiState = MutableStateFlow<ProfileUiState>(ProfileUiState.Loading)
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    private val _creciFieldError = MutableStateFlow<Int?>(null)
    val creciFieldError = _creciFieldError.asStateFlow()

    fun init() {
        if (isInitialized) return

        watchUser()

        isInitialized = true
    }

    private fun watchUser() {
        viewModelScope.launch {
            userQueryRepository.watch().collectLatest { result ->
                result
                    .onError { e -> _uiEvents.trySend(UiEvent.ShowError(e)) }
                    .onSuccess { user -> _uiState.update { user.toProfileUiState() } }
            }
        }
    }

    fun editUser(editedUiState: ProfileUiState.Loaded) {
        if (editedUiState == uiState.value) {
            _uiEvents.trySend(
                UiEvent.EditUserSuccess(messageId = R.string.no_data_changed_success_message)
            )
            return
        }

        val command = UserCommandModel(creciNumber = editedUiState.creciNumber)

        viewModelScope.launch {
            writeUser(command)
                .onError { error ->
                    when (error) {
                        is ValidationErrors -> {
                            _creciFieldError.update {
                                error.errors.firstOrNull()?.toInlineMessage()
                            }
                        }

                        is DomainError -> _creciFieldError.update { error.toInlineMessage() }
                        is ApplicationError ->
                            _uiEvents.trySend(UiEvent.ShowError(error))
                    }
                }
                .onSuccess {
                    val event =
                        UiEvent.EditUserSuccess(messageId = R.string.edit_user_creci_success_message)
                    _uiEvents.trySend(event)
                }
        }
    }

    fun onCreciNumberChange() {
        _creciFieldError.update { null }
    }

    fun onCreciFocusLoss(input: String?) {
        if (input == null) return

        Creci.parse(creciNumber = input)
            .onError { e ->
                _creciFieldError.update { e.toDomainErrors().firstOrNull()?.toInlineMessage() }
            }
    }

    fun clearErrors() {
        _creciFieldError.update { null }
    }

    fun signOutUser() {
        viewModelScope.launch {
            clearGoogleCredentialState()
                .onError { error ->
                    _uiEvents.trySend(UiEvent.ShowSignOutError(error))

                    return@launch
                }

            userSessionService.onUserInitiatedSignOut()

            _uiEvents.trySend(UiEvent.FinishSignOut)
        }
    }

    sealed interface UiEvent {
        data class ShowError(val error: BaseError) : UiEvent
        data class EditUserSuccess(val messageId: Int) : UiEvent
        data class ShowSignOutError(val error: BaseError) : UiEvent
        data object FinishSignOut : UiEvent
    }
}
