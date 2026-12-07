package com.fstengineering.leasilycrm.periodoOcupadoRegistration.presentation.composables.fields

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.fstengineering.leasilycrm.R
import com.fstengineering.leasilycrm.core.infra.utils.formatToTwoDigitsDateTime
import com.fstengineering.leasilycrm.core.presentation.composables.textFields.FormTextField

@Composable
fun EstadiaCheckInTimeFormField(
    checkInHour: Int?,
    checkInMinute: Int?,
    error: Int?,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
    isPeriodoIndisponivel: Boolean = false,
) {
    FormTextField(
        label = stringResource(
            if (isPeriodoIndisponivel) R.string.estadia_registration_periodo_indisponivel_start_time_label
            else R.string.estadia_registration_check_in_time_label
        ),
        value = when {
            checkInHour != null && checkInMinute != null -> {
                stringResource(
                    R.string.estadia_registration_time_value,
                    checkInHour.formatToTwoDigitsDateTime(),
                    checkInMinute.formatToTwoDigitsDateTime(),
                )
            }

            else -> ""
        },
        isInvalid = !isPeriodoIndisponivel && error != null,
        supportingText = if (!isPeriodoIndisponivel) {
            stringResource(error ?: R.string.inline_required)
        } else null,
        onTap = onTap,
        isReadOnly = true,
        modifier = modifier
    )
}
