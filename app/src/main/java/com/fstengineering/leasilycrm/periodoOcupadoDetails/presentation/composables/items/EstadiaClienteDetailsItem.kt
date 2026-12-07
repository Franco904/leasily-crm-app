package com.fstengineering.leasilycrm.periodoOcupadoDetails.presentation.composables.items

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.fstengineering.leasilycrm.R
import com.fstengineering.leasilycrm.core.presentation.composables.cards.ClienteCard
import com.fstengineering.leasilycrm.core.presentation.models.ClienteUiState

@Composable
fun EstadiaClienteDetailsItem(
    cliente: ClienteUiState?,
    cameFromCliente: Boolean,
    onViewClienteDetails: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
    ) {
        Text(
            text = stringResource(R.string.estadia_registration_hospede_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(16.dp))
        if (cliente != null) {
            ClienteCard(
                cliente = cliente,
                onCardClick = if (cameFromCliente) null else onViewClienteDetails,
            )
        }
    }
}
