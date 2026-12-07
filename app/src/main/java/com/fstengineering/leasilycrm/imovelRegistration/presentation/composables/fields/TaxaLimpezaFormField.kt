package com.fstengineering.leasilycrm.imovelRegistration.presentation.composables.fields

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import com.fstengineering.leasilycrm.R
import com.fstengineering.leasilycrm.core.presentation.composables.textFields.FormTextField

@Composable
fun TaxaLimpezaFormField(
    taxaLimpeza: String,
    onTaxaLimpezaChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    FormTextField(
        label = stringResource(R.string.property_registration_taxa_limpeza_label),
        value = taxaLimpeza,
        onValueChange = { taxaLimpezaInput ->
            if (!taxaLimpezaInput.all { it.isDigit() || it == ',' || it == '.' }) return@FormTextField

            if (taxaLimpezaInput.count { it == ',' || it == '.' } > 1) return@FormTextField

            onTaxaLimpezaChange(taxaLimpezaInput)
        },
        prefix = {
            Text(
                text = "R$ ",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        keyboardType = KeyboardType.Decimal,
        modifier = modifier
    )
}
