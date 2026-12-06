package com.fstengineering.leasilycrm.imovelOcupacao.application.models

import com.fstengineering.leasilycrm.core.domain.valueObjects.AppYearMonth
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableMap

data class ImovelPeriodosOcupadosReadModel(
    val periodosOcupados: ImmutableMap<AppYearMonth, ImmutableList<ImovelOccupiedDateReadModel>>,
)
