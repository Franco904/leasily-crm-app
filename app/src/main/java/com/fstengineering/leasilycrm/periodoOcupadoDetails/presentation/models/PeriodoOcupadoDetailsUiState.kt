package com.fstengineering.leasilycrm.periodoOcupadoDetails.presentation.models

import com.fstengineering.leasilycrm.core.domain.valueObjects.AppDateTime
import com.fstengineering.leasilycrm.core.domain.valueObjects.AppDecimal
import com.fstengineering.leasilycrm.core.domain.valueObjects.AppYearMonth
import com.fstengineering.leasilycrm.core.presentation.models.ClienteUiState
import com.fstengineering.leasilycrm.core.presentation.models.ImovelCalendarOccupiedDateUiState
import com.fstengineering.leasilycrm.core.presentation.models.ImovelCardUiState
import com.fstengineering.leasilycrm.core.presentation.models.MovimentacaoFinanceiraUiState
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableMap

sealed interface PeriodoOcupadoDetailsUiState {
    data object Loading : PeriodoOcupadoDetailsUiState

    data class Loaded(
        val id: Long,
        val clienteId: Long?,
        val imovel: ImovelCardUiState,
        val cliente: ClienteUiState?,
        val vehicleMake: String?,
        val vehicleColor: String?,
        val vehicleLicensePlate: String?,
        val guests: Int?,
        val checkInDateTime: AppDateTime,
        val checkInHourMinute: Pair<Int, Int>,
        val checkOutDateTime: AppDateTime,
        val checkOutHourMinute: Pair<Int, Int>,
        val isAutoCheckIn: Boolean,
        val isAutoCheckOut: Boolean,
        val totalPrice: AppDecimal?,
        val comissao: AppDecimal?,
        val observations: String?,
        val isCheckInDone: Boolean,
        val isCheckOutDone: Boolean,
        val files: ImmutableList<EstadiaFileUiState>,
        val movimentacoesFinanceiras: ImmutableList<MovimentacaoFinanceiraUiState>,
        val occupiedDatesGrouped: ImmutableMap<AppYearMonth, ImmutableList<ImovelCalendarOccupiedDateUiState>>,
        val cameFromImovel: Boolean,
        val cameFromCliente: Boolean,
    ) : PeriodoOcupadoDetailsUiState {
        val isPeriodoIndisponivel get() = clienteId == null
    }
}
