package com.fstengineering.leasilycrm.periodosOcupados.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fstengineering.leasilycrm.core.application.useCases.RegisterEstadiaCheckOutUseCase
import com.fstengineering.leasilycrm.core.application.useCases.UndoRegisterEstadiaCheckOutUseCase
import com.fstengineering.leasilycrm.core.domain.utils.BaseError
import com.fstengineering.leasilycrm.core.domain.utils.onError
import com.fstengineering.leasilycrm.core.domain.utils.onSuccess
import com.fstengineering.leasilycrm.core.infra.dataSources.database.EstadiaSharedReadDataSource
import com.fstengineering.leasilycrm.core.infra.dataSources.database.EstadiaSharedWriteDataSource
import com.fstengineering.leasilycrm.core.infra.localStorage.interfaces.LocalStorage
import com.fstengineering.leasilycrm.core.infra.localStorage.plain.PlainPreferences
import com.fstengineering.leasilycrm.core.presentation.models.PeriodoOcupadoFilterType
import com.fstengineering.leasilycrm.periodosOcupados.application.models.PeriodoOcupadoListReadModel
import com.fstengineering.leasilycrm.periodosOcupados.infra.dataSources.PeriodosOcupadosReadDataSource
import com.fstengineering.leasilycrm.periodosOcupados.presentation.mappers.toPeriodoOcupadoListItemUiState
import com.fstengineering.leasilycrm.periodosOcupados.presentation.models.PeriodoOcupadoListItemUiState
import com.fstengineering.leasilycrm.periodosOcupados.presentation.models.PeriodosOcupadosUiState
import kotlinx.collections.immutable.toPersistentList
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

class PeriodosOcupadosViewModel(
    private val registerEstadiaCheckOutUseCase: RegisterEstadiaCheckOutUseCase,
    private val undoRegisterEstadiaCheckOutUseCase: UndoRegisterEstadiaCheckOutUseCase,
    private val estadiaSharedWriteDataSource: EstadiaSharedWriteDataSource,
    private val plainLocalStorage: LocalStorage<PlainPreferences>,
    private val periodosOcupadosReadDataSource: PeriodosOcupadosReadDataSource,
    private val estadiaSharedReadDataSource: EstadiaSharedReadDataSource,
) : ViewModel() {
    private var isLoaded = false
    private var watchJob: Job? = null

    private val _uiEvents = Channel<UiEvent>(Channel.BUFFERED)
    val uiEvents = _uiEvents.receiveAsFlow()

    private val _uiState =
        MutableStateFlow<PeriodosOcupadosUiState>(PeriodosOcupadosUiState.Loading)
    val uiState: StateFlow<PeriodosOcupadosUiState> = _uiState.asStateFlow()

    private val _periodoOcupadoToDelete = MutableStateFlow<PeriodoOcupadoListItemUiState?>(null)
    val periodoOcupadoToDelete = _periodoOcupadoToDelete.asStateFlow()

    private var estadiaIdToRegisterCheckIn: Long? = null
    private var estadiaToRegisterCheckOut: PeriodoOcupadoListItemUiState? = null

    var mustNotShowCheckOutDialog: Boolean = true
        private set

    private val _currentPeriodoOcupadoFilterType =
        MutableStateFlow(PeriodoOcupadoFilterType.UpcomingCheckIn)
    val currentPeriodoOcupadoFilterType = _currentPeriodoOcupadoFilterType.asStateFlow()

    private val _estadiasAbleToCheckInCount = MutableStateFlow(0)
    val estadiasAbleToCheckInCount = _estadiasAbleToCheckInCount.asStateFlow()

    private val _estadiasAbleToCheckOutCount = MutableStateFlow(0)
    val estadiasAbleToCheckOutCount = _estadiasAbleToCheckOutCount.asStateFlow()

    fun init() {
        if (isLoaded) return

        isLoaded = true

        watchJob?.cancel()
        watchJob = viewModelScope.launch {
            launch { watchMustNotShowCheckOutDialogAnymore() }
            launch { watchPeriodosOcupados() }
            launch { watchTodayCheckInsAndCheckouts() }
        }
    }

    fun onPause() {
        isLoaded = false
    }

    private suspend fun watchMustNotShowCheckOutDialogAnymore() {
        plainLocalStorage.readPreferences()
            .onError { e -> _uiEvents.trySend(UiEvent.ShowErrorBottomSheet(e)) }
            .onSuccess { preferencesFlow ->
                preferencesFlow.collectLatest { preferences ->
                    mustNotShowCheckOutDialog =
                        preferences.mustNotShowCheckOutDialogAnymore ?: false
                }
            }
    }

    @OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
    private suspend fun watchPeriodosOcupados() {
        currentPeriodoOcupadoFilterType
            .flatMapLatest { newFilter ->
                _uiState.update { PeriodosOcupadosUiState.Loading }

                periodosOcupadosReadDataSource.watchPeriodosOcupados()
                    .map { it to newFilter }
            }
            .collectLatest { (watchAllResult, newFilter) ->
                watchAllResult
                    .onError { e -> _uiEvents.trySend(UiEvent.ShowErrorBottomSheet(e)) }
                    .onSuccess { periodosOcupados ->
                        _uiState.update {
                            PeriodosOcupadosUiState.Loaded(
                                periodosOcupados = periodosOcupados.filterAndSortPeriodosOcupados(filterType = newFilter)
                                    .map { it.toPeriodoOcupadoListItemUiState() }
                                    .toPersistentList(),
                            )
                        }
                    }
            }
    }

    private fun List<PeriodoOcupadoListReadModel>.filterAndSortPeriodosOcupados(
        filterType: PeriodoOcupadoFilterType,
    ): List<PeriodoOcupadoListReadModel> {
        val filteredPeriodosOcupados = filter { periodoOcupado ->
            when (filterType) {
                PeriodoOcupadoFilterType.UpcomingCheckIn -> !periodoOcupado.isCheckInDone && !periodoOcupado.isCheckOutDone && !periodoOcupado.isPeriodoIndisponivel
                PeriodoOcupadoFilterType.UpcomingCheckOut -> periodoOcupado.isCheckInDone && !periodoOcupado.isCheckOutDone && !periodoOcupado.isPeriodoIndisponivel
                PeriodoOcupadoFilterType.Finished -> periodoOcupado.isCheckInDone && periodoOcupado.isCheckOutDone && !periodoOcupado.isPeriodoIndisponivel
                PeriodoOcupadoFilterType.PeriodoIndisponivel -> periodoOcupado.isPeriodoIndisponivel
                PeriodoOcupadoFilterType.All -> true
            }
        }

        val sortedPeriodosOcupados = when (filterType) {
            PeriodoOcupadoFilterType.Finished, PeriodoOcupadoFilterType.All -> filteredPeriodosOcupados.sortedByDescending { it.checkInDateTime }
            PeriodoOcupadoFilterType.UpcomingCheckOut -> filteredPeriodosOcupados.sortedBy { it.checkOutDateTime }
            else -> filteredPeriodosOcupados.sortedBy { it.checkInDateTime }
        }

        return sortedPeriodosOcupados
    }

    private suspend fun watchTodayCheckInsAndCheckouts() {
        estadiaSharedReadDataSource.watchCheckInCheckOutPendentesCounts()
            .collectLatest { result ->
                result
                    .onError { e -> _uiEvents.trySend(UiEvent.ShowErrorBottomSheet(e)) }
                    .onSuccess { (estadiasAbleToCheckInCount, estadiasAbleToCheckOutCount) ->
                        _estadiasAbleToCheckInCount.update { estadiasAbleToCheckInCount }
                        _estadiasAbleToCheckOutCount.update { estadiasAbleToCheckOutCount }
                    }
            }
    }

    fun onEstadiaFilterTypeChange(periodoOcupadoFilterType: PeriodoOcupadoFilterType) {
        _currentPeriodoOcupadoFilterType.update { periodoOcupadoFilterType }
    }

    fun onDeleteEstadia(estadia: PeriodoOcupadoListItemUiState?) {
        _periodoOcupadoToDelete.update { estadia }
    }

    fun deleteEstadia() {
        viewModelScope.launch {
            val estadiaToDelete =
                this@PeriodosOcupadosViewModel.periodoOcupadoToDelete.value ?: return@launch

            estadiaSharedWriteDataSource.delete(estadiaId = estadiaToDelete.id)
                .onError { e -> _uiEvents.trySend(UiEvent.ShowErrorBottomSheet(e)) }
                .onSuccess { _uiEvents.trySend(UiEvent.FinishPeriodoOcupadoDelete) }
        }
    }

    fun registerEstadiaCheckIn(estadia: PeriodoOcupadoListItemUiState) {
        viewModelScope.launch {
            estadiaIdToRegisterCheckIn = estadia.id

            estadiaSharedWriteDataSource.registerCheckIn(estadiaId = estadia.id)
                .onError { e -> _uiEvents.trySend(UiEvent.ShowErrorBottomSheet(e)) }
                .onSuccess {
                    _uiEvents.trySend(UiEvent.RegisterCheckInSuccess)

                    delay(100.milliseconds)
                    _currentPeriodoOcupadoFilterType.update { PeriodoOcupadoFilterType.UpcomingCheckOut }
                }
        }
    }

    fun undoRegisterEstadiaCheckIn() {
        val id = estadiaIdToRegisterCheckIn ?: return

        viewModelScope.launch {
            estadiaSharedWriteDataSource.undoRegisterCheckIn(estadiaId = id)
                .onError { e -> _uiEvents.trySend(UiEvent.ShowErrorBottomSheet(e)) }
        }
    }

    fun onRegisterEstadiaCheckOut(estadia: PeriodoOcupadoListItemUiState) {
        estadiaToRegisterCheckOut = estadia
    }

    fun registerEstadiaCheckOut(
        mustNotShowCheckOutDialogAnymore: Boolean = true,
    ) {
        val estadia = estadiaToRegisterCheckOut ?: return

        viewModelScope.launch {
            registerEstadiaCheckOutUseCase(
                estadiaId = estadia.id,
                clienteId = estadia.clienteId,
            )
                .onError { error ->
                    _uiEvents.trySend(UiEvent.ShowErrorBottomSheet(error))
                }
                .onSuccess {
                    _uiEvents.trySend(UiEvent.RegisterCheckOutSuccess)

                    delay(100.milliseconds)
                    _currentPeriodoOcupadoFilterType.update { PeriodoOcupadoFilterType.Finished }
                }
        }

        viewModelScope.launch {
            plainLocalStorage.savePreferences { prefs ->
                prefs.copy(mustNotShowCheckOutDialogAnymore = mustNotShowCheckOutDialogAnymore)
            }
                .onError { e -> _uiEvents.trySend(UiEvent.ShowErrorBottomSheet(e)) }
        }
    }

    fun undoRegisterEstadiaCheckOut() {
        val estadia = estadiaToRegisterCheckOut ?: return

        viewModelScope.launch {
            undoRegisterEstadiaCheckOutUseCase(
                estadiaId = estadia.id,
                clienteId = estadia.clienteId,
            )
                .onError { error ->
                    _uiEvents.trySend(UiEvent.ShowErrorBottomSheet(error))
                }
        }
    }

    sealed interface UiEvent {
        data class ShowErrorBottomSheet(val error: BaseError) : UiEvent
        data object FinishPeriodoOcupadoDelete : UiEvent
        data object RegisterCheckInSuccess : UiEvent
        data object RegisterCheckOutSuccess : UiEvent
    }
}
