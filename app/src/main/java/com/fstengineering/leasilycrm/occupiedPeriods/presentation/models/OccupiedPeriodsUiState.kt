package com.fstengineering.leasilycrm.occupiedPeriods.presentation.models

import kotlinx.collections.immutable.ImmutableList

sealed interface OccupiedPeriodsUiState {
    data object Loading : OccupiedPeriodsUiState
    data class Loaded(
        val periodosOcupados: ImmutableList<PeriodoOcupadoListItemUiState>,
    ) : OccupiedPeriodsUiState
}
