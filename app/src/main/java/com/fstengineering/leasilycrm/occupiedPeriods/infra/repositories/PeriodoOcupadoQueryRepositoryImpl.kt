package com.fstengineering.leasilycrm.occupiedPeriods.infra.repositories

import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.core.domain.utils.fold
import com.fstengineering.leasilycrm.core.infra.dataSources.database.interfaces.EstadiaDatabaseDataSource
import com.fstengineering.leasilycrm.core.infra.localStorage.interfaces.LocalStorage
import com.fstengineering.leasilycrm.core.infra.localStorage.plain.PlainPreferences
import com.fstengineering.leasilycrm.occupiedPeriods.application.models.PeriodoOcupadoListReadModel
import com.fstengineering.leasilycrm.occupiedPeriods.application.repositories.PeriodoOcupadoQueryRepository
import com.fstengineering.leasilycrm.occupiedPeriods.infra.mappers.toReadModel
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toPersistentList
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

class PeriodoOcupadoQueryRepositoryImpl(
    private val periodoOcupadoDatabaseDataSource: EstadiaDatabaseDataSource,
    private val plainLocalStorage: LocalStorage<PlainPreferences>,
) : PeriodoOcupadoQueryRepository {
    override fun watchAll(): Flow<AppResult<ImmutableList<PeriodoOcupadoListReadModel>>> =
        flow {
            val estadiasFlow = periodoOcupadoDatabaseDataSource.watchAllWithDetails()
                .fold(
                    onError = { return@flow emit(AppResult.Error(error = it)) },
                    onSuccess = { it },
                )
                .map {
                    val periods =
                        it.map { projection -> projection.toReadModel() }.toPersistentList()
                    AppResult.Success<ImmutableList<PeriodoOcupadoListReadModel>>(
                        data = periods
                    )
                }
                .distinctUntilChanged()

            emitAll(estadiasFlow)
        }

    override fun watchMustNotShowCheckOutDialogAnymore(): Flow<AppResult<Boolean>> =
        flow {
            plainLocalStorage.readPreferences()
                .fold(
                    onError = { return@flow emit(AppResult.Error(error = it)) },
                    onSuccess = { prefsFlow ->
                        emitAll(
                            prefsFlow.map {
                                AppResult.Success(
                                    data = it.mustNotShowCheckOutDialogAnymore ?: false
                                )
                            }
                        )
                    }
                )
        }
}
