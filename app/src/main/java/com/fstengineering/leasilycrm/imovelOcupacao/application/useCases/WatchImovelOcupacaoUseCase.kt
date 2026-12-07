package com.fstengineering.leasilycrm.imovelOcupacao.application.useCases

import com.fstengineering.leasilycrm.core.domain.services.ImovelOccupiedDatesService
import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.core.domain.utils.fold
import com.fstengineering.leasilycrm.core.infra.dataSources.database.ClienteSharedReadDataSource
import com.fstengineering.leasilycrm.imovelOcupacao.application.mappers.toReadModel
import com.fstengineering.leasilycrm.imovelOcupacao.application.models.ImovelPeriodosOcupadosReadModel
import com.fstengineering.leasilycrm.imovelOcupacao.infra.dataSources.ImovelOcupacaoReadDataSource
import kotlinx.collections.immutable.toPersistentList
import kotlinx.collections.immutable.toPersistentMap
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class WatchImovelOcupacaoUseCase(
    private val imovelOcupacaoReadDataSource: ImovelOcupacaoReadDataSource,
    private val clienteSharedReadDataSource: ClienteSharedReadDataSource,
) {
    suspend operator fun invoke(
        imovelId: Long,
    ): Flow<AppResult<ImovelPeriodosOcupadosReadModel>> {
        return imovelOcupacaoReadDataSource.watchPeriodosOcupados(imovelId = imovelId)
            .map { periodosOcupadosResult ->
                val periodosOcupados = periodosOcupadosResult
                    .fold(
                        onError = { e -> return@map AppResult.Error(error = e) },
                        onSuccess = { periods ->
                            periods.toPersistentList()
                        },
                    )

                val hospedeNamesById = periodosOcupados
                    .mapNotNull { it.clienteId }
                    .distinct()
                    .associateWith { clienteId ->
                        clienteSharedReadDataSource.getName(clienteId = clienteId)
                            .fold(
                                onError = { e -> return@map AppResult.Error(error = e) },
                                onSuccess = { it },
                            )
                    }

                val periodosOcupadosGrouped = ImovelOccupiedDatesService
                    .getPeriodosOcupadosGroupedByMonthYear(periodosOcupados)
                    .mapValues { (_, dates) ->
                        dates.map { date ->
                            val clienteName = date.clienteId?.let(hospedeNamesById::get)
                            date.toReadModel(clienteName)
                        }.toPersistentList()
                    }
                    .toPersistentMap()

                val readModel = ImovelPeriodosOcupadosReadModel(
                    periodosOcupados = periodosOcupadosGrouped,
                )

                AppResult.Success(data = readModel)
            }
    }
}
