package com.fstengineering.leasilycrm.imovelDashboard.application.mappers

import com.fstengineering.leasilycrm.core.domain.valueObjects.ImovelOccupiedDate
import com.fstengineering.leasilycrm.imovelDashboard.application.models.ImovelOccupiedDateReadModel

fun ImovelOccupiedDate.toReadModel(clienteName: String?) =
    ImovelOccupiedDateReadModel(
        date = date,
        firstHalfPeriodIndex = firstHalfPeriodIndex,
        secondHalfPeriodIndex = secondHalfPeriodIndex,
        periodId = periodId,
        clienteName = clienteName,
    )
