package com.fstengineering.leasilycrm.occupiedPeriods.infra.mappers

import com.fstengineering.leasilycrm.core.domain.valueObjects.ImovelType
import com.fstengineering.leasilycrm.core.infra.dataSources.database.entities.compounds.PeriodoOcupadoListProjection
import com.fstengineering.leasilycrm.occupiedPeriods.application.models.PeriodoOcupadoListReadModel

fun PeriodoOcupadoListProjection.toReadModel() = PeriodoOcupadoListReadModel(
    id = id,
    clienteId = clienteId,
    clienteName = clienteName,
    imovelType = imovelTypeId?.let { ImovelType.fromId(it) },
    imovelNeighborhood = neighborhood,
    checkInDateTime = checkInDateTime,
    checkInHourMinute = checkInDateTime.hour to checkInDateTime.minute,
    checkOutDateTime = checkOutDateTime,
    checkOutHourMinute = checkOutDateTime.hour to checkOutDateTime.minute,
    isAutoCheckIn = isAutoCheckIn ?: false,
    isAutoCheckOut = isAutoCheckOut ?: false,
    isCheckInDone = (status ?: 0) >= 1,
    isCheckOutDone = (status ?: 0) >= 2,
)
