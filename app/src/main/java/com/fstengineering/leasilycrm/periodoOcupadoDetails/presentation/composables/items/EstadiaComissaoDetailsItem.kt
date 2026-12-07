package com.fstengineering.leasilycrm.periodoOcupadoDetails.presentation.composables.items

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.fstengineering.leasilycrm.R
import com.fstengineering.leasilycrm.core.domain.valueObjects.AppDecimal
import com.fstengineering.leasilycrm.core.presentation.composables.details.IconLabelValueDetailsItem

@Composable
fun EstadiaComissaoDetailsItem(
    comissao: AppDecimal?,
    modifier: Modifier = Modifier,
) {
    IconLabelValueDetailsItem(
        iconDrawable = R.drawable.wallet,
        label = stringResource(R.string.estadia_details_comissao_label),
        value = when {
            comissao != null -> {
                stringResource(
                    R.string.reais_currency_value,
                    comissao
                        .toString()
                        .replace(".", ","),
                )
            }

            else -> stringResource(R.string.not_registered_info_body_text)
        },
        isEmptyText = comissao == null,
        modifier = modifier
    )
}
