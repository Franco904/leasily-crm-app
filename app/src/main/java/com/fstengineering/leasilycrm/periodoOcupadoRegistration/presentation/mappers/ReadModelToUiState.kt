package com.fstengineering.leasilycrm.periodoOcupadoRegistration.presentation.mappers

import com.fstengineering.leasilycrm.core.presentation.models.ClienteUiState
import com.fstengineering.leasilycrm.core.presentation.models.ImovelCardUiState
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.models.ClienteReadModel
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.models.EstadiaFileReadModel
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.models.EstadiaReadModel
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.models.ImovelReadModel
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.models.UnavailablePeriodReadModel
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.presentation.models.EstadiaFileUiState
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.presentation.models.PeriodoOcupadoFormUiState
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toPersistentList

fun EstadiaReadModel.toUiState(): PeriodoOcupadoFormUiState.Loaded.Estadia =
    PeriodoOcupadoFormUiState.Loaded.Estadia(
        id = id,
        createDateTime = createDateTime,
        imovel = imovel?.toUiState(),
        cliente = cliente?.toUiState(),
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
        files = files?.map { it.toUiState() }?.toPersistentList() ?: persistentListOf(),
        observations = observations,
    )

fun UnavailablePeriodReadModel.toUiState(): PeriodoOcupadoFormUiState.Loaded.UnavailablePeriod =
    PeriodoOcupadoFormUiState.Loaded.UnavailablePeriod(
        id = id,
        createDateTime = createDateTime,
        imovel = imovel?.toUiState(),
        checkInDateTime = checkInDateTime,
        checkOutDateTime = checkOutDateTime,
        observations = observations,
    )

fun ImovelReadModel.toUiState(): ImovelCardUiState {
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

fun ClienteReadModel.toUiState(): ClienteUiState = ClienteUiState(
    id = id,
    name = name,
    city = city,
)

fun EstadiaFileReadModel.toUiState(): EstadiaFileUiState = EstadiaFileUiState(
    id = id,
    uriString = uriString,
    name = name,
)
