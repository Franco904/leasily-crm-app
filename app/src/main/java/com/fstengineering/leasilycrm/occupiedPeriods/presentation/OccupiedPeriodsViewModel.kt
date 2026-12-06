package com.fstengineering.leasilycrm.occupiedPeriods.presentation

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
import com.fstengineering.leasilycrm.occupiedPeriods.application.models.PeriodoOcupadoListReadModel
import com.fstengineering.leasilycrm.occupiedPeriods.infra.dataSources.OccupiedPeriodsReadDataSource
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toPersistentList
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

class OccupiedPeriodsViewModel(
    private val registerEstadiaCheckOutUseCase: RegisterEstadiaCheckOutUseCase,
    private val undoRegisterEstadiaCheckOutUseCase: UndoRegisterEstadiaCheckOutUseCase,
    private val estadiaSharedWriteDataSource: EstadiaSharedWriteDataSource,
    private val plainLocalStorage: LocalStorage<PlainPreferences>,
    private val occupiedPeriodsReadDataSource: OccupiedPeriodsReadDataSource,
    private val estadiaSharedReadDataSource: EstadiaSharedReadDataSource,
) : ViewModel() {
    private var isLoaded = false

    private val _uiEvents = Channel<UiEvent>(Channel.BUFFERED)
    val uiEvents = _uiEvents.receiveAsFlow()

    private val _occupiedPeriods =
        MutableStateFlow<ImmutableList<PeriodoOcupadoListReadModel>>(persistentListOf())
    val occupiedPeriods = _occupiedPeriods.asStateFlow()

    private val _occupiedPeriodToDelete = MutableStateFlow<PeriodoOcupadoListReadModel?>(null)
    val periodoOcupadoToDelete = _occupiedPeriodToDelete.asStateFlow()

    private var estadiaIdToRegisterCheckIn: Long? = null
    private var estadiaToRegisterCheckOut: PeriodoOcupadoListReadModel? = null

    var mustNotShowCheckOutDialog: Boolean = true
        private set

    private val _currentPeriodoOcupadoFilterType =
        MutableStateFlow(PeriodoOcupadoFilterType.UpcomingCheckIn)
    val currentPeriodoOcupadoFilterType = _currentPeriodoOcupadoFilterType.asStateFlow()

    private val _staysAbleToCheckInCount = MutableStateFlow(0)
    val estadiasAbleToCheckInCount = _staysAbleToCheckInCount.asStateFlow()

    private val _staysAbleToCheckOutCount = MutableStateFlow(0)
    val estadiasAbleToCheckOutCount = _staysAbleToCheckOutCount.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading = _isLoading.asStateFlow()

    fun init() {
        if (isLoaded) return

        isLoaded = true

        watchMustNotShowCheckOutDialogAnymore()

        watchPeriodosOcupados()
        watchTodayCheckInsAndCheckouts()
    }

    fun onPause() {
        isLoaded = false
    }

    private fun watchMustNotShowCheckOutDialogAnymore() {
        viewModelScope.launch {
            plainLocalStorage.readPreferences()
                .onError { e -> _uiEvents.trySend(UiEvent.ShowErrorBottomSheet(e)) }
                .onSuccess { preferencesFlow ->
                    preferencesFlow.collectLatest { preferences ->
                        mustNotShowCheckOutDialog =
                            preferences.mustNotShowCheckOutDialogAnymore ?: false
                    }
                }
        }
    }

    @OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
    private fun watchPeriodosOcupados() {
        viewModelScope.launch {
            currentPeriodoOcupadoFilterType
                .flatMapLatest { newFilter ->
                    _isLoading.update { true }

                    occupiedPeriodsReadDataSource.watchPeriodosOcupados()
                        .map { it to newFilter }
                }
                .collectLatest { (watchAllResult, newFilter) ->
                    watchAllResult
                        .onError { e -> _uiEvents.trySend(UiEvent.ShowErrorBottomSheet(e)) }
                        .onSuccess { estadias ->
                            _occupiedPeriods.update {
                                estadias.filterAndSortEstadias(filterType = newFilter)
                            }
                        }

                    _isLoading.update { false }
                }
        }
    }

    private fun List<PeriodoOcupadoListReadModel>.filterAndSortEstadias(
        filterType: PeriodoOcupadoFilterType,
    ): ImmutableList<PeriodoOcupadoListReadModel> {
        val filteredEstadias = filter { estadia ->
            when (filterType) {
                PeriodoOcupadoFilterType.UpcomingCheckIn -> !estadia.isCheckInDone && !estadia.isCheckOutDone && !estadia.isUnavailablePeriod
                PeriodoOcupadoFilterType.UpcomingCheckOut -> estadia.isCheckInDone && !estadia.isCheckOutDone && !estadia.isUnavailablePeriod
                PeriodoOcupadoFilterType.Finished -> estadia.isCheckInDone && estadia.isCheckOutDone && !estadia.isUnavailablePeriod
                PeriodoOcupadoFilterType.UnavailablePeriod -> estadia.isUnavailablePeriod
                PeriodoOcupadoFilterType.All -> true
            }
        }

        val sortedEstadias = when (filterType) {
            PeriodoOcupadoFilterType.Finished, PeriodoOcupadoFilterType.All -> filteredEstadias.sortedByDescending { it.checkInDateTime }
            PeriodoOcupadoFilterType.UpcomingCheckOut -> filteredEstadias.sortedBy { it.checkOutDateTime }
            else -> filteredEstadias.sortedBy { it.checkInDateTime }
        }

        return sortedEstadias.toPersistentList()
    }

    private fun watchTodayCheckInsAndCheckouts() {
        viewModelScope.launch {
            estadiaSharedReadDataSource.watchCheckInCheckOutPendentesCounts()
                .collectLatest { result ->
                    result
                        .onError { e -> _uiEvents.trySend(UiEvent.ShowErrorBottomSheet(e)) }
                        .onSuccess { (estadiasAbleToCheckInCount, estadiasAbleToCheckOutCount) ->
                            _staysAbleToCheckInCount.update { estadiasAbleToCheckInCount }
                            _staysAbleToCheckOutCount.update { estadiasAbleToCheckOutCount }
                        }
                }
        }
    }

    fun onEstadiaFilterTypeChange(periodoOcupadoFilterType: PeriodoOcupadoFilterType) {
        _currentPeriodoOcupadoFilterType.update { periodoOcupadoFilterType }
    }

    fun onDeleteEstadia(estadia: PeriodoOcupadoListReadModel?) {
        _occupiedPeriodToDelete.update { estadia }
    }

    fun deleteEstadia() {
        viewModelScope.launch {
            val estadiaToDelete =
                this@OccupiedPeriodsViewModel.periodoOcupadoToDelete.value ?: return@launch

            estadiaSharedWriteDataSource.delete(estadiaId = estadiaToDelete.id)
                .onError { e -> _uiEvents.trySend(UiEvent.ShowErrorBottomSheet(e)) }

            _uiEvents.trySend(UiEvent.FinishPeriodoOcupadoDelete)
        }
    }

    fun registerEstadiaCheckIn(estadia: PeriodoOcupadoListReadModel) {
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

    fun onRegisterEstadiaCheckOut(estadia: PeriodoOcupadoListReadModel) {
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
