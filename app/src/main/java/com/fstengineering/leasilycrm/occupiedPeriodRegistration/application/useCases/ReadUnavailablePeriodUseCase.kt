package com.fstengineering.leasilycrm.occupiedPeriodRegistration.application.useCases

import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.core.domain.utils.fold
import com.fstengineering.leasilycrm.occupiedPeriodRegistration.application.models.UnavailablePeriodReadModel
import com.fstengineering.leasilycrm.occupiedPeriodRegistration.application.repositories.ImovelQueryRepository
import com.fstengineering.leasilycrm.occupiedPeriodRegistration.application.repositories.OccupiedPeriodQueryRepository

class ReadUnavailablePeriodUseCase(
    private val occupiedPeriodQueryRepository: OccupiedPeriodQueryRepository,
    private val imovelQueryRepository: ImovelQueryRepository,
) {
    suspend operator fun invoke(
        unavailablePeriodId: Long?,
    ): AppResult<UnavailablePeriodReadModel> {
        val unavailablePeriodRaw = unavailablePeriodId?.let {
            occupiedPeriodQueryRepository.getUnavailablePeriodById(unavailablePeriodId)
                .fold(
                    onError = { e -> return AppResult.Error(error = e) },
                    onSuccess = { storedUnavailablePeriod -> storedUnavailablePeriod },
                )
        }

        val imovel = unavailablePeriodRaw?.let {
            imovelQueryRepository.getById(it.imovelId)
                .fold(
                    onError = { e -> return AppResult.Error(error = e) },
                    onSuccess = { storedImovel -> storedImovel },
                )
        }

        val updatedReadModel = UnavailablePeriodReadModel.create(
            unavailablePeriodRaw = unavailablePeriodRaw,
            imovel = imovel,
        )

        return AppResult.Success(data = updatedReadModel)
    }
}
