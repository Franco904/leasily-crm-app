package com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.mappers

import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.models.EstadiaCommandModel
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.models.EstadiaFileCommandModel
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.models.UnavailablePeriodCommandModel
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.domain.entities.Estadia
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.domain.entities.EstadiaFile
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.domain.entities.UnavailablePeriod
import kotlinx.collections.immutable.toPersistentList

fun EstadiaCommandModel.toEntity() = Estadia.parse(
    id = id,
    createDateTime = createDateTime,
    imovelId = imovelId,
    clienteId = clienteId,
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
    files = files.map { it.toEntity() }.toPersistentList(),
    observations = observations,
)

private fun EstadiaFileCommandModel.toEntity() = EstadiaFile.parse(
    id = id,
    uriString = uriString,
    name = name,
)

fun UnavailablePeriodCommandModel.toEntity() = UnavailablePeriod.parse(
    id = id,
    createDateTime = createDateTime,
    imovelId = imovelId,
    checkInDateTime = checkInDateTime,
    checkOutDateTime = checkOutDateTime,
    observations = observations,
)
