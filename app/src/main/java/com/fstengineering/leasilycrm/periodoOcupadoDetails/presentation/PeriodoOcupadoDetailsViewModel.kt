package com.fstengineering.leasilycrm.periodoOcupadoDetails.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fstengineering.leasilycrm.core.application.useCases.RegisterEstadiaCheckOutUseCase
import com.fstengineering.leasilycrm.core.application.useCases.UndoRegisterEstadiaCheckOutUseCase
import com.fstengineering.leasilycrm.core.domain.utils.BaseError
import com.fstengineering.leasilycrm.core.domain.utils.onError
import com.fstengineering.leasilycrm.core.domain.utils.onSuccess
import com.fstengineering.leasilycrm.core.infra.dataSources.database.EstadiaSharedWriteDataSource
import com.fstengineering.leasilycrm.core.infra.localStorage.interfaces.LocalStorage
import com.fstengineering.leasilycrm.core.infra.localStorage.plain.PlainPreferences
import com.fstengineering.leasilycrm.periodoOcupadoDetails.infra.dataSources.PeriodoOcupadoDetailsReadDataSource
import com.fstengineering.leasilycrm.periodoOcupadoDetails.presentation.mappers.toUiState
import com.fstengineering.leasilycrm.periodoOcupadoDetails.presentation.models.PeriodoOcupadoDetailsUiState
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class PeriodoOcupadoDetailsViewModel(
    private val periodoOcupadoDetailsReadDataSource: PeriodoOcupadoDetailsReadDataSource,
    private val registerEstadiaCheckOut: RegisterEstadiaCheckOutUseCase,
    private val undoRegisterEstadiaCheckOut: UndoRegisterEstadiaCheckOutUseCase,
    private val estadiaSharedWriteDataSource: EstadiaSharedWriteDataSource,
    private val plainLocalStorage: LocalStorage<PlainPreferences>,
) : ViewModel() {
    private var isInitialized = false

    private val _uiEvents = Channel<UiEvent>(Channel.BUFFERED)
    val uiEvents = _uiEvents.receiveAsFlow()

    private val _uiState =
        MutableStateFlow<PeriodoOcupadoDetailsUiState>(PeriodoOcupadoDetailsUiState.Loading)
    val uiState: StateFlow<PeriodoOcupadoDetailsUiState> = _uiState.asStateFlow()

    var mustNotShowCheckOutDialog: Boolean = false
        private set

    fun init(estadiaId: Long) {
        if (isInitialized) return

        watchPeriodoOcupado(estadiaId)
        watchCheckOutDialogPreference()

        isInitialized = true
    }

    private fun watchPeriodoOcupado(estadiaId: Long) {
        viewModelScope.launch {
            periodoOcupadoDetailsReadDataSource.watchPeriodoOcupado(estadiaId)
                .collectLatest { result ->
                    result
                        .onError { e -> _uiEvents.trySend(UiEvent.ShowError(e)) }
                        .onSuccess { storedPeriod ->
                            if (storedPeriod == null) {
                                _uiEvents.trySend(UiEvent.NavigateUp)

                                return@onSuccess
                            }

                            _uiState.update { storedPeriod.toUiState() }
                        }
                }
        }
    }

    private fun watchCheckOutDialogPreference() {
        viewModelScope.launch {
            plainLocalStorage.readPreferences().onSuccess { preferencesFlow ->
                preferencesFlow.collectLatest { preferences ->
                    mustNotShowCheckOutDialog =
                        preferences.mustNotShowCheckOutDialogAnymore ?: false
                }
            }
        }
    }

    fun deletePeriod() {
        val periodId = (_uiState.value as? PeriodoOcupadoDetailsUiState.Loaded)?.id ?: return

        viewModelScope.launch {
            estadiaSharedWriteDataSource.delete(periodId)
                .onError { e -> _uiEvents.trySend(UiEvent.ShowError(e)) }
                .onSuccess { _uiEvents.trySend(UiEvent.FinishPeriodoOcupadoDelete) }
        }
    }

    fun registerEstadiaCheckIn() {
        val periodId = (_uiState.value as? PeriodoOcupadoDetailsUiState.Loaded)?.id ?: return

        viewModelScope.launch {
            estadiaSharedWriteDataSource.registerCheckIn(periodId)
                .onError { e -> _uiEvents.trySend(UiEvent.ShowError(e)) }
                .onSuccess { _uiEvents.trySend(UiEvent.RegisterCheckInSuccess) }
        }
    }

    fun undoRegisterEstadiaCheckIn() {
        val periodId = (_uiState.value as? PeriodoOcupadoDetailsUiState.Loaded)?.id ?: return

        viewModelScope.launch {
            estadiaSharedWriteDataSource.undoRegisterCheckIn(periodId)
                .onError { e -> _uiEvents.trySend(UiEvent.ShowError(e)) }
        }
    }

    fun registerEstadiaCheckOut(mustNotShowCheckOutDialogAnymore: Boolean = true) {
        val loaded = _uiState.value as? PeriodoOcupadoDetailsUiState.Loaded ?: return

        viewModelScope.launch {
            registerEstadiaCheckOut(
                estadiaId = loaded.id,
                clienteId = loaded.clienteId,
            )
                .onError { error ->
                    _uiEvents.trySend(UiEvent.ShowError(error))
                }
                .onSuccess { _uiEvents.trySend(UiEvent.RegisterCheckOutSuccess) }
        }

        viewModelScope.launch {
            plainLocalStorage.savePreferences { prefs ->
                prefs.copy(mustNotShowCheckOutDialogAnymore = mustNotShowCheckOutDialogAnymore)
            }
                .onError { e -> _uiEvents.trySend(UiEvent.ShowError(e)) }
        }
    }

    fun undoRegisterEstadiaCheckOut() {
        val loaded = _uiState.value as? PeriodoOcupadoDetailsUiState.Loaded ?: return

        viewModelScope.launch {
            undoRegisterEstadiaCheckOut(
                estadiaId = loaded.id,
                clienteId = loaded.clienteId,
            )
                .onError { error ->
                    _uiEvents.trySend(UiEvent.ShowError(error))
                }
        }
    }

    sealed interface UiEvent {
        data class ShowError(val error: BaseError) : UiEvent
        data object NavigateUp : UiEvent
        data object FinishPeriodoOcupadoDelete : UiEvent
        data object RegisterCheckInSuccess : UiEvent
        data object RegisterCheckOutSuccess : UiEvent
    }
}
