package com.fstengineering.leasilycrm.periodoOcupadoRegistration.presentation.composables.fields

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.fstengineering.leasilycrm.R
import com.fstengineering.leasilycrm.core.domain.valueObjects.AppDate
import com.fstengineering.leasilycrm.core.infra.utils.formatToTwoDigitsDateTime
import com.fstengineering.leasilycrm.core.presentation.composables.textFields.FormTextField

@Composable
fun MovimentacaoFinanceiraDateFormField(
    movimentacaoFinanceiraDate: AppDate?,
    error: Int?,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    FormTextField(
        label = stringResource(R.string.stay_registration_transfers_date_column_header),
        value = when {
            movimentacaoFinanceiraDate != null -> {
                stringResource(
                    R.string.assistance_registration_interaction_registration_interaction_date_value,
                    movimentacaoFinanceiraDate.dayOfMonth.formatToTwoDigitsDateTime(),
                    movimentacaoFinanceiraDate.month.formatToTwoDigitsDateTime(),
                    movimentacaoFinanceiraDate.year,
                )
            }

            else -> ""
        },
        suffix = {
            Icon(
                imageVector = Icons.Outlined.Event,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        onTap = onTap,
        isReadOnly = true,
        isInvalid = error != null,
        supportingText = stringResource(error ?: R.string.inline_required),
        modifier = modifier
    )
}
