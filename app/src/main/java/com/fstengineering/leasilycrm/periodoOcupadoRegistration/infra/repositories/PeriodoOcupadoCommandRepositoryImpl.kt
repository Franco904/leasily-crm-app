package com.fstengineering.leasilycrm.periodoOcupadoRegistration.infra.repositories

import com.fstengineering.leasilycrm.core.domain.providers.interfaces.AppDateTimeProvider
import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.core.infra.adapters.DatabaseAdapter
import com.fstengineering.leasilycrm.core.infra.dataSources.database.interfaces.EstadiaDatabaseDataSource
import com.fstengineering.leasilycrm.core.infra.dataSources.database.interfaces.EstadiaFileDatabaseDataSource
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.repositories.PeriodoOcupadoCommandRepository
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.domain.entities.Estadia
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.domain.entities.UnavailablePeriod
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.infra.mappers.toLocalDataModel

class PeriodoOcupadoCommandRepositoryImpl(
    private val databaseAdapter: DatabaseAdapter,
    private val estadiaDatabaseDataSource: EstadiaDatabaseDataSource,
    private val estadiaFileDatabaseDataSource: EstadiaFileDatabaseDataSource,
    private val dateTimeProvider: AppDateTimeProvider,
) : PeriodoOcupadoCommandRepository {
    override suspend fun insertOrUpdate(estadia: Estadia): AppResult<Unit> {
        return databaseAdapter.transaction {
            saveDataInDatabase(estadia)
            AppResult.Success(data = Unit)
        }
    }

    private suspend fun saveDataInDatabase(estadia: Estadia) {
        val estadiaLocalModel = estadia.toLocalDataModel(now = dateTimeProvider.now())

        val estadiaId = estadiaDatabaseDataSource.insertOrUpdate(estadiaLocalModel)
            .let { estadia.id ?: it }

        estadia.files.forEach {
            val file = it.toLocalDataModel(estadiaId)
            estadiaFileDatabaseDataSource.insertOrUpdate(file)
        }
    }

    override suspend fun insertOrUpdate(unavailablePeriod: UnavailablePeriod): AppResult<Unit> {
        return databaseAdapter.transaction {
            estadiaDatabaseDataSource.insertOrUpdate(unavailablePeriod.toLocalDataModel(now = dateTimeProvider.now()))
            AppResult.Success(data = Unit)
        }
    }
}
