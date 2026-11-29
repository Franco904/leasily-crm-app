package com.fstengineering.leasilycrm.imovelRegistration.presentation.composables

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.fstengineering.leasilycrm.R
import com.fstengineering.leasilycrm.core.domain.valueObjects.toDecimalOrNull
import com.fstengineering.leasilycrm.core.presentation.composables.AppCheckbox
import com.fstengineering.leasilycrm.core.presentation.composables.ImovelPricesEmptySection
import com.fstengineering.leasilycrm.core.presentation.composables.buttons.BackStepButton
import com.fstengineering.leasilycrm.core.presentation.composables.buttons.NextStepButton
import com.fstengineering.leasilycrm.core.presentation.composables.cards.ImovelPriceCard
import com.fstengineering.leasilycrm.core.presentation.models.ImovelPriceUiState
import com.fstengineering.leasilycrm.core.presentation.utils.LocalAppDateProvider
import com.fstengineering.leasilycrm.core.presentation.utils.getMonthLabelByNumber
import com.fstengineering.leasilycrm.core.presentation.utils.itemsIndexed
import com.fstengineering.leasilycrm.imovelRegistration.presentation.composables.fields.CleaningServiceTaxFormField
import com.fstengineering.leasilycrm.imovelRegistration.presentation.models.ImovelDraftFormUiState

@Composable
fun ImovelRegistrationFormSectionStep3(
    form: ImovelDraftFormUiState.Loaded,
    onFormChange: (ImovelDraftFormUiState.Loaded) -> Unit,
    onAddImovelPrice: () -> Unit,
    onEditImovelPrice: (ImovelPriceUiState) -> Unit,
    onDeleteImovelPrice: (ImovelPriceUiState) -> Unit,
    onBack: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val outlineColor = MaterialTheme.colorScheme.outline

    val dateProvider = LocalAppDateProvider.current
    val currentYear = remember { dateProvider.now().year }

    var cleaningServiceTaxInput by rememberSaveable(form.cleaningServiceTax) {
        mutableStateOf(form.cleaningServiceTax?.toString() ?: "")
    }

    Box(
        modifier = modifier
            .fillMaxSize()
    ) {
        LazyColumn(
            modifier = Modifier
                .padding(horizontal = 16.dp)
        ) {
            item { Spacer(modifier = Modifier.height(16.dp)) }
            item {
                Text(
                    text = stringResource(R.string.property_registration_step_3_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            item { Spacer(modifier = Modifier.height(24.dp)) }
            item {
                CleaningServiceTaxFormField(
                    cleaningServiceTax = cleaningServiceTaxInput,
                    onCleaningServiceTaxChange = {
                        cleaningServiceTaxInput = it
                        onFormChange(form.copy(hasCleaningServiceIncluded = true))
                    },
                )
            }
            item {
                AppCheckbox(
                    label = stringResource(R.string.property_registration_does_not_include_cleaning_service_body_text),
                    isChecked = !form.hasCleaningServiceIncluded,
                    onCheckedChange = { newNotHasCleaningServiceIncluded ->
                        onFormChange(
                            form.copy(hasCleaningServiceIncluded = !newNotHasCleaningServiceIncluded)
                        )

                        if (newNotHasCleaningServiceIncluded) {
                            cleaningServiceTaxInput = ""
                        }
                    },
                    isEnabled = cleaningServiceTaxInput.isBlank(),
                )
            }
            item { Spacer(modifier = Modifier.height(24.dp)) }
            item { HorizontalDivider() }
            item { Spacer(modifier = Modifier.height(24.dp)) }
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.property_registration_daily_price_label),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .weight(1f)
                    )
                    TextButton(onClick = onAddImovelPrice) {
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
            if (form.pricesByMonthYear.isEmpty()) {
                item { ImovelPricesEmptySection() }
            } else {
                itemsIndexed(
                    items = form.pricesByMonthYear,
                    key = { _, entry -> "${entry.key.month}-${entry.key.year}" },
                    contentType = { _, entryType -> entryType },
                ) { i, (monthYear, prices) ->
                    val isCurrentYear = monthYear.year == currentYear

                    val monthLabel = context.getMonthLabelByNumber(monthNumber = monthYear.month)
                    val monthYearLabel = "$monthLabel ${if (isCurrentYear) "" else monthYear.year}"

                    if (i > 0) Spacer(modifier = Modifier.height(8.dp))
                    ImovelPriceCard(
                        monthYearLabel = monthYearLabel,
                        monthPrices = prices,
                        onEditImovelPrice = onEditImovelPrice,
                        onDeleteImovelPrice = onDeleteImovelPrice,
                    )
                }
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
                BackStepButton(onBack = {
                    val cleaningServiceTax = cleaningServiceTaxInput
                        .replace(',', '.').toDecimalOrNull()

                    val updatedImovelForm = form.copy(
                        cleaningServiceTax = cleaningServiceTax,
                        hasCleaningServiceIncluded = !cleaningServiceTaxInput.isBlank(),
                    )
                    onFormChange(updatedImovelForm)

                    onBack()
                })
                Spacer(modifier = Modifier.width(8.dp))
                NextStepButton(onNext = {
                    val cleaningServiceTax = cleaningServiceTaxInput
                        .replace(',', '.').toDecimalOrNull()

                    val updatedImovelForm = form.copy(
                        cleaningServiceTax = cleaningServiceTax,
                        hasCleaningServiceIncluded = !cleaningServiceTaxInput.isBlank(),
                    )
                    onFormChange(updatedImovelForm)

                    onNext()
                })
            }
        }
    }
}
