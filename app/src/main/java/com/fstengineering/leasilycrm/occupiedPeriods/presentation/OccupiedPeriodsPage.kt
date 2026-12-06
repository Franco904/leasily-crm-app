package com.fstengineering.leasilycrm.occupiedPeriods.presentation

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fstengineering.leasilycrm.R
import com.fstengineering.leasilycrm.core.domain.valueObjects.CalendarMonthYear
import com.fstengineering.leasilycrm.core.presentation.composables.AppCircularProgressIndicator
import com.fstengineering.leasilycrm.core.presentation.composables.OccupiedPeriodsEmptySection
import com.fstengineering.leasilycrm.core.presentation.composables.dialogs.ConfirmDeleteEstadiaDialog
import com.fstengineering.leasilycrm.core.presentation.composables.dialogs.ConfirmRegisterEstadiaCheckOutDialog
import com.fstengineering.leasilycrm.core.presentation.composables.dialogs.PeriodoOcupadoTypeDialog
import com.fstengineering.leasilycrm.core.presentation.composables.rememberHorizontalCenterScroller
import com.fstengineering.leasilycrm.core.presentation.models.ListState
import com.fstengineering.leasilycrm.core.presentation.models.PeriodoOcupadoFilterType
import com.fstengineering.leasilycrm.core.presentation.models.UiEvent
import com.fstengineering.leasilycrm.core.presentation.utils.LocalAppDateProvider
import com.fstengineering.leasilycrm.core.presentation.utils.capitalizeFirst
import com.fstengineering.leasilycrm.core.presentation.utils.collectWithLifecycle
import com.fstengineering.leasilycrm.core.presentation.utils.getMonthLabelByNumber
import com.fstengineering.leasilycrm.core.presentation.utils.itemsIndexed
import com.fstengineering.leasilycrm.core.presentation.utils.strategies.DefaultErrorBottomSheetDataPropertiesStrategy
import com.fstengineering.leasilycrm.core.presentation.utils.uiMappers.toBottomSheetData
import com.fstengineering.leasilycrm.occupiedPeriods.presentation.OccupiedPeriodsViewModel.UiEvent.FinishPeriodoOcupadoDelete
import com.fstengineering.leasilycrm.occupiedPeriods.presentation.OccupiedPeriodsViewModel.UiEvent.RegisterCheckInSuccess
import com.fstengineering.leasilycrm.occupiedPeriods.presentation.OccupiedPeriodsViewModel.UiEvent.RegisterCheckOutSuccess
import com.fstengineering.leasilycrm.occupiedPeriods.presentation.OccupiedPeriodsViewModel.UiEvent.ShowErrorBottomSheet
import com.fstengineering.leasilycrm.occupiedPeriods.presentation.composables.PeriodoOcupadoCard
import com.fstengineering.leasilycrm.occupiedPeriods.presentation.composables.PeriodoOcupadoFilterButtonGroup
import kotlinx.collections.immutable.PersistentMap
import kotlinx.collections.immutable.toPersistentMap
import kotlinx.coroutines.launch

@Composable
fun OccupiedPeriodsPage(
    viewModel: OccupiedPeriodsViewModel,
    onRegisterPeriodoOcupado: (Long?, Boolean) -> Unit,
    onViewPeriodoOcupadoDetails: (Long) -> Unit,
    onUiEvent: (UiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val coroutineScope = rememberCoroutineScope()

    val horizontalScrollState = rememberScrollState()
    val centerHorizontalScrollState = rememberHorizontalCenterScroller(horizontalScrollState)
    val lazyListState = rememberLazyListState()

    var scrollContainerCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var buttonsCoords by remember {
        mutableStateOf<PersistentMap<PeriodoOcupadoFilterType, LayoutCoordinates?>>(
            PeriodoOcupadoFilterType.entries
                .associateWith { null }
                .toPersistentMap(),
        )
    }

    val dateProvider = LocalAppDateProvider.current
    val currentMonth = remember { dateProvider.now().month }
    val currentYear = remember { dateProvider.now().year }

    val occupiedPeriods by viewModel.occupiedPeriods.collectAsStateWithLifecycle()
    val periodoOcupadoToDelete by viewModel.periodoOcupadoToDelete.collectAsStateWithLifecycle()

    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()

    val currentPeriodoOcupadoFilterType by viewModel.currentPeriodoOcupadoFilterType.collectAsStateWithLifecycle()

    val estadiasAbleToCheckInCount by viewModel.estadiasAbleToCheckInCount.collectAsStateWithLifecycle()
    val estadiasAbleToCheckOutCount by viewModel.estadiasAbleToCheckOutCount.collectAsStateWithLifecycle()

    val listStatus = remember(isLoading, occupiedPeriods) {
        when {
            isLoading -> ListState.Loading
            occupiedPeriods.isEmpty() -> ListState.Empty
            else -> ListState.Idle
        }
    }

    var mustShowPeriodoOcupadoTypeDialog by rememberSaveable { mutableStateOf(false) }
    var mustShowConfirmRegisterEstadiaCheckOutDialog by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.init()
    }

    LaunchedEffect(viewModel, lifecycleOwner.lifecycle) {
        viewModel.uiEvents.collectWithLifecycle(lifecycleOwner.lifecycle) { uiEvent ->
            when (uiEvent) {
                is ShowErrorBottomSheet -> {
                    val errorData = uiEvent.error.toBottomSheetData(
                        DefaultErrorBottomSheetDataPropertiesStrategy,
                    )
                    onUiEvent(UiEvent.ShowErrorBottomSheet(errorData))
                }

                is FinishPeriodoOcupadoDelete -> {
                    val deletedPeriod = periodoOcupadoToDelete ?: return@collectWithLifecycle

                    val messageId = if (deletedPeriod.isUnavailablePeriod) {
                        R.string.delete_unavailable_period_success_message
                    } else {
                        R.string.delete_stay_success_message
                    }

                    onUiEvent(UiEvent.ShowSnackBar(messageId))
                    viewModel.onDeleteEstadia(estadia = null)
                }

                RegisterCheckInSuccess -> {
                    onUiEvent(
                        UiEvent.ShowActionSnackBar(
                            R.string.register_check_in_stay_success_message,
                            R.string.undo_button_text,
                            viewModel::undoRegisterEstadiaCheckIn,
                        )
                    )
                }

                RegisterCheckOutSuccess -> {
                    onUiEvent(
                        UiEvent.ShowActionSnackBar(
                            R.string.register_check_out_stay_success_message,
                            R.string.undo_button_text,
                            viewModel::undoRegisterEstadiaCheckOut,
                        )
                    )
                }
            }
        }
    }

    LaunchedEffect(currentPeriodoOcupadoFilterType, buttonsCoords) {
        val filterTypeButtonCoords =
            buttonsCoords[currentPeriodoOcupadoFilterType] ?: return@LaunchedEffect

        coroutineScope.launch {
            centerHorizontalScrollState(
                scrollContainerCoords,
                filterTypeButtonCoords,
            )
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) viewModel.onPause()
        }

        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                containerColor = MaterialTheme.colorScheme.primary,
                onClick = { mustShowPeriodoOcupadoTypeDialog = true },
            ) {
                Icon(
                    painter = painterResource(R.drawable.calendar_add_on),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                )
            }
        },
        modifier = modifier
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
        ) {
            Spacer(modifier = Modifier.height(16.dp))
            PeriodoOcupadoFilterButtonGroup(
                selectedFilterType = currentPeriodoOcupadoFilterType,
                onFilterTypeSelect = viewModel::onEstadiaFilterTypeChange,
                buttonsCoords = buttonsCoords,
                onButtonGroupCoords = { coords -> buttonsCoords = coords },
                estadiasAbleToCheckInCount = estadiasAbleToCheckInCount,
                estadiasAbleToCheckOutCount = estadiasAbleToCheckOutCount,
                modifier = Modifier
                    .horizontalScroll(horizontalScrollState)
                    .onGloballyPositioned { coords -> scrollContainerCoords = coords }
            )
            AnimatedContent(
                targetState = listStatus,
                modifier = modifier
                    .fillMaxSize()
            ) { listStatus ->
                when (listStatus) {
                    ListState.Loading -> {
                        Box(
                            contentAlignment = Alignment.Center,
                        ) {
                            AppCircularProgressIndicator(
                                modifier = Modifier
                                    .size(64.dp)
                            )
                        }
                    }

                    ListState.Empty -> {
                        OccupiedPeriodsEmptySection(periodoOcupadoFilterType = currentPeriodoOcupadoFilterType)
                    }

                    ListState.Idle -> {
                        LazyColumn(
                            state = lazyListState,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp)
                        ) {
                            item { Spacer(modifier = Modifier.height(16.dp)) }
                            itemsIndexed(
                                items = occupiedPeriods.groupBy { estadia ->
                                    CalendarMonthYear(
                                        month = estadia.checkInDateTime.month,
                                        year = estadia.checkInDateTime.year,
                                    )
                                },
                                key = { i, (monthYear, _) -> monthYear.id },
                                contentType = { _, entryType -> entryType },
                            ) { i, (monthYear, estadias) ->
                                val monthLabel = when {
                                    monthYear.month == currentMonth -> stringResource(R.string.this_month_label)
                                    else -> context
                                        .getMonthLabelByNumber(monthYear.month)
                                        .lowercase()
                                        .capitalizeFirst()
                                }

                                val isCurrentYear = monthYear.year == currentYear

                                if (i > 0) Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    text = "$monthLabel ${if (!isCurrentYear) monthYear.year else ""}",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Column {
                                    estadias.forEach { estadia ->
                                        PeriodoOcupadoCard(
                                            periodoOcupado = estadia,
                                            onCardClick = { onViewPeriodoOcupadoDetails(estadia.id) },
                                            onEditPeriod = {
                                                onRegisterPeriodoOcupado(
                                                    estadia.id,
                                                    estadia.isUnavailablePeriod,
                                                )
                                            },
                                            onDeletePeriod = { viewModel.onDeleteEstadia(estadia) },
                                            onRegisterEstadiaCheckIn = {
                                                viewModel.registerEstadiaCheckIn(
                                                    estadia
                                                )
                                            },
                                            onRegisterEstadiaCheckOut = {
                                                viewModel.onRegisterEstadiaCheckOut(estadia)

                                                if (viewModel.mustNotShowCheckOutDialog) {
                                                    viewModel.registerEstadiaCheckOut()
                                                } else {
                                                    mustShowConfirmRegisterEstadiaCheckOutDialog =
                                                        true
                                                }
                                            },
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                    }
                                }
                            }
                            item { Spacer(modifier = Modifier.height(72.dp)) }
                        }
                    }
                }
            }
        }
        periodoOcupadoToDelete?.let { periodToDelete ->
            ConfirmDeleteEstadiaDialog(
                isUnavailablePeriod = periodToDelete.isUnavailablePeriod,
                onConfirmDelete = viewModel::deleteEstadia,
                onCancel = { viewModel.onDeleteEstadia(estadia = null) },
            )
        }
        if (mustShowPeriodoOcupadoTypeDialog) {
            PeriodoOcupadoTypeDialog(
                onClienteEstadiaType = {
                    onRegisterPeriodoOcupado(null, false)
                    mustShowPeriodoOcupadoTypeDialog = false
                },
                onUnavailablePeriodStayType = {
                    onRegisterPeriodoOcupado(null, true)
                    mustShowPeriodoOcupadoTypeDialog = false
                },
                onCancel = { mustShowPeriodoOcupadoTypeDialog = false }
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
    }
}
