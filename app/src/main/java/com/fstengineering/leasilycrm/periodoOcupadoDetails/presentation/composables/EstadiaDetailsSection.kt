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
import com.fstengineering.leasilycrm.periodoOcupadoDetails.presentation.composables.items.EstadiaClienteDetailsItem
import com.fstengineering.leasilycrm.periodoOcupadoDetails.presentation.composables.items.EstadiaClienteVehicleDataDetailsItem
import com.fstengineering.leasilycrm.periodoOcupadoDetails.presentation.composables.items.EstadiaCommissionDetailsItem
import com.fstengineering.leasilycrm.periodoOcupadoDetails.presentation.composables.items.EstadiaImovelDetailsItem
import com.fstengineering.leasilycrm.periodoOcupadoDetails.presentation.composables.items.EstadiaObservationsDetailsItem
import com.fstengineering.leasilycrm.periodoOcupadoDetails.presentation.composables.items.EstadiaPeriodDetailsItem
import com.fstengineering.leasilycrm.periodoOcupadoDetails.presentation.composables.items.EstadiaQtGuestsDetailsItem
import com.fstengineering.leasilycrm.periodoOcupadoDetails.presentation.composables.items.EstadiaTotalPriceDetailsItem
import com.fstengineering.leasilycrm.periodoOcupadoDetails.presentation.composables.items.MovimentacoesFinanceirasDetailsItem
import com.fstengineering.leasilycrm.periodoOcupadoDetails.presentation.composables.items.estadiaDocumentsDetailsItem
import com.fstengineering.leasilycrm.periodoOcupadoDetails.presentation.models.EstadiaFileUiState
import com.fstengineering.leasilycrm.periodoOcupadoDetails.presentation.models.PeriodoOcupadoDetailsUiState

@Composable
fun EstadiaDetailsSection(
    estadia: PeriodoOcupadoDetailsUiState.Loaded,
    onOpenEstadiaFile: (EstadiaFileUiState) -> Unit,
    cameFromImovel: Boolean,
    cameFromCliente: Boolean,
    onViewImovelDashboard: () -> Unit,
    onViewClienteDetails: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hasAnyVehicleData = estadia.vehicleMake != null
        || estadia.vehicleColor != null
        || estadia.vehicleLicensePlate != null

    LazyColumn(
        modifier = modifier
    ) {
        item { Spacer(modifier = Modifier.height(16.dp)) }
        item {
            EstadiaImovelDetailsItem(
                imovel = estadia.imovel,
                cameFromImovel = cameFromImovel,
                onViewImovelDashboard = onViewImovelDashboard,
            )
        }
        item { Spacer(modifier = Modifier.height(24.dp)) }
        item { HorizontalDivider() }
        item { Spacer(modifier = Modifier.height(24.dp)) }
        item {
            EstadiaClienteDetailsItem(
                cliente = estadia.cliente,
                cameFromCliente = cameFromCliente,
                onViewClienteDetails = onViewClienteDetails,
            )
        }
        item { Spacer(modifier = Modifier.height(24.dp)) }
        if (hasAnyVehicleData) {
            item {
                EstadiaClienteVehicleDataDetailsItem(
                    vehicleMake = estadia.vehicleMake,
                    vehicleColor = estadia.vehicleColor,
                    vehicleLicensePlate = estadia.vehicleLicensePlate,
                )
            }
            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
        item { HorizontalDivider() }
        item { Spacer(modifier = Modifier.height(24.dp)) }
        item {
            Text(
                text = stringResource(R.string.stay_registration_stay_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
        item { EstadiaQtGuestsDetailsItem(qtGuests = estadia.guests) }
        item { Spacer(modifier = Modifier.height(24.dp)) }
        item {
            EstadiaPeriodDetailsItem(
                occupiedDatesGrouped = estadia.occupiedDatesGrouped,
                isUnavailablePeriod = estadia.isUnavailablePeriod,
            )
        }
        item { Spacer(modifier = Modifier.height(24.dp)) }
        item {
            EstadiaCheckInCheckOutDetailsItem(
                checkInDateTime = estadia.checkInDateTime,
                checkOutDateTime = estadia.checkOutDateTime,
                checkInHourMinute = estadia.checkInHourMinute,
                checkOutHourMinute = estadia.checkOutHourMinute,
                isAutoCheckIn = estadia.isAutoCheckIn,
                isAutoCheckOut = estadia.isAutoCheckOut,
                isCheckInDone = estadia.isCheckInDone,
                isCheckOutDone = estadia.isCheckOutDone,
                isUnavailablePeriod = estadia.isUnavailablePeriod,
            )
        }
        item { Spacer(modifier = Modifier.height(24.dp)) }
        item { HorizontalDivider() }

        item { Spacer(modifier = Modifier.height(24.dp)) }
        item { EstadiaTotalPriceDetailsItem(totalPrice = estadia.totalPrice) }

        item { Spacer(modifier = Modifier.height(24.dp)) }
        item { EstadiaCommissionDetailsItem(commission = estadia.commission) }

        item { Spacer(modifier = Modifier.height(24.dp)) }
        item { MovimentacoesFinanceirasDetailsItem(transfers = estadia.transfers) }

        item { Spacer(modifier = Modifier.height(24.dp)) }
        item { HorizontalDivider() }
        item { Spacer(modifier = Modifier.height(24.dp)) }
        estadiaDocumentsDetailsItem(
            files = estadia.files,
            onOpenEstadiaFile = onOpenEstadiaFile,
        )
        item { Spacer(modifier = Modifier.height(24.dp)) }
        item { HorizontalDivider() }
        item { Spacer(modifier = Modifier.height(24.dp)) }
        item {
            EstadiaObservationsDetailsItem(
                observations = estadia.observations,
                isUnavailablePeriod = estadia.isUnavailablePeriod,
            )
        }
        item { Spacer(modifier = Modifier.height(120.dp)) }
    }
}
