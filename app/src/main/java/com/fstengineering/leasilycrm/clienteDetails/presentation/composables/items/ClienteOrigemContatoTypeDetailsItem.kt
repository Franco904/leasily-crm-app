package com.fstengineering.leasilycrm.clienteDetails.presentation.composables.items

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Message
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.fstengineering.leasilycrm.R
import com.fstengineering.leasilycrm.core.presentation.composables.details.IconLabelValueDetailsItem

@Composable
fun ClienteOrigemContatoTypeDetailsItem(
    origemContatoTypeName: String?,
    modifier: Modifier = Modifier,
) {
    IconLabelValueDetailsItem(
        icon = Icons.AutoMirrored.Outlined.Message,
        label = stringResource(R.string.lead_tenant_registration_origem_contato_type_label),
        value = origemContatoTypeName ?: stringResource(R.string.not_registered_info_body_text),
        isEmptyText = origemContatoTypeName == null,
        modifier = modifier
    )
}
