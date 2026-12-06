package com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.useCases

import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.core.domain.utils.fold
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.mappers.toPeriodoOcupadoIntervals
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.models.ImovelReadModel
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.domain.services.ImovelOccupiedDatesService
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.infra.dataSources.ImovelReadDataSource
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.infra.dataSources.PeriodoOcupadoRegistrationReadDataSource
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toPersistentList

class ReadSelectableImoveisUseCase(
    private val imovelReadDataSource: ImovelReadDataSource,
    private val periodoOcupadoRegistrationReadDataSource: PeriodoOcupadoRegistrationReadDataSource,
) {
    suspend operator fun invoke(
        matching: String?,
        estadiaId: Long?,
    ): AppResult<ImmutableList<ImovelReadModel>> {
        val imoveis = imovelReadDataSource.getImoveis(matching)
            .fold(
                onError = { e -> return AppResult.Error(error = e) },
                onSuccess = { storedImoveis -> storedImoveis },
            )

        val imoveisWithOccupiedDates = imoveis
            .map { imovel ->
                val periodosOcupados = periodoOcupadoRegistrationReadDataSource
                    .getPeriodosOcupados(imovel.id)
                    .fold(
                        onError = { e -> return AppResult.Error(error = e) },
                        onSuccess = { storedPeriodosOcupados -> storedPeriodosOcupados },
                    )

                val occupiedDates = ImovelOccupiedDatesService.getOccupiedDates(
                    periodosOcupados = periodosOcupados.toPeriodoOcupadoIntervals(),
                    periodoOcupadoToEditId = estadiaId,
                )

                imovel.copy(occupiedDates = occupiedDates)
            }
            .toPersistentList()

        return AppResult.Success(data = imoveisWithOccupiedDates)
    }
}
