package com.fstengineering.leasilycrm.periodoOcupadoRegistration.presentation.composables.fields

import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.fstengineering.leasilycrm.R
import com.fstengineering.leasilycrm.core.presentation.composables.textFields.FormTextField

@Composable
fun EstadiasObservationsFormField(
    value: String?,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    isPeriodoIndisponivel: Boolean = false,
) {
    FormTextField(
        label = stringResource(
            if (isPeriodoIndisponivel) R.string.estadia_registration_periodo_indisponivel_observations_label
            else R.string.estadia_registration_observations_label
        ),
        value = value ?: "",
        onValueChange = onValueChange,
        isSingleLine = false,
        maxLength = 2000,
        modifier = modifier
            .height(180.dp)
    )
}
