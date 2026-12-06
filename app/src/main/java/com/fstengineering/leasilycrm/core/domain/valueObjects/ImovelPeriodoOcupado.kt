package com.fstengineering.leasilycrm.core.domain.valueObjects

data class ImovelPeriodoOcupado(
    val id: Long,
    val clienteId: Long?,
    val checkInDateTime: AppDateTime,
    val checkOutDateTime: AppDateTime,
) {
    val isPeriodoIndisponivel get() = clienteId == null
}
