package com.fstengineering.leasilycrm.core.infra.dataSources.database

import com.fstengineering.leasilycrm.core.domain.providers.interfaces.AppDateTimeProvider
import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.core.infra.dataSources.database.daos.EstadiaDao
import com.fstengineering.leasilycrm.core.infra.dataSources.database.entities.EstadiaOrm
import com.fstengineering.leasilycrm.core.infra.dataSources.database.entities.compounds.EstadiaCheckInCheckOutCountsProjection
import com.fstengineering.leasilycrm.core.infra.dataSources.database.entities.compounds.EstadiaCompound
import com.fstengineering.leasilycrm.core.infra.dataSources.database.entities.compounds.PeriodoOcupadoListProjection
import com.fstengineering.leasilycrm.core.infra.dataSources.database.entities.compounds.PeriodoOcupadoNotificationProjection
import com.fstengineering.leasilycrm.core.infra.dataSources.database.interfaces.EstadiaDatabaseDataSource
import com.fstengineering.leasilycrm.core.infra.utils.asDatabaseFlowResult
import com.fstengineering.leasilycrm.core.infra.utils.onDatabase
import kotlinx.coroutines.flow.Flow

class EstadiaDatabaseDataSourceImpl(
    private val dao: EstadiaDao,
    private val dateTimeProvider: AppDateTimeProvider,
) : EstadiaDatabaseDataSource {
    override suspend fun insertOrUpdate(estadia: EstadiaOrm): Long =
        dao.insertOrUpdate(estadia)

    override suspend fun delete(id: Long) =
        dao.delete(id)

    override suspend fun updateStatus(id: Long, status: Int) =
        dao.updateStatus(id, status)

    override suspend fun getById(id: Long): AppResult<EstadiaCompound> {
        return onDatabase { dao.getById(id) }
    }

    override suspend fun getAllByClienteId(clienteId: Long): AppResult<List<EstadiaOrm>> {
        return onDatabase { dao.getAllByClienteId(clienteId) }
    }

    override suspend fun getCurrentEstadiaIdByClienteId(clienteId: Long): AppResult<Long?> {
        return onDatabase { dao.getCurrentEstadiaIdByClienteId(clienteId) }
    }

    override fun watchById(id: Long): AppResult<Flow<EstadiaCompound?>> {
        return onDatabase { dao.watchById(id) }
    }

    override fun watchAll(): AppResult<Flow<List<EstadiaCompound>>> {
        return onDatabase { dao.watchAll() }
    }

    override fun watchAllWithDetails(): AppResult<Flow<List<PeriodoOcupadoListProjection>>> {
        return onDatabase { dao.watchAllWithDetails() }
    }

    override fun watchAllByImovelId(imovelId: Long): Flow<AppResult<List<EstadiaOrm>>> {
        return dao.watchAllByImovelId(imovelId).asDatabaseFlowResult()
    }

    override fun getAllTodayCheckInsAndCheckOutsToNotify(): AppResult<List<PeriodoOcupadoNotificationProjection>> {
        return onDatabase {
            dao.getAllTodayCheckInsAndCheckOutsToNotify(
                dateTimeProvider.now().toEpochMillisUTC()
            )
        }
    }

    override fun watchAllPastCheckInCheckOutNotDoneCounts(): Flow<AppResult<EstadiaCheckInCheckOutCountsProjection>> {
        val nowAdjusted = dateTimeProvider.now().withHourMinute(23, 59)

        return dao.watchAllPastCheckInCheckOutNotDoneCounts(nowAdjusted).asDatabaseFlowResult()
    }
}
