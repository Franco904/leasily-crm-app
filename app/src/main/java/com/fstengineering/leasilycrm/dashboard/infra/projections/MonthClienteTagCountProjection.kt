package com.fstengineering.leasilycrm.dashboard.infra.projections

import androidx.room.ColumnInfo

data class MonthClienteTagCountProjection(
    @ColumnInfo(name = "month_year") val monthYear: String,
    @ColumnInfo(name = "cliente_tag") val clienteTag: String,
    @ColumnInfo(name = "total") val total: Int,
)
