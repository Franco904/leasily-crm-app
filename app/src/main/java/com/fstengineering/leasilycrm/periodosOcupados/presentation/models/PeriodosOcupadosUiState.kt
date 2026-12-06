package com.fstengineering.leasilycrm.periodosOcupados.presentation.models

import kotlinx.collections.immutable.ImmutableList

sealed interface PeriodosOcupadosUiState {
    data object Loading : PeriodosOcupadosUiState
    data class Loaded(
        val periodosOcupados: ImmutableList<PeriodoOcupadoListItemUiState>,
    ) : PeriodosOcupadosUiState
}
