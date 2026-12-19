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

fun PeriodoOcupadoReadModel.toPeriodoOcupadoDetailsUiState(
    cameFromImovel: Boolean,
    cameFromCliente: Boolean,
): PeriodoOcupadoDetailsUiState.Loaded =
    PeriodoOcupadoDetailsUiState.Loaded(
        id = id,
        clienteId = clienteId,
        imovel = imovel.toImovelCardUiState(),
        cliente = cliente?.toClienteUiState(),
        vehicleMake = vehicleMake?.ifBlank { null },
        vehicleColor = vehicleColor?.ifBlank { null },
        vehicleLicensePlate = vehicleLicensePlate?.ifBlank { null },
        guests = guests,
        checkInDateTime = checkInDateTime,
        checkInHourMinute = checkInHourMinute,
        checkOutDateTime = checkOutDateTime,
        checkOutHourMinute = checkOutHourMinute,
        isAutoCheckIn = isAutoCheckIn,
        isAutoCheckOut = isAutoCheckOut,
        totalPrice = totalPrice,
        comissao = comissao,
        observations = observations?.ifBlank { null },
        isCheckInDone = isCheckInDone,
        isCheckOutDone = isCheckOutDone,
        files = files.map { it.toEstadiaFileUiState() }.toPersistentList(),
        movimentacoesFinanceiras = movimentacoesFinanceiras
            .map { it.toMovimentacaoFinanceiraUiState() }
            .toPersistentList(),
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
        cameFromImovel = cameFromImovel,
        cameFromCliente = cameFromCliente,
    )

fun ImovelReadModel.toImovelCardUiState(): ImovelCardUiState {
    val numberText = if (number != null) ", $number" else ""

    return ImovelCardUiState(
        id = id,
        mainPictureUriString = mainPictureUriString,
        neighborhood = neighborhood,
        streetAddressAndNumber = "$streetAddress$numberText",
        type = type,
    )
}

fun ClienteReadModel.toClienteUiState(): ClienteUiState = ClienteUiState(
    id = id,
    name = name,
    city = city,
)

fun EstadiaFileReadModel.toEstadiaFileUiState(): EstadiaFileUiState = EstadiaFileUiState(
    uriString = uriString,
    name = name,
)

fun MovimentacaoFinanceiraReadModel.toMovimentacaoFinanceiraUiState(): MovimentacaoFinanceiraUiState =
    MovimentacaoFinanceiraUiState(
        id = id,
        date = date,
        transferAmount = amount,
        transferDescription = description,
    )

private fun PeriodoOcupadoReadModel.toOccupiedDatesGrouped() =
    ImovelOccupiedDatesService.getPeriodosOcupadosGroupedByMonthYear(
        periodosOcupados = persistentListOf(
            ImovelPeriodoOcupado(
                id = id,
                clienteId = clienteId,
                checkInDateTime = checkInDateTime,
                checkOutDateTime = checkOutDateTime,
            ),
        ),
    )
