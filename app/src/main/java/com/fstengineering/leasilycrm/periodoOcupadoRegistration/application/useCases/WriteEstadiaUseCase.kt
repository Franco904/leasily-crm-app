package com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.useCases

import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.core.domain.utils.fold
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.mappers.toEntity
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.models.EstadiaCommandModel
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.repositories.PeriodoOcupadoCommandRepository

class WriteEstadiaUseCase(
    private val periodoOcupadoCommandRepository: PeriodoOcupadoCommandRepository,
) {
    suspend operator fun invoke(
        command: EstadiaCommandModel,
    ): AppResult<Unit> {
        val estadia = command.toEntity()
            .fold(onError = { return AppResult.Error(error = it) }, onSuccess = { it })

        return periodoOcupadoCommandRepository.insertOrUpdate(estadia)
    }
}
