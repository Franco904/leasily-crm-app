package com.fstengineering.leasilycrm.periodoOcupadoRegistration.infra.mappers

import com.fstengineering.leasilycrm.BuildConfig
import com.fstengineering.leasilycrm.core.domain.valueObjects.AppDateTime
import com.fstengineering.leasilycrm.core.infra.dataSources.database.entities.EstadiaFileOrm
import com.fstengineering.leasilycrm.core.infra.dataSources.database.entities.EstadiaOrm
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.domain.entities.Estadia
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.domain.entities.EstadiaFile
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.domain.entities.UnavailablePeriod

fun Estadia.toLocalDataModel(now: AppDateTime): EstadiaOrm {
    return EstadiaOrm(
        id = id,
        createDateTime = createDateTime ?: now,
        updateDateTime = now,
        vehicleMake = vehicleMake,
        vehicleColor = vehicleColor,
        vehicleLicensePlate = vehicleLicensePlate,
        guests = guestsCount.value,
        checkInDateTime = period.checkInDateTime,
        checkOutDateTime = period.checkOutDateTime,
        isAutoCheckIn = isAutoCheckIn,
        isAutoCheckOut = isAutoCheckOut,
        totalPrice = totalPrice?.value,
        commission = commission.value,
        imovelId = imovelId,
        clienteId = clienteId,
        observations = observations,
        isDeleted = false,
        status = null,
        contractVersion = BuildConfig.CONTRACT_VERSION,
    )
}

fun UnavailablePeriod.toLocalDataModel(now: AppDateTime): EstadiaOrm {
    return EstadiaOrm(
        id = id,
        createDateTime = createDateTime ?: now,
        updateDateTime = now,
        vehicleMake = null,
        vehicleColor = null,
        vehicleLicensePlate = null,
        guests = null,
        checkInDateTime = period.checkInDateTime,
        checkOutDateTime = period.checkOutDateTime,
        isAutoCheckIn = null,
        isAutoCheckOut = null,
        totalPrice = null,
        commission = null,
        imovelId = imovelId,
        clienteId = null,
        observations = observations,
        isDeleted = false,
        status = null,
        contractVersion = BuildConfig.CONTRACT_VERSION,
    )
}

fun EstadiaFile.toLocalDataModel(estadiaId: Long) = EstadiaFileOrm(
    id = id,
    estadiaFileUri = uriString,
    estadiaFileName = name,
    estadiaId = estadiaId,
)
