package com.fstengineering.leasilycrm.periodoOcupadoRegistration.domain.valueObjects

import com.fstengineering.leasilycrm.core.domain.valueObjects.AppDateTime

/** Intervalo de um Período Ocupado do Imóvel, do check-in ao check-out. */
data class PeriodoOcupadoInterval(
    val estadiaId: Long,
    val checkInDateTime: AppDateTime,
    val checkOutDateTime: AppDateTime,
)
