package com.fstengineering.leasilycrm.core.infra.dataSources.database.interfaces

import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.core.infra.dataSources.database.entities.EstadiaOrm
import com.fstengineering.leasilycrm.core.infra.dataSources.database.entities.compounds.EstadiaCompound
import com.fstengineering.leasilycrm.core.infra.dataSources.database.entities.compounds.PeriodoOcupadoListProjection
import kotlinx.coroutines.flow.Flow

interface EstadiaDatabaseDataSource {
    suspend fun insertOrUpdate(estadia: EstadiaOrm): Long

    suspend fun getById(id: Long): AppResult<EstadiaCompound>

    fun watchById(id: Long): AppResult<Flow<EstadiaCompound?>>

    fun watchAllWithDetails(): AppResult<Flow<List<PeriodoOcupadoListProjection>>>

    fun watchAllByImovelId(imovelId: Long): Flow<AppResult<List<EstadiaOrm>>>
}
