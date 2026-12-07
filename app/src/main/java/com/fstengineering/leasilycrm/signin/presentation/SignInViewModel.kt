package com.fstengineering.leasilycrm.signin.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fstengineering.leasilycrm.Destinations
import com.fstengineering.leasilycrm.core.domain.utils.ApplicationError
import com.fstengineering.leasilycrm.core.domain.utils.BaseError
import com.fstengineering.leasilycrm.core.domain.utils.fold
import com.fstengineering.leasilycrm.core.domain.utils.onError
import com.fstengineering.leasilycrm.core.domain.utils.onSuccess
import com.fstengineering.leasilycrm.core.infra.adapters.CredentialManagerAdapter
import com.fstengineering.leasilycrm.signin.application.useCases.SignInUseCase
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

class SignInViewModel(
    private val route: Destinations.SignIn,
    private val signIn: SignInUseCase,
    private val credentialManager: CredentialManagerAdapter,
) : ViewModel() {
    private val _uiEvents = Channel<UiEvent>(Channel.BUFFERED)
    val uiEvents = _uiEvents.receiveAsFlow()

    fun onSignInSelect() {
        viewModelScope.launch {
            val idToken = credentialManager.chooseGoogleAccount(!route.hasSessionExpired)
                .fold(
                    onError = { error ->
                        _uiEvents.trySend(
                            if (error == ApplicationError.CorretorCancellation) UiEvent.CloseSignInAttempt
                            else UiEvent.ShowError(error),
                        )

                        return@launch
                    },
                    onSuccess = { it },
                )

            signInCorretor(idToken)
        }
    }

    private suspend fun signInCorretor(idToken: String) {
        signIn(idToken = idToken)
            .onError { error ->
                _uiEvents.trySend(UiEvent.ShowError(error))
            }
            .onSuccess { _uiEvents.trySend(UiEvent.FinishSignIn) }
    }

    sealed interface UiEvent {
        data class ShowError(val error: BaseError) : UiEvent
        data object CloseSignInAttempt : UiEvent
        data object FinishSignIn : UiEvent
    }
}
