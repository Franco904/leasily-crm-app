package com.fstengineering.leasilycrm.imovelDashboard.presentation.models

import com.fstengineering.leasilycrm.core.presentation.models.ImovelCalendarOccupiedDateUiState

data class ImovelOccupiedDateUiState(
    val dayOfMonth: String,
    val firstHalfPeriodIndex: Int?,
    val secondHalfPeriodIndex: Int?,
    val periodId: Long,
    val clienteName: String?,
) {
    val isPeriodoIndisponivel = clienteName == null

    fun toCalendarState() = ImovelCalendarOccupiedDateUiState(
        dayOfMonth = dayOfMonth,
        firstHalfPeriodIndex = firstHalfPeriodIndex,
        secondHalfPeriodIndex = secondHalfPeriodIndex,
        periodId = periodId,
    )
}
