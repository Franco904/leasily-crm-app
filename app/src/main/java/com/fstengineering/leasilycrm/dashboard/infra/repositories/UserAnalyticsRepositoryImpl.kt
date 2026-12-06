package com.fstengineering.leasilycrm.dashboard.infra.repositories

import com.fstengineering.leasilycrm.core.domain.providers.interfaces.AppDateProvider
import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.core.domain.utils.fold
import com.fstengineering.leasilycrm.core.domain.valueObjects.AppDecimal
import com.fstengineering.leasilycrm.core.domain.valueObjects.CalendarMonthYear
import com.fstengineering.leasilycrm.core.domain.valueObjects.toDecimal
import com.fstengineering.leasilycrm.core.infra.dataSources.database.interfaces.UserAnalyticsDatabaseDataSource
import com.fstengineering.leasilycrm.dashboard.application.repositories.UserAnalyticsRepository
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.toPersistentMap
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlin.math.roundToInt

class UserAnalyticsRepositoryImpl(
    private val databaseDataSource: UserAnalyticsDatabaseDataSource,
    private val dateProvider: AppDateProvider,
) : UserAnalyticsRepository {
    override fun watchGeneratedLeadsPerMonth(): Flow<AppResult<ImmutableMap<CalendarMonthYear, Int>>> =
        flow {
            val generatedLeadsPerMonthFlow = databaseDataSource
                .watchGeneratedLeadsPerMonth()
                .fold(
                    onError = { return@flow emit(AppResult.Error(error = it)) },
                    onSuccess = { it }
                )

            val generatedLeadsPerMonthFlowMapped =
                generatedLeadsPerMonthFlow.map { generatedLeadsPerMonth ->
                    val generatedLeadsPerMonthMap = generatedLeadsPerMonth
                        .associate {
                            val split = it.monthYear.split("-")

                            val monthYear = CalendarMonthYear(
                                month = split[0].toInt(),
                                year = split[1].toInt(),
                            )

                            monthYear to it.leadCount
                        }
                        .toPersistentMap()

                    val generatedLeadsWithMissingMonthsMap = dateProvider.now().getLast12Months()
                        .associateWith { 0 }
                        .toMutableMap()

                    generatedLeadsWithMissingMonthsMap.entries.forEach { (monthYear, _) ->
                        val leadsCount = generatedLeadsPerMonthMap[monthYear]
                        generatedLeadsWithMissingMonthsMap[monthYear] = leadsCount ?: 0
                    }

                    AppResult.Success<ImmutableMap<CalendarMonthYear, Int>>(
                        data = generatedLeadsWithMissingMonthsMap.toPersistentMap(),
                    )
                }

            emitAll(generatedLeadsPerMonthFlowMapped)
        }

    override fun watchGeneratedLeadsPerTenantTagPerMonth(): Flow<AppResult<ImmutableMap<CalendarMonthYear, ImmutableMap<String, Int>>>> =
        flow {
            val generatedLeadsPerTenantSegmentPerMonthFlow = databaseDataSource
                .watchGeneratedLeadsPerTenantTagPerMonth()
                .fold(
                    onError = { return@flow emit(AppResult.Error(error = it)) },
                    onSuccess = { it }
                )

            val generatedLeadsPerTenantSegmentPerMonthFlowMapped =
                generatedLeadsPerTenantSegmentPerMonthFlow.map { generatedLeadsPerTenantSegmentPerMonth ->
                    val generatedLeadsPerTenantSegmentPerMonthMap =
                        generatedLeadsPerTenantSegmentPerMonth
                            .groupBy {
                                val split = it.monthYear.split("-")

                                CalendarMonthYear(
                                    month = split[0].toInt(),
                                    year = split[1].toInt(),
                                )
                            }
                            .mapValues { (_, compounds) ->
                                compounds
                                    .associate { it.tenantTagName to it.leadCount }
                                    .toPersistentMap()
                            }
                            .toPersistentMap()

                    val generatedLeadsWithMissingMonthsMap = dateProvider.now().getLast12Months()
                        .associateWith { persistentMapOf<String, Int>() }
                        .toMutableMap()

                    generatedLeadsWithMissingMonthsMap.entries.forEach { (monthYear, _) ->
                        val leadsCountPerTenantSegment =
                            generatedLeadsPerTenantSegmentPerMonthMap[monthYear]
                        generatedLeadsWithMissingMonthsMap[monthYear] =
                            leadsCountPerTenantSegment ?: persistentMapOf()
                    }

                    AppResult.Success<ImmutableMap<CalendarMonthYear, ImmutableMap<String, Int>>>(
                        data = generatedLeadsWithMissingMonthsMap
                            .toPersistentMap(),
                    )
                }

            emitAll(generatedLeadsPerTenantSegmentPerMonthFlowMapped)
        }

    override fun watchLeadContactChannelDistribution(): Flow<AppResult<ImmutableMap<String?, Double>>> =
        flow {
            val leadContactChannelDistributionFlow = databaseDataSource
                .watchCountLeadsByContactChannelType()
                .fold(
                    onError = { return@flow emit(AppResult.Error(error = it)) },
                    onSuccess = { it }
                )

            val leadContactChannelDistributionFlowMapped =
                leadContactChannelDistributionFlow.map { leadContactChannelCounts ->
                    val totalLeads = leadContactChannelCounts.sumOf { it.leadCount }

                    val leadContactChannelDistribution = leadContactChannelCounts
                        .sortedBy { it.leadContactChannelName }
                        .associate {
                            val roundedLeadsCount = (it.leadCount.toDouble() / totalLeads) * 100
                            it.leadContactChannelName to roundedLeadsCount.roundToInt().toDouble()
                        }
                        .filterValues { it > 0.0 }
                        .toPersistentMap()

                    AppResult.Success<ImmutableMap<String?, Double>>(
                        data = leadContactChannelDistribution,
                    )
                }

            emitAll(leadContactChannelDistributionFlowMapped)
        }

    override fun watchNewStayBookingsPerMonth(): Flow<AppResult<ImmutableMap<CalendarMonthYear, Int>>> =
        flow {
            val newEstadiaBookingsPerMonthFlow = databaseDataSource
                .watchNewStayBookingsPerMonth()
                .fold(
                    onError = { return@flow emit(AppResult.Error(error = it)) },
                    onSuccess = { it }
                )

            val newEstadiaBookingsPerMonthFlowMapped =
                newEstadiaBookingsPerMonthFlow.map { newEstadiaBookingsPerMonth ->
                    val newEstadiaBookingsPerMonthMap = newEstadiaBookingsPerMonth
                        .associate {
                            val split = it.monthYear.split("-")

                            val monthYear = CalendarMonthYear(
                                month = split[0].toInt(),
                                year = split[1].toInt(),
                            )

                            monthYear to it.bookingsCount
                        }
                        .toPersistentMap()

                    val newEstadiaBookingsWithMissingMonthsMap =
                        dateProvider.now().getLast12Months()
                            .associateWith { 0 }
                            .toMutableMap()

                    newEstadiaBookingsWithMissingMonthsMap.entries.forEach { (monthYear, _) ->
                        val bookingsCount = newEstadiaBookingsPerMonthMap[monthYear]
                        newEstadiaBookingsWithMissingMonthsMap[monthYear] = bookingsCount ?: 0
                    }

                    AppResult.Success<ImmutableMap<CalendarMonthYear, Int>>(
                        data = newEstadiaBookingsWithMissingMonthsMap.toPersistentMap(),
                    )
                }

            emitAll(newEstadiaBookingsPerMonthFlowMapped)
        }

    override fun watchNewStayBookingsPerTenantTagPerMonth(): Flow<AppResult<ImmutableMap<CalendarMonthYear, ImmutableMap<String, Int>>>> =
        flow {
            val newEstadiaBookingsPerTenantSegmentPerMonthFlow = databaseDataSource
                .watchNewStayBookingsPerTenantTagPerMonth()
                .fold(
                    onError = { return@flow emit(AppResult.Error(error = it)) },
                    onSuccess = { it }
                )

            val newEstadiaBookingsPerTenantSegmentPerMonthFlowMapped =
                newEstadiaBookingsPerTenantSegmentPerMonthFlow.map { newEstadiaBookingsPerTenantSegmentPerMonth ->
                    val newEstadiaBookingsPerTenantSegmentPerMonthMap =
                        newEstadiaBookingsPerTenantSegmentPerMonth
                            .groupBy {
                                val split = it.monthYear.split("-")

                                CalendarMonthYear(
                                    month = split[0].toInt(),
                                    year = split[1].toInt(),
                                )
                            }
                            .mapValues { (_, compounds) ->
                                compounds
                                    .associate { it.tenantTagName to it.bookingsCount }
                                    .toPersistentMap()
                            }
                            .toPersistentMap()

                    val newEstadiaBookingsWithMissingMonthsMap =
                        dateProvider.now().getLast12Months()
                            .associateWith { persistentMapOf<String, Int>() }
                            .toMutableMap()

                    newEstadiaBookingsWithMissingMonthsMap.entries.forEach { (monthYear, _) ->
                        val bookingsCountPerTenantSegment =
                            newEstadiaBookingsPerTenantSegmentPerMonthMap[monthYear]
                        newEstadiaBookingsWithMissingMonthsMap[monthYear] =
                            bookingsCountPerTenantSegment ?: persistentMapOf()
                    }

                    AppResult.Success<ImmutableMap<CalendarMonthYear, ImmutableMap<String, Int>>>(
                        data = newEstadiaBookingsWithMissingMonthsMap
                            .toPersistentMap(),
                    )
                }

            emitAll(newEstadiaBookingsPerTenantSegmentPerMonthFlowMapped)
        }

    override fun watchNewStayBookingsPerTop3NeighborhoodsPerMonth(): Flow<AppResult<ImmutableMap<CalendarMonthYear, ImmutableMap<String, Int>>>> =
        flow {
            val newEstadiaBookingsPerTop3NeighborhoodsPerMonthFlow = databaseDataSource
                .watchNewStayBookingsPerTop3NeighborhoodsPerMonth()
                .fold(
                    onError = { return@flow emit(AppResult.Error(error = it)) },
                    onSuccess = { it }
                )

            val newEstadiaBookingsPerTop3NeighborhoodsPerMonthFlowMapped =
                newEstadiaBookingsPerTop3NeighborhoodsPerMonthFlow.map { newEstadiaBookingsPerTop3NeighborhoodsPerMonth ->
                    val newEstadiaBookingsPerTop3NeighborhoodsPerMonthMap =
                        newEstadiaBookingsPerTop3NeighborhoodsPerMonth
                            .groupBy {
                                val split = it.monthYear.split("-")

                                CalendarMonthYear(
                                    month = split[0].toInt(),
                                    year = split[1].toInt(),
                                )
                            }
                            .mapValues { (_, compounds) ->
                                compounds
                                    .take(3)
                                    .associate { it.imovelNeighborhood to it.bookingsCount }
                                    .toPersistentMap()
                            }
                            .toPersistentMap()

                    val newEstadiaBookingsWithMissingMonthsMap =
                        dateProvider.now().getLast12Months()
                            .associateWith { persistentMapOf<String, Int>() }
                            .toMutableMap()

                    newEstadiaBookingsWithMissingMonthsMap.entries.forEach { (monthYear, _) ->
                        val bookingsCountPerTop3Neighborhoods =
                            newEstadiaBookingsPerTop3NeighborhoodsPerMonthMap[monthYear]
                        newEstadiaBookingsWithMissingMonthsMap[monthYear] =
                            bookingsCountPerTop3Neighborhoods ?: persistentMapOf()
                    }

                    AppResult.Success<ImmutableMap<CalendarMonthYear, ImmutableMap<String, Int>>>(
                        data = newEstadiaBookingsWithMissingMonthsMap
                            .toPersistentMap(),
                    )
                }

            emitAll(newEstadiaBookingsPerTop3NeighborhoodsPerMonthFlowMapped)
        }

    override fun watchCommissionInvoicePerMonth(): Flow<AppResult<ImmutableMap<CalendarMonthYear, AppDecimal>>> =
        flow {
            val commissionInvoicePerMonthFlow = databaseDataSource
                .watchCommissionInvoicePerMonth()
                .fold(
                    onError = { return@flow emit(AppResult.Error(error = it)) },
                    onSuccess = { it }
                )

            val commissionInvoicePerMonthFlowMapped =
                commissionInvoicePerMonthFlow.map { commissionInvoicePerMonth ->
                    val commissionInvoicePerMonthMap = commissionInvoicePerMonth
                        .associate {
                            val split = it.monthYear.split("-")

                            val monthYear = CalendarMonthYear(
                                month = split[0].toInt(),
                                year = split[1].toInt(),
                            )

                            monthYear to it.commissionInvoice
                        }
                        .toPersistentMap()

                    val commissionInvoiceWithMissingMonthsMap = dateProvider.now().getLast12Months()
                        .associateWith { 0.toDecimal() }
                        .toMutableMap()

                    commissionInvoiceWithMissingMonthsMap.entries.forEach { (monthYear, _) ->
                        val commissionInvoice = commissionInvoicePerMonthMap[monthYear]
                        commissionInvoiceWithMissingMonthsMap[monthYear] =
                            commissionInvoice ?: 0.toDecimal()
                    }

                    AppResult.Success<ImmutableMap<CalendarMonthYear, AppDecimal>>(
                        data = commissionInvoiceWithMissingMonthsMap.toPersistentMap(),
                    )
                }

            emitAll(commissionInvoicePerMonthFlowMapped)
        }

    override fun watchCommissionInvoicePerTenantTagPerMonth(): Flow<AppResult<ImmutableMap<CalendarMonthYear, ImmutableMap<String, AppDecimal>>>> =
        flow {
            val commissionInvoicePerTenantSegmentPerMonthFlow = databaseDataSource
                .watchCommissionInvoicePerTenantTagPerMonth()
                .fold(
                    onError = { return@flow emit(AppResult.Error(error = it)) },
                    onSuccess = { it }
                )

            val commissionInvoicePerTenantSegmentPerMonthFlowMapped =
                commissionInvoicePerTenantSegmentPerMonthFlow.map { commissionInvoicePerTenantSegmentPerMonth ->
                    val commissionInvoicePerTenantSegmentPerMonthMap =
                        commissionInvoicePerTenantSegmentPerMonth
                            .groupBy {
                                val split = it.monthYear.split("-")

                                CalendarMonthYear(
                                    month = split[0].toInt(),
                                    year = split[1].toInt(),
                                )
                            }
                            .mapValues { (_, compounds) ->
                                compounds
                                    .associate { it.tenantTagName to it.commissionInvoice }
                                    .toPersistentMap()
                            }
                            .toPersistentMap()

                    val commissionInvoiceWithMissingMonthsMap = dateProvider.now().getLast12Months()
                        .associateWith { persistentMapOf<String, AppDecimal>() }
                        .toMutableMap()

                    commissionInvoiceWithMissingMonthsMap.entries.forEach { (monthYear, _) ->
                        val commissionInvoicePerTenantSegment =
                            commissionInvoicePerTenantSegmentPerMonthMap[monthYear]
                        commissionInvoiceWithMissingMonthsMap[monthYear] =
                            commissionInvoicePerTenantSegment ?: persistentMapOf()
                    }

                    AppResult.Success<ImmutableMap<CalendarMonthYear, ImmutableMap<String, AppDecimal>>>(
                        data = commissionInvoiceWithMissingMonthsMap
                            .toPersistentMap(),
                    )
                }

            emitAll(commissionInvoicePerTenantSegmentPerMonthFlowMapped)
        }

    override fun watchCommissionInvoicePerTop3NeighborhoodsPerMonth(): Flow<AppResult<ImmutableMap<CalendarMonthYear, ImmutableMap<String, AppDecimal>>>> =
        flow {
            val commissionInvoicePerTop3NeighborhoodsPerMonthFlow = databaseDataSource
                .watchCommissionInvoicePerTop3NeighborhoodsPerMonth()
                .fold(
                    onError = { return@flow emit(AppResult.Error(error = it)) },
                    onSuccess = { it }
                )

            val commissionInvoicePerTop3NeighborhoodsPerMonthFlowMapped =
                commissionInvoicePerTop3NeighborhoodsPerMonthFlow.map { commissionInvoicePerTop3NeighborhoodsPerMonth ->
                    val commissionInvoicePerTop3NeighborhoodsPerMonthMap =
                        commissionInvoicePerTop3NeighborhoodsPerMonth
                            .groupBy {
                                val split = it.monthYear.split("-")

                                CalendarMonthYear(
                                    month = split[0].toInt(),
                                    year = split[1].toInt(),
                                )
                            }
                            .mapValues { (_, compounds) ->
                                compounds
                                    .take(3)
                                    .associate { it.imovelNeighborhood to it.commissionInvoice }
                                    .toPersistentMap()
                            }
                            .toPersistentMap()

                    val commissionInvoiceWithMissingMonthsMap = dateProvider.now().getLast12Months()
                        .associateWith { persistentMapOf<String, AppDecimal>() }
                        .toMutableMap()

                    commissionInvoiceWithMissingMonthsMap.entries.forEach { (monthYear, _) ->
                        val commissionInvoicePerTop3Neighborhoods =
                            commissionInvoicePerTop3NeighborhoodsPerMonthMap[monthYear]
                        commissionInvoiceWithMissingMonthsMap[monthYear] =
                            commissionInvoicePerTop3Neighborhoods ?: persistentMapOf()
                    }

                    AppResult.Success<ImmutableMap<CalendarMonthYear, ImmutableMap<String, AppDecimal>>>(
                        data = commissionInvoiceWithMissingMonthsMap
                            .toPersistentMap(),
                    )
                }

            emitAll(commissionInvoicePerTop3NeighborhoodsPerMonthFlowMapped)
        }

    override fun watchAverageTicketPerMonth(): Flow<AppResult<ImmutableMap<CalendarMonthYear, AppDecimal>>> =
        flow {
            val averageTicketPerMonthFlow = databaseDataSource
                .watchAverageTicketPerMonth()
                .fold(
                    onError = { return@flow emit(AppResult.Error(error = it)) },
                    onSuccess = { it }
                )

            val averageTicketPerMonthFlowMapped =
                averageTicketPerMonthFlow.map { averageTicketPerMonth ->
                    val averageTicketPerMonthMap = averageTicketPerMonth
                        .associate {
                            val split = it.monthYear.split("-")

                            val monthYear = CalendarMonthYear(
                                month = split[0].toInt(),
                                year = split[1].toInt(),
                            )

                            monthYear to it.averageTicket
                        }
                        .toPersistentMap()

                    val averageTicketWithMissingMonthsMap = dateProvider.now().getLast12Months()
                        .associateWith { 0.toDecimal() }
                        .toMutableMap()

                    averageTicketWithMissingMonthsMap.entries.forEach { (monthYear, _) ->
                        val averageTicket = averageTicketPerMonthMap[monthYear]
                        averageTicketWithMissingMonthsMap[monthYear] =
                            averageTicket ?: 0.toDecimal()
                    }

                    AppResult.Success<ImmutableMap<CalendarMonthYear, AppDecimal>>(
                        data = averageTicketWithMissingMonthsMap.toPersistentMap(),
                    )
                }

            emitAll(averageTicketPerMonthFlowMapped)
        }
}
