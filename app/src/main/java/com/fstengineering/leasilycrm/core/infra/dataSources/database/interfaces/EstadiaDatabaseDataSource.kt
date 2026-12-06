package com.fstengineering.leasilycrm.core.infra.dataSources.database.interfaces

import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.core.infra.dataSources.database.entities.EstadiaOrm
import com.fstengineering.leasilycrm.core.infra.dataSources.database.entities.compounds.EstadiaCheckInCheckOutCountsProjection
import com.fstengineering.leasilycrm.core.infra.dataSources.database.entities.compounds.EstadiaCompound
import com.fstengineering.leasilycrm.core.infra.dataSources.database.entities.compounds.PeriodoOcupadoListProjection
import com.fstengineering.leasilycrm.core.infra.dataSources.database.entities.compounds.PeriodoOcupadoNotificationProjection
import kotlinx.coroutines.flow.Flow

interface EstadiaDatabaseDataSource {
    suspend fun insertOrUpdate(estadia: EstadiaOrm): Long

    suspend fun delete(id: Long)

    suspend fun updateStatus(id: Long, status: Int)

    suspend fun getById(id: Long): AppResult<EstadiaCompound>

    suspend fun getAllByClienteId(clienteId: Long): AppResult<List<EstadiaOrm>>

    suspend fun getCurrentEstadiaIdByClienteId(clienteId: Long): AppResult<Long?>

    fun watchById(id: Long): AppResult<Flow<EstadiaCompound?>>

    fun watchAll(): AppResult<Flow<List<EstadiaCompound>>>

    fun watchAllWithDetails(): AppResult<Flow<List<PeriodoOcupadoListProjection>>>

    fun watchAllByImovelId(imovelId: Long): Flow<AppResult<List<EstadiaOrm>>>

    fun getAllTodayCheckInsAndCheckOutsToNotify(): AppResult<List<PeriodoOcupadoNotificationProjection>>

    fun watchAllPastCheckInCheckOutNotDoneCounts(): Flow<AppResult<EstadiaCheckInCheckOutCountsProjection>>
}
