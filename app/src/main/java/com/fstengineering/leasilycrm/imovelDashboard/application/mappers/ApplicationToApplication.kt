package com.fstengineering.leasilycrm.imovelDashboard.application.mappers

import com.fstengineering.leasilycrm.core.domain.valueObjects.AppYearMonth
import com.fstengineering.leasilycrm.imovelDashboard.application.models.ImovelOccupiedDateReadModel
import com.fstengineering.leasilycrm.imovelDashboard.application.models.ImovelReadModel
import com.fstengineering.leasilycrm.imovelDashboard.application.models.ImovelSummaryReadModel
import kotlinx.collections.immutable.ImmutableList

fun ImovelSummaryReadModel.toReadModel(
    currentMonthPeriodosOcupados: Pair<AppYearMonth, ImmutableList<ImovelOccupiedDateReadModel>>,
) = ImovelReadModel(
    id = id,
    mainPictureUriString = mainPictureUriString,
    type = type,
    neighborhood = neighborhood,
    streetAddress = streetAddress,
    number = number,
    proprietario = proprietario,
    currentMonthPeriodosOcupados = currentMonthPeriodosOcupados,
)
