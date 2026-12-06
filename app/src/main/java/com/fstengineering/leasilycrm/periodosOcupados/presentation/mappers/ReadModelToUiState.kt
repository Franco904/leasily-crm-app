package com.fstengineering.leasilycrm.periodosOcupados.presentation.mappers

import com.fstengineering.leasilycrm.periodosOcupados.application.models.PeriodoOcupadoListReadModel
import com.fstengineering.leasilycrm.periodosOcupados.presentation.models.PeriodoOcupadoListItemUiState

fun PeriodoOcupadoListReadModel.toPeriodoOcupadoListItemUiState(): PeriodoOcupadoListItemUiState =
    PeriodoOcupadoListItemUiState(
        id = id,
        clienteId = clienteId,
        clienteName = clienteName,
        imovelType = imovelType,
        imovelNeighborhood = imovelNeighborhood,
        checkInDateTime = checkInDateTime,
        checkInHourMinute = checkInHourMinute,
        checkOutDateTime = checkOutDateTime,
        checkOutHourMinute = checkOutHourMinute,
        isAutoCheckIn = isAutoCheckIn,
        isAutoCheckOut = isAutoCheckOut,
        isCheckInDone = isCheckInDone,
        isCheckOutDone = isCheckOutDone,
        isPeriodoIndisponivel = isPeriodoIndisponivel,
    )
