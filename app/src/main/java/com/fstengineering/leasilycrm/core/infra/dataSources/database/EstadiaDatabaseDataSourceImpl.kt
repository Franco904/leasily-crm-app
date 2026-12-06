package com.fstengineering.leasilycrm.core.infra.dataSources.database

import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.core.infra.dataSources.database.daos.EstadiaDao
import com.fstengineering.leasilycrm.core.infra.dataSources.database.entities.EstadiaOrm
import com.fstengineering.leasilycrm.core.infra.dataSources.database.entities.compounds.EstadiaCompound
import com.fstengineering.leasilycrm.core.infra.dataSources.database.entities.compounds.PeriodoOcupadoListProjection
import com.fstengineering.leasilycrm.core.infra.dataSources.database.interfaces.EstadiaDatabaseDataSource
import com.fstengineering.leasilycrm.core.infra.utils.asDatabaseFlowResult
import com.fstengineering.leasilycrm.core.infra.utils.onDatabase
import kotlinx.coroutines.flow.Flow

class EstadiaDatabaseDataSourceImpl(
    private val dao: EstadiaDao,
) : EstadiaDatabaseDataSource {
    override suspend fun insertOrUpdate(estadia: EstadiaOrm): Long =
        dao.insertOrUpdate(estadia)

    override suspend fun getById(id: Long): AppResult<EstadiaCompound> {
        return onDatabase { dao.getById(id) }
    }

    override fun watchById(id: Long): AppResult<Flow<EstadiaCompound?>> {
        return onDatabase { dao.watchById(id) }
    }

    override fun watchAllWithDetails(): AppResult<Flow<List<PeriodoOcupadoListProjection>>> {
        return onDatabase { dao.watchAllWithDetails() }
    }

    override fun watchAllByImovelId(imovelId: Long): Flow<AppResult<List<EstadiaOrm>>> {
        return dao.watchAllByImovelId(imovelId).asDatabaseFlowResult()
    }
}
