package com.fstengineering.leasilycrm.periodoOcupadoDetails.infra.mappers

import com.fstengineering.leasilycrm.core.domain.valueObjects.ImovelType
import com.fstengineering.leasilycrm.core.infra.dataSources.database.entities.EstadiaFileOrm
import com.fstengineering.leasilycrm.core.infra.dataSources.database.entities.compounds.EstadiaCompound
import com.fstengineering.leasilycrm.core.infra.dataSources.database.entities.compounds.ImovelCompound
import com.fstengineering.leasilycrm.periodoOcupadoDetails.application.models.EstadiaFileReadModel
import com.fstengineering.leasilycrm.periodoOcupadoDetails.application.models.ImovelReadModel
import com.fstengineering.leasilycrm.periodoOcupadoDetails.application.models.PeriodoOcupadoRawReadModel
import kotlinx.collections.immutable.toPersistentList

fun EstadiaCompound.toRawReadModel(): PeriodoOcupadoRawReadModel {
    val files = files
        .map { it.toReadModel() }
        .toPersistentList()

    return PeriodoOcupadoRawReadModel(
        id = requireNotNull(estadia.id),
        imovelId = estadia.imovelId,
        clienteId = estadia.clienteId,
        vehicleMake = estadia.vehicleMake,
        vehicleColor = estadia.vehicleColor,
        vehicleLicensePlate = estadia.vehicleLicensePlate,
        guests = estadia.guests,
        checkInDateTime = estadia.checkInDateTime,
        checkInHourMinute = estadia.checkInDateTime.hour to estadia.checkInDateTime.minute,
        checkOutDateTime = estadia.checkOutDateTime,
        checkOutHourMinute = estadia.checkOutDateTime.hour to estadia.checkOutDateTime.minute,
        isAutoCheckIn = estadia.isAutoCheckIn,
        isAutoCheckOut = estadia.isAutoCheckOut,
        totalPrice = estadia.totalPrice,
        commission = estadia.commission,
        observations = estadia.observations,
        isCheckInDone = estadia.status == 1 || estadia.status == 2,
        isCheckOutDone = estadia.status == 2,
        files = files,
    )
}

fun ImovelCompound.toReadModel() = ImovelReadModel(
    id = requireNotNull(imovel.id),
    mainPictureUriString = files
        .find { it.isMainPicture }
        ?.imovelFileUri,
    neighborhood = imovel.neighborhood,
    streetAddress = imovel.streetAddress,
    number = imovel.number,
    type = requireNotNull(ImovelType.fromId(imovel.typeId)),
)

private fun EstadiaFileOrm.toReadModel() = EstadiaFileReadModel(
    uriString = estadiaFileUri,
    name = estadiaFileName,
)
