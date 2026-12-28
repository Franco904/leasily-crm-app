package com.fstengineering.leasilycrm.atendimentoRegistration.presentation.composables

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.fstengineering.leasilycrm.R
import com.fstengineering.leasilycrm.atendimentoRegistration.presentation.composables.fields.GuestsCountFormField
import com.fstengineering.leasilycrm.atendimentoRegistration.presentation.composables.fields.MaxAcceptedDiariaFormField
import com.fstengineering.leasilycrm.atendimentoRegistration.presentation.composables.fields.ObservationsFormField
import com.fstengineering.leasilycrm.atendimentoRegistration.presentation.composables.fields.PreferredCharacteristicsCountFormField
import com.fstengineering.leasilycrm.atendimentoRegistration.presentation.composables.fields.PreferredEstadiaPeriodFormField
import com.fstengineering.leasilycrm.atendimentoRegistration.presentation.composables.fields.PreferredOtherCharacteristicsFormField
import com.fstengineering.leasilycrm.atendimentoRegistration.presentation.composables.fields.PreferredSeaProximityTypeFormField
import com.fstengineering.leasilycrm.atendimentoRegistration.presentation.models.AtendimentoDraftFormUiState
import com.fstengineering.leasilycrm.atendimentoRegistration.presentation.models.fields.AtendimentoStep1Field
import com.fstengineering.leasilycrm.core.di.LocalAppDateProvider
import com.fstengineering.leasilycrm.core.domain.valueObjects.toDate
import com.fstengineering.leasilycrm.core.domain.valueObjects.toDecimalOrNull
import com.fstengineering.leasilycrm.core.presentation.composables.AppCheckbox
import com.fstengineering.leasilycrm.core.presentation.composables.buttons.NextStepButton
import com.fstengineering.leasilycrm.core.presentation.composables.centerVisibleLazyItemByKey
import com.fstengineering.leasilycrm.core.presentation.composables.dialogs.DateRangePickerDialog
import com.fstengineering.leasilycrm.core.presentation.utils.getMonthTimestamp
import com.fstengineering.leasilycrm.core.presentation.utils.getSelectableDates
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.persistentSetOf
import kotlinx.collections.immutable.toPersistentList
import kotlinx.coroutines.flow.Flow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AtendimentoRegistrationFormSectionStep1(
    atendimentoForm: AtendimentoDraftFormUiState.Loaded,
    onAtendimentoFormChange: (
        change: (AtendimentoDraftFormUiState.Loaded) -> AtendimentoDraftFormUiState.Loaded,
    ) -> Unit,
    onAddPreferredNeighborhood: () -> Unit,
    onEditPreferredNeighborhood: (String) -> Unit,
    onDeletePreferredNeighborhood: (String) -> Unit,
    formErrors: ImmutableMap<AtendimentoStep1Field, Int?>,
    scrollToFieldFlow: Flow<AtendimentoStep1Field>,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val outlineColor = MaterialTheme.colorScheme.outline

    val lazyListState = rememberLazyListState()

    val bringIntoViewRequesters = remember {
        AtendimentoStep1Field.entries.associateWith { BringIntoViewRequester() }
    }

    val dateProvider = LocalAppDateProvider.current
    val initialDateSelection = remember {
        val today = dateProvider.now()

        Triple(today.dayOfMonth, today.month, today.year)
    }

    var maxAcceptedDiariaInput by rememberSaveable(atendimentoForm.maxAcceptedDiaria) {
        mutableStateOf(atendimentoForm.maxAcceptedDiaria?.toString() ?: "")
    }

    val atendimentoNotDeletedPreferredNeighborhoods = remember(atendimentoForm) {
        atendimentoForm.preferredNeighborhoods
            .toPersistentList()
    }

    var mustShowDateRangePickerDialog by rememberSaveable { mutableStateOf(false) }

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

    Box(
        modifier = modifier
            .fillMaxSize()
    ) {
        LazyColumn(
            state = lazyListState,
            modifier = Modifier
                .padding(horizontal = 16.dp)
        ) {
            item { Spacer(modifier = Modifier.height(16.dp)) }
            item {
                Text(
                    text = stringResource(R.string.atendimento_registration_step_1_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            item { Spacer(modifier = Modifier.height(24.dp)) }
            item {
                PreferredEstadiaPeriodFormField(
                    preferredStartDate = atendimentoForm.preferredStartDate,
                    preferredEndDate = atendimentoForm.preferredEndDate,
                    onTap = { mustShowDateRangePickerDialog = true },
                )
            }
            item {
                AppCheckbox(
                    label = stringResource(R.string.atendimento_registration_customer_has_flexibility_body_text),
                    isChecked = atendimentoForm.hasFlexibilityForPeriod,
                    onCheckedChange = { isChecked ->
                        onAtendimentoFormChange { form ->
                            form.copy(hasFlexibilityForPeriod = isChecked)
                        }
                    },
                )
            }
            item { Spacer(modifier = Modifier.height(24.dp)) }
            item {
                MaxAcceptedDiariaFormField(
                    maxAcceptedDiaria = maxAcceptedDiariaInput,
                    onMaxAcceptedDiariaChange = { maxAcceptedDiariaInput = it }
                )
            }
            item { Spacer(modifier = Modifier.height(24.dp)) }
            item {
                Text(
                    text = stringResource(R.string.atendimento_registration_guests_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            item { Spacer(modifier = Modifier.height(8.dp)) }
            item {
                Text(
                    text = stringResource(R.string.atendimento_registration_guests_helper_text),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            item { Spacer(modifier = Modifier.height(16.dp)) }
            item {
                GuestsCountFormField(
                    atendimentoForm = atendimentoForm,
                    onAtendimentoFormChange = onAtendimentoFormChange,
                )
            }
            item { Spacer(modifier = Modifier.height(24.dp)) }
            item {
                Text(
                    text = stringResource(R.string.atendimento_registration_basic_preferences_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            item { Spacer(modifier = Modifier.height(16.dp)) }
            item {
                PreferredCharacteristicsCountFormField(
                    atendimentoForm = atendimentoForm,
                    onAtendimentoFormChange = onAtendimentoFormChange,
                )
            }
            item { Spacer(modifier = Modifier.height(24.dp)) }
            item {
                Text(
                    text = stringResource(R.string.atendimento_registration_sea_proximity_type_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            item { Spacer(modifier = Modifier.height(16.dp)) }
            item(key = AtendimentoStep1Field.DistanceToSea) {
                Box(
                    modifier = Modifier
                        .bringIntoViewRequester(
                            bringIntoViewRequesters.getValue(AtendimentoStep1Field.DistanceToSea),
                        )
                ) {
                    PreferredSeaProximityTypeFormField(
                        atendimentoForm = atendimentoForm,
                        onAtendimentoFormChange = onAtendimentoFormChange,
                        distanceToSeaError = formErrors[AtendimentoStep1Field.DistanceToSea],
                    )
                }
            }
            item { Spacer(modifier = Modifier.height(24.dp)) }
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.atendimento_registration_imovel_location_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .weight(1f)
                    )
                    TextButton(onClick = onAddPreferredNeighborhood) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.add_action_button_text),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(24.dp)) }
            if (atendimentoNotDeletedPreferredNeighborhoods.isEmpty()) {
                item { AtendimentoPreferredNeighborhoodsEmptySection() }
            } else {
                itemsIndexed(
                    items = atendimentoNotDeletedPreferredNeighborhoods,
                    key = { i, neighborhood -> "$neighborhood$i" },
                ) { i, searchedNeighborhood ->
                    if (i > 0) Spacer(modifier = Modifier.height(8.dp))
                    AtendimentoPreferredNeighborhoodCard(
                        neighborhood = searchedNeighborhood,
                        onEdit = { onEditPreferredNeighborhood(searchedNeighborhood) },
                        onDelete = { onDeletePreferredNeighborhood(searchedNeighborhood) },
                    )
                }
            }
            item { Spacer(modifier = Modifier.height(24.dp)) }
            item { HorizontalDivider() }
            item { Spacer(modifier = Modifier.height(24.dp)) }
            item {
                Text(
                    text = stringResource(R.string.atendimento_registration_other_preferences_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            item { Spacer(modifier = Modifier.height(16.dp)) }
            item {
                PreferredOtherCharacteristicsFormField(
                    form = atendimentoForm,
                    onFormChange = onAtendimentoFormChange,
                )
            }
            item { Spacer(modifier = Modifier.height(24.dp)) }
            item { HorizontalDivider() }
            item { Spacer(modifier = Modifier.height(24.dp)) }
            item {
                ObservationsFormField(
                    value = atendimentoForm.observations,
                    onValueChange = { observations ->
                        onAtendimentoFormChange { form ->
                            form.copy(observations = observations.ifBlank { null })
                        }
                    },
                )
            }
            item { Spacer(modifier = Modifier.height(120.dp)) }
        }
        Surface(
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .drawBehind {
                    drawLine(
                        color = outlineColor,
                        start = Offset(x = 0f, y = 0f),
                        end = Offset(x = size.width, y = 0f),
                        strokeWidth = 1.dp.toPx()
                    )
                }
        ) {
            Row(
                modifier = Modifier
                    .padding(16.dp)
            ) {
                Spacer(modifier = Modifier.weight(1f))
                NextStepButton(onNext = {
                    val maxAcceptedDiaria = maxAcceptedDiariaInput
                        .replace(',', '.').toDecimalOrNull()
                    onAtendimentoFormChange { form ->
                        form.copy(maxAcceptedDiaria = maxAcceptedDiaria)
                    }

                    onNext()
                })
            }
        }
    }
    if (mustShowDateRangePickerDialog) {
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
                fixedNonSelectableDates = persistentSetOf(),
            ),
            onDateRangeSelected = { (startDateTimestamp, endDateTimestamp) ->
                onAtendimentoFormChange { form ->
                    form.copy(
                        preferredStartDate = startDateTimestamp.toDate(),
                        preferredEndDate = endDateTimestamp.toDate(),
                    )
                }

                mustShowDateRangePickerDialog = false
            },
            isDateSelectionEmpty = true,
            onDismiss = { mustShowDateRangePickerDialog = false },
        )
    }
}
