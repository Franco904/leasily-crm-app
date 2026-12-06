package com.fstengineering.leasilycrm.core.infra.dataSources.database

import androidx.room.Dao
import androidx.room.Query
import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.core.domain.valueObjects.StatusEstadia
import com.fstengineering.leasilycrm.core.infra.utils.onDatabase

/**
 * Escrita de Estadia usada por mais de um contexto delimitado: pelos detalhes e pela listagem de
 * Períodos Ocupados, para excluir a Estadia e registrar ou desfazer o check-in e o check-out.
 */
@Dao
abstract class EstadiaSharedWriteDataSource {
    /** Exclui a Estadia ou o Período indisponível. */
    suspend fun delete(estadiaId: Long): AppResult<Unit> =
        onDatabase { markAsDeleted(estadiaId) }

    /** Transiciona a Estadia de "Aguardando check-in" para "Em andamento". */
    suspend fun registerCheckIn(estadiaId: Long): AppResult<Unit> =
        onDatabase { updateStatus(estadiaId, StatusEstadia.CheckInDone.id) }

    /** Devolve a Estadia de "Em andamento" para "Aguardando check-in". */
    suspend fun undoRegisterCheckIn(estadiaId: Long): AppResult<Unit> =
        onDatabase { updateStatus(estadiaId, StatusEstadia.Upcoming.id) }

    /** Transiciona a Estadia para "Finalizada". */
    suspend fun registerCheckOut(estadiaId: Long): AppResult<Unit> =
        onDatabase { updateStatus(estadiaId, StatusEstadia.CheckOutDone.id) }

    /** Devolve a Estadia de "Finalizada" para "Em andamento". */
    suspend fun undoRegisterCheckOut(estadiaId: Long): AppResult<Unit> =
        onDatabase { updateStatus(estadiaId, StatusEstadia.CheckInDone.id) }

    @Query("UPDATE estadias SET is_deleted = 1 WHERE id = :estadiaId")
    protected abstract suspend fun markAsDeleted(estadiaId: Long)

    @Query("UPDATE estadias SET status = :status WHERE id = :estadiaId")
    protected abstract suspend fun updateStatus(estadiaId: Long, status: Int)
}
