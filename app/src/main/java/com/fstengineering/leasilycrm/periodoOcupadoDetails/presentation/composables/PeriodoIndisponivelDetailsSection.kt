package com.fstengineering.leasilycrm.periodoOcupadoDetails.presentation.composables

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.fstengineering.leasilycrm.R
import com.fstengineering.leasilycrm.periodoOcupadoDetails.presentation.composables.items.EstadiaCheckInCheckOutDetailsItem
import com.fstengineering.leasilycrm.periodoOcupadoDetails.presentation.composables.items.EstadiaImovelDetailsItem
import com.fstengineering.leasilycrm.periodoOcupadoDetails.presentation.composables.items.EstadiaObservationsDetailsItem
import com.fstengineering.leasilycrm.periodoOcupadoDetails.presentation.composables.items.EstadiaPeriodDetailsItem
import com.fstengineering.leasilycrm.periodoOcupadoDetails.presentation.models.PeriodoOcupadoDetailsUiState

@Composable
fun PeriodoIndisponivelDetailsSection(
    periodoIndisponivel: PeriodoOcupadoDetailsUiState.Loaded,
    onViewImovelDashboard: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier
    ) {
        item { Spacer(modifier = Modifier.height(16.dp)) }
        item {
            EstadiaImovelDetailsItem(
                imovel = periodoIndisponivel.imovel,
                cameFromImovel = periodoIndisponivel.cameFromImovel,
                onViewImovelDashboard = onViewImovelDashboard,
            )
        }
        item { Spacer(modifier = Modifier.height(24.dp)) }
        item { HorizontalDivider() }
        item { Spacer(modifier = Modifier.height(24.dp)) }
        item {
            Text(
                text = stringResource(R.string.estadia_registration_period_label),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        item { Spacer(modifier = Modifier.height(24.dp)) }
        item {
            EstadiaPeriodDetailsItem(
                occupiedDatesGrouped = periodoIndisponivel.occupiedDatesGrouped,
                isPeriodoIndisponivel = periodoIndisponivel.isPeriodoIndisponivel,
            )
        }
        item { Spacer(modifier = Modifier.height(24.dp)) }
        item {
            EstadiaCheckInCheckOutDetailsItem(
                checkInDateTime = periodoIndisponivel.checkInDateTime,
                checkOutDateTime = periodoIndisponivel.checkOutDateTime,
                checkInHourMinute = periodoIndisponivel.checkInHourMinute,
                checkOutHourMinute = periodoIndisponivel.checkOutHourMinute,
                isAutoCheckIn = periodoIndisponivel.isAutoCheckIn,
                isAutoCheckOut = periodoIndisponivel.isAutoCheckOut,
                isCheckInDone = periodoIndisponivel.isCheckInDone,
                isCheckOutDone = periodoIndisponivel.isCheckOutDone,
                isPeriodoIndisponivel = periodoIndisponivel.isPeriodoIndisponivel,
            )
        }
        item { Spacer(modifier = Modifier.height(24.dp)) }
        item { HorizontalDivider() }
        item { Spacer(modifier = Modifier.height(24.dp)) }
        item {
            EstadiaObservationsDetailsItem(
                observations = periodoIndisponivel.observations,
                isPeriodoIndisponivel = periodoIndisponivel.isPeriodoIndisponivel,
            )
        }
        item { Spacer(modifier = Modifier.height(120.dp)) }
    }
}
