package com.fstengineering.leasilycrm.periodoOcupadoRegistration.presentation

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fstengineering.leasilycrm.R
import com.fstengineering.leasilycrm.core.domain.valueObjects.toDecimalOrNull
import com.fstengineering.leasilycrm.core.presentation.composables.FullScreenLoadingIndicator
import com.fstengineering.leasilycrm.core.presentation.composables.HospedesEmptySection
import com.fstengineering.leasilycrm.core.presentation.composables.ImoveisEmptySection
import com.fstengineering.leasilycrm.core.presentation.composables.SystemBarsTheme
import com.fstengineering.leasilycrm.core.presentation.composables.dialogs.ConfirmLeaveRegistrationDialog
import com.fstengineering.leasilycrm.core.presentation.models.UiEvent
import com.fstengineering.leasilycrm.core.presentation.utils.collectWithLifecycle
import com.fstengineering.leasilycrm.core.presentation.utils.strategies.DefaultErrorBottomSheetDataPropertiesStrategy
import com.fstengineering.leasilycrm.core.presentation.utils.uiMappers.toBottomSheetData
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.presentation.composables.EstadiaClienteSelectionList
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.presentation.composables.EstadiaRegistrationFormSection
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.presentation.composables.EstadiaRegistrationTopAppBar
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.presentation.composables.PeriodoIndisponivelRegistrationFormSection
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.presentation.composables.PeriodoOcupadoImovelSelectionList
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.presentation.models.PeriodoOcupadoField
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.presentation.models.PeriodoOcupadoFormUiState
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.presentation.models.PeriodoOcupadoRegistrationListState
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PeriodoOcupadoRegistrationScreen(
    viewModel: PeriodoOcupadoRegistrationViewModel,
    onBack: (success: Boolean) -> Unit,
    onUiEvent: (UiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current

    val isEditing = viewModel.isEditing
    val isPeriodoIndisponivel = viewModel.isPeriodoIndisponivel

    val draftForm by viewModel.draftFormUiState.collectAsStateWithLifecycle()
    val estadiaForm = (draftForm as? PeriodoOcupadoFormUiState.Loaded.Estadia)
    val periodoIndisponivelForm =
        (draftForm as? PeriodoOcupadoFormUiState.Loaded.PeriodoIndisponivel)

    val formErrors by viewModel.formErrors.collectAsStateWithLifecycle()

    val imovelSearchInput by viewModel.imovelSearchInput.collectAsStateWithLifecycle()
    val imoveis by viewModel.imoveis.collectAsStateWithLifecycle()

    val clienteSearchInput by viewModel.clienteSearchInput.collectAsStateWithLifecycle()
    val clientes by viewModel.clientes.collectAsStateWithLifecycle()

    var isSearching by rememberSaveable { mutableStateOf(false) }

    val scrollToFieldChannel = remember { Channel<PeriodoOcupadoField>(Channel.BUFFERED) }
    val scrollToFieldFlow = remember(scrollToFieldChannel) { scrollToFieldChannel.receiveAsFlow() }

    var listStatus by rememberSaveable { mutableStateOf(PeriodoOcupadoRegistrationListState.ShowingMainForm) }

    var mustShowConfirmLeaveRegistrationDialog by remember { mutableStateOf(false) }

    var totalPriceInput by rememberSaveable(estadiaForm?.totalPrice) {
        mutableStateOf(estadiaForm?.totalPrice?.toString() ?: "")
    }
    var commissionInput by rememberSaveable(estadiaForm?.commission) {
        mutableStateOf(estadiaForm?.commission?.toString() ?: "")
    }

    val openDocumentFile = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { contentUri ->
            if (contentUri == null) return@rememberLauncherForActivityResult

            context.contentResolver.takePersistableUriPermission(
                contentUri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION,
            )

            viewModel.onEstadiaFilePick(
                contentUriString = contentUri.toString(),
                defaultFileName = context.getString(R.string.unknown_text),
            )
        }
    )

    val lifecycle = LocalLifecycleOwner.current.lifecycle

    LaunchedEffect(Unit) { viewModel.init() }

    LaunchedEffect(viewModel, lifecycle) {
        viewModel.uiEvents.collectWithLifecycle(lifecycle) { uiEvent ->
            when (uiEvent) {
                is PeriodoOcupadoRegistrationViewModel.UiEvent.ShowErrorBottomSheet -> {
                    val errorData = uiEvent.error.toBottomSheetData(
                        DefaultErrorBottomSheetDataPropertiesStrategy,
                    )
                    onUiEvent(UiEvent.ShowErrorBottomSheet(errorData))
                }

                is PeriodoOcupadoRegistrationViewModel.UiEvent.ScrollToField -> {
                    scrollToFieldChannel.trySend(uiEvent.field)
                }

                is PeriodoOcupadoRegistrationViewModel.UiEvent.FinishEstadiaCreate -> {
                    onBack(true)

                    val messageId =
                        if (isPeriodoIndisponivel) R.string.create_unavailable_period_success_message
                        else R.string.create_stay_success_message
                    onUiEvent(UiEvent.ShowSnackBar(messageId))
                }

                is PeriodoOcupadoRegistrationViewModel.UiEvent.FinishEstadiaEdit -> {
                    onBack(true)

                    onUiEvent(UiEvent.ShowSnackBar(uiEvent.messageId))
                }

                is PeriodoOcupadoRegistrationViewModel.UiEvent.Exit -> {
                    if (uiEvent.needConfirmation) mustShowConfirmLeaveRegistrationDialog = true
                    else {
                        mustShowConfirmLeaveRegistrationDialog = false
                        onBack(false)
                    }
                }
            }
        }
    }

    SystemBarsTheme(
        statusBar = MaterialTheme.colorScheme.surface,
        navigationBar = MaterialTheme.colorScheme.surface,
    )

    BackHandler {
        when {
            listStatus == PeriodoOcupadoRegistrationListState.ShowingMainForm -> {
                viewModel.onExit()
            }

            isSearching -> {
                isSearching = false
                viewModel.onImovelSearchInputChange(searchInput = null)
                viewModel.onClienteSearchInputChange(searchInput = null)
            }

            else -> listStatus =
                PeriodoOcupadoRegistrationListState.ShowingMainForm
        }
    }

    Scaffold(
        topBar = {
            val isSelectingImovel =
                listStatus == PeriodoOcupadoRegistrationListState.SelectingImovel
            val isSelectingCliente =
                listStatus == PeriodoOcupadoRegistrationListState.SelectingCliente

            Column {
                EstadiaRegistrationTopAppBar(
                    isEditing = isEditing,
                    onSaveEstadia = {
                        if (estadiaForm != null) {
                            viewModel.onOwnedEstadiaFormChange(
                                estadiaForm.copy(
                                    totalPrice = totalPriceInput.replace(',', '.')
                                        .toDecimalOrNull(),
                                    commission = commissionInput.replace(',', '.')
                                        .toDecimalOrNull(),
                                )
                            )
                        }

                        if (estadiaForm != null || periodoIndisponivelForm != null) {
                            viewModel.saveEstadia()
                        }
                    },
                    isPeriodoIndisponivel = isPeriodoIndisponivel,
                    isSelectingImovel = isSelectingImovel,
                    isSelectingCliente = isSelectingCliente,
                    mustShowSearchAction = when {
                        isSearching -> false
                        isSelectingImovel -> imoveis.isNotEmpty()
                        isSelectingCliente -> clientes.isNotEmpty()
                        else -> false
                    },
                    isSearching = isSearching,
                    onSearch = { isSearching = true },
                    searchInput = when {
                        !isSearching -> null
                        isSelectingImovel -> imovelSearchInput
                        isSelectingCliente -> clienteSearchInput
                        else -> null
                    },
                    onSearchInputChange = when {
                        isSelectingImovel -> viewModel::onImovelSearchInputChange
                        isSelectingCliente -> viewModel::onClienteSearchInputChange
                        else -> {
                            {}
                        }
                    },
                    onBack = {
                        when {
                            listStatus == PeriodoOcupadoRegistrationListState.ShowingMainForm -> {
                                viewModel.onExit()
                            }

                            isSearching -> {
                                isSearching = false
                                viewModel.onImovelSearchInputChange(searchInput = null)
                                viewModel.onClienteSearchInputChange(searchInput = null)
                            }

                            else -> listStatus =
                                PeriodoOcupadoRegistrationListState.ShowingMainForm
                        }
                    },
                )
                HorizontalDivider()
            }
        },
        modifier = modifier
            .pointerInput(Unit) {
                detectTapGestures { focusManager.clearFocus() }
            }
    ) { innerPadding ->
        when (draftForm) {
            is PeriodoOcupadoFormUiState.Loading -> {
                FullScreenLoadingIndicator(innerPadding)
            }

            else -> {
                AnimatedContent(
                    targetState = listStatus,
                ) { status ->
                    when (status) {
                        PeriodoOcupadoRegistrationListState.ShowingMainForm -> {
                            if (isPeriodoIndisponivel) {
                                val form = periodoIndisponivelForm ?: return@AnimatedContent

                                PeriodoIndisponivelRegistrationFormSection(
                                    form = form,
                                    onFormChange = viewModel::onPeriodoIndisponivelFormChange,
                                    estadiaFormErrors = formErrors.errors,
                                    onSelectImovel = {
                                        listStatus =
                                            PeriodoOcupadoRegistrationListState.SelectingImovel
                                    },
                                    onPeriodDisabledByImovelUnselected = {
                                        onUiEvent(UiEvent.ShowSnackBar(R.string.register_first_select_property_warning_message))
                                    },
                                    scrollToFieldFlow = scrollToFieldFlow,
                                    modifier = Modifier
                                        .padding(innerPadding)
                                        .padding(horizontal = 24.dp)
                                )
                            } else {
                                val form = estadiaForm ?: return@AnimatedContent

                                EstadiaRegistrationFormSection(
                                    form = form,
                                    onFormChange = viewModel::onOwnedEstadiaFormChange,
                                    totalPriceInput = totalPriceInput,
                                    onTotalPriceChange = { totalPriceInput = it },
                                    commissionInput = commissionInput,
                                    onCommissionChange = {
                                        commissionInput = it
                                        viewModel.clearCommissionError()
                                    },
                                    estadiaFormErrors = formErrors.errors,
                                    onSelectImovel = { isEnabled ->
                                        if (isEnabled) {
                                            listStatus =
                                                PeriodoOcupadoRegistrationListState.SelectingImovel
                                        } else {
                                            onUiEvent(UiEvent.ShowSnackBar(R.string.register_stay_check_in_already_done_warning_message))
                                        }
                                    },
                                    onSelectCliente = { isEnabled ->
                                        if (isEnabled) {
                                            listStatus =
                                                PeriodoOcupadoRegistrationListState.SelectingCliente
                                        } else {
                                            onUiEvent(UiEvent.ShowSnackBar(R.string.register_stay_check_in_already_done_warning_message))
                                        }
                                    },
                                    onPeriodDisabledByImovelUnselected = {
                                        onUiEvent(UiEvent.ShowSnackBar(R.string.register_first_select_property_warning_message))
                                    },
                                    onPeriodDisabledByCheckInDone = {
                                        onUiEvent(UiEvent.ShowSnackBar(R.string.register_stay_check_in_already_done_warning_message))
                                    },
                                    onLastTextFieldDone = { focusManager.clearFocus() },
                                    onAddEstadiaFile = {
                                        val acceptedMimeTypes = arrayOf("application/*", "text/*")
                                        openDocumentFile.launch(acceptedMimeTypes)
                                    },
                                    scrollToFieldFlow = scrollToFieldFlow,
                                    modifier = Modifier
                                        .padding(innerPadding)
                                        .padding(horizontal = 24.dp)
                                )
                            }
                        }

                        PeriodoOcupadoRegistrationListState.SelectingImovel -> {
                            if (imoveis.isEmpty()) {
                                ImoveisEmptySection(isSearchingImovel = isSearching)
                            } else {
                                PeriodoOcupadoImovelSelectionList(
                                    imoveis = imoveis,
                                    onImovelSelect = { imovel ->
                                        when {
                                            estadiaForm != null -> viewModel.onOwnedEstadiaFormChange(
                                                estadiaForm.copy(
                                                    imovel = imovel,
                                                    checkInDateTime = null,
                                                    checkOutDateTime = null,
                                                )
                                            )

                                            periodoIndisponivelForm != null ->
                                                viewModel.onPeriodoIndisponivelFormChange(
                                                    periodoIndisponivelForm.copy(
                                                        imovel = imovel,
                                                        checkInDateTime = null,
                                                        checkOutDateTime = null,
                                                    )
                                                )

                                            else -> return@PeriodoOcupadoImovelSelectionList
                                        }

                                        listStatus =
                                            PeriodoOcupadoRegistrationListState.ShowingMainForm
                                        isSearching = false
                                        viewModel.onImovelSearchInputChange(searchInput = null)
                                    },
                                    modifier = Modifier
                                        .padding(innerPadding)
                                        .padding(horizontal = 24.dp)
                                )
                            }
                        }

                        PeriodoOcupadoRegistrationListState.SelectingCliente -> {
                            if (clientes.isEmpty()) {
                                HospedesEmptySection(
                                    messageId = if (isSearching) R.string.tenants_empty_search_text
                                    else R.string.tenants_empty_select_text,
                                )
                            } else {
                                EstadiaClienteSelectionList(
                                    clientes = clientes,
                                    onClienteSelect = { cliente ->
                                        val form = estadiaForm ?: return@EstadiaClienteSelectionList
                                        viewModel.onOwnedEstadiaFormChange(form.copy(cliente = cliente))

                                        listStatus =
                                            PeriodoOcupadoRegistrationListState.ShowingMainForm
                                        isSearching = false
                                        viewModel.onClienteSearchInputChange(searchInput = null)
                                    },
                                    modifier = Modifier
                                        .padding(innerPadding)
                                        .padding(horizontal = 24.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        if (mustShowConfirmLeaveRegistrationDialog) {
            ConfirmLeaveRegistrationDialog(
                isEditing = isEditing,
                onConfirmLeave = {
                    mustShowConfirmLeaveRegistrationDialog = false
                    onBack(false)
                },
                onCancel = { mustShowConfirmLeaveRegistrationDialog = false }
            )
        }
    }
}
