package com.fstengineering.leasilycrm.periodoOcupadoRegistration.presentation.composables

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.fstengineering.leasilycrm.R
import com.fstengineering.leasilycrm.core.domain.valueObjects.toDateTime
import com.fstengineering.leasilycrm.core.presentation.composables.centerVisibleLazyItemByKey
import com.fstengineering.leasilycrm.core.presentation.composables.dialogs.DateRangePickerDialog
import com.fstengineering.leasilycrm.core.presentation.utils.LocalAppDateProvider
import com.fstengineering.leasilycrm.core.presentation.utils.getMonthTimestamp
import com.fstengineering.leasilycrm.core.presentation.utils.getSelectableDates
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.presentation.composables.fields.EstadiaCheckInTimeFormField
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.presentation.composables.fields.EstadiaCheckOutTimeFormField
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.presentation.composables.fields.EstadiaImovelFormField
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.presentation.composables.fields.EstadiaPeriodFormField
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.presentation.composables.fields.EstadiasObservationsFormField
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.presentation.models.PeriodoOcupadoField
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.presentation.models.PeriodoOcupadoFormUiState
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.persistentSetOf
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PeriodoIndisponivelRegistrationFormSection(
    form: PeriodoOcupadoFormUiState.Loaded.PeriodoIndisponivel,
    onFormChange: (PeriodoOcupadoFormUiState.Loaded.PeriodoIndisponivel) -> Unit,
    estadiaFormErrors: ImmutableMap<PeriodoOcupadoField, Int?>,
    onSelectImovel: () -> Unit,
    onPeriodDisabledByImovelUnselected: () -> Unit,
    scrollToFieldFlow: Flow<PeriodoOcupadoField>,
    modifier: Modifier = Modifier,
) {
    val coroutineScope = rememberCoroutineScope()
    val lazyListState = rememberLazyListState()

    val bringIntoViewRequesters = remember {
        PeriodoOcupadoField.entries.associateWith { BringIntoViewRequester() }
    }

    val dateProvider = LocalAppDateProvider.current
    val initialDateSelection = remember {
        val today = dateProvider.now()

        Triple(today.dayOfMonth, today.month, today.year)
    }

    var mustShowEstadiaDateRangePickerDialog by rememberSaveable { mutableStateOf(false) }
    var mustShowEstadiaCheckInTimePickerDialog by rememberSaveable { mutableStateOf(false) }
    var mustShowEstadiaCheckOutTimePickerDialog by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        scrollToFieldFlow.collect { fieldToScroll ->
            bringIntoViewRequesters[fieldToScroll]?.bringIntoView()

            centerVisibleLazyItemByKey(
                lazyListState = lazyListState,
                key = fieldToScroll,
                fallbackIndex = fieldToScroll.scrollIndex,
            )
        }
    }

    LazyColumn(
        state = lazyListState,
        contentPadding = PaddingValues(bottom = 240.dp),
        modifier = modifier
    ) {
        item { Spacer(modifier = Modifier.height(24.dp)) }
        item(key = PeriodoOcupadoField.Imovel) {
            Box(
                modifier = Modifier
                    .bringIntoViewRequester(bringIntoViewRequesters.getValue(PeriodoOcupadoField.Imovel))
            ) {
                EstadiaImovelFormField(
                    estadiaImovel = form.imovel,
                    onSelectEstadiaImovel = onSelectImovel,
                    isEnabled = true,
                    error = estadiaFormErrors[PeriodoOcupadoField.Imovel],
                )
            }
        }
        item { Spacer(modifier = Modifier.height(24.dp)) }
        item { HorizontalDivider() }
        item { Spacer(modifier = Modifier.height(24.dp)) }
        item {
            Text(
                text = stringResource(R.string.stay_registration_period_label),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
        item(key = PeriodoOcupadoField.Period) {
            Box(
                modifier = Modifier
                    .bringIntoViewRequester(bringIntoViewRequesters.getValue(PeriodoOcupadoField.Period))
            ) {
                val isEnabled = form.imovel != null

                EstadiaPeriodFormField(
                    checkInDateTime = form.checkInDateTime,
                    checkOutDateTime = form.checkOutDateTime,
                    error = estadiaFormErrors[PeriodoOcupadoField.Period],
                    isEnabled = isEnabled,
                    onTap = {
                        if (isEnabled) {
                            mustShowEstadiaDateRangePickerDialog = true

                            return@EstadiaPeriodFormField
                        }

                        coroutineScope.launch {
                            centerVisibleLazyItemByKey(
                                lazyListState = lazyListState,
                                key = PeriodoOcupadoField.Imovel,
                                fallbackIndex = PeriodoOcupadoField.Imovel.scrollIndex,
                            )

                            onPeriodDisabledByImovelUnselected()
                        }
                    },
                )
            }
        }
        item { Spacer(modifier = Modifier.height(28.dp)) }
        item(key = PeriodoOcupadoField.CheckInTime) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .bringIntoViewRequester(bringIntoViewRequesters.getValue(PeriodoOcupadoField.CheckInTime))
                ) {
                    EstadiaCheckInTimeFormField(
                        checkInHour = 0,
                        checkInMinute = 0,
                        isPeriodoIndisponivel = true,
                        error = estadiaFormErrors[PeriodoOcupadoField.CheckInTime],
                        onTap = { mustShowEstadiaCheckInTimePickerDialog = true },
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .bringIntoViewRequester(bringIntoViewRequesters.getValue(PeriodoOcupadoField.CheckOutTime))
                ) {
                    EstadiaCheckOutTimeFormField(
                        checkOutHour = 0,
                        checkOutMinute = 0,
                        isPeriodoIndisponivel = true,
                        error = estadiaFormErrors[PeriodoOcupadoField.CheckOutTime],
                        onTap = { mustShowEstadiaCheckOutTimePickerDialog = true },
                    )
                }
            }
        }
        item { Spacer(modifier = Modifier.height(24.dp)) }
        item { HorizontalDivider() }
        item { Spacer(modifier = Modifier.height(24.dp)) }
        item {
            EstadiasObservationsFormField(
                value = form.observations,
                onValueChange = { onFormChange(form.copy(observations = it)) },
                isPeriodoIndisponivel = true,
            )
        }
    }
    if (mustShowEstadiaDateRangePickerDialog) {
        val (initialDayOfMonth, initialMonth, initialYear) = initialDateSelection

        DateRangePickerDialog(
            initialDisplayedMonthMillis = getMonthTimestamp(
                month = initialMonth,
                year = initialYear,
            ),
            selectableDates = getSelectableDates(
                initialDayOfMonth = initialDayOfMonth,
                initialMonth = initialMonth,
                initialYear = initialYear,
                fixedNonSelectableDates = form.imovel?.occupiedDates ?: persistentSetOf(),
            ),
            onDateRangeSelected = { (startDateTimestamp, endDateTimestamp) ->
                onFormChange(
                    form.copy(
                        checkInDateTime = startDateTimestamp.toDateTime(),
                        checkOutDateTime = endDateTimestamp.toDateTime(),
                    )
                )

                mustShowEstadiaDateRangePickerDialog = false
            },
            isDateSelectionEmpty = form.checkInDateTime == null,
            onDismiss = { mustShowEstadiaDateRangePickerDialog = false },
        )
    }
}
