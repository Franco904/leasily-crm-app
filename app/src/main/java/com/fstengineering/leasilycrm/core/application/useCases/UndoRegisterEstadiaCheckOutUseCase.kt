package com.fstengineering.leasilycrm.core.application.useCases

import com.fstengineering.leasilycrm.core.application.repositories.PeriodoOcupadoSharedCommandRepository
import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.core.domain.utils.onError
import com.fstengineering.leasilycrm.core.infra.dataSources.database.AtendimentoSharedWriteDataSource

class UndoRegisterEstadiaCheckOutUseCase(
    private val periodoOcupadoSharedCommandRepository: PeriodoOcupadoSharedCommandRepository,
    private val atendimentoSharedWriteDataSource: AtendimentoSharedWriteDataSource,
) {
    suspend operator fun invoke(estadiaId: Long, clienteId: Long?): AppResult<Unit> {
        periodoOcupadoSharedCommandRepository.undoRegisterCheckOut(estadiaId)
            .onError { return AppResult.Error(error = it) }

        if (clienteId != null) {
            atendimentoSharedWriteDataSource.unfinish(clienteId)
                .onError { return AppResult.Error(error = it) }
        }

        return AppResult.Success(data = Unit)
    }
}
