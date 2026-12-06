package com.fstengineering.leasilycrm.periodoOcupadoRegistration.infra.projections

import com.fstengineering.leasilycrm.core.domain.valueObjects.AppDateTime

data class PeriodoOcupadoProjection(
    val estadiaId: Long,
    val checkInDateTime: AppDateTime,
    val checkOutDateTime: AppDateTime,
)
