package com.fstengineering.leasilycrm.periodoOcupadoDetails.application.models

import com.fstengineering.leasilycrm.core.domain.valueObjects.AppDate
import com.fstengineering.leasilycrm.core.domain.valueObjects.AppDecimal

data class MovimentacaoFinanceiraReadModel(
    val id: Long,
    val date: AppDate,
    val amount: AppDecimal,
    val description: String?,
)
