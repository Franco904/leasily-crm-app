package com.fstengineering.leasilycrm.imovelDashboard.presentation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fstengineering.leasilycrm.R
import com.fstengineering.leasilycrm.core.presentation.composables.FullScreenLoadingIndicator
import com.fstengineering.leasilycrm.core.presentation.composables.SystemBarsTheme
import com.fstengineering.leasilycrm.core.presentation.composables.dialogs.ConfirmDeleteImovelDialog
import com.fstengineering.leasilycrm.core.presentation.composables.dialogs.PeriodoOcupadoTypeDialog
import com.fstengineering.leasilycrm.core.presentation.models.UiEvent
import com.fstengineering.leasilycrm.core.presentation.utils.collectWithLifecycle
import com.fstengineering.leasilycrm.core.presentation.utils.strategies.DefaultErrorBottomSheetDataPropertiesStrategy
import com.fstengineering.leasilycrm.core.presentation.utils.uiMappers.toBottomSheetData
import com.fstengineering.leasilycrm.imovelDashboard.presentation.ImovelDashboardViewModel.UiEvent.NavigateUp
import com.fstengineering.leasilycrm.imovelDashboard.presentation.ImovelDashboardViewModel.UiEvent.ShowDeleteSuccessSnackbar
import com.fstengineering.leasilycrm.imovelDashboard.presentation.ImovelDashboardViewModel.UiEvent.ShowErrorBottomSheet
import com.fstengineering.leasilycrm.imovelDashboard.presentation.composables.ImovelDashboardSection
import com.fstengineering.leasilycrm.imovelDashboard.presentation.composables.ImovelDashboardTopAppBar
import com.fstengineering.leasilycrm.imovelDashboard.presentation.models.ImovelUiState

@Composable
fun ImovelDashboardScreen(
    viewModel: ImovelDashboardViewModel,
    onBack: () -> Unit,
    onEditImovel: () -> Unit,
    onViewImovelDetails: () -> Unit,
    onViewProprietarioDetails: (Long) -> Unit,
    onViewAllImovelEstadias: () -> Unit,
    onNewEstadia: (Boolean) -> Unit,
    onViewEstadia: (Long) -> Unit,
    onUiEvent: (UiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val imovel by viewModel.imovel.collectAsStateWithLifecycle()

    var mustShowConfirmDeleteDialog by rememberSaveable { mutableStateOf(false) }
    var mustShowEstadiaTypeDialog by rememberSaveable { mutableStateOf(false) }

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

                is NavigateUp -> {
                    onBack()
                }

                is ShowDeleteSuccessSnackbar -> {
                    onUiEvent(UiEvent.ShowSnackBar(R.string.delete_property_success_message))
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
                ImovelDashboardTopAppBar(
                    onBack = onBack,
                    onEditImovel = onEditImovel,
                    onDeleteImovel = { mustShowConfirmDeleteDialog = true },
                )
                HorizontalDivider()
            }
        },
        modifier = modifier
    ) { innerPadding ->
        when (imovel) {
            is ImovelUiState.Loading -> {
                FullScreenLoadingIndicator(innerPadding)
            }

            is ImovelUiState.Loaded -> {
                val loadedImovel = imovel as ImovelUiState.Loaded

                ImovelDashboardSection(
                    imovel = loadedImovel,
                    onViewImovelDetails = onViewImovelDetails,
                    onViewProprietarioDetails = {
                        loadedImovel.proprietario?.let { onViewProprietarioDetails(it.id) }
                    },
                    onViewAllImovelEstadias = onViewAllImovelEstadias,
                    onNewEstadia = { mustShowEstadiaTypeDialog = true },
                    onViewEstadia = onViewEstadia,
                    modifier = Modifier
                        .padding(innerPadding)
                        .padding(horizontal = 16.dp)
                )
            }
        }

        if (mustShowConfirmDeleteDialog) {
            ConfirmDeleteImovelDialog(
                onConfirmDelete = {
                    viewModel.deleteImovel()

                    mustShowConfirmDeleteDialog = false
                    onBack()
                },
                onCancel = { mustShowConfirmDeleteDialog = false },
            )
        }

        if (mustShowEstadiaTypeDialog) {
            PeriodoOcupadoTypeDialog(
                onClienteEstadiaType = {
                    mustShowEstadiaTypeDialog = false
                    onNewEstadia(false)
                },
                onPeriodoIndisponivelStayType = {
                    mustShowEstadiaTypeDialog = false
                    onNewEstadia(true)
                },
                onCancel = { mustShowEstadiaTypeDialog = false }
            )
        }
    }
}
