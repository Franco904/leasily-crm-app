package com.fstengineering.leasilycrm.periodoOcupadoDetails.application.models

import com.fstengineering.leasilycrm.core.domain.valueObjects.AppDateTime
import com.fstengineering.leasilycrm.core.domain.valueObjects.AppDecimal
import kotlinx.collections.immutable.ImmutableList

data class PeriodoOcupadoReadModel(
    val id: Long,
    val clienteId: Long?,
    val imovel: ImovelReadModel,
    val cliente: ClienteReadModel?,
    val vehicleMake: String?,
    val vehicleColor: String?,
    val vehicleLicensePlate: String?,
    val guests: Int?,
    val checkInDateTime: AppDateTime,
    val checkInHourMinute: Pair<Int, Int>,
    val checkOutDateTime: AppDateTime,
    val checkOutHourMinute: Pair<Int, Int>,
    val isAutoCheckIn: Boolean,
    val isAutoCheckOut: Boolean,
    val totalPrice: AppDecimal?,
    val commission: AppDecimal?,
    val observations: String?,
    val isCheckInDone: Boolean,
    val isCheckOutDone: Boolean,
    val files: ImmutableList<EstadiaFileReadModel>,
    val movimentacoesFinanceiras: ImmutableList<MovimentacaoFinanceiraReadModel>,
) {
    val isPeriodoIndisponivel: Boolean get() = clienteId == null
}
