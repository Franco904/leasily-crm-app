package com.fstengineering.leasilycrm.core.infra.repositories

import com.fstengineering.leasilycrm.core.application.models.EstadiaCheckInCheckOutCountsReadModel
import com.fstengineering.leasilycrm.core.application.models.PeriodoOcupadoNotificationReadModel
import com.fstengineering.leasilycrm.core.application.repositories.PeriodoOcupadoSharedQueryRepository
import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.core.domain.utils.fold
import com.fstengineering.leasilycrm.core.infra.dataSources.database.interfaces.EstadiaDatabaseDataSource
import com.fstengineering.leasilycrm.core.infra.mappers.toReadModel
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toPersistentList
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class PeriodoOcupadoSharedQueryRepositoryImpl(
    private val periodoOcupadoDatabaseDataSource: EstadiaDatabaseDataSource,
) : PeriodoOcupadoSharedQueryRepository {
    override fun getAllTodayCheckInsAndCheckOutsToNotify(): AppResult<ImmutableList<PeriodoOcupadoNotificationReadModel>> {
        return periodoOcupadoDatabaseDataSource
            .getAllTodayCheckInsAndCheckOutsToNotify()
            .fold(
                onError = { AppResult.Error(error = it) },
                onSuccess = { notificationProjections ->
                    val readModels = notificationProjections
                        .map { it.toReadModel() }
                        .toPersistentList()

                    AppResult.Success(data = readModels)
                },
            )
    }

    override fun watchAllPastCheckInCheckOutNotDoneCounts(): Flow<AppResult<EstadiaCheckInCheckOutCountsReadModel>> {
        return periodoOcupadoDatabaseDataSource
            .watchAllPastCheckInCheckOutNotDoneCounts()
            .map { result ->
                result.fold(
                    onError = { e -> AppResult.Error(error = e) },
                    onSuccess = { counts ->
                        AppResult.Success(
                            data = EstadiaCheckInCheckOutCountsReadModel(
                                estadiasAbleToCheckInCount = counts.estadiasAbleToCheckInCount,
                                estadiasAbleToCheckOutCount = counts.estadiasAbleToCheckOutCount,
                            )
                        )
                    },
                )
            }
    }
}
