package com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.models

import com.fstengineering.leasilycrm.core.domain.valueObjects.AppDateTime
import com.fstengineering.leasilycrm.core.domain.valueObjects.AppDecimal
import kotlinx.collections.immutable.ImmutableList

data class EstadiaReadModel(
    val id: Long?,
    val createDateTime: AppDateTime?,
    val imovel: ImovelReadModel?,
    val cliente: ClienteReadModel?,
    val vehicleMake: String?,
    val vehicleColor: String?,
    val vehicleLicensePlate: String?,
    val guests: Int?,
    val checkInDateTime: AppDateTime?,
    val checkInTime: Pair<Int?, Int?>,
    val checkOutDateTime: AppDateTime?,
    val checkOutTime: Pair<Int?, Int?>,
    val isAutoCheckIn: Boolean?,
    val isAutoCheckOut: Boolean?,
    val totalPrice: AppDecimal?,
    val commission: AppDecimal?,
    val files: ImmutableList<EstadiaFileReadModel>?,
    val observations: String?,
) {
    companion object {
        fun create(
            estadiaRaw: EstadiaRawReadModel?,
            imovel: ImovelReadModel?,
            cliente: ClienteReadModel?,
        ): EstadiaReadModel = EstadiaReadModel(
            id = estadiaRaw?.id,
            createDateTime = estadiaRaw?.createDateTime,
            imovel = imovel,
            cliente = cliente,
            vehicleMake = estadiaRaw?.vehicleMake,
            vehicleColor = estadiaRaw?.vehicleColor,
            vehicleLicensePlate = estadiaRaw?.vehicleLicensePlate,
            guests = estadiaRaw?.guests,
            checkInDateTime = estadiaRaw?.checkInDateTime,
            checkInTime = estadiaRaw?.checkInTime?.first to estadiaRaw?.checkInTime?.second,
            checkOutDateTime = estadiaRaw?.checkOutDateTime,
            checkOutTime = estadiaRaw?.checkOutTime?.first to estadiaRaw?.checkOutTime?.second,
            isAutoCheckIn = estadiaRaw?.isAutoCheckIn,
            isAutoCheckOut = estadiaRaw?.isAutoCheckOut,
            totalPrice = estadiaRaw?.totalPrice,
            commission = estadiaRaw?.commission,
            files = estadiaRaw?.files,
            observations = estadiaRaw?.observations,
        )
    }
}
