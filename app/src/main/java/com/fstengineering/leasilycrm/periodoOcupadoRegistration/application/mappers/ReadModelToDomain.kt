package com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.mappers

import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.models.PeriodoOcupadoReadModel
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.domain.valueObjects.PeriodoOcupadoInterval
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toPersistentList

fun List<PeriodoOcupadoReadModel>.toPeriodoOcupadoIntervals(): ImmutableList<PeriodoOcupadoInterval> =
    map {
        PeriodoOcupadoInterval(
            estadiaId = it.estadiaId,
            checkInDateTime = it.checkInDateTime,
            checkOutDateTime = it.checkOutDateTime,
        )
    }.toPersistentList()
