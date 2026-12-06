package com.fstengineering.leasilycrm.periodosOcupados.infra.projections

import androidx.room.ColumnInfo
import com.fstengineering.leasilycrm.core.domain.valueObjects.AppDateTime

data class PeriodoOcupadoListProjection(
    @ColumnInfo(name = "id") val id: Long,
    @ColumnInfo(name = "cliente_id") val clienteId: Long?,
    @ColumnInfo(name = "check_in_date_time") val checkInDateTime: AppDateTime,
    @ColumnInfo(name = "check_out_date_time") val checkOutDateTime: AppDateTime,
    @ColumnInfo(name = "is_auto_check_in") val isAutoCheckIn: Boolean?,
    @ColumnInfo(name = "is_auto_check_out") val isAutoCheckOut: Boolean?,
    @ColumnInfo(name = "status") val status: Int?,
    @ColumnInfo(name = "hospede_name") val clienteName: String?,
    @ColumnInfo(name = "imovel_type_id") val imovelTypeId: Long?,
    @ColumnInfo(name = "neighborhood") val neighborhood: String?,
)
