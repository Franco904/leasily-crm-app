package com.fstengineering.leasilycrm.dashboard.infra.projections

import androidx.room.ColumnInfo

data class OrigemContatoCountProjection(
    @ColumnInfo(name = "origem_contato") val origemContato: String?,
    @ColumnInfo(name = "lead_count") val leadCount: Int,
)
