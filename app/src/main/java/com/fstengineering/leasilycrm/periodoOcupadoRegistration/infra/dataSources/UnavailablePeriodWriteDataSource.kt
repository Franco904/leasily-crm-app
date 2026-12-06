package com.fstengineering.leasilycrm.periodoOcupadoRegistration.infra.dataSources

import androidx.room.Dao
import androidx.room.Upsert
import com.fstengineering.leasilycrm.core.domain.providers.interfaces.AppDateTimeProvider
import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.core.infra.dataSources.database.entities.EstadiaOrm
import com.fstengineering.leasilycrm.core.infra.utils.onDatabase
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.domain.entities.UnavailablePeriod
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.infra.mappers.toEstadiaOrm
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

/** Escrita provisória de Período indisponível, até a issue própria do Período indisponível. */
@Dao
abstract class UnavailablePeriodWriteDataSource : KoinComponent {
    private val dateTimeProvider: AppDateTimeProvider by inject()

    /** Salva o Período indisponível. */
    suspend fun save(unavailablePeriod: UnavailablePeriod): AppResult<Unit> =
        onDatabase { upsert(unavailablePeriod.toEstadiaOrm(now = dateTimeProvider.now())) }

    @Upsert
    protected abstract suspend fun upsert(unavailablePeriod: EstadiaOrm)
}
