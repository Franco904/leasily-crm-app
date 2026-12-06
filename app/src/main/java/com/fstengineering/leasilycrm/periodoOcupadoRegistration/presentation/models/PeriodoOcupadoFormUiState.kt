package com.fstengineering.leasilycrm.periodoOcupadoRegistration.presentation.models

import com.fstengineering.leasilycrm.core.domain.valueObjects.AppDateTime
import com.fstengineering.leasilycrm.core.domain.valueObjects.AppDecimal
import com.fstengineering.leasilycrm.core.presentation.models.ClienteUiState
import com.fstengineering.leasilycrm.core.presentation.models.ImovelCardUiState
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toPersistentList

sealed interface PeriodoOcupadoFormUiState {
    data object Loading : PeriodoOcupadoFormUiState

    sealed interface Loaded : PeriodoOcupadoFormUiState {
        val id: Long?
        val createDateTime: AppDateTime?
        val imovel: ImovelCardUiState?
        val checkInDateTime: AppDateTime?
        val checkOutDateTime: AppDateTime?
        val observations: String?

        val isAnyFormFieldInitialized: Boolean

        data class Estadia(
            override val id: Long?,
            override val createDateTime: AppDateTime?,
            override val imovel: ImovelCardUiState?,
            val cliente: ClienteUiState?,
            val vehicleMake: String?,
            val vehicleColor: String?,
            val vehicleLicensePlate: String?,
            val guests: Int,
            override val checkInDateTime: AppDateTime?,
            val checkInTime: Pair<Int?, Int?>,
            override val checkOutDateTime: AppDateTime?,
            val checkOutTime: Pair<Int?, Int?>,
            val isAutoCheckIn: Boolean,
            val isAutoCheckOut: Boolean,
            val totalPrice: AppDecimal?,
            val commission: AppDecimal?,
            val files: ImmutableList<EstadiaFileUiState>,
            override val observations: String?,
        ) : Loaded {
            override val isAnyFormFieldInitialized = imovel != null ||
                cliente != null ||
                vehicleMake != null ||
                vehicleColor != null ||
                vehicleLicensePlate != null ||
                checkInDateTime != null ||
                checkInTime.first != null ||
                checkInTime.second != null ||
                checkOutDateTime != null ||
                checkOutTime.first != null ||
                checkOutTime.second != null ||
                isAutoCheckIn ||
                isAutoCheckOut ||
                totalPrice != null ||
                commission != null ||
                files.isNotEmpty() ||
                observations != null

            fun addFile(newFile: EstadiaFileUiState) = copy(
                files = (files + newFile).toPersistentList(),
            )
        }

        data class PeriodoIndisponivel(
            override val id: Long?,
            override val createDateTime: AppDateTime?,
            override val imovel: ImovelCardUiState?,
            override val checkInDateTime: AppDateTime?,
            override val checkOutDateTime: AppDateTime?,
            override val observations: String?,
        ) : Loaded {
            override val isAnyFormFieldInitialized = imovel != null ||
                checkInDateTime != null ||
                checkOutDateTime != null ||
                observations != null

            companion object {
                fun empty(): PeriodoIndisponivel = PeriodoIndisponivel(
                    id = null,
                    createDateTime = null,
                    imovel = null,
                    checkInDateTime = null,
                    checkOutDateTime = null,
                    observations = null,
                )
            }
        }
    }
}
