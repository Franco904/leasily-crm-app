package com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.useCases

import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.core.domain.utils.fold
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.models.UnavailablePeriodReadModel
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.infra.dataSources.ImovelReadDataSource
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.infra.dataSources.PeriodoOcupadoRegistrationReadDataSource

class ReadUnavailablePeriodUseCase(
    private val periodoOcupadoRegistrationReadDataSource: PeriodoOcupadoRegistrationReadDataSource,
    private val imovelReadDataSource: ImovelReadDataSource,
) {
    suspend operator fun invoke(
        unavailablePeriodId: Long?,
    ): AppResult<UnavailablePeriodReadModel> {
        val unavailablePeriodRaw = unavailablePeriodId?.let {
            periodoOcupadoRegistrationReadDataSource.getUnavailablePeriod(unavailablePeriodId)
                .fold(
                    onError = { e -> return AppResult.Error(error = e) },
                    onSuccess = { storedUnavailablePeriod -> storedUnavailablePeriod },
                )
        }

        val imovel = unavailablePeriodRaw?.let {
            imovelReadDataSource.getImovel(it.imovelId)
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
