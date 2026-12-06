package com.fstengineering.leasilycrm.dashboard.infra.projections

import androidx.room.ColumnInfo
import com.fstengineering.leasilycrm.core.domain.valueObjects.AppDecimal

data class MonthClienteTagAmountProjection(
    @ColumnInfo(name = "month_year") val monthYear: String,
    @ColumnInfo(name = "cliente_tag") val clienteTag: String,
    @ColumnInfo(name = "amount") val amount: AppDecimal,
)
