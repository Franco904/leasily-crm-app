package com.fstengineering.leasilycrm.periodoOcupadoDetails.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fstengineering.leasilycrm.Destinations
import com.fstengineering.leasilycrm.core.application.useCases.RegisterEstadiaCheckOutUseCase
import com.fstengineering.leasilycrm.core.application.useCases.UndoRegisterEstadiaCheckOutUseCase
import com.fstengineering.leasilycrm.core.domain.utils.BaseError
import com.fstengineering.leasilycrm.core.domain.utils.onError
import com.fstengineering.leasilycrm.core.domain.utils.onSuccess
import com.fstengineering.leasilycrm.core.infra.dataSources.database.EstadiaSharedWriteDataSource
import com.fstengineering.leasilycrm.core.infra.localStorage.interfaces.LocalStorage
import com.fstengineering.leasilycrm.core.infra.localStorage.plain.PlainPreferences
import com.fstengineering.leasilycrm.periodoOcupadoDetails.infra.dataSources.PeriodoOcupadoDetailsReadDataSource
import com.fstengineering.leasilycrm.periodoOcupadoDetails.presentation.mappers.toPeriodoOcupadoDetailsUiState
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
    private val route: Destinations.PeriodoOcupadoDetails,
    private val periodoOcupadoDetailsReadDataSource: PeriodoOcupadoDetailsReadDataSource,
    private val registerEstadiaCheckOut: RegisterEstadiaCheckOutUseCase,
    private val undoRegisterEstadiaCheckOut: UndoRegisterEstadiaCheckOutUseCase,
    private val estadiaSharedWriteDataSource: EstadiaSharedWriteDataSource,
    private val plainLocalStorage: LocalStorage<PlainPreferences>,
) : ViewModel() {
    private var isLoaded = false

    private val _uiEvents = Channel<UiEvent>(Channel.BUFFERED)
    val uiEvents = _uiEvents.receiveAsFlow()

    private val _uiState =
        MutableStateFlow<PeriodoOcupadoDetailsUiState>(PeriodoOcupadoDetailsUiState.Loading)
    val uiState: StateFlow<PeriodoOcupadoDetailsUiState> = _uiState.asStateFlow()

    var mustNotShowCheckOutDialog: Boolean = false
        private set

    private val loaded: PeriodoOcupadoDetailsUiState.Loaded?
        get() = _uiState.value as? PeriodoOcupadoDetailsUiState.Loaded

    fun init() {
        if (isLoaded) return

        isLoaded = true

        watchPeriodoOcupado()
        watchCheckOutDialogPreference()
    }

    private fun watchPeriodoOcupado() {
        viewModelScope.launch {
            periodoOcupadoDetailsReadDataSource
                .watchPeriodoOcupado(route.periodoOcupadoId)
                .collectLatest { result ->
                    result
                        .onError { e -> _uiEvents.trySend(UiEvent.ShowErrorBottomSheet(e)) }
                        .onSuccess { periodoOcupado ->
                            if (periodoOcupado == null) {
                                _uiEvents.trySend(UiEvent.NavigateUp)

                                return@onSuccess
                            }

                            _uiState.update {
                                periodoOcupado.toPeriodoOcupadoDetailsUiState(
                                    cameFromImovel = route.cameFromImovel,
                                    cameFromCliente = route.cameFromCliente,
                                )
                            }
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

    fun deletePeriodoOcupado() {
        val periodoOcupadoId = loaded?.id ?: return

        viewModelScope.launch {
            estadiaSharedWriteDataSource.delete(periodoOcupadoId)
                .onError { e -> _uiEvents.trySend(UiEvent.ShowErrorBottomSheet(e)) }
                .onSuccess { _uiEvents.trySend(UiEvent.FinishPeriodoOcupadoDelete) }
        }
    }

    fun registerEstadiaCheckIn() {
        val estadiaId = loaded?.id ?: return

        viewModelScope.launch {
            estadiaSharedWriteDataSource.registerCheckIn(estadiaId)
                .onError { e -> _uiEvents.trySend(UiEvent.ShowErrorBottomSheet(e)) }
                .onSuccess { _uiEvents.trySend(UiEvent.RegisterCheckInSuccess) }
        }
    }

    fun undoRegisterEstadiaCheckIn() {
        val estadiaId = loaded?.id ?: return

        viewModelScope.launch {
            estadiaSharedWriteDataSource.undoRegisterCheckIn(estadiaId)
                .onError { e -> _uiEvents.trySend(UiEvent.ShowErrorBottomSheet(e)) }
        }
    }

    fun registerEstadiaCheckOut(mustNotShowCheckOutDialogAnymore: Boolean = true) {
        val periodoOcupado = loaded ?: return

        viewModelScope.launch {
            registerEstadiaCheckOut(
                estadiaId = periodoOcupado.id,
                clienteId = periodoOcupado.clienteId,
            )
                .onError { e -> _uiEvents.trySend(UiEvent.ShowErrorBottomSheet(e)) }
                .onSuccess { _uiEvents.trySend(UiEvent.RegisterCheckOutSuccess) }
        }

        viewModelScope.launch {
            plainLocalStorage.savePreferences { preferences ->
                preferences.copy(mustNotShowCheckOutDialogAnymore = mustNotShowCheckOutDialogAnymore)
            }
                .onError { e -> _uiEvents.trySend(UiEvent.ShowErrorBottomSheet(e)) }
        }
    }

    fun undoRegisterEstadiaCheckOut() {
        val periodoOcupado = loaded ?: return

        viewModelScope.launch {
            undoRegisterEstadiaCheckOut(
                estadiaId = periodoOcupado.id,
                clienteId = periodoOcupado.clienteId,
            )
                .onError { e -> _uiEvents.trySend(UiEvent.ShowErrorBottomSheet(e)) }
        }
    }

    sealed interface UiEvent {
        data class ShowErrorBottomSheet(val error: BaseError) : UiEvent
        data object NavigateUp : UiEvent
        data object FinishPeriodoOcupadoDelete : UiEvent
        data object RegisterCheckInSuccess : UiEvent
        data object RegisterCheckOutSuccess : UiEvent
    }
}
