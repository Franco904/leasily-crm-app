package com.fstengineering.leasilycrm.occupiedPeriodRegistration.presentation

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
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
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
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
import com.fstengineering.leasilycrm.core.presentation.composables.dialogs.ConfirmLeaveRegistrationDialog
import com.fstengineering.leasilycrm.core.presentation.models.UiEvent
import com.fstengineering.leasilycrm.core.presentation.utils.collectWithLifecycle
import com.fstengineering.leasilycrm.core.presentation.utils.strategies.DefaultErrorBottomSheetDataPropertiesStrategy
import com.fstengineering.leasilycrm.core.presentation.utils.uiMappers.toBottomSheetData
import com.fstengineering.leasilycrm.occupiedPeriodRegistration.presentation.composables.OccupiedPeriodImovelSelectionList
import com.fstengineering.leasilycrm.occupiedPeriodRegistration.presentation.composables.StayRegistrationFormSection
import com.fstengineering.leasilycrm.occupiedPeriodRegistration.presentation.composables.StayRegistrationTopAppBar
import com.fstengineering.leasilycrm.occupiedPeriodRegistration.presentation.composables.StayTenantSelectionList
import com.fstengineering.leasilycrm.occupiedPeriodRegistration.presentation.composables.UnavailablePeriodRegistrationFormSection
import com.fstengineering.leasilycrm.occupiedPeriodRegistration.presentation.models.OccupiedPeriodField
import com.fstengineering.leasilycrm.occupiedPeriodRegistration.presentation.models.OccupiedPeriodFormUiState
import com.fstengineering.leasilycrm.occupiedPeriodRegistration.presentation.models.OccupiedPeriodRegistrationListState
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OccupiedPeriodRegistrationScreen(
    stayId: Long?,
    imovelId: Long?,
    tenantId: Long?,
    isUnavailablePeriod: Boolean,
    viewModel: OccupiedPeriodRegistrationViewModel,
    onBack: (success: Boolean) -> Unit,
    onUiEvent: (UiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val activity = LocalActivity.current!!
    val focusManager = LocalFocusManager.current

    val surfaceColor = MaterialTheme.colorScheme.surface

    val draftForm by viewModel.draftFormUiState.collectAsStateWithLifecycle()
    val stayForm = (draftForm as? OccupiedPeriodFormUiState.Loaded.Stay)
    val unavailablePeriodForm = (draftForm as? OccupiedPeriodFormUiState.Loaded.UnavailablePeriod)

    val formErrors by viewModel.formErrors.collectAsStateWithLifecycle()

    val imovelSearchInput by viewModel.imovelSearchInput.collectAsStateWithLifecycle()
    val imoveis by viewModel.imoveis.collectAsStateWithLifecycle()

    val tenantSearchInput by viewModel.tenantSearchInput.collectAsStateWithLifecycle()
    val tenants by viewModel.tenants.collectAsStateWithLifecycle()

    var isSearching by rememberSaveable { mutableStateOf(false) }

    val scrollToFieldChannel = remember { Channel<OccupiedPeriodField>(Channel.BUFFERED) }
    val scrollToFieldFlow = remember(scrollToFieldChannel) { scrollToFieldChannel.receiveAsFlow() }

    var listStatus by rememberSaveable { mutableStateOf(OccupiedPeriodRegistrationListState.ShowingMainForm) }

    var mustShowConfirmLeaveRegistrationDialog by remember { mutableStateOf(false) }

    var totalPriceInput by rememberSaveable(stayForm?.totalPrice) {
        mutableStateOf(stayForm?.totalPrice?.toString() ?: "")
    }
    var commissionInput by rememberSaveable(stayForm?.commission) {
        mutableStateOf(stayForm?.commission?.toString() ?: "")
    }

    val openDocumentFile = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { contentUri ->
            if (contentUri == null) return@rememberLauncherForActivityResult

            context.contentResolver.takePersistableUriPermission(
                contentUri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION,
            )

            viewModel.onStayFilePick(
                contentUriString = contentUri.toString(),
                defaultFileName = context.getString(R.string.unknown_text),
            )
        }
    )

    val lifecycle = LocalLifecycleOwner.current.lifecycle

    LaunchedEffect(Unit) {
        viewModel.init(
            occupiedPeriodId = stayId,
            imovelId = imovelId,
            tenantId = tenantId,
            isUnavailablePeriod = isUnavailablePeriod,
        )
    }

    LaunchedEffect(viewModel, lifecycle) {
        viewModel.uiEvents.collectWithLifecycle(lifecycle) { uiEvent ->
            when (uiEvent) {
                is OccupiedPeriodRegistrationViewModel.UiEvent.ShowError -> {
                    val errorData = uiEvent.error.toBottomSheetData(
                        DefaultErrorBottomSheetDataPropertiesStrategy,
                    )
                    onUiEvent(UiEvent.ShowErrorBottomSheet(errorData))
                }

                is OccupiedPeriodRegistrationViewModel.UiEvent.ScrollToField -> {
                    scrollToFieldChannel.trySend(uiEvent.field)
                }

                is OccupiedPeriodRegistrationViewModel.UiEvent.FinishStayCreate -> {
                    onBack(true)

                    val messageId =
                        if (isUnavailablePeriod) R.string.create_unavailable_period_success_message
                        else R.string.create_stay_success_message
                    onUiEvent(UiEvent.ShowSnackBar(messageId))
                }

                is OccupiedPeriodRegistrationViewModel.UiEvent.FinishStayEdit -> {
                    onBack(true)

                    onUiEvent(UiEvent.ShowSnackBar(uiEvent.messageId))
                }

                is OccupiedPeriodRegistrationViewModel.UiEvent.Exit -> {
                    if (uiEvent.needConfirmation) mustShowConfirmLeaveRegistrationDialog = true
                    else {
                        mustShowConfirmLeaveRegistrationDialog = false
                        onBack(false)
                    }
                }
            }
        }
    }

    @Suppress("DEPRECATION")
    SideEffect {
        activity.window.statusBarColor = surfaceColor.toArgb()
        activity.window.navigationBarColor = surfaceColor.toArgb()
    }

    BackHandler {
        when {
            listStatus == OccupiedPeriodRegistrationListState.ShowingMainForm -> {
                viewModel.onExit()
            }

            isSearching -> {
                isSearching = false
                viewModel.onImovelSearchInputChange(searchInput = null)
                viewModel.onTenantSearchInputChange(searchInput = null)
            }

            else -> listStatus =
                OccupiedPeriodRegistrationListState.ShowingMainForm
        }
    }

    Scaffold(
        topBar = {
            val isSelectingImovel =
                listStatus == OccupiedPeriodRegistrationListState.SelectingImovel
            val isSelectingTenant =
                listStatus == OccupiedPeriodRegistrationListState.SelectingTenant

            Column {
                StayRegistrationTopAppBar(
                    isEditing = stayId != null,
                    onSaveStay = {
                        val form = stayForm ?: return@StayRegistrationTopAppBar

                        viewModel.onOwnedStayFormChange(
                            form.copy(
                                totalPrice = totalPriceInput.replace(',', '.').toDecimalOrNull(),
                                commission = commissionInput.replace(',', '.').toDecimalOrNull(),
                            )
                        )

                        viewModel.saveStay()
                    },
                    isUnavailablePeriod = isUnavailablePeriod,
                    isSelectingImovel = isSelectingImovel,
                    isSelectingTenant = isSelectingTenant,
                    mustShowSearchAction = when {
                        isSearching -> false
                        isSelectingImovel -> imoveis.isNotEmpty()
                        isSelectingTenant -> tenants.isNotEmpty()
                        else -> false
                    },
                    isSearching = isSearching,
                    onSearch = { isSearching = true },
                    searchInput = when {
                        !isSearching -> null
                        isSelectingImovel -> imovelSearchInput
                        isSelectingTenant -> tenantSearchInput
                        else -> null
                    },
                    onSearchInputChange = when {
                        isSelectingImovel -> viewModel::onImovelSearchInputChange
                        isSelectingTenant -> viewModel::onTenantSearchInputChange
                        else -> {
                            {}
                        }
                    },
                    onBack = {
                        when {
                            listStatus == OccupiedPeriodRegistrationListState.ShowingMainForm -> {
                                viewModel.onExit()
                            }

                            isSearching -> {
                                isSearching = false
                                viewModel.onImovelSearchInputChange(searchInput = null)
                                viewModel.onTenantSearchInputChange(searchInput = null)
                            }

                            else -> listStatus =
                                OccupiedPeriodRegistrationListState.ShowingMainForm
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
            is OccupiedPeriodFormUiState.Loading -> {
                FullScreenLoadingIndicator(innerPadding)
            }

            else -> {
                AnimatedContent(
                    targetState = listStatus,
                ) { status ->
                    when (status) {
                        OccupiedPeriodRegistrationListState.ShowingMainForm -> {
                            if (isUnavailablePeriod) {
                                val form = unavailablePeriodForm ?: return@AnimatedContent

                                UnavailablePeriodRegistrationFormSection(
                                    form = form,
                                    onFormChange = viewModel::onUnavailablePeriodFormChange,
                                    stayFormErrors = formErrors.errors,
                                    onSelectImovel = {
                                        listStatus =
                                            OccupiedPeriodRegistrationListState.SelectingImovel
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
                                val form = stayForm ?: return@AnimatedContent

                                StayRegistrationFormSection(
                                    form = form,
                                    onFormChange = viewModel::onOwnedStayFormChange,
                                    totalPriceInput = totalPriceInput,
                                    onTotalPriceChange = { totalPriceInput = it },
                                    commissionInput = commissionInput,
                                    onCommissionChange = {
                                        commissionInput = it
                                        viewModel.clearCommissionError()
                                    },
                                    stayFormErrors = formErrors.errors,
                                    onSelectImovel = { isEnabled ->
                                        if (isEnabled) {
                                            listStatus =
                                                OccupiedPeriodRegistrationListState.SelectingImovel
                                        } else {
                                            onUiEvent(UiEvent.ShowSnackBar(R.string.register_stay_check_in_already_done_warning_message))
                                        }
                                    },
                                    onSelectTenant = { isEnabled ->
                                        if (isEnabled) {
                                            listStatus =
                                                OccupiedPeriodRegistrationListState.SelectingTenant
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
                                    onAddStayFile = {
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

                        OccupiedPeriodRegistrationListState.SelectingImovel -> {
                            if (imoveis.isEmpty()) {
                                ImoveisEmptySection(isSearchingImovel = isSearching)
                            } else {
                                OccupiedPeriodImovelSelectionList(
                                    imoveis = imoveis,
                                    onImovelSelect = { imovel ->
                                        val form =
                                            stayForm ?: return@OccupiedPeriodImovelSelectionList
                                        viewModel.onOwnedStayFormChange(
                                            form.copy(
                                                imovel = imovel,
                                                checkInDateTime = null,
                                                checkOutDateTime = null,
                                            )
                                        )

                                        listStatus =
                                            OccupiedPeriodRegistrationListState.ShowingMainForm
                                        isSearching = false
                                        viewModel.onImovelSearchInputChange(searchInput = null)
                                    },
                                    modifier = Modifier
                                        .padding(innerPadding)
                                        .padding(horizontal = 24.dp)
                                )
                            }
                        }

                        OccupiedPeriodRegistrationListState.SelectingTenant -> {
                            if (tenants.isEmpty()) {
                                HospedesEmptySection(
                                    messageId = if (isSearching) R.string.tenants_empty_search_text
                                    else R.string.tenants_empty_select_text,
                                )
                            } else {
                                StayTenantSelectionList(
                                    tenants = tenants,
                                    onTenantSelect = { tenant ->
                                        val form = stayForm ?: return@StayTenantSelectionList
                                        viewModel.onOwnedStayFormChange(form.copy(tenant = tenant))

                                        listStatus =
                                            OccupiedPeriodRegistrationListState.ShowingMainForm
                                        isSearching = false
                                        viewModel.onTenantSearchInputChange(searchInput = null)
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
                isEditing = stayId != null,
                onConfirmLeave = {
                    mustShowConfirmLeaveRegistrationDialog = false
                    onBack(false)
                },
                onCancel = { mustShowConfirmLeaveRegistrationDialog = false }
            )
        }
    }
}
