package com.fstengineering.leasilycrm.periodoOcupadoRegistration.presentation.models

import kotlinx.collections.immutable.PersistentMap
import kotlinx.collections.immutable.toPersistentMap

data class MovimentacaoFinanceiraErrorUiState(
    val errors: PersistentMap<MovimentacaoFinanceiraField, Int?> = MovimentacaoFinanceiraField.entries
        .associateWith { null }
        .toPersistentMap(),
)
