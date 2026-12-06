package com.fstengineering.leasilycrm.periodoOcupadoRegistration.infra.mappers

import com.fstengineering.leasilycrm.core.domain.valueObjects.ImovelType
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.models.ClienteReadModel
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.models.EstadiaFileReadModel
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.models.EstadiaReadModel
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.models.ImovelReadModel
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.models.PeriodoIndisponivelReadModel
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.models.PeriodoOcupadoReadModel
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.infra.projections.ClienteProjection
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.infra.projections.EstadiaFileProjection
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.infra.projections.EstadiaRegistrationProjection
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.infra.projections.ImovelProjection
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.infra.projections.PeriodoIndisponivelRegistrationProjection
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.infra.projections.PeriodoOcupadoImovelProjection
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.infra.projections.PeriodoOcupadoProjection
import kotlinx.collections.immutable.persistentSetOf
import kotlinx.collections.immutable.toPersistentList

/** Falha quando o Imóvel ou o Cliente da Estadia não existe ou foi excluído. */
fun EstadiaRegistrationProjection.toReadModel(): EstadiaReadModel {
    val storedImovel = requireNotNull(imovel?.takeUnless { it.isDeleted })
    val storedCliente = requireNotNull(cliente?.takeUnless { it.isDeleted })

    return EstadiaReadModel(
        id = estadia.id,
        createDateTime = estadia.createDateTime,
        imovel = storedImovel.toReadModel(),
        cliente = ClienteReadModel(
            id = storedCliente.id,
            name = storedCliente.name,
            city = storedCliente.city,
        ),
        vehicleMake = estadia.vehicleMake,
        vehicleColor = estadia.vehicleColor,
        vehicleLicensePlate = estadia.vehicleLicensePlate,
        guests = requireNotNull(estadia.guests),
        checkInDateTime = estadia.checkInDateTime,
        checkOutDateTime = estadia.checkOutDateTime,
        isAutoCheckIn = requireNotNull(estadia.isAutoCheckIn),
        isAutoCheckOut = requireNotNull(estadia.isAutoCheckOut),
        totalPrice = estadia.totalPrice,
        commission = estadia.commission,
        files = files.map { it.toReadModel() }.toPersistentList(),
        observations = estadia.observations,
    )
}

/** Falha quando o Imóvel do Período indisponível não existe ou foi excluído. */
fun PeriodoIndisponivelRegistrationProjection.toReadModel(): PeriodoIndisponivelReadModel {
    val storedImovel = requireNotNull(imovel?.takeUnless { it.isDeleted })

    return PeriodoIndisponivelReadModel(
        id = requireNotNull(periodoIndisponivel.id),
        createDateTime = periodoIndisponivel.createDateTime,
        imovel = storedImovel.toReadModel(),
        checkInDateTime = periodoIndisponivel.checkInDateTime,
        checkOutDateTime = periodoIndisponivel.checkOutDateTime,
        observations = periodoIndisponivel.observations,
    )
}

fun ImovelProjection.toReadModel() = ImovelReadModel(
    id = id,
    type = requireNotNull(ImovelType.fromId(typeId)),
    neighborhood = neighborhood,
    streetAddress = streetAddress,
    number = number,
    mainPictureUriString = mainPictureUriString,
    occupiedDates = persistentSetOf(),
)

fun PeriodoOcupadoProjection.toReadModel() = PeriodoOcupadoReadModel(
    estadiaId = estadiaId,
    checkInDateTime = checkInDateTime,
    checkOutDateTime = checkOutDateTime,
)

private fun PeriodoOcupadoImovelProjection.toReadModel() = ImovelReadModel(
    id = id,
    type = requireNotNull(ImovelType.fromId(typeId)),
    neighborhood = neighborhood,
    streetAddress = streetAddress,
    number = number,
    mainPictureUriString = files.find { it.isMainPicture }?.uriString,
    occupiedDates = persistentSetOf(),
)

private fun EstadiaFileProjection.toReadModel() = EstadiaFileReadModel(
    id = id,
    uriString = uriString,
    name = name,
)

fun ClienteProjection.toReadModel() = ClienteReadModel(id = id, name = name, city = city)
