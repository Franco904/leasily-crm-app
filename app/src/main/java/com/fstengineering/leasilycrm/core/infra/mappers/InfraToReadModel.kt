package com.fstengineering.leasilycrm.core.infra.mappers

import com.fstengineering.leasilycrm.core.application.models.PeriodoOcupadoNotificationReadModel
import com.fstengineering.leasilycrm.core.domain.valueObjects.ImovelType
import com.fstengineering.leasilycrm.core.infra.dataSources.database.entities.compounds.PeriodoOcupadoNotificationProjection

fun PeriodoOcupadoNotificationProjection.toReadModel() =
    PeriodoOcupadoNotificationReadModel(
        clienteName = clienteName,
        imovelType = ImovelType.fromId(imovelTypeId) ?: ImovelType.Apartment,
        proprietarioName = proprietarioName,
        hourMinute = if (isCheckInToday) checkInDateTime.toHourMinute() else checkOutDateTime.toHourMinute(),
        isCheckInToday = isCheckInToday,
        isCheckOutToday = isCheckOutToday,
    )
