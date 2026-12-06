package com.fstengineering.leasilycrm.periodoOcupadoRegistration.infra.mappers

import com.fstengineering.leasilycrm.core.domain.valueObjects.ImovelType
import com.fstengineering.leasilycrm.core.infra.dataSources.database.entities.EstadiaFileOrm
import com.fstengineering.leasilycrm.core.infra.dataSources.database.entities.EstadiaOrm
import com.fstengineering.leasilycrm.core.infra.dataSources.database.entities.compounds.EstadiaCompound
import com.fstengineering.leasilycrm.core.infra.dataSources.database.entities.compounds.ImovelCompound
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.models.EstadiaFileReadModel
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.models.EstadiaRawReadModel
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.models.ImovelReadModel
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.models.PeriodoOcupadoReadModel
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.models.UnavailablePeriodRawReadModel
import kotlinx.collections.immutable.persistentSetOf
import kotlinx.collections.immutable.toPersistentList

fun EstadiaCompound.toEstadiaRawReadModel(): EstadiaRawReadModel {
    val files = files
        .map { it.toReadModel() }
        .toPersistentList()

    return EstadiaRawReadModel(
        id = estadia.id,
        createDateTime = estadia.createDateTime,
        imovelId = estadia.imovelId,
        clienteId = requireNotNull(estadia.clienteId),
        vehicleMake = estadia.vehicleMake,
        vehicleColor = estadia.vehicleColor,
        vehicleLicensePlate = estadia.vehicleLicensePlate,
        guests = requireNotNull(estadia.guests),
        checkInDateTime = estadia.checkInDateTime,
        checkInTime = estadia.checkInDateTime.hour to estadia.checkInDateTime.minute,
        checkOutDateTime = estadia.checkOutDateTime,
        checkOutTime = estadia.checkOutDateTime.hour to estadia.checkOutDateTime.minute,
        isAutoCheckIn = requireNotNull(estadia.isAutoCheckIn),
        isAutoCheckOut = requireNotNull(estadia.isAutoCheckOut),
        totalPrice = estadia.totalPrice,
        commission = estadia.commission,
        files = files,
        observations = estadia.observations,
    )
}

fun EstadiaCompound.toUnavailablePeriodRawReadModel() = UnavailablePeriodRawReadModel(
    id = estadia.id,
    createDateTime = estadia.createDateTime,
    imovelId = estadia.imovelId,
    checkInDateTime = estadia.checkInDateTime,
    checkOutDateTime = estadia.checkOutDateTime,
    observations = estadia.observations,
)

fun EstadiaOrm.toCheckInCheckOutReadModel() = PeriodoOcupadoReadModel(
    estadiaId = requireNotNull(id),
    checkInDateTime = checkInDateTime,
    checkOutDateTime = checkOutDateTime,
)

private fun EstadiaFileOrm.toReadModel() = EstadiaFileReadModel(
    id = id,
    uriString = estadiaFileUri,
    name = estadiaFileName,
)

fun ImovelCompound.toReadModel() = ImovelReadModel(
    id = requireNotNull(imovel.id),
    type = requireNotNull(ImovelType.fromId(imovel.typeId)),
    neighborhood = imovel.neighborhood,
    streetAddress = imovel.streetAddress,
    number = imovel.number,
    mainPictureUriString = files
        .find { picture -> picture.isMainPicture }
        ?.imovelFileUri,
    occupiedDates = persistentSetOf(),
)
