package com.fstengineering.leasilycrm.periodoOcupadoRegistration.infra.repositories

import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.core.domain.utils.fold
import com.fstengineering.leasilycrm.core.infra.dataSources.database.interfaces.EstadiaDatabaseDataSource
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.models.EstadiaRawReadModel
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.models.PeriodoOcupadoReadModel
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.models.UnavailablePeriodRawReadModel
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.repositories.PeriodoOcupadoQueryRepository
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.infra.mappers.toCheckInCheckOutReadModel
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.infra.mappers.toEstadiaRawReadModel
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.infra.mappers.toUnavailablePeriodRawReadModel
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toPersistentList
import kotlinx.coroutines.flow.first

class PeriodoOcupadoQueryRepositoryImpl(
    private val databaseDataSource: EstadiaDatabaseDataSource,
) : PeriodoOcupadoQueryRepository {
    override suspend fun getEstadiaById(id: Long): AppResult<EstadiaRawReadModel> {
        return databaseDataSource.getById(id = id)
            .fold(
                onError = { AppResult.Error(error = it) },
                onSuccess = { AppResult.Success(data = it.toEstadiaRawReadModel()) },
            )
    }

    override suspend fun getUnavailablePeriodById(
        id: Long,
    ): AppResult<UnavailablePeriodRawReadModel> {
        return databaseDataSource.getById(id = id)
            .fold(
                onError = { AppResult.Error(error = it) },
                onSuccess = { AppResult.Success(data = it.toUnavailablePeriodRawReadModel()) },
            )
    }

    override suspend fun getPeriodosOcupadosByImovelId(
        imovelId: Long,
    ): AppResult<ImmutableList<PeriodoOcupadoReadModel>> {
        return databaseDataSource.watchAllByImovelId(imovelId)
            .first()
            .fold(
                onError = { e -> AppResult.Error(error = e) },
                onSuccess = {
                    val dates = it.map { localModel -> localModel.toCheckInCheckOutReadModel() }
                    AppResult.Success(data = dates.toPersistentList())
                },
            )
    }
}
