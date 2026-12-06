package com.fstengineering.leasilycrm.core.application.models

import com.fstengineering.leasilycrm.core.domain.valueObjects.AppDateTime

data class EstadiaSharedReadModel(
    val id: Long,
    val clienteId: Long?,
    val checkInDateTime: AppDateTime,
    val checkOutDateTime: AppDateTime,
    val isCheckInDone: Boolean,
    val isCheckOutDone: Boolean,
) {
    val isPeriodoIndisponivel: Boolean get() = clienteId == null
}
