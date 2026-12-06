package com.fstengineering.leasilycrm.periodoOcupadoRegistration.infra.dataSources

import androidx.room.Dao
import androidx.room.Upsert
import com.fstengineering.leasilycrm.core.domain.providers.interfaces.AppDateTimeProvider
import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.core.infra.dataSources.database.entities.EstadiaOrm
import com.fstengineering.leasilycrm.core.infra.utils.onDatabase
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.domain.entities.PeriodoIndisponivel
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.infra.mappers.toEstadiaOrm
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

/** Escrita de Período indisponível. */
@Dao
abstract class PeriodoIndisponivelWriteDataSource : KoinComponent {
    private val dateTimeProvider: AppDateTimeProvider by inject()

    suspend fun save(periodoIndisponivel: PeriodoIndisponivel): AppResult<Unit> =
        onDatabase { upsert(periodoIndisponivel.toEstadiaOrm(now = dateTimeProvider.now())) }

    @Upsert
    protected abstract suspend fun upsert(periodoIndisponivel: EstadiaOrm)
}
