package com.fstengineering.leasilycrm.clienteDetails.presentation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fstengineering.leasilycrm.R
import com.fstengineering.leasilycrm.clienteDetails.presentation.ClienteDetailsViewModel.UiEvent.NavigateUp
import com.fstengineering.leasilycrm.clienteDetails.presentation.ClienteDetailsViewModel.UiEvent.ShowAtendimentoDeleteSnackbar
import com.fstengineering.leasilycrm.clienteDetails.presentation.ClienteDetailsViewModel.UiEvent.ShowClienteDeleteSnackbar
import com.fstengineering.leasilycrm.clienteDetails.presentation.ClienteDetailsViewModel.UiEvent.ShowErrorBottomSheet
import com.fstengineering.leasilycrm.clienteDetails.presentation.composables.ClienteDetailsCurrentAtendimentoPage
import com.fstengineering.leasilycrm.clienteDetails.presentation.composables.ClienteDetailsFloatingActionButton
import com.fstengineering.leasilycrm.clienteDetails.presentation.composables.ClienteDetailsHistoryPage
import com.fstengineering.leasilycrm.clienteDetails.presentation.composables.ClienteDetailsIdentificationPage
import com.fstengineering.leasilycrm.clienteDetails.presentation.composables.ClienteDetailsTabRow
import com.fstengineering.leasilycrm.clienteDetails.presentation.composables.ClienteDetailsTopAppBar
import com.fstengineering.leasilycrm.clienteDetails.presentation.models.AtendimentoUiState
import com.fstengineering.leasilycrm.clienteDetails.presentation.models.ClienteDetailsTab
import com.fstengineering.leasilycrm.clienteDetails.presentation.models.ClienteDetailsUiState
import com.fstengineering.leasilycrm.clienteDetails.presentation.models.InteracaoUiState
import com.fstengineering.leasilycrm.core.di.LocalAppDateProvider
import com.fstengineering.leasilycrm.core.presentation.composables.FullScreenLoadingIndicator
import com.fstengineering.leasilycrm.core.presentation.composables.InteracaoDetailsBottomSheet
import com.fstengineering.leasilycrm.core.presentation.composables.SystemBarsTheme
import com.fstengineering.leasilycrm.core.presentation.composables.cards.ImovelCard
import com.fstengineering.leasilycrm.core.presentation.composables.cards.InteracaoCard
import com.fstengineering.leasilycrm.core.presentation.composables.dialogs.ConfirmDeleteAtendimentoDialog
import com.fstengineering.leasilycrm.core.presentation.composables.dialogs.ConfirmDeleteHospedeDialog
import com.fstengineering.leasilycrm.core.presentation.composables.dialogs.ConfirmDeleteLeadDialog
import com.fstengineering.leasilycrm.core.presentation.models.InteracaoBottomSheetUiState
import com.fstengineering.leasilycrm.core.presentation.models.UiEvent
import com.fstengineering.leasilycrm.core.presentation.utils.capitalizeFirst
import com.fstengineering.leasilycrm.core.presentation.utils.collectWithLifecycle
import com.fstengineering.leasilycrm.core.presentation.utils.getMonthLabelByNumber
import com.fstengineering.leasilycrm.core.presentation.utils.itemsIndexed
import com.fstengineering.leasilycrm.core.presentation.utils.strategies.DefaultErrorBottomSheetDataPropertiesStrategy
import com.fstengineering.leasilycrm.core.presentation.utils.uiMappers.toBottomSheetData

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClienteDetailsScreen(
    viewModel: ClienteDetailsViewModel,
    onEditCliente: () -> Unit,
    onRegisterAtendimento: (Long?) -> Unit,
    onNewEstadia: () -> Unit,
    onViewEstadia: (Long) -> Unit,
    onViewImovelEnviadoDetails: (Long) -> Unit,
    onBack: () -> Unit,
    onUiEvent: (UiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current

    val lazyListState = rememberLazyListState()
    val sheetState = rememberModalBottomSheetState()

    val dateProvider = LocalAppDateProvider.current
    val currentMonth = remember { dateProvider.now().month }

    var selectedTabId by rememberSaveable {
        mutableIntStateOf(ClienteDetailsTab.Details.id)
    }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val loaded = uiState as? ClienteDetailsUiState.Loaded

    var interacaoToView by remember { mutableStateOf<InteracaoUiState?>(null) }
    var pastAtendimentoToView by remember { mutableStateOf<AtendimentoUiState?>(null) }

    var isViewingAllImoveisEnviados by rememberSaveable { mutableStateOf(false) }
    var isViewingAllInteracoes by rememberSaveable { mutableStateOf(false) }

    var mustShowConfirmDeleteClienteDialog by rememberSaveable { mutableStateOf(false) }
    var mustShowConfirmDeleteAtendimentoDialog by rememberSaveable { mutableStateOf(false) }

    var isBringIntoViewEnabled by rememberSaveable { mutableStateOf(false) }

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

                is ShowClienteDeleteSnackbar -> {
                    val deleteMessageId = when {
                        uiEvent.isLead -> R.string.delete_lead_success_message
                        else -> R.string.delete_hospede_success_message
                    }

                    onUiEvent(UiEvent.ShowSnackBar(deleteMessageId))
                }

                is ShowAtendimentoDeleteSnackbar -> {
                    onUiEvent(UiEvent.ShowSnackBar(R.string.delete_atendimento_success_message))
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
            pastAtendimentoToView != null -> pastAtendimentoToView = null
            isViewingAllImoveisEnviados || isViewingAllInteracoes -> {
                isViewingAllImoveisEnviados = false
                isViewingAllInteracoes = false
                pastAtendimentoToView = null

                isBringIntoViewEnabled = true
            }

            else -> onBack()
        }
    }

    Scaffold(
        topBar = {
            ClienteDetailsTopAppBar(
                titleText = when {
                    isViewingAllImoveisEnviados -> stringResource(R.string.cliente_details_top_app_bar_title_all_imoveis_enviados)
                    isViewingAllInteracoes -> stringResource(R.string.cliente_details_top_app_bar_title_all_interacoes)
                    pastAtendimentoToView != null -> stringResource(R.string.cliente_details_top_app_bar_title_past_atendimento)
                    loaded?.isLead == true -> stringResource(R.string.cliente_details_top_app_bar_title_lead)
                    else -> stringResource(R.string.cliente_details_top_app_bar_title_hospede)
                },
                hasMoreOptions = !(isViewingAllImoveisEnviados || isViewingAllInteracoes || pastAtendimentoToView != null),
                onBack = when {
                    pastAtendimentoToView != null -> {
                        { pastAtendimentoToView = null }
                    }

                    isViewingAllImoveisEnviados || isViewingAllInteracoes -> {
                        {
                            isViewingAllImoveisEnviados = false
                            isViewingAllInteracoes = false

                            isBringIntoViewEnabled = true
                        }
                    }

                    else -> onBack
                },
                onEditCliente = onEditCliente,
                onDeleteCliente = { mustShowConfirmDeleteClienteDialog = true },
            )
        },
        floatingActionButton = {
            if (loaded != null) {
                ClienteDetailsFloatingActionButton(
                    hasCurrentEstadia = loaded.currentEstadiaId != null,
                    onClick = {
                        if (loaded.currentEstadiaId != null) onViewEstadia(loaded.currentEstadiaId)
                        else onNewEstadia()
                    },
                )
            }
        },
        modifier = modifier
    ) { innerPadding ->
        when {
            uiState is ClienteDetailsUiState.Loading -> {
                FullScreenLoadingIndicator(innerPadding)
            }

            loaded != null && (isViewingAllImoveisEnviados || isViewingAllInteracoes) -> {
                val currentAtendimento = loaded.currentAtendimento

                LazyColumn(
                    state = lazyListState,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(horizontal = 16.dp)
                ) {
                    item { Spacer(modifier = Modifier.height(16.dp)) }
                    when {
                        isViewingAllImoveisEnviados -> {
                            val sortedImoveisEnviados = currentAtendimento?.imoveisEnviados
                                ?: emptyList()

                            itemsIndexed(
                                items = sortedImoveisEnviados,
                                key = { _, entry -> entry.id },
                                contentType = { _, entryType -> entryType },
                            ) { i, selectedImovel ->
                                if (i > 0) Spacer(modifier = Modifier.height(8.dp))
                                ImovelCard(
                                    imovel = selectedImovel,
                                    onCardClick = { onViewImovelEnviadoDetails(selectedImovel.id) },
                                    hasMoreOptionsMenu = false,
                                    hasCharacteristicsChipsRow = false,
                                )
                            }
                        }

                        isViewingAllInteracoes -> {
                            val interacoes = currentAtendimento?.interacoesByMonth
                                ?: emptyMap()

                            itemsIndexed(
                                items = interacoes,
                                key = { _, (monthYear, _) -> monthYear.id },
                                contentType = { _, entryType -> entryType },
                            ) { i, (monthYear, interacoes) ->
                                val monthLabel = when {
                                    monthYear.month == currentMonth -> stringResource(R.string.this_month_label)
                                    else -> context
                                        .getMonthLabelByNumber(monthYear.month)
                                        .lowercase()
                                        .capitalizeFirst()
                                }

                                if (i > 0) Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    text = monthLabel,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Column {
                                    interacoes.forEach { interacao ->
                                        InteracaoCard(
                                            interacao = interacao.toCardUiState(),
                                            onViewInteracaoDetails = {
                                                interacaoToView = interacao
                                            },
                                            hasMoreOptionsMenu = false,
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            loaded != null && pastAtendimentoToView != null -> {
                ClienteDetailsCurrentAtendimentoPage(
                    currentAtendimento = pastAtendimentoToView,
                    onRegisterAtendimento = { onRegisterAtendimento(null) },
                    onEditAtendimento = { onRegisterAtendimento(loaded.currentAtendimento?.id) },
                    onDeleteAtendimento = { mustShowConfirmDeleteAtendimentoDialog = true },
                    onViewAllImoveisEnviados = { isViewingAllImoveisEnviados = true },
                    onViewAllInteracoes = { isViewingAllInteracoes = true },
                    onViewImovelEnviadoDetails = { imovelId ->
                        onViewImovelEnviadoDetails(imovelId)
                    },
                    onViewInteracaoDetails = { interacao ->
                        interacaoToView = interacao
                    },
                    isViewingAllImoveisEnviados = isViewingAllImoveisEnviados,
                    isViewingAllInteracoes = isViewingAllInteracoes,
                    isBringIntoViewEnabled = isBringIntoViewEnabled,
                    modifier = Modifier
                        .padding(innerPadding)
                        .padding(horizontal = 16.dp)
                )
            }

            loaded != null -> {
                Column {
                    AnimatedVisibility(
                        visible = !(isViewingAllImoveisEnviados || isViewingAllInteracoes),
                    ) {
                        ClienteDetailsTabRow(
                            selectedTabId = selectedTabId,
                            onTabSelect = { selectedTabId = it },
                            hasHistoryTab = loaded.isOld,
                            modifier = Modifier
                                .padding(innerPadding)
                        )
                    }
                    AnimatedContent(
                        targetState = ClienteDetailsTab.fromId(selectedTabId),
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp)
                    ) { selectedTab ->
                        when (selectedTab) {
                            ClienteDetailsTab.Details -> {
                                ClienteDetailsIdentificationPage(
                                    tag = loaded.tag,
                                    name = loaded.name,
                                    city = loaded.city,
                                    identityDocument = loaded.identityDocument,
                                    phone = loaded.phone,
                                    email = loaded.email,
                                    origemContato = loaded.origemContato,
                                    observations = loaded.observations,
                                    isLead = loaded.isLead,
                                )
                            }

                            ClienteDetailsTab.CurrentAtendimento -> {
                                ClienteDetailsCurrentAtendimentoPage(
                                    currentAtendimento = loaded.currentAtendimento,
                                    onRegisterAtendimento = { onRegisterAtendimento(null) },
                                    onEditAtendimento = { onRegisterAtendimento(loaded.currentAtendimento?.id) },
                                    onDeleteAtendimento = {
                                        mustShowConfirmDeleteAtendimentoDialog = true
                                    },
                                    onViewAllImoveisEnviados = {
                                        isViewingAllImoveisEnviados = true
                                    },
                                    onViewAllInteracoes = { isViewingAllInteracoes = true },
                                    onViewImovelEnviadoDetails = { imovelId ->
                                        onViewImovelEnviadoDetails(imovelId)
                                    },
                                    onViewInteracaoDetails = { interacao ->
                                        interacaoToView = interacao
                                    },
                                    isViewingAllImoveisEnviados = isViewingAllImoveisEnviados,
                                    isViewingAllInteracoes = isViewingAllInteracoes,
                                    isBringIntoViewEnabled = isBringIntoViewEnabled,
                                )
                            }

                            ClienteDetailsTab.History -> {
                                ClienteDetailsHistoryPage(
                                    historyByYear = loaded.historyByYear,
                                    onViewHistoryItem = { id, isAtendimento ->
                                        when {
                                            isAtendimento -> {
                                                pastAtendimentoToView = loaded.pastAtendimentos
                                                    .find { it.id == id }
                                            }

                                            else -> onViewEstadia(id)
                                        }
                                    }
                                )
                            }

                            else -> {}
                        }
                    }
                }
            }
        }

        interacaoToView?.let { interacao ->
            InteracaoDetailsBottomSheet(
                sheetState = sheetState,
                interacao = InteracaoBottomSheetUiState(
                    date = interacao.date,
                    title = interacao.title,
                    description = interacao.description,
                ),
                onDismissRequest = { interacaoToView = null },
            )
        }

        if (mustShowConfirmDeleteClienteDialog && loaded != null) {
            if (loaded.isLead) {
                ConfirmDeleteLeadDialog(
                    onConfirmDelete = {
                        viewModel.onDeleteCliente()

                        mustShowConfirmDeleteClienteDialog = false
                        onBack()
                    },
                    onCancel = { mustShowConfirmDeleteClienteDialog = false },
                )
            } else {
                ConfirmDeleteHospedeDialog(
                    onConfirmDelete = {
                        viewModel.onDeleteCliente()

                        mustShowConfirmDeleteClienteDialog = false
                        onBack()
                    },
                    onCancel = { mustShowConfirmDeleteClienteDialog = false },
                )
            }
        }

        if (mustShowConfirmDeleteAtendimentoDialog) {
            ConfirmDeleteAtendimentoDialog(
                onConfirmDelete = {
                    val atendimentoId =
                        loaded?.currentAtendimento?.id ?: return@ConfirmDeleteAtendimentoDialog
                    viewModel.deleteCurrentAtendimento(atendimentoId)

                    mustShowConfirmDeleteAtendimentoDialog = false
                },
                onCancel = { mustShowConfirmDeleteAtendimentoDialog = false },
            )
        }
    }
}
