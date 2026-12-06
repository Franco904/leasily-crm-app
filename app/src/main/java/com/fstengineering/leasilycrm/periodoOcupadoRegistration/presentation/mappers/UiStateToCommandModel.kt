package com.fstengineering.leasilycrm.periodoOcupadoRegistration.presentation.mappers

import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.models.EstadiaCommandModel
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.models.EstadiaFileCommandModel
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.models.UnavailablePeriodCommandModel
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.presentation.models.EstadiaFileUiState
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.presentation.models.PeriodoOcupadoFormUiState
import kotlinx.collections.immutable.toPersistentList

fun PeriodoOcupadoFormUiState.Loaded.Estadia.toCommandModel(): EstadiaCommandModel {
    return EstadiaCommandModel(
        id = id,
        createDateTime = createDateTime,
        imovelId = imovel?.id,
        clienteId = cliente?.id,
        vehicleMake = vehicleMake,
        vehicleColor = vehicleColor,
        vehicleLicensePlate = vehicleLicensePlate,
        guests = guests,
        checkInDateTime = checkInDateTime,
        checkInTime = checkInTime,
        checkOutDateTime = checkOutDateTime,
        checkOutTime = checkOutTime,
        isAutoCheckIn = isAutoCheckIn,
        isAutoCheckOut = isAutoCheckOut,
        totalPrice = totalPrice,
        commission = commission,
        files = files.map { it.toCommandModel() }.toPersistentList(),
        observations = observations,
    )
}

fun PeriodoOcupadoFormUiState.Loaded.UnavailablePeriod.toCommandModel():
    UnavailablePeriodCommandModel =
    UnavailablePeriodCommandModel(
        id = id,
        createDateTime = createDateTime,
        imovelId = imovel?.id,
        checkInDateTime = checkInDateTime,
        checkOutDateTime = checkOutDateTime,
        observations = observations,
    )

fun EstadiaFileUiState.toCommandModel(): EstadiaFileCommandModel = EstadiaFileCommandModel(
    id = id,
    uriString = uriString,
    name = name,
)
