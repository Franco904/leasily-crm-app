package com.fstengineering.leasilycrm.periodoOcupadoRegistration.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fstengineering.leasilycrm.R
import com.fstengineering.leasilycrm.core.domain.utils.ApplicationError
import com.fstengineering.leasilycrm.core.domain.utils.BaseError
import com.fstengineering.leasilycrm.core.domain.utils.DomainError
import com.fstengineering.leasilycrm.core.domain.utils.ValidationErrors
import com.fstengineering.leasilycrm.core.domain.utils.onError
import com.fstengineering.leasilycrm.core.domain.utils.onSuccess
import com.fstengineering.leasilycrm.core.infra.sharedStorage.SharedStorage
import com.fstengineering.leasilycrm.core.presentation.models.ClienteUiState
import com.fstengineering.leasilycrm.core.presentation.models.ImovelCardUiState
import com.fstengineering.leasilycrm.core.presentation.utils.uiMappers.toInlineMessage
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.models.EstadiaCommandModel
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.models.UnavailablePeriodCommandModel
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.repositories.ClienteQueryRepository
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.repositories.ImovelQueryRepository
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.useCases.ReadEstadiaUseCase
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.useCases.ReadSelectableImoveisUseCase
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.useCases.ReadUnavailablePeriodUseCase
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.useCases.WriteEstadiaUseCase
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.useCases.WriteUnavailablePeriodUseCase
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.presentation.mappers.toCommandModel
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.presentation.mappers.toUiState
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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

class PeriodoOcupadoRegistrationViewModel(
    private val readEstadia: ReadEstadiaUseCase,
    private val readUnavailablePeriod: ReadUnavailablePeriodUseCase,
    private val readSelectableImoveis: ReadSelectableImoveisUseCase,
    private val writeEstadia: WriteEstadiaUseCase,
    private val writeUnavailablePeriod: WriteUnavailablePeriodUseCase,
    private val imovelQueryRepository: ImovelQueryRepository,
    private val clienteQueryRepository: ClienteQueryRepository,
    private val sharedStorage: SharedStorage,
) : ViewModel() {
    private var isInitialized = false

    private val _uiEvents = Channel<UiEvent>(Channel.BUFFERED)
    val uiEvents = _uiEvents.receiveAsFlow()

    private val _imoveis =
        MutableStateFlow<ImmutableList<ImovelCardUiState>>(persistentListOf())
    val imoveis = _imoveis.asStateFlow()

    private val _tenants = MutableStateFlow<ImmutableList<ClienteUiState>>(persistentListOf())
    val clientes = _tenants.asStateFlow()

    private val _draftFormUiState =
        MutableStateFlow<PeriodoOcupadoFormUiState>(PeriodoOcupadoFormUiState.Loading)
    val draftFormUiState = _draftFormUiState.asStateFlow()

    private var formToEdit: PeriodoOcupadoFormUiState? = null

    private val _formErrors = MutableStateFlow(PeriodoOcupadoErrorUiState())
    val formErrors = _formErrors.asStateFlow()

    private val _imovelSearchInput = MutableStateFlow<String?>(null)
    val imovelSearchInput = _imovelSearchInput.asStateFlow()

    private val _tenantSearchInput = MutableStateFlow<String?>(null)
    val clienteSearchInput = _tenantSearchInput.asStateFlow()

    fun init(
        periodoOcupadoId: Long?,
        imovelId: Long?,
        clienteId: Long?,
        isUnavailablePeriod: Boolean,
    ) {
        if (isInitialized) return

        loadData(periodoOcupadoId, imovelId, clienteId, isUnavailablePeriod)

        isInitialized = true
    }

    private fun loadData(
        periodoOcupadoId: Long?,
        imovelId: Long?,
        clienteId: Long?,
        isUnavailablePeriod: Boolean,
    ) {
        viewModelScope.launch {
            if (isUnavailablePeriod) {
                readUnavailablePeriod(unavailablePeriodId = periodoOcupadoId)
                    .onError { e -> _uiEvents.trySend(UiEvent.ShowError(e)) }
                    .onSuccess { storedUnavailablePeriod ->
                        val draftForm = storedUnavailablePeriod.toUiState()

                        _draftFormUiState.update { draftForm }
                        formToEdit = periodoOcupadoId?.let { draftForm }
                    }
            } else {
                readEstadia(estadiaId = periodoOcupadoId)
                    .onError { e -> _uiEvents.trySend(UiEvent.ShowError(e)) }
                    .onSuccess { storedEstadia ->
                        val draftForm = storedEstadia.toUiState()

                        _draftFormUiState.update { draftForm }
                        formToEdit = periodoOcupadoId?.let { draftForm }
                    }
            }

            if (periodoOcupadoId == null) {
                if (imovelId != null) loadImovelToAutofill(imovelId)
                if (clienteId != null) loadClienteToAutofill(clienteId)
            }

            watchImovelSearchInput(periodoOcupadoId)
            watchClienteSearchInput()
        }
    }

    private fun loadImovelToAutofill(imovelId: Long) {
        viewModelScope.launch {
            imovelQueryRepository.getById(imovelId)
                .onError { e -> _uiEvents.trySend(UiEvent.ShowError(e)) }
                .onSuccess { storedImovel ->
                    _draftFormUiState.update {
                        when (it) {
                            is PeriodoOcupadoFormUiState.Loaded.Estadia -> it.copy(imovel = storedImovel.toUiState())
                            is PeriodoOcupadoFormUiState.Loaded.UnavailablePeriod -> it.copy(
                                imovel = storedImovel.toUiState()
                            )

                            else -> it
                        }
                    }
                }
        }
    }

    private fun loadClienteToAutofill(clienteId: Long) {
        viewModelScope.launch {
            clienteQueryRepository.getById(clienteId)
                .onError { e -> _uiEvents.trySend(UiEvent.ShowError(e)) }
                .onSuccess { storedCliente ->
                    _draftFormUiState.update {
                        when (it) {
                            is PeriodoOcupadoFormUiState.Loaded.Estadia -> it.copy(cliente = storedCliente.toUiState())
                            else -> it
                        }
                    }
                }
        }
    }

    @OptIn(FlowPreview::class)
    fun watchImovelSearchInput(estadiaId: Long?) {
        viewModelScope.launch {
            imovelSearchInput
                .debounce(500.milliseconds)
                .collectLatest { searchInput ->
                    readSelectableImoveis(matching = searchInput, estadiaId = estadiaId)
                        .onError { e -> _uiEvents.trySend(UiEvent.ShowError(e)) }
                        .onSuccess { matchingImoveis ->
                            val imoveis =
                                matchingImoveis.map { it.toUiState() }.toPersistentList()
                            _imoveis.update { imoveis }
                        }
                }
        }
    }

    @OptIn(FlowPreview::class)
    fun watchClienteSearchInput() {
        viewModelScope.launch {
            clienteSearchInput
                .debounce(500.milliseconds)
                .collectLatest { searchInput ->
                    val cliente = (formToEdit as? PeriodoOcupadoFormUiState.Loaded.Estadia)?.cliente

                    clienteQueryRepository.getAllWithoutUpcomingEstadias(
                        matching = searchInput,
                        currentClienteId = cliente?.id,
                    )
                        .onError { e -> _uiEvents.trySend(UiEvent.ShowError(e)) }
                        .onSuccess { matchingClientes ->
                            val clientes =
                                matchingClientes.map { it.toUiState() }.toPersistentList()
                            _tenants.update { clientes }
                        }
                }
        }
    }

    fun onImovelSearchInputChange(searchInput: String?) {
        _imovelSearchInput.update { searchInput?.ifBlank { null } }
    }

    fun onClienteSearchInputChange(searchInput: String?) {
        _tenantSearchInput.update { searchInput?.ifBlank { null } }
    }

    fun onOwnedEstadiaFormChange(newForm: PeriodoOcupadoFormUiState.Loaded.Estadia) {
        val form = (draftFormUiState.value as? PeriodoOcupadoFormUiState.Loaded.Estadia) ?: return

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

        _draftFormUiState.update { form }
    }

    fun onUnavailablePeriodFormChange(newForm: PeriodoOcupadoFormUiState.Loaded.UnavailablePeriod) {
        val form =
            (draftFormUiState.value as? PeriodoOcupadoFormUiState.Loaded.UnavailablePeriod)
                ?: return

        _formErrors.update {
            val newErrors = it.errors.mutate { map ->
                if (form.imovel != newForm.imovel) map[PeriodoOcupadoField.Imovel] = null
                if (form.checkInDateTime != newForm.checkInDateTime) map[PeriodoOcupadoField.Period] =
                    null
            }

            it.copy(errors = newErrors)
        }

        _draftFormUiState.update { form }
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

            onOwnedEstadiaFormChange(newForm = form.addFile(fileDraft))
        }
    }

    fun saveEstadia() {
        if (formToEdit != null && draftFormUiState.value == formToEdit) {
            _uiEvents.trySend(UiEvent.FinishEstadiaEdit(messageId = R.string.no_data_changed_success_message))

            return
        }

        val command = when (val form = draftFormUiState.value) {
            is PeriodoOcupadoFormUiState.Loaded.Estadia -> form.toCommandModel()
            is PeriodoOcupadoFormUiState.Loaded.UnavailablePeriod -> form.toCommandModel()
            else -> return
        }

        viewModelScope.launch {
            val editMessageId = when (command) {
                is EstadiaCommandModel -> {
                    writeEstadia(command)
                        .onError { error ->
                            when (error) {
                                is ValidationErrors -> setFieldErrors(error.errors)
                                is DomainError -> setFieldErrors(listOf(error))
                                is ApplicationError ->
                                    _uiEvents.trySend(UiEvent.ShowError(error))
                            }

                            return@launch
                        }

                    R.string.edit_stay_success_message
                }

                is UnavailablePeriodCommandModel -> {
                    writeUnavailablePeriod(command)
                        .onError { error ->
                            when (error) {
                                is ValidationErrors -> setFieldErrors(error.errors)
                                is DomainError -> setFieldErrors(listOf(error))
                                is ApplicationError ->
                                    _uiEvents.trySend(UiEvent.ShowError(error))
                            }

                            return@launch
                        }

                    R.string.edit_unavailable_period_success_message
                }

                else -> return@launch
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
        data class ShowError(val error: BaseError) : UiEvent

        data class ScrollToField(val field: PeriodoOcupadoField) : UiEvent

        data class FinishEstadiaEdit(val messageId: Int) : UiEvent

        data object FinishEstadiaCreate : UiEvent

        data class Exit(val needConfirmation: Boolean) : UiEvent
    }
}
