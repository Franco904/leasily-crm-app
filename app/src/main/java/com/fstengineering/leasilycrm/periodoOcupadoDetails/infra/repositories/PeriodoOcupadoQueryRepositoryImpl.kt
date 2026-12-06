package com.fstengineering.leasilycrm.periodoOcupadoDetails.infra.repositories

import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.core.domain.utils.fold
import com.fstengineering.leasilycrm.core.infra.dataSources.database.interfaces.EstadiaDatabaseDataSource
import com.fstengineering.leasilycrm.core.infra.localStorage.interfaces.LocalStorage
import com.fstengineering.leasilycrm.core.infra.localStorage.plain.PlainPreferences
import com.fstengineering.leasilycrm.periodoOcupadoDetails.application.models.PeriodoOcupadoRawReadModel
import com.fstengineering.leasilycrm.periodoOcupadoDetails.application.repositories.PeriodoOcupadoQueryRepository
import com.fstengineering.leasilycrm.periodoOcupadoDetails.infra.mappers.toRawReadModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

class PeriodoOcupadoQueryRepositoryImpl(
    private val estadiaDatabaseDataSource: EstadiaDatabaseDataSource,
    private val plainLocalStorage: LocalStorage<PlainPreferences>,
) : PeriodoOcupadoQueryRepository {
    override fun watchById(estadiaId: Long): Flow<AppResult<PeriodoOcupadoRawReadModel?>> =
        flow {
            val estadiaFlow = estadiaDatabaseDataSource.watchById(id = estadiaId)
                .fold(
                    onError = { return@flow emit(AppResult.Error(error = it)) },
                    onSuccess = { it },
                )
                .map { compound ->
                    val raw = compound?.toRawReadModel()
                        ?: return@map AppResult.Success(data = null)

                    AppResult.Success<PeriodoOcupadoRawReadModel?>(data = raw)
                }
                .distinctUntilChanged()

            emitAll(estadiaFlow)
        }

    override fun watchMustNotShowCheckOutDialogAnymore(): Flow<AppResult<Boolean>> =
        flow {
            plainLocalStorage.readPreferences()
                .fold(
                    onError = { return@flow emit(AppResult.Error(error = it)) },
                    onSuccess = { prefsFlow ->
                        emitAll(
                            prefsFlow.map {
                                val mustNotShow = it.mustNotShowCheckOutDialogAnymore ?: false
                                AppResult.Success(data = mustNotShow)
                            }
                        )
                    }
                )
        }
}
