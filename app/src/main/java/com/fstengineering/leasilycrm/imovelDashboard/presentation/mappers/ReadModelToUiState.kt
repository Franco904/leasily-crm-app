package com.fstengineering.leasilycrm.imovelDashboard.presentation.mappers

import com.fstengineering.leasilycrm.core.presentation.models.ImovelPictureUiState
import com.fstengineering.leasilycrm.core.presentation.models.ProprietarioUiState
import com.fstengineering.leasilycrm.imovelDashboard.application.models.ImovelOccupiedDateReadModel
import com.fstengineering.leasilycrm.imovelDashboard.application.models.ImovelReadModel
import com.fstengineering.leasilycrm.imovelDashboard.application.models.ProprietarioReadModel
import com.fstengineering.leasilycrm.imovelDashboard.presentation.models.ImovelAddressUiState
import com.fstengineering.leasilycrm.imovelDashboard.presentation.models.ImovelOccupiedDateUiState
import com.fstengineering.leasilycrm.imovelDashboard.presentation.models.ImovelUiState
import kotlinx.collections.immutable.toPersistentList

fun ImovelReadModel.toUiState(): ImovelUiState.Loaded {
    val (currentYearMonth, periodosOcupados) = currentMonthPeriodosOcupados

    return ImovelUiState.Loaded(
        id = id,
        mainPicture = mainPictureUriString?.let {
            ImovelPictureUiState(uriString = it, isMainPicture = true)
        },
        type = type,
        address = ImovelAddressUiState(
            neighborhood = neighborhood,
            streetAddress = streetAddress,
            number = number,
        ),
        proprietario = proprietario?.toUiState(),
        currentMonthPeriodosOcupados = currentYearMonth to periodosOcupados
            .map { it.toUiState() }
            .toPersistentList(),
    )
}

private fun ImovelOccupiedDateReadModel.toUiState() = ImovelOccupiedDateUiState(
    dayOfMonth = date.dayOfMonth.toString(),
    firstHalfPeriodIndex = firstHalfPeriodIndex,
    secondHalfPeriodIndex = secondHalfPeriodIndex,
    periodId = periodId,
    clienteName = clienteName,
)

private fun ProprietarioReadModel.toUiState() = ProprietarioUiState(
    id = id,
    name = name,
)
