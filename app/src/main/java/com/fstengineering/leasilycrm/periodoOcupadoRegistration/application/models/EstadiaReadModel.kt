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
    val checkOutDateTime: AppDateTime?,
    val isAutoCheckIn: Boolean?,
    val isAutoCheckOut: Boolean?,
    val totalPrice: AppDecimal?,
    val commission: AppDecimal?,
    val files: ImmutableList<EstadiaFileReadModel>?,
    val observations: String?,
) {
    companion object {
        fun empty(): EstadiaReadModel = EstadiaReadModel(
            id = null,
            createDateTime = null,
            imovel = null,
            cliente = null,
            vehicleMake = null,
            vehicleColor = null,
            vehicleLicensePlate = null,
            guests = null,
            checkInDateTime = null,
            checkOutDateTime = null,
            isAutoCheckIn = null,
            isAutoCheckOut = null,
            totalPrice = null,
            commission = null,
            files = null,
            observations = null,
        )
    }
}
