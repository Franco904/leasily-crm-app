package com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.useCases

import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.core.domain.utils.fold
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.mappers.toEntity
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.models.UnavailablePeriodCommandModel
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.infra.dataSources.UnavailablePeriodWriteDataSource

class WriteUnavailablePeriodUseCase(
    private val unavailablePeriodWriteDataSource: UnavailablePeriodWriteDataSource,
) {
    suspend operator fun invoke(
        command: UnavailablePeriodCommandModel,
    ): AppResult<Unit> {
        val unavailablePeriod = command.toEntity()
            .fold(onError = { return AppResult.Error(error = it) }, onSuccess = { it })

        return unavailablePeriodWriteDataSource.save(unavailablePeriod)
    }
}
