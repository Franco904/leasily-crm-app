package com.fstengineering.leasilycrm.dashboard.infra.projections

import androidx.room.ColumnInfo

data class MonthNeighborhoodCountProjection(
    @ColumnInfo(name = "month_year") val monthYear: String,
    @ColumnInfo(name = "neighborhood") val neighborhood: String,
    @ColumnInfo(name = "total") val total: Int,
)
