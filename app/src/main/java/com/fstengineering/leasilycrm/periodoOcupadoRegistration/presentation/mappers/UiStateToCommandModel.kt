package com.fstengineering.leasilycrm.periodoOcupadoRegistration.presentation.mappers

import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.models.UnavailablePeriodCommandModel
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.presentation.models.PeriodoOcupadoFormUiState

fun PeriodoOcupadoFormUiState.Loaded.UnavailablePeriod.toCommandModel():
    UnavailablePeriodCommandModel =
    UnavailablePeriodCommandModel(
        id = id,
        createDateTime = createDateTime,
        imovelId = imovel?.id,
        checkInDateTime = checkInDateTime,
        checkOutDateTime = checkOutDateTime,
        observations = observations,
    )
