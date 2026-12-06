package com.fstengineering.leasilycrm.periodosOcupados.application.models

import com.fstengineering.leasilycrm.core.domain.valueObjects.AppDateTime
import com.fstengineering.leasilycrm.core.domain.valueObjects.ImovelType

data class PeriodoOcupadoListReadModel(
    val id: Long,
    val clienteId: Long?,
    val clienteName: String?,
    val imovelType: ImovelType?,
    val imovelNeighborhood: String?,
    val checkInDateTime: AppDateTime,
    val checkInHourMinute: Pair<Int, Int>,
    val checkOutDateTime: AppDateTime,
    val checkOutHourMinute: Pair<Int, Int>,
    val isAutoCheckIn: Boolean,
    val isAutoCheckOut: Boolean,
    val isCheckInDone: Boolean,
    val isCheckOutDone: Boolean,
) {
    val isPeriodoIndisponivel: Boolean get() = clienteId == null
}
