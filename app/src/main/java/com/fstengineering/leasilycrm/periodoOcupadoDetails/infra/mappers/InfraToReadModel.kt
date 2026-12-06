package com.fstengineering.leasilycrm.periodoOcupadoDetails.infra.mappers

import com.fstengineering.leasilycrm.core.domain.valueObjects.ImovelType
import com.fstengineering.leasilycrm.core.domain.valueObjects.StatusEstadia
import com.fstengineering.leasilycrm.periodoOcupadoDetails.application.models.ClienteReadModel
import com.fstengineering.leasilycrm.periodoOcupadoDetails.application.models.EstadiaFileReadModel
import com.fstengineering.leasilycrm.periodoOcupadoDetails.application.models.ImovelReadModel
import com.fstengineering.leasilycrm.periodoOcupadoDetails.application.models.MovimentacaoFinanceiraReadModel
import com.fstengineering.leasilycrm.periodoOcupadoDetails.application.models.PeriodoOcupadoReadModel
import com.fstengineering.leasilycrm.periodoOcupadoDetails.infra.projections.ClienteProjection
import com.fstengineering.leasilycrm.periodoOcupadoDetails.infra.projections.EstadiaFileProjection
import com.fstengineering.leasilycrm.periodoOcupadoDetails.infra.projections.ImovelProjection
import com.fstengineering.leasilycrm.periodoOcupadoDetails.infra.projections.MovimentacaoFinanceiraProjection
import com.fstengineering.leasilycrm.periodoOcupadoDetails.infra.projections.PeriodoOcupadoDetailsProjection
import kotlinx.collections.immutable.toPersistentList

fun PeriodoOcupadoDetailsProjection.toReadModel(): PeriodoOcupadoReadModel {
    val statusId = status ?: StatusEstadia.Upcoming.id

    return PeriodoOcupadoReadModel(
        id = id,
        clienteId = clienteId,
        imovel = requireNotNull(imovel?.takeUnless { it.isDeleted }).toReadModel(),
        cliente = clienteId?.let {
            requireNotNull(cliente?.takeUnless { it.isDeleted }).toReadModel()
        },
        vehicleMake = vehicleMake,
        vehicleColor = vehicleColor,
        vehicleLicensePlate = vehicleLicensePlate,
        guests = guests,
        checkInDateTime = checkInDateTime,
        checkInHourMinute = checkInDateTime.hour to checkInDateTime.minute,
        checkOutDateTime = checkOutDateTime,
        checkOutHourMinute = checkOutDateTime.hour to checkOutDateTime.minute,
        isAutoCheckIn = isAutoCheckIn ?: false,
        isAutoCheckOut = isAutoCheckOut ?: false,
        totalPrice = totalPrice,
        commission = commission,
        observations = observations,
        isCheckInDone = statusId >= StatusEstadia.CheckInDone.id,
        isCheckOutDone = statusId >= StatusEstadia.CheckOutDone.id,
        files = files.map { it.toReadModel() }.toPersistentList(),
        movimentacoesFinanceiras = movimentacoesFinanceiras
            .map { it.toReadModel() }
            .toPersistentList(),
    )
}

private fun ImovelProjection.toReadModel() = ImovelReadModel(
    id = id,
    mainPictureUriString = files.find { it.isMainPicture }?.uriString,
    neighborhood = neighborhood,
    streetAddress = streetAddress,
    number = number,
    type = requireNotNull(ImovelType.fromId(typeId)),
)

private fun ClienteProjection.toReadModel() = ClienteReadModel(
    id = id,
    name = name,
    city = city,
)

private fun EstadiaFileProjection.toReadModel() = EstadiaFileReadModel(
    uriString = uriString,
    name = name,
)

private fun MovimentacaoFinanceiraProjection.toReadModel() = MovimentacaoFinanceiraReadModel(
    id = id,
    date = date,
    amount = amount,
    description = description,
)
