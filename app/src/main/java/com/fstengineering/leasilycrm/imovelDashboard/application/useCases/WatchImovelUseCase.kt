package com.fstengineering.leasilycrm.imovelDashboard.application.useCases

import com.fstengineering.leasilycrm.core.domain.providers.interfaces.AppDateProvider
import com.fstengineering.leasilycrm.core.domain.services.ImovelOccupiedDatesService
import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.core.domain.utils.fold
import com.fstengineering.leasilycrm.core.domain.valueObjects.AppYearMonth
import com.fstengineering.leasilycrm.core.domain.valueObjects.ImovelPeriodoOcupado
import com.fstengineering.leasilycrm.core.infra.dataSources.database.ClienteSharedReadDataSource
import com.fstengineering.leasilycrm.imovelDashboard.application.mappers.toReadModel
import com.fstengineering.leasilycrm.imovelDashboard.application.models.ImovelOccupiedDateReadModel
import com.fstengineering.leasilycrm.imovelDashboard.application.models.ImovelReadModel
import com.fstengineering.leasilycrm.imovelDashboard.infra.dataSources.ImovelDashboardReadDataSource
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toPersistentList
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

class WatchImovelUseCase(
    private val imovelDashboardReadDataSource: ImovelDashboardReadDataSource,
    private val clienteSharedReadDataSource: ClienteSharedReadDataSource,
    private val dateProvider: AppDateProvider,
) {
    suspend operator fun invoke(
        imovelId: Long,
    ): Flow<AppResult<ImovelReadModel>> {
        val imovelFlow = imovelDashboardReadDataSource.watchImovel(imovelId = imovelId)
        val periodosOcupadosFlow =
            imovelDashboardReadDataSource.watchPeriodosOcupados(imovelId = imovelId)

        return imovelFlow.combine(periodosOcupadosFlow) { imovelResult, periodosOcupadosResult ->
            imovelResult to periodosOcupadosResult
        }
            .map outer@{ (imovelResult, periodosOcupadosResult) ->
                val imovelSummary = imovelResult
                    .fold(
                        onError = { e -> return@outer AppResult.Error(error = e) },
                        onSuccess = { it },
                    )

                val currentMonthPeriodosOcupados =
                    getCurrentMonthPeriodosOcupados(periodosOcupadosResult)
                        .fold(
                            onError = { e -> return@outer AppResult.Error(error = e) },
                            onSuccess = { it },
                        )

                AppResult.Success(
                    data = imovelSummary.toReadModel(currentMonthPeriodosOcupados),
                )
            }
    }

    private suspend fun getCurrentMonthPeriodosOcupados(
        periodosOcupadosResult: AppResult<List<ImovelPeriodoOcupado>>,
    ): AppResult<Pair<AppYearMonth, ImmutableList<ImovelOccupiedDateReadModel>>> {
        val periodosOcupados = periodosOcupadosResult
            .fold(
                onError = { e -> return AppResult.Error(error = e) },
                onSuccess = { periods -> periods.toPersistentList() },
            )

        val tenantNamesById = periodosOcupados
            .mapNotNull { it.clienteId }
            .distinct()
            .associateWith { clienteId ->
                clienteSharedReadDataSource.getName(clienteId = clienteId)
                    .fold(
                        onError = { e -> return AppResult.Error(error = e) },
                        onSuccess = { it },
                    )
            }

        val now = dateProvider.now()
        val currentYearMonth = AppYearMonth.of(now.year, now.month)

        val periodosOcupadosGrouped = ImovelOccupiedDatesService
            .getPeriodosOcupadosGroupedByMonthYear(periodosOcupados)

        val currentMonthPeriodosOcupados = periodosOcupadosGrouped[currentYearMonth]
            ?.map { date ->
                val clienteName = date.clienteId?.let(tenantNamesById::get)
                date.toReadModel(clienteName)
            }
            ?.toPersistentList()
            ?: persistentListOf()

        return AppResult.Success(data = currentYearMonth to currentMonthPeriodosOcupados)
    }
}
