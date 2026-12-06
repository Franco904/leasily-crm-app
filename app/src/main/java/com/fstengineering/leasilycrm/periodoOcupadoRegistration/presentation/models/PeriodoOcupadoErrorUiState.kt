package com.fstengineering.leasilycrm.periodoOcupadoRegistration.presentation.models

import kotlinx.collections.immutable.PersistentMap
import kotlinx.collections.immutable.toPersistentMap

data class PeriodoOcupadoErrorUiState(
    val errors: PersistentMap<PeriodoOcupadoField, Int?> = PeriodoOcupadoField.entries
        .associateWith { null }
        .toPersistentMap(),
)
