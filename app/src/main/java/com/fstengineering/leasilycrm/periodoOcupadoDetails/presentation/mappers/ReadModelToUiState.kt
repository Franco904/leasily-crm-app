package com.fstengineering.leasilycrm.periodoOcupadoDetails.presentation.mappers

import com.fstengineering.leasilycrm.core.domain.services.ImovelOccupiedDatesService
import com.fstengineering.leasilycrm.core.domain.valueObjects.ImovelPeriodoOcupado
import com.fstengineering.leasilycrm.core.presentation.models.ClienteUiState
import com.fstengineering.leasilycrm.core.presentation.models.ImovelCalendarOccupiedDateUiState
import com.fstengineering.leasilycrm.core.presentation.models.ImovelCardUiState
import com.fstengineering.leasilycrm.core.presentation.models.MovimentacaoFinanceiraUiState
import com.fstengineering.leasilycrm.periodoOcupadoDetails.application.models.ClienteReadModel
import com.fstengineering.leasilycrm.periodoOcupadoDetails.application.models.EstadiaFileReadModel
import com.fstengineering.leasilycrm.periodoOcupadoDetails.application.models.ImovelReadModel
import com.fstengineering.leasilycrm.periodoOcupadoDetails.application.models.MovimentacaoFinanceiraReadModel
import com.fstengineering.leasilycrm.periodoOcupadoDetails.application.models.PeriodoOcupadoReadModel
import com.fstengineering.leasilycrm.periodoOcupadoDetails.presentation.models.EstadiaFileUiState
import com.fstengineering.leasilycrm.periodoOcupadoDetails.presentation.models.PeriodoOcupadoDetailsUiState
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toPersistentList
import kotlinx.collections.immutable.toPersistentMap

fun PeriodoOcupadoReadModel.toUiState(): PeriodoOcupadoDetailsUiState.Loaded =
    PeriodoOcupadoDetailsUiState.Loaded(
        id = id,
        clienteId = clienteId,
        imovel = imovel.toUiState(),
        cliente = cliente?.toUiState(),
        vehicleMake = vehicleMake,
        vehicleColor = vehicleColor,
        vehicleLicensePlate = vehicleLicensePlate,
        guests = guests,
        checkInDateTime = checkInDateTime,
        checkInHourMinute = checkInHourMinute,
        checkOutDateTime = checkOutDateTime,
        checkOutHourMinute = checkOutHourMinute,
        isAutoCheckIn = isAutoCheckIn,
        isAutoCheckOut = isAutoCheckOut,
        totalPrice = totalPrice,
        commission = commission,
        observations = observations,
        isCheckInDone = isCheckInDone,
        isCheckOutDone = isCheckOutDone,
        files = files.map { it.toUiState() }.toPersistentList(),
        transfers = movimentacoesFinanceiras.map { it.toUiState() }.toPersistentList(),
        occupiedDatesGrouped = toOccupiedDatesGrouped()
            .mapValues { (_, dates) ->
                dates.map { date ->
                    ImovelCalendarOccupiedDateUiState(
                        dayOfMonth = date.date.dayOfMonth.toString(),
                        firstHalfPeriodIndex = date.firstHalfPeriodIndex,
                        secondHalfPeriodIndex = date.secondHalfPeriodIndex,
                        periodId = date.periodId,
                    )
                }.toPersistentList()
            }
            .toPersistentMap(),
    )

fun ImovelReadModel.toUiState(): ImovelCardUiState {
    val numberText = if (number != null) ", $number" else ""

    return ImovelCardUiState(
        id = id,
        mainPictureUriString = mainPictureUriString,
        neighborhood = neighborhood,
        streetAddressAndNumber = "$streetAddress$numberText",
        type = type,
    )
}

fun ClienteReadModel.toUiState(): ClienteUiState = ClienteUiState(
    id = id,
    name = name,
    city = city,
)

fun EstadiaFileReadModel.toUiState(): EstadiaFileUiState = EstadiaFileUiState(
    uriString = uriString,
    name = name,
)

fun MovimentacaoFinanceiraReadModel.toUiState(): MovimentacaoFinanceiraUiState =
    MovimentacaoFinanceiraUiState(
        id = id,
        date = date,
        transferAmount = amount,
        transferDescription = description,
    )

private fun PeriodoOcupadoReadModel.toOccupiedDatesGrouped() =
    ImovelOccupiedDatesService.getOccupiedPeriodsGroupedByMonthYear(
        occupiedPeriods = persistentListOf(
            ImovelPeriodoOcupado(
                id = id,
                clienteId = clienteId,
                checkInDateTime = checkInDateTime,
                checkOutDateTime = checkOutDateTime,
            ),
        ),
    )
