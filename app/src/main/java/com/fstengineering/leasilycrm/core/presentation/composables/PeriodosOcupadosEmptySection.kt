package com.fstengineering.leasilycrm.core.presentation.composables

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.fstengineering.leasilycrm.R
import com.fstengineering.leasilycrm.core.presentation.models.PeriodoOcupadoFilterType

@Composable
fun PeriodosOcupadosEmptySection(
    periodoOcupadoFilterType: PeriodoOcupadoFilterType,
    modifier: Modifier = Modifier,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .fillMaxSize()
    ) {
        Icon(
            imageVector = Icons.Outlined.DateRange,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .size(36.dp)
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = stringResource(
                when (periodoOcupadoFilterType) {
                    PeriodoOcupadoFilterType.UpcomingCheckIn -> R.string.periodos_ocupados_upcoming_check_in_empty_text
                    PeriodoOcupadoFilterType.UpcomingCheckOut -> R.string.periodos_ocupados_upcoming_check_out_empty_text
                    PeriodoOcupadoFilterType.Finished -> R.string.periodos_ocupados_finished_empty_text
                    PeriodoOcupadoFilterType.PeriodoIndisponivel -> R.string.periodos_ocupados_periodo_indisponivel_empty_text
                    PeriodoOcupadoFilterType.All -> R.string.periodos_ocupados_generic_empty_text
                },
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
        )
    }
}
