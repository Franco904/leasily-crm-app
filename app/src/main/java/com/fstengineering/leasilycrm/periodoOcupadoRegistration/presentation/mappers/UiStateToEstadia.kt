package com.fstengineering.leasilycrm.periodoOcupadoRegistration.presentation.mappers

import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.domain.entities.Estadia
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.domain.entities.EstadiaFile
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.presentation.models.PeriodoOcupadoFormUiState
import kotlinx.collections.immutable.toPersistentList

fun PeriodoOcupadoFormUiState.Loaded.Estadia.toEstadia(): AppResult<Estadia> = Estadia.parse(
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
    files = files
        .map { EstadiaFile.parse(id = it.id, uriString = it.uriString, name = it.name) }
        .toPersistentList(),
    observations = observations,
)
