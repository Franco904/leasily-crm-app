package com.fstengineering.leasilycrm.dashboard.infra.projections

import androidx.room.ColumnInfo

data class MonthCountProjection(
    @ColumnInfo(name = "month_year") val monthYear: String,
    @ColumnInfo(name = "total") val total: Int,
)
