package com.fstengineering.leasilycrm.core.presentation.models

import com.fstengineering.leasilycrm.R

enum class PeriodoOcupadoFilterType(
    val label: Int,
) {
    UpcomingCheckIn(R.string.periodos_ocupados_upcoming_check_in_filter_text),
    UpcomingCheckOut(R.string.periodos_ocupados_upcoming_check_out_filter_text),
    Finished(R.string.periodos_ocupados_finished_filter_text),
    PeriodoIndisponivel(R.string.periodos_ocupados_periodo_indisponivel_filter_text),
    All(R.string.periodos_ocupados_all_filter_text),
}
