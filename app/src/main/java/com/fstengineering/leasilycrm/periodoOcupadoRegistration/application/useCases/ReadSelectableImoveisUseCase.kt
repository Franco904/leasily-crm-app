package com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.useCases

import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.core.domain.utils.fold
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.mappers.toIntervals
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.models.ImovelReadModel
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.repositories.ImovelQueryRepository
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.repositories.PeriodoOcupadoQueryRepository
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.domain.services.ImovelOccupiedDatesService
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toPersistentList

class ReadSelectableImoveisUseCase(
    private val imovelQueryRepository: ImovelQueryRepository,
    private val periodoOcupadoQueryRepository: PeriodoOcupadoQueryRepository,
) {
    suspend operator fun invoke(
        matching: String?,
        estadiaId: Long?,
    ): AppResult<ImmutableList<ImovelReadModel>> {
        val imoveis = imovelQueryRepository.getAll(matching)
            .fold(
                onError = { e -> return AppResult.Error(error = e) },
                onSuccess = { storedImovel -> storedImovel },
            )

        val imovelWithPeriodosOcupados = imoveis
            .map { imovel ->
                val periodosOcupados =
                    periodoOcupadoQueryRepository.getPeriodosOcupadosByImovelId(imovel.id)
                        .fold(
                            onError = { e -> return AppResult.Error(error = e) },
                            onSuccess = { it },
                        )

                val occupiedDates = ImovelOccupiedDatesService.getOccupiedDates(
                    periodosOcupados = periodosOcupados.toIntervals(),
                    estadiaToEditId = estadiaId,
                )

                imovel.copy(occupiedDates = occupiedDates)
            }
            .toPersistentList()

        return AppResult.Success(data = imovelWithPeriodosOcupados)
    }
}
