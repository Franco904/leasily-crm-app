package com.fstengineering.leasilycrm.atendimentoRegistration.presentation.viewModels

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fstengineering.leasilycrm.R
import com.fstengineering.leasilycrm.atendimentoRegistration.domain.entities.Interacao
import com.fstengineering.leasilycrm.atendimentoRegistration.presentation.models.AtendimentoDraftFormUiState
import com.fstengineering.leasilycrm.atendimentoRegistration.presentation.models.InteracaoDraftFormUiState
import com.fstengineering.leasilycrm.atendimentoRegistration.presentation.models.InteracaoErrorUiState
import com.fstengineering.leasilycrm.atendimentoRegistration.presentation.models.fields.InteracaoField
import com.fstengineering.leasilycrm.core.domain.providers.AppDateProvider
import com.fstengineering.leasilycrm.core.domain.utils.DomainError
import com.fstengineering.leasilycrm.core.domain.utils.onError
import com.fstengineering.leasilycrm.core.domain.utils.toDomainErrors
import com.fstengineering.leasilycrm.core.presentation.utils.uiMappers.toInlineMessage
import kotlinx.collections.immutable.mutate
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class AtendimentoRegistrationStep3ViewModel(
    private val dateProvider: AppDateProvider,
) : ViewModel() {
    private val _uiEvents = Channel<UiEvent>(Channel.BUFFERED)
    val uiEvents = _uiEvents.receiveAsFlow()

    private val _interacaoForm = MutableStateFlow<InteracaoDraftFormUiState.Loaded?>(null)

    /** Formulário de Interação aberto na folha de cadastro; nulo com a folha fechada. */
    val interacaoForm: StateFlow<InteracaoDraftFormUiState.Loaded?> = _interacaoForm.asStateFlow()

    private var interacaoFormBeforeEdit: InteracaoDraftFormUiState.Loaded? = null

    private val _formErrors = MutableStateFlow(InteracaoErrorUiState())
    val formErrors = _formErrors.asStateFlow()

    fun onOpenInteracaoForm() {
        _interacaoForm.update {
            InteracaoDraftFormUiState.Loaded(
                id = null,
                date = dateProvider.now(),
                title = "",
                description = null,
            )
        }
    }

    fun onInteracaoFormChange(newForm: InteracaoDraftFormUiState.Loaded) {
        val form = interacaoForm.value ?: return

        _formErrors.update {
            val newErrors = it.errors.mutate { map ->
                if (form.date != newForm.date) {
                    map[InteracaoField.Date] = null
                }
                if (form.title != newForm.title) {
                    map[InteracaoField.Title] = null
                }
            }

            it.copy(errors = newErrors)
        }

        _interacaoForm.update { newForm }
    }

    fun clearInteracaoForm() {
        _interacaoForm.update { null }
        _formErrors.update { InteracaoErrorUiState() }
        interacaoFormBeforeEdit = null
    }

    fun onEditInteracao(interacao: InteracaoDraftFormUiState.Loaded) {
        interacaoFormBeforeEdit = interacao
        _interacaoForm.update { interacao }
    }

    fun validateInteracaoForm(atendimentoForm: AtendimentoDraftFormUiState.Loaded) {
        clearErrors()

        val interacaoFromForm = interacaoForm.value ?: return

        val interacaoBeforeEdit = interacaoFormBeforeEdit

        if (interacaoBeforeEdit != null) {
            val storedInteracao = atendimentoForm.interacoes
                .find { it == interacaoBeforeEdit }

            if (interacaoFromForm == storedInteracao) {
                val event = UiEvent.FinishInteracaoEdit(
                    interacaoBeforeEdit = interacaoBeforeEdit,
                    interacao = interacaoFromForm,
                    messageId = R.string.no_data_changed_success_message,
                )
                _uiEvents.trySend(event)

                return
            }
        }

        viewModelScope.launch {
            val parsingResults = Interacao.parse(
                id = interacaoFromForm.id,
                date = interacaoFromForm.date,
                title = interacaoFromForm.title,
                description = interacaoFromForm.description,
            )

            parsingResults
                .onError { error ->
                    val errors = error.toDomainErrors()
                    val dateError =
                        errors.firstOrNull { it is DomainError.InteracaoDate }
                    val titleError =
                        errors.firstOrNull { it is DomainError.InteracaoTitle }

                    _formErrors.update {
                        val newErrors = it.errors.mutate { map ->
                            map[InteracaoField.Date] =
                                dateError?.toInlineMessage()
                            map[InteracaoField.Title] = titleError?.toInlineMessage()
                        }

                        it.copy(errors = newErrors)
                    }

                    return@launch
                }

            val saveEvent =
                if (interacaoBeforeEdit != null) {
                    UiEvent.FinishInteracaoEdit(
                        interacaoBeforeEdit = interacaoBeforeEdit,
                        interacao = interacaoFromForm,
                        messageId = R.string.edit_atendimento_interacao_success_message,
                    )
                } else {
                    UiEvent.FinishInteracaoCreate(interacao = interacaoFromForm)
                }

            _uiEvents.trySend(saveEvent)
        }
    }

    private fun clearErrors() {
        _formErrors.update { InteracaoErrorUiState() }
    }

    sealed interface UiEvent {
        data class FinishInteracaoCreate(val interacao: InteracaoDraftFormUiState.Loaded) : UiEvent

        data class FinishInteracaoEdit(
            val interacaoBeforeEdit: InteracaoDraftFormUiState.Loaded,
            val interacao: InteracaoDraftFormUiState.Loaded,
            @StringRes val messageId: Int,
        ) : UiEvent
    }
}
