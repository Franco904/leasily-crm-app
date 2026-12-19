package com.fstengineering.leasilycrm.periodoOcupadoDetails.presentation.composables.items

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fstengineering.leasilycrm.R
import com.fstengineering.leasilycrm.core.presentation.composables.cards.MovimentacoesFinanceirasCard
import com.fstengineering.leasilycrm.core.presentation.models.MovimentacaoFinanceiraUiState
import kotlinx.collections.immutable.ImmutableList

@Composable
fun MovimentacoesFinanceirasDetailsItem(
    movimentacoesFinanceiras: ImmutableList<MovimentacaoFinanceiraUiState>,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(R.drawable.money_range),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.estadia_registration_movimentacoes_financeiras_title),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        MovimentacoesFinanceirasCard(
            movimentacaoFinanceiraUiStates = movimentacoesFinanceiras,
            hasMoreOptionsMenu = false,
        )
    }
}
