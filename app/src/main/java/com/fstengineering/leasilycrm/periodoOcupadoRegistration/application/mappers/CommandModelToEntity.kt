package com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.mappers

import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.models.UnavailablePeriodCommandModel
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.domain.entities.UnavailablePeriod

fun UnavailablePeriodCommandModel.toEntity() = UnavailablePeriod.parse(
    id = id,
    createDateTime = createDateTime,
    imovelId = imovelId,
    checkInDateTime = checkInDateTime,
    checkOutDateTime = checkOutDateTime,
    observations = observations,
)
