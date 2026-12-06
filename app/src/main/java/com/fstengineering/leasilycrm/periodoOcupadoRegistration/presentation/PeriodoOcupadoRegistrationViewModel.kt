package com.fstengineering.leasilycrm.periodoOcupadoRegistration.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fstengineering.leasilycrm.Destinations
import com.fstengineering.leasilycrm.R
import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.core.domain.utils.ApplicationError
import com.fstengineering.leasilycrm.core.domain.utils.BaseError
import com.fstengineering.leasilycrm.core.domain.utils.DomainError
import com.fstengineering.leasilycrm.core.domain.utils.ValidationErrors
import com.fstengineering.leasilycrm.core.domain.utils.fold
import com.fstengineering.leasilycrm.core.domain.utils.onError
import com.fstengineering.leasilycrm.core.domain.utils.onSuccess
import com.fstengineering.leasilycrm.core.infra.sharedStorage.SharedStorage
import com.fstengineering.leasilycrm.core.presentation.models.ClienteUiState
import com.fstengineering.leasilycrm.core.presentation.models.ImovelCardUiState
import com.fstengineering.leasilycrm.core.presentation.utils.uiMappers.toInlineMessage
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.useCases.ReadEstadiaUseCase
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.useCases.ReadSelectableImoveisUseCase
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.infra.dataSources.ClienteReadDataSource
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.infra.dataSources.EstadiaWriteDataSource
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.infra.dataSources.ImovelReadDataSource
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.infra.dataSources.PeriodoOcupadoRegistrationReadDataSource
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.infra.dataSources.UnavailablePeriodWriteDataSource
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.presentation.mappers.toClienteUiState
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.presentation.mappers.toEstadia
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.presentation.mappers.toEstadiaFormUiState
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.presentation.mappers.toImovelCardUiState
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.presentation.mappers.toUnavailablePeriod
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.presentation.mappers.toUnavailablePeriodFormUiState
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.presentation.models.EstadiaFileUiState
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.presentation.models.PeriodoOcupadoErrorUiState
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.presentation.models.PeriodoOcupadoField
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.presentation.models.PeriodoOcupadoFormUiState
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.mutate
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toPersistentList
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

class PeriodoOcupadoRegistrationViewModel(
    private val route: Destinations.PeriodoOcupadoRegistration,
    private val readEstadia: ReadEstadiaUseCase,
    private val readSelectableImoveis: ReadSelectableImoveisUseCase,
    private val periodoOcupadoRegistrationReadDataSource: PeriodoOcupadoRegistrationReadDataSource,
    private val estadiaWriteDataSource: EstadiaWriteDataSource,
    private val unavailablePeriodWriteDataSource: UnavailablePeriodWriteDataSource,
    private val imovelReadDataSource: ImovelReadDataSource,
    private val clienteReadDataSource: ClienteReadDataSource,
    private val sharedStorage: SharedStorage,
) : ViewModel() {
    private var isLoaded = false

    val isEditing: Boolean = route.periodoOcupadoId != null

    val isUnavailablePeriod: Boolean = route.isUnavailablePeriod

    private val _uiEvents = Channel<UiEvent>(Channel.BUFFERED)
    val uiEvents: Flow<UiEvent> = _uiEvents.receiveAsFlow()

    private val _imoveis =
        MutableStateFlow<ImmutableList<ImovelCardUiState>>(persistentListOf())
    val imoveis: StateFlow<ImmutableList<ImovelCardUiState>> = _imoveis.asStateFlow()

    private val _clientes = MutableStateFlow<ImmutableList<ClienteUiState>>(persistentListOf())
    val clientes: StateFlow<ImmutableList<ClienteUiState>> = _clientes.asStateFlow()

    private val _draftFormUiState =
        MutableStateFlow<PeriodoOcupadoFormUiState>(PeriodoOcupadoFormUiState.Loading)
    val draftFormUiState: StateFlow<PeriodoOcupadoFormUiState> = _draftFormUiState.asStateFlow()

    private var formToEdit: PeriodoOcupadoFormUiState? = null

    private val _formErrors = MutableStateFlow(PeriodoOcupadoErrorUiState())
    val formErrors: StateFlow<PeriodoOcupadoErrorUiState> = _formErrors.asStateFlow()

    private val _imovelSearchInput = MutableStateFlow<String?>(null)
    val imovelSearchInput: StateFlow<String?> = _imovelSearchInput.asStateFlow()

    private val _clienteSearchInput = MutableStateFlow<String?>(null)
    val clienteSearchInput: StateFlow<String?> = _clienteSearchInput.asStateFlow()

    fun init() {
        if (isLoaded) return

        isLoaded = true

        viewModelScope.launch {
            loadPeriodoOcupado()

            if (route.periodoOcupadoId == null) {
                route.imovelId?.let { loadImovelToAutofill(it) }
                route.clienteId?.let { loadClienteToAutofill(it) }
            }

            watchImovelSearchInput()
            watchClienteSearchInput()
        }
    }

    private suspend fun loadPeriodoOcupado() {
        val periodoOcupadoId = route.periodoOcupadoId

        val draftForm = when {
            route.isUnavailablePeriod && periodoOcupadoId == null -> newUnavailablePeriodForm()

            route.isUnavailablePeriod && periodoOcupadoId != null ->
                periodoOcupadoRegistrationReadDataSource.getUnavailablePeriod(periodoOcupadoId)
                    .onError { e -> _uiEvents.trySend(UiEvent.ShowErrorBottomSheet(e)) }
                    .fold(
                        onError = { null },
                        onSuccess = { it.toUnavailablePeriodFormUiState() },
                    )

            else ->
                readEstadia(estadiaId = periodoOcupadoId)
                    .onError { e -> _uiEvents.trySend(UiEvent.ShowErrorBottomSheet(e)) }
                    .fold(
                        onError = { null },
                        onSuccess = { it.toEstadiaFormUiState() },
                    )
        } ?: return

        _draftFormUiState.update { draftForm }
        formToEdit = periodoOcupadoId?.let { draftForm }
    }

    private fun newUnavailablePeriodForm() = PeriodoOcupadoFormUiState.Loaded.UnavailablePeriod(
        id = null,
        createDateTime = null,
        imovel = null,
        checkInDateTime = null,
        checkOutDateTime = null,
        observations = null,
    )

    private fun loadImovelToAutofill(imovelId: Long) {
        viewModelScope.launch {
            imovelReadDataSource.getImovel(imovelId)
                .onError { e -> _uiEvents.trySend(UiEvent.ShowErrorBottomSheet(e)) }
                .onSuccess { storedImovel ->
                    _draftFormUiState.update {
                        when (it) {
                            is PeriodoOcupadoFormUiState.Loaded.Estadia ->
                                it.copy(imovel = storedImovel.toImovelCardUiState())

                            is PeriodoOcupadoFormUiState.Loaded.UnavailablePeriod ->
                                it.copy(imovel = storedImovel.toImovelCardUiState())

                            else -> it
                        }
                    }
                }
        }
    }

    private fun loadClienteToAutofill(clienteId: Long) {
        viewModelScope.launch {
            clienteReadDataSource.getCliente(clienteId)
                .onError { e -> _uiEvents.trySend(UiEvent.ShowErrorBottomSheet(e)) }
                .onSuccess { storedCliente ->
                    _draftFormUiState.update {
                        when (it) {
                            is PeriodoOcupadoFormUiState.Loaded.Estadia ->
                                it.copy(cliente = storedCliente.toClienteUiState())

                            else -> it
                        }
                    }
                }
        }
    }

    @OptIn(FlowPreview::class)
    private fun watchImovelSearchInput() {
        viewModelScope.launch {
            imovelSearchInput
                .debounce(500.milliseconds)
                .collectLatest { searchInput ->
                    readSelectableImoveis(
                        matching = searchInput,
                        estadiaId = route.periodoOcupadoId,
                    )
                        .onError { e -> _uiEvents.trySend(UiEvent.ShowErrorBottomSheet(e)) }
                        .onSuccess { matchingImoveis ->
                            val imoveis = matchingImoveis
                                .map { it.toImovelCardUiState() }
                                .toPersistentList()

                            _imoveis.update { imoveis }
                        }
                }
        }
    }

    @OptIn(FlowPreview::class)
    private fun watchClienteSearchInput() {
        viewModelScope.launch {
            clienteSearchInput
                .debounce(500.milliseconds)
                .collectLatest { searchInput ->
                    val cliente =
                        (formToEdit as? PeriodoOcupadoFormUiState.Loaded.Estadia)?.cliente

                    clienteReadDataSource.getClientesWithoutEstadiaAtiva(
                        matching = searchInput,
                        currentClienteId = cliente?.id,
                    )
                        .onError { e -> _uiEvents.trySend(UiEvent.ShowErrorBottomSheet(e)) }
                        .onSuccess { matchingClientes ->
                            val clientes = matchingClientes
                                .map { it.toClienteUiState() }
                                .toPersistentList()

                            _clientes.update { clientes }
                        }
                }
        }
    }

    fun onImovelSearchInputChange(searchInput: String?) {
        _imovelSearchInput.update { searchInput?.ifBlank { null } }
    }

    fun onClienteSearchInputChange(searchInput: String?) {
        _clienteSearchInput.update { searchInput?.ifBlank { null } }
    }

    fun onOwnedEstadiaFormChange(editedForm: PeriodoOcupadoFormUiState.Loaded.Estadia) {
        val form = (draftFormUiState.value as? PeriodoOcupadoFormUiState.Loaded.Estadia) ?: return
        val newForm = editedForm.copy(
            vehicleMake = editedForm.vehicleMake?.ifBlank { null },
            vehicleColor = editedForm.vehicleColor?.ifBlank { null },
            vehicleLicensePlate = editedForm.vehicleLicensePlate?.ifBlank { null },
            observations = editedForm.observations?.ifBlank { null },
        )

        _formErrors.update {
            val newErrors = it.errors.mutate { map ->
                if (form.imovel != newForm.imovel) map[PeriodoOcupadoField.Imovel] = null
                if (form.cliente != newForm.cliente) map[PeriodoOcupadoField.Cliente] = null
                if (form.checkInDateTime != newForm.checkInDateTime) map[PeriodoOcupadoField.Period] =
                    null
                if (form.checkInTime != newForm.checkInTime) map[PeriodoOcupadoField.CheckInTime] =
                    null
                if (form.checkOutTime != newForm.checkOutTime) map[PeriodoOcupadoField.CheckOutTime] =
                    null
                if (form.commission != newForm.commission) map[PeriodoOcupadoField.Commission] =
                    null
            }

            it.copy(errors = newErrors)
        }

        _draftFormUiState.update { newForm }
    }

    fun onUnavailablePeriodFormChange(
        editedForm: PeriodoOcupadoFormUiState.Loaded.UnavailablePeriod,
    ) {
        val form =
            (draftFormUiState.value as? PeriodoOcupadoFormUiState.Loaded.UnavailablePeriod)
                ?: return
        val newForm = editedForm.copy(observations = editedForm.observations?.ifBlank { null })

        _formErrors.update {
            val newErrors = it.errors.mutate { map ->
                if (form.imovel != newForm.imovel) map[PeriodoOcupadoField.Imovel] = null
                if (form.checkInDateTime != newForm.checkInDateTime) map[PeriodoOcupadoField.Period] =
                    null
            }

            it.copy(errors = newErrors)
        }

        _draftFormUiState.update { newForm }
    }

    fun clearCommissionError() {
        _formErrors.update {
            val newErrors = it.errors.mutate { map -> map[PeriodoOcupadoField.Commission] = null }
            it.copy(errors = newErrors)
        }
    }

    fun onEstadiaFilePick(
        contentUriString: String,
        defaultFileName: String,
    ) {
        val form = (draftFormUiState.value as? PeriodoOcupadoFormUiState.Loaded.Estadia) ?: return

        viewModelScope.launch {
            val fileName = sharedStorage.getFileName(contentUriString)

            val fileDraft = EstadiaFileUiState(
                uriString = contentUriString,
                name = fileName ?: defaultFileName,
            )

            onOwnedEstadiaFormChange(editedForm = form.addFile(fileDraft))
        }
    }

    fun saveEstadia() {
        if (formToEdit != null && draftFormUiState.value == formToEdit) {
            _uiEvents.trySend(UiEvent.FinishEstadiaEdit(messageId = R.string.no_data_changed_success_message))

            return
        }

        val form = (draftFormUiState.value as? PeriodoOcupadoFormUiState.Loaded) ?: return

        viewModelScope.launch {
            val saveResult: AppResult<Unit> = when (form) {
                is PeriodoOcupadoFormUiState.Loaded.Estadia ->
                    form.toEstadia().fold(
                        onError = { error -> AppResult.Error(error) },
                        onSuccess = { estadia -> estadiaWriteDataSource.save(estadia) },
                    )

                is PeriodoOcupadoFormUiState.Loaded.UnavailablePeriod ->
                    form.toUnavailablePeriod().fold(
                        onError = { error -> AppResult.Error(error) },
                        onSuccess = { unavailablePeriod ->
                            unavailablePeriodWriteDataSource.save(unavailablePeriod)
                        },
                    )
            }

            saveResult.onError { error ->
                when (error) {
                    is ValidationErrors -> setFieldErrors(error.errors)
                    is DomainError -> setFieldErrors(listOf(error))
                    is ApplicationError -> _uiEvents.trySend(UiEvent.ShowErrorBottomSheet(error))
                }

                return@launch
            }

            val editMessageId = when (form) {
                is PeriodoOcupadoFormUiState.Loaded.Estadia -> R.string.edit_stay_success_message
                is PeriodoOcupadoFormUiState.Loaded.UnavailablePeriod ->
                    R.string.edit_unavailable_period_success_message
            }

            val saveEvent =
                if (formToEdit != null) UiEvent.FinishEstadiaEdit(messageId = editMessageId)
                else UiEvent.FinishEstadiaCreate

            _uiEvents.trySend(saveEvent)
        }
    }

    private suspend fun setFieldErrors(errors: List<DomainError>) {
        _formErrors.update { PeriodoOcupadoErrorUiState() }
        delay(150.milliseconds)

        val estadiaImovelError = errors.firstOrNull { it is DomainError.EstadiaImovel }
        val estadiaClienteError = errors.firstOrNull { it is DomainError.EstadiaCliente }
        val periodError = errors.firstOrNull { it is DomainError.EstadiaPeriod }

        val checkInTimeError = errors.firstOrNull { it is DomainError.EstadiaCheckInTime }
        val checkOutTimeError = errors.firstOrNull { it is DomainError.EstadiaCheckOutTime }
        val commissionError = errors.firstOrNull { it is DomainError.EstadiaCommission }

        _formErrors.update {
            val newErrors = it.errors.mutate { map ->
                map[PeriodoOcupadoField.Imovel] = estadiaImovelError?.toInlineMessage()
                map[PeriodoOcupadoField.Cliente] = estadiaClienteError?.toInlineMessage()
                map[PeriodoOcupadoField.Period] = periodError?.toInlineMessage()

                map[PeriodoOcupadoField.CheckInTime] = checkInTimeError?.toInlineMessage()
                map[PeriodoOcupadoField.CheckOutTime] = checkOutTimeError?.toInlineMessage()
                map[PeriodoOcupadoField.Commission] = commissionError?.toInlineMessage()
            }

            it.copy(errors = newErrors)
        }

        val firstFieldWithError =
            _formErrors.value.errors.entries.first { it.value != null }.key
        _uiEvents.trySend(UiEvent.ScrollToField(firstFieldWithError))
    }

    fun onExit() {
        val needConfirmation = when {
            formToEdit != null -> {
                formToEdit != draftFormUiState.value
            }

            else -> {
                val loadedForm = (draftFormUiState.value as? PeriodoOcupadoFormUiState.Loaded)
                loadedForm?.isAnyFormFieldInitialized ?: false
            }
        }

        _uiEvents.trySend(UiEvent.Exit(needConfirmation))
    }

    sealed interface UiEvent {
        data class ShowErrorBottomSheet(val error: BaseError) : UiEvent

        data class ScrollToField(val field: PeriodoOcupadoField) : UiEvent

        data class FinishEstadiaEdit(val messageId: Int) : UiEvent

        data object FinishEstadiaCreate : UiEvent

        data class Exit(val needConfirmation: Boolean) : UiEvent
    }
}
