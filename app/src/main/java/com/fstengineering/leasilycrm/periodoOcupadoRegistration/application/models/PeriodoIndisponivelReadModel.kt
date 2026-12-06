package com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.models

import com.fstengineering.leasilycrm.core.domain.valueObjects.AppDateTime

data class PeriodoIndisponivelReadModel(
    val id: Long,
    val createDateTime: AppDateTime,
    val imovel: ImovelReadModel,
    val checkInDateTime: AppDateTime,
    val checkOutDateTime: AppDateTime,
    val observations: String?,
)
