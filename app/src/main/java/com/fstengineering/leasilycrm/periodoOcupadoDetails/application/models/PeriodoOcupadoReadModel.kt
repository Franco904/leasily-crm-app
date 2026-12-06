package com.fstengineering.leasilycrm.periodoOcupadoDetails.application.models

import com.fstengineering.leasilycrm.core.domain.valueObjects.AppDateTime
import com.fstengineering.leasilycrm.core.domain.valueObjects.AppDecimal
import com.fstengineering.leasilycrm.core.domain.valueObjects.AppYearMonth
import com.fstengineering.leasilycrm.core.domain.valueObjects.ImovelOccupiedDate
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableMap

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
    val occupiedDatesGrouped: ImmutableMap<AppYearMonth, ImmutableList<ImovelOccupiedDate>>,
) {
    val isUnavailablePeriod: Boolean get() = clienteId == null

    companion object {
        fun create(
            raw: PeriodoOcupadoRawReadModel,
            imovel: ImovelReadModel,
            cliente: ClienteReadModel?,
            occupiedDatesGrouped: ImmutableMap<AppYearMonth, ImmutableList<ImovelOccupiedDate>>,
        ): PeriodoOcupadoReadModel = PeriodoOcupadoReadModel(
            id = raw.id,
            clienteId = raw.clienteId,
            imovel = imovel,
            cliente = cliente,
            vehicleMake = raw.vehicleMake,
            vehicleColor = raw.vehicleColor,
            vehicleLicensePlate = raw.vehicleLicensePlate,
            guests = raw.guests,
            checkInDateTime = raw.checkInDateTime,
            checkInHourMinute = raw.checkInHourMinute,
            checkOutDateTime = raw.checkOutDateTime,
            checkOutHourMinute = raw.checkOutHourMinute,
            isAutoCheckIn = raw.isAutoCheckIn ?: false,
            isAutoCheckOut = raw.isAutoCheckOut ?: false,
            totalPrice = raw.totalPrice,
            commission = raw.commission,
            observations = raw.observations,
            isCheckInDone = raw.isCheckInDone,
            isCheckOutDone = raw.isCheckOutDone,
            files = raw.files,
            occupiedDatesGrouped = occupiedDatesGrouped,
        )
    }
}
