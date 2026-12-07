package com.fstengineering.leasilycrm.periodoOcupadoDetails.presentation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fstengineering.leasilycrm.R
import com.fstengineering.leasilycrm.core.presentation.composables.FullScreenLoadingIndicator
import com.fstengineering.leasilycrm.core.presentation.composables.SystemBarsTheme
import com.fstengineering.leasilycrm.core.presentation.composables.dialogs.ConfirmDeleteEstadiaDialog
import com.fstengineering.leasilycrm.core.presentation.composables.dialogs.ConfirmRegisterEstadiaCheckOutDialog
import com.fstengineering.leasilycrm.core.presentation.composables.dialogs.NoAppToShowFileContentDialog
import com.fstengineering.leasilycrm.core.presentation.models.UiEvent
import com.fstengineering.leasilycrm.core.presentation.utils.collectWithLifecycle
import com.fstengineering.leasilycrm.core.presentation.utils.openFileWithChooser
import com.fstengineering.leasilycrm.core.presentation.utils.openPlayStoreApp
import com.fstengineering.leasilycrm.core.presentation.utils.rememberNow
import com.fstengineering.leasilycrm.core.presentation.utils.strategies.DefaultErrorBottomSheetDataPropertiesStrategy
import com.fstengineering.leasilycrm.core.presentation.utils.uiMappers.toBottomSheetData
import com.fstengineering.leasilycrm.periodoOcupadoDetails.presentation.PeriodoOcupadoDetailsViewModel.UiEvent.FinishPeriodoOcupadoDelete
import com.fstengineering.leasilycrm.periodoOcupadoDetails.presentation.PeriodoOcupadoDetailsViewModel.UiEvent.NavigateUp
import com.fstengineering.leasilycrm.periodoOcupadoDetails.presentation.PeriodoOcupadoDetailsViewModel.UiEvent.RegisterCheckInSuccess
import com.fstengineering.leasilycrm.periodoOcupadoDetails.presentation.PeriodoOcupadoDetailsViewModel.UiEvent.RegisterCheckOutSuccess
import com.fstengineering.leasilycrm.periodoOcupadoDetails.presentation.PeriodoOcupadoDetailsViewModel.UiEvent.ShowErrorBottomSheet
import com.fstengineering.leasilycrm.periodoOcupadoDetails.presentation.composables.EstadiaDetailsFloatingActionButton
import com.fstengineering.leasilycrm.periodoOcupadoDetails.presentation.composables.EstadiaDetailsSection
import com.fstengineering.leasilycrm.periodoOcupadoDetails.presentation.composables.EstadiaDetailsTopAppBar
import com.fstengineering.leasilycrm.periodoOcupadoDetails.presentation.composables.PeriodoIndisponivelDetailsSection
import com.fstengineering.leasilycrm.periodoOcupadoDetails.presentation.models.PeriodoOcupadoDetailsUiState

@Composable
fun PeriodoOcupadoDetailsScreen(
    viewModel: PeriodoOcupadoDetailsViewModel,
    onEdit: (Long, Long?, Long?, Boolean) -> Unit,
    onViewImovelDashboard: (Long) -> Unit,
    onViewClienteDetails: (Long) -> Unit,
    onBack: () -> Unit,
    onUiEvent: (UiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val loaded = uiState as? PeriodoOcupadoDetailsUiState.Loaded

    val now by rememberNow()

    val canRegisterCheckIn = loaded != null
        && !loaded.isCheckInDone
        && now.isAfter(loaded.checkInDateTime.toStartOfDay())
        && !loaded.isPeriodoIndisponivel

    val canRegisterCheckOut = loaded != null
        && !loaded.isCheckOutDone
        && now.isAfter(loaded.checkOutDateTime.toStartOfDay())
        && !loaded.isPeriodoIndisponivel

    var mustShowConfirmDeleteDialog by remember { mutableStateOf(false) }
    var mustShowConfirmRegisterEstadiaCheckOutDialog by rememberSaveable { mutableStateOf(false) }
    var mustShowNoAppToShowFileContentDialog by remember { mutableStateOf(false) }

    val lifecycle = LocalLifecycleOwner.current.lifecycle

    LaunchedEffect(Unit) {
        viewModel.init()
    }

    LaunchedEffect(viewModel, lifecycle) {
        viewModel.uiEvents.collectWithLifecycle(lifecycle) { uiEvent ->
            when (uiEvent) {
                is ShowErrorBottomSheet -> {
                    val errorData = uiEvent.error.toBottomSheetData(
                        DefaultErrorBottomSheetDataPropertiesStrategy,
                    )
                    onUiEvent(UiEvent.ShowErrorBottomSheet(errorData))
                }

                is FinishPeriodoOcupadoDelete -> {
                    val messageId =
                        if (loaded?.isPeriodoIndisponivel == true) R.string.delete_periodo_indisponivel_success_message
                        else R.string.delete_estadia_success_message

                    onUiEvent(UiEvent.ShowSnackBar(messageId))
                }

                RegisterCheckInSuccess -> {
                    onUiEvent(
                        UiEvent.ShowActionSnackBar(
                            R.string.register_check_in_estadia_success_message,
                            R.string.undo_button_text,
                            viewModel::undoRegisterEstadiaCheckIn,
                        )
                    )
                }

                RegisterCheckOutSuccess -> {
                    onUiEvent(
                        UiEvent.ShowActionSnackBar(
                            R.string.register_check_out_estadia_success_message,
                            R.string.undo_button_text,
                            viewModel::undoRegisterEstadiaCheckOut,
                        )
                    )
                }

                NavigateUp -> {
                    onBack()
                }
            }
        }
    }

    SystemBarsTheme(
        statusBar = MaterialTheme.colorScheme.surface,
        navigationBar = MaterialTheme.colorScheme.surface,
    )

    Scaffold(
        topBar = {
            Column {
                EstadiaDetailsTopAppBar(
                    isPeriodoIndisponivel = loaded?.isPeriodoIndisponivel ?: false,
                    isCheckOutDone = loaded?.isCheckOutDone ?: false,
                    onBack = onBack,
                    onEdit = {
                        if (loaded != null) {
                            onEdit(
                                loaded.id,
                                loaded.imovel.id,
                                loaded.clienteId,
                                loaded.isPeriodoIndisponivel,
                            )
                        }
                    },
                    onDelete = { mustShowConfirmDeleteDialog = true },
                )
                HorizontalDivider()
            }
        },
        floatingActionButton = {
            if (canRegisterCheckIn || canRegisterCheckOut) {
                EstadiaDetailsFloatingActionButton(
                    canRegisterCheckIn = canRegisterCheckIn,
                    onClick = {
                        when {
                            canRegisterCheckIn -> viewModel.registerEstadiaCheckIn()
                            viewModel.mustNotShowCheckOutDialog -> viewModel.registerEstadiaCheckOut()
                            else -> mustShowConfirmRegisterEstadiaCheckOutDialog = true
                        }
                    },
                )
            }
        },
        modifier = modifier
    ) { innerPadding ->
        when (uiState) {
            is PeriodoOcupadoDetailsUiState.Loading -> {
                FullScreenLoadingIndicator(innerPadding)
            }

            is PeriodoOcupadoDetailsUiState.Loaded -> {
                val loaded = uiState as PeriodoOcupadoDetailsUiState.Loaded

                if (loaded.isPeriodoIndisponivel) {
                    PeriodoIndisponivelDetailsSection(
                        periodoIndisponivel = loaded,
                        onViewImovelDashboard = { onViewImovelDashboard(loaded.imovel.id) },
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .padding(horizontal = 16.dp)
                    )
                } else {
                    EstadiaDetailsSection(
                        estadia = loaded,
                        onOpenEstadiaFile = { file ->
                            context.openFileWithChooser(
                                uriString = file.uriString,
                                onActivityNotFound = { mustShowNoAppToShowFileContentDialog = true }
                            )
                        },
                        onViewImovelDashboard = { onViewImovelDashboard(loaded.imovel.id) },
                        onViewClienteDetails = { loaded.clienteId?.let(onViewClienteDetails) },
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .padding(horizontal = 16.dp)
                    )
                }
            }
        }

        if (mustShowConfirmDeleteDialog) {
            ConfirmDeleteEstadiaDialog(
                isPeriodoIndisponivel = loaded?.isPeriodoIndisponivel ?: false,
                onConfirmDelete = {
                    viewModel.deletePeriodoOcupado()
                    mustShowConfirmDeleteDialog = false
                },
                onCancel = { mustShowConfirmDeleteDialog = false },
            )
        }

        if (mustShowConfirmRegisterEstadiaCheckOutDialog) {
            ConfirmRegisterEstadiaCheckOutDialog(
                onConfirmCheckOut = { mustNotShowCheckOutDialogAnymore ->
                    viewModel.registerEstadiaCheckOut(
                        mustNotShowCheckOutDialogAnymore = mustNotShowCheckOutDialogAnymore,
                    )
                    mustShowConfirmRegisterEstadiaCheckOutDialog = false
                },
                onCancel = { mustShowConfirmRegisterEstadiaCheckOutDialog = false },
            )
        }

        if (mustShowNoAppToShowFileContentDialog) {
            NoAppToShowFileContentDialog(
                onOpenPlayStore = { context.openPlayStoreApp() },
                onClose = { mustShowNoAppToShowFileContentDialog = false }
            )
        }
    }
}
