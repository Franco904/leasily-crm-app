package com.fstengineering.leasilycrm.periodoOcupadoRegistration.presentation.mappers

import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.domain.entities.UnavailablePeriod
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.presentation.models.PeriodoOcupadoFormUiState

fun PeriodoOcupadoFormUiState.Loaded.UnavailablePeriod.toUnavailablePeriod():
    AppResult<UnavailablePeriod> = UnavailablePeriod.parse(
    id = id,
    createDateTime = createDateTime,
    imovelId = imovel?.id,
    checkInDateTime = checkInDateTime,
    checkOutDateTime = checkOutDateTime,
    observations = observations,
)
