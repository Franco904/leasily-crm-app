package com.fstengineering.leasilycrm.periodoOcupadoRegistration.presentation.mappers

import com.fstengineering.leasilycrm.core.presentation.models.ClienteUiState
import com.fstengineering.leasilycrm.core.presentation.models.ImovelCardUiState
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.models.ClienteReadModel
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.models.EstadiaFileReadModel
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.models.EstadiaReadModel
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.models.ImovelReadModel
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.models.PeriodoIndisponivelReadModel
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.presentation.models.EstadiaFileUiState
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.presentation.models.PeriodoOcupadoFormUiState
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toPersistentList

fun EstadiaReadModel.toEstadiaFormUiState(): PeriodoOcupadoFormUiState.Loaded.Estadia =
    PeriodoOcupadoFormUiState.Loaded.Estadia(
        id = id,
        createDateTime = createDateTime,
        imovel = imovel?.toImovelCardUiState(),
        cliente = cliente?.toClienteUiState(),
        vehicleMake = vehicleMake,
        vehicleColor = vehicleColor,
        vehicleLicensePlate = vehicleLicensePlate,
        guests = guests ?: 0,
        checkInDateTime = checkInDateTime,
        checkInTime = checkInDateTime?.hour to checkInDateTime?.minute,
        checkOutDateTime = checkOutDateTime,
        checkOutTime = checkOutDateTime?.hour to checkOutDateTime?.minute,
        isAutoCheckIn = isAutoCheckIn == true,
        isAutoCheckOut = isAutoCheckOut == true,
        totalPrice = totalPrice,
        commission = commission,
        files = files?.map { it.toEstadiaFileUiState() }?.toPersistentList() ?: persistentListOf(),
        observations = observations,
    )

fun PeriodoIndisponivelReadModel.toPeriodoIndisponivelFormUiState(): PeriodoOcupadoFormUiState.Loaded.PeriodoIndisponivel =
    PeriodoOcupadoFormUiState.Loaded.PeriodoIndisponivel(
        id = id,
        createDateTime = createDateTime,
        imovel = imovel.toImovelCardUiState(),
        checkInDateTime = checkInDateTime,
        checkOutDateTime = checkOutDateTime,
        observations = observations,
    )

fun ImovelReadModel.toImovelCardUiState(): ImovelCardUiState {
    val numberText = if (number != null) ", $number" else ""
    val streetAddressAndNumber = "${streetAddress}$numberText"

    return ImovelCardUiState(
        id = id,
        mainPictureUriString = mainPictureUriString,
        neighborhood = neighborhood,
        streetAddressAndNumber = streetAddressAndNumber,
        type = type,
        occupiedDates = occupiedDates,
    )
}

fun ClienteReadModel.toClienteUiState(): ClienteUiState = ClienteUiState(
    id = id,
    name = name,
    city = city,
)

fun EstadiaFileReadModel.toEstadiaFileUiState(): EstadiaFileUiState = EstadiaFileUiState(
    id = id,
    uriString = uriString,
    name = name,
)
