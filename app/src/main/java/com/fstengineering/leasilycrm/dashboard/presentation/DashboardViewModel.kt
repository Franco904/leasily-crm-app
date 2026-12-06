package com.fstengineering.leasilycrm.dashboard.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fstengineering.leasilycrm.core.domain.utils.onSuccess
import com.fstengineering.leasilycrm.core.domain.valueObjects.AppDecimal
import com.fstengineering.leasilycrm.core.domain.valueObjects.CalendarMonthYear
import com.fstengineering.leasilycrm.dashboard.application.repositories.UserAnalyticsRepository
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class DashboardViewModel(
    private val userAnalyticsRepository: UserAnalyticsRepository,
) : ViewModel() {
    private var isInitialized = false

    private val _generatedLeadsPerMonth =
        MutableStateFlow<ImmutableMap<CalendarMonthYear, Int>>(persistentMapOf())
    val generatedLeadsPerMonth = _generatedLeadsPerMonth.asStateFlow()

    private val _generatedLeadsPerTenantTagPerMonth =
        MutableStateFlow<ImmutableMap<CalendarMonthYear, ImmutableMap<String, Int>>>(persistentMapOf())
    val generatedLeadsPerTenantTagPerMonth =
        _generatedLeadsPerTenantTagPerMonth.asStateFlow()

    private val _leadContactChannelDistribution =
        MutableStateFlow<ImmutableMap<String?, Double>>(persistentMapOf())
    val leadContactChannelDistribution = _leadContactChannelDistribution.asStateFlow()

    private val _newEstadiaBookingsPerMonth =
        MutableStateFlow<ImmutableMap<CalendarMonthYear, Int>>(persistentMapOf())
    val newEstadiaBookingsPerMonth = _newEstadiaBookingsPerMonth.asStateFlow()

    private val _newEstadiaBookingsPerTenantTagPerMonth =
        MutableStateFlow<ImmutableMap<CalendarMonthYear, ImmutableMap<String, Int>>>(persistentMapOf())
    val newEstadiaBookingsPerTenantTagPerMonth =
        _newEstadiaBookingsPerTenantTagPerMonth.asStateFlow()

    private val _newEstadiaBookingsPerTop3NeighborhoodsPerMonth =
        MutableStateFlow<ImmutableMap<CalendarMonthYear, ImmutableMap<String, Int>>>(persistentMapOf())
    val newEstadiaBookingsPerTop3NeighborhoodsPerMonth =
        _newEstadiaBookingsPerTop3NeighborhoodsPerMonth.asStateFlow()

    private val _commissionInvoicePerMonth =
        MutableStateFlow<ImmutableMap<CalendarMonthYear, AppDecimal>>(persistentMapOf())
    val commissionInvoicePerMonth = _commissionInvoicePerMonth.asStateFlow()

    private val _commissionInvoicePerTenantTagPerMonth =
        MutableStateFlow<ImmutableMap<CalendarMonthYear, ImmutableMap<String, AppDecimal>>>(
            persistentMapOf()
        )
    val commissionInvoicePerTenantTagPerMonth =
        _commissionInvoicePerTenantTagPerMonth.asStateFlow()

    private val _commissionInvoicePerTop3NeighborhoodsPerMonth =
        MutableStateFlow<ImmutableMap<CalendarMonthYear, ImmutableMap<String, AppDecimal>>>(
            persistentMapOf()
        )
    val commissionInvoicePerTop3NeighborhoodsPerMonth =
        _commissionInvoicePerTop3NeighborhoodsPerMonth.asStateFlow()

    private val _averageTicketPerMonth =
        MutableStateFlow<ImmutableMap<CalendarMonthYear, AppDecimal>>(persistentMapOf())
    val averageTicketPerMonth = _averageTicketPerMonth.asStateFlow()

    fun init() {
        if (isInitialized) return

        // Leads CRM metrics
        watchGeneratedLeadsPerMonth()
        watchGeneratedLeadsPerTenantTagPerMonth()
        watchLeadContactChannelDistribution()

        // Estadia bookings CRM metrics
        watchNewStayBookingsPerMonth()
        watchNewStayBookingsPerTenantTagPerMonth()
        watchNewStayBookingsPerTop3NeighborhoodsPerMonth()

        // Commission invoice CRM metrics
        watchCommissionInvoicePerMonth()
        watchCommissionInvoicePerTenantTagPerMonth()
        watchCommissionInvoicePerTop3NeighborhoodsPerMonth()

        watchAverageTicketPerMonth()

        isInitialized = true
    }

    fun onPause() {
        isInitialized = false
    }

    private fun watchGeneratedLeadsPerMonth() {
        viewModelScope.launch {
            userAnalyticsRepository.watchGeneratedLeadsPerMonth().collectLatest { result ->
                result
                    .onSuccess { generatedLeadsPerMonth ->
                        _generatedLeadsPerMonth.update { generatedLeadsPerMonth }
                    }
            }
        }
    }

    private fun watchGeneratedLeadsPerTenantTagPerMonth() {
        viewModelScope.launch {
            userAnalyticsRepository.watchGeneratedLeadsPerTenantTagPerMonth()
                .collectLatest { result ->
                    result
                        .onSuccess { generatedLeadsPerTenantSegmentPerMonth ->
                            _generatedLeadsPerTenantTagPerMonth.update {
                                generatedLeadsPerTenantSegmentPerMonth
                            }
                        }
                }
        }
    }

    private fun watchLeadContactChannelDistribution() {
        viewModelScope.launch {
            userAnalyticsRepository.watchLeadContactChannelDistribution().collectLatest { result ->
                result
                    .onSuccess { leadContactChannelDistribution ->
                        _leadContactChannelDistribution.update { leadContactChannelDistribution }
                    }
            }
        }
    }

    private fun watchNewStayBookingsPerMonth() {
        viewModelScope.launch {
            userAnalyticsRepository.watchNewStayBookingsPerMonth().collectLatest { result ->
                result
                    .onSuccess { newEstadiaBookingsPerMonth ->
                        _newEstadiaBookingsPerMonth.update { newEstadiaBookingsPerMonth }
                    }
            }
        }
    }

    private fun watchNewStayBookingsPerTenantTagPerMonth() {
        viewModelScope.launch {
            userAnalyticsRepository.watchNewStayBookingsPerTenantTagPerMonth()
                .collectLatest { result ->
                    result
                        .onSuccess { newEstadiaBookingsPerTenantSegmentPerMonth ->
                            _newEstadiaBookingsPerTenantTagPerMonth.update {
                                newEstadiaBookingsPerTenantSegmentPerMonth
                            }
                        }
                }
        }
    }

    private fun watchNewStayBookingsPerTop3NeighborhoodsPerMonth() {
        viewModelScope.launch {
            userAnalyticsRepository.watchNewStayBookingsPerTop3NeighborhoodsPerMonth()
                .collectLatest { result ->
                    result
                        .onSuccess { newEstadiaBookingsPerTop3NeighborhoodsPerMonth ->
                            _newEstadiaBookingsPerTop3NeighborhoodsPerMonth.update {
                                newEstadiaBookingsPerTop3NeighborhoodsPerMonth
                            }
                        }
                }
        }
    }

    private fun watchCommissionInvoicePerMonth() {
        viewModelScope.launch {
            userAnalyticsRepository.watchCommissionInvoicePerMonth().collectLatest { result ->
                result
                    .onSuccess { commissionInvoicePerMonth ->
                        _commissionInvoicePerMonth.update { commissionInvoicePerMonth }
                    }
            }
        }
    }

    private fun watchCommissionInvoicePerTenantTagPerMonth() {
        viewModelScope.launch {
            userAnalyticsRepository.watchCommissionInvoicePerTenantTagPerMonth()
                .collectLatest { result ->
                    result
                        .onSuccess { commissionInvoicePerTenantSegmentPerMonth ->
                            _commissionInvoicePerTenantTagPerMonth.update {
                                commissionInvoicePerTenantSegmentPerMonth
                            }
                        }
                }
        }
    }

    private fun watchCommissionInvoicePerTop3NeighborhoodsPerMonth() {
        viewModelScope.launch {
            userAnalyticsRepository.watchCommissionInvoicePerTop3NeighborhoodsPerMonth()
                .collectLatest { result ->
                    result
                        .onSuccess { commissionInvoicePerTop3NeighborhoodsPerMonth ->
                            _commissionInvoicePerTop3NeighborhoodsPerMonth.update {
                                commissionInvoicePerTop3NeighborhoodsPerMonth
                            }
                        }
                }
        }
    }

    private fun watchAverageTicketPerMonth() {
        viewModelScope.launch {
            userAnalyticsRepository.watchAverageTicketPerMonth().collectLatest { result ->
                result
                    .onSuccess { averageTicketPerMonth ->
                        _averageTicketPerMonth.update { averageTicketPerMonth }
                    }
            }
        }
    }
}
