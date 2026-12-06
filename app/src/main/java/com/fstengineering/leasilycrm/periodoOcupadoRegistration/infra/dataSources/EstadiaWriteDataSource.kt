package com.fstengineering.leasilycrm.periodoOcupadoRegistration.infra.dataSources

import androidx.room.Dao
import androidx.room.Transaction
import androidx.room.Upsert
import com.fstengineering.leasilycrm.core.domain.providers.interfaces.AppDateTimeProvider
import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.core.infra.dataSources.database.entities.EstadiaFileOrm
import com.fstengineering.leasilycrm.core.infra.dataSources.database.entities.EstadiaOrm
import com.fstengineering.leasilycrm.core.infra.utils.onDatabase
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.domain.entities.Estadia
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.infra.mappers.toEstadiaFileOrm
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.infra.mappers.toEstadiaOrm
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

/** Escrita de Estadia. */
@Dao
abstract class EstadiaWriteDataSource : KoinComponent {
    private val dateTimeProvider: AppDateTimeProvider by inject()

    /**
     * Salva a Estadia com os arquivos numa única transação: se o salvamento de algum deles falha,
     * nada é salvo.
     */
    suspend fun save(estadia: Estadia): AppResult<Unit> =
        onDatabase { saveInTransaction(estadia) }

    @Transaction
    protected open suspend fun saveInTransaction(estadia: Estadia) {
        val estadiaId = upsert(estadia.toEstadiaOrm(now = dateTimeProvider.now()))
            .let { insertedId -> estadia.id ?: insertedId }

        estadia.files.forEach { upsert(it.toEstadiaFileOrm(estadiaId)) }
    }

    @Upsert
    protected abstract suspend fun upsert(estadia: EstadiaOrm): Long

    @Upsert
    protected abstract suspend fun upsert(file: EstadiaFileOrm): Long
}
