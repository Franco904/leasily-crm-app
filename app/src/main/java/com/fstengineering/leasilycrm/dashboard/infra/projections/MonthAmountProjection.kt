package com.fstengineering.leasilycrm.dashboard.infra.projections

import androidx.room.ColumnInfo
import com.fstengineering.leasilycrm.core.domain.valueObjects.AppDecimal

data class MonthAmountProjection(
    @ColumnInfo(name = "month_year") val monthYear: String,
    @ColumnInfo(name = "amount") val amount: AppDecimal,
)
