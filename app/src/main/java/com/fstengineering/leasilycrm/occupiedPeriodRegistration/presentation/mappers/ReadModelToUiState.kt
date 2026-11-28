package com.fstengineering.leasilycrm.occupiedPeriodRegistration.presentation.mappers

import com.fstengineering.leasilycrm.core.presentation.models.ClienteUiState
import com.fstengineering.leasilycrm.core.presentation.models.ImovelCardUiState
import com.fstengineering.leasilycrm.occupiedPeriodRegistration.application.models.dtos.ImovelReadModel
import com.fstengineering.leasilycrm.occupiedPeriodRegistration.application.models.dtos.StayFileReadModel
import com.fstengineering.leasilycrm.occupiedPeriodRegistration.application.models.dtos.StayReadModel
import com.fstengineering.leasilycrm.occupiedPeriodRegistration.application.models.dtos.TenantReadModel
import com.fstengineering.leasilycrm.occupiedPeriodRegistration.application.models.dtos.UnavailablePeriodReadModel
import com.fstengineering.leasilycrm.occupiedPeriodRegistration.presentation.models.OccupiedPeriodFormUiState
import com.fstengineering.leasilycrm.occupiedPeriodRegistration.presentation.models.StayFileUiState
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toPersistentList

fun StayReadModel.toUiState(): OccupiedPeriodFormUiState.Loaded.Stay =
    OccupiedPeriodFormUiState.Loaded.Stay(
        id = id,
        createDateTime = createDateTime,
        imovel = imovel?.toUiState(),
        tenant = tenant?.toUiState(),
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

fun UnavailablePeriodReadModel.toUiState(): OccupiedPeriodFormUiState.Loaded.UnavailablePeriod =
    OccupiedPeriodFormUiState.Loaded.UnavailablePeriod(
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
        id = requireNotNull(id),
        mainPictureUriString = mainPictureUriString,
        neighborhood = neighborhood,
        streetAddressAndNumber = streetAddressAndNumber,
        type = type,
        occupiedDates = occupiedDates,
    )
}

fun TenantReadModel.toUiState(): ClienteUiState = ClienteUiState(
    id = requireNotNull(id),
    name = name,
    city = city,
)

fun StayFileReadModel.toUiState(): StayFileUiState = StayFileUiState(
    id = id,
    uriString = uriString,
    name = name,
)
