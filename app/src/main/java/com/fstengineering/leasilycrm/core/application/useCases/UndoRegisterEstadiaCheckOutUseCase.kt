package com.fstengineering.leasilycrm.core.application.useCases

import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.core.domain.utils.onError
import com.fstengineering.leasilycrm.core.infra.adapters.DatabaseAdapter
import com.fstengineering.leasilycrm.core.infra.dataSources.database.AtendimentoSharedWriteDataSource
import com.fstengineering.leasilycrm.core.infra.dataSources.database.EstadiaSharedWriteDataSource

class UndoRegisterEstadiaCheckOutUseCase(
    private val databaseAdapter: DatabaseAdapter,
    private val estadiaSharedWriteDataSource: EstadiaSharedWriteDataSource,
    private val atendimentoSharedWriteDataSource: AtendimentoSharedWriteDataSource,
) {
    suspend operator fun invoke(estadiaId: Long, clienteId: Long?): AppResult<Unit> {
        return databaseAdapter.transaction {
            estadiaSharedWriteDataSource.undoRegisterCheckOut(estadiaId)
                .onError { return@transaction AppResult.Error(error = it) }

            if (clienteId == null) return@transaction AppResult.Success(data = Unit)

            atendimentoSharedWriteDataSource.unfinish(clienteId)
        }
    }
}
