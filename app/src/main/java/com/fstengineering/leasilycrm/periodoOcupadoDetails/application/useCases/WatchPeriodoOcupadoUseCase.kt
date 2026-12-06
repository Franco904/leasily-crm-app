package com.fstengineering.leasilycrm.periodoOcupadoDetails.application.useCases

import com.fstengineering.leasilycrm.core.domain.services.ImovelOccupiedDatesService
import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.core.domain.utils.fold
import com.fstengineering.leasilycrm.core.domain.valueObjects.ImovelPeriodoOcupado
import com.fstengineering.leasilycrm.periodoOcupadoDetails.application.models.PeriodoOcupadoReadModel
import com.fstengineering.leasilycrm.periodoOcupadoDetails.application.repositories.ClienteQueryRepository
import com.fstengineering.leasilycrm.periodoOcupadoDetails.application.repositories.ImovelQueryRepository
import com.fstengineering.leasilycrm.periodoOcupadoDetails.application.repositories.PeriodoOcupadoQueryRepository
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class WatchPeriodoOcupadoUseCase(
    private val periodoOcupadoQueryRepository: PeriodoOcupadoQueryRepository,
    private val imovelQueryRepository: ImovelQueryRepository,
    private val clienteQueryRepository: ClienteQueryRepository,
) {
    suspend operator fun invoke(
        periodId: Long,
    ): Flow<AppResult<PeriodoOcupadoReadModel?>> {
        return periodoOcupadoQueryRepository.watchById(periodId).map outer@{ periodResult ->
            val raw = periodResult.fold(
                onError = { e -> return@outer AppResult.Error(error = e) },
                onSuccess = { it },
            ) ?: return@outer AppResult.Success(data = null)

            val imovel = imovelQueryRepository.getById(raw.imovelId)
                .fold(
                    onError = { e -> return@outer AppResult.Error(error = e) },
                    onSuccess = { it },
                )

            val cliente = raw.clienteId?.let {
                clienteQueryRepository.getById(it)
                    .fold(
                        onError = { e -> return@outer AppResult.Error(error = e) },
                        onSuccess = { cliente -> cliente },
                    )
            }

            val occupiedDatesGrouped =
                ImovelOccupiedDatesService.getOccupiedPeriodsGroupedByMonthYear(
                    occupiedPeriods = persistentListOf(
                        ImovelPeriodoOcupado(
                            id = raw.id,
                            clienteId = raw.clienteId,
                            checkInDateTime = raw.checkInDateTime,
                            checkOutDateTime = raw.checkOutDateTime,
                        ),
                    ),
                )

            val readModel = PeriodoOcupadoReadModel.create(
                raw = raw,
                imovel = imovel,
                cliente = cliente,
                occupiedDatesGrouped = occupiedDatesGrouped,
            )

            AppResult.Success(data = readModel)
        }
    }
}
