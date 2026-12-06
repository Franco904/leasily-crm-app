package com.fstengineering.leasilycrm.dashboard.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fstengineering.leasilycrm.core.domain.providers.interfaces.AppDateProvider
import com.fstengineering.leasilycrm.core.domain.utils.onSuccess
import com.fstengineering.leasilycrm.core.domain.valueObjects.AppDecimal
import com.fstengineering.leasilycrm.core.domain.valueObjects.CalendarMonthYear
import com.fstengineering.leasilycrm.core.domain.valueObjects.toDecimal
import com.fstengineering.leasilycrm.dashboard.infra.dataSources.DashboardReadDataSource
import com.fstengineering.leasilycrm.dashboard.presentation.utils.withMonths
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class DashboardViewModel(
    private val dashboardReadDataSource: DashboardReadDataSource,
    private val dateProvider: AppDateProvider,
) : ViewModel() {
    private var isLoaded = false

    private val _generatedLeadsPerMonth =
        MutableStateFlow<ImmutableMap<CalendarMonthYear, Int>>(persistentMapOf())
    val generatedLeadsPerMonth = _generatedLeadsPerMonth.asStateFlow()

    private val _generatedLeadsPerClienteTagPerMonth =
        MutableStateFlow<ImmutableMap<CalendarMonthYear, ImmutableMap<String, Int>>>(persistentMapOf())
    val generatedLeadsPerClienteTagPerMonth =
        _generatedLeadsPerClienteTagPerMonth.asStateFlow()

    private val _origemContatoDistribution =
        MutableStateFlow<ImmutableMap<String?, Double>>(persistentMapOf())
    val origemContatoDistribution = _origemContatoDistribution.asStateFlow()

    private val _newEstadiaBookingsPerMonth =
        MutableStateFlow<ImmutableMap<CalendarMonthYear, Int>>(persistentMapOf())
    val newEstadiaBookingsPerMonth = _newEstadiaBookingsPerMonth.asStateFlow()

    private val _newEstadiaBookingsPerClienteTagPerMonth =
        MutableStateFlow<ImmutableMap<CalendarMonthYear, ImmutableMap<String, Int>>>(persistentMapOf())
    val newEstadiaBookingsPerClienteTagPerMonth =
        _newEstadiaBookingsPerClienteTagPerMonth.asStateFlow()

    private val _newEstadiaBookingsPerTop3NeighborhoodsPerMonth =
        MutableStateFlow<ImmutableMap<CalendarMonthYear, ImmutableMap<String, Int>>>(persistentMapOf())
    val newEstadiaBookingsPerTop3NeighborhoodsPerMonth =
        _newEstadiaBookingsPerTop3NeighborhoodsPerMonth.asStateFlow()

    private val _faturamentoPerMonth =
        MutableStateFlow<ImmutableMap<CalendarMonthYear, AppDecimal>>(persistentMapOf())
    val faturamentoPerMonth = _faturamentoPerMonth.asStateFlow()

    private val _faturamentoPerClienteTagPerMonth =
        MutableStateFlow<ImmutableMap<CalendarMonthYear, ImmutableMap<String, AppDecimal>>>(
            persistentMapOf()
        )
    val faturamentoPerClienteTagPerMonth =
        _faturamentoPerClienteTagPerMonth.asStateFlow()

    private val _faturamentoPerTop3NeighborhoodsPerMonth =
        MutableStateFlow<ImmutableMap<CalendarMonthYear, ImmutableMap<String, AppDecimal>>>(
            persistentMapOf()
        )
    val faturamentoPerTop3NeighborhoodsPerMonth =
        _faturamentoPerTop3NeighborhoodsPerMonth.asStateFlow()

    private val _ticketMedioPerMonth =
        MutableStateFlow<ImmutableMap<CalendarMonthYear, AppDecimal>>(persistentMapOf())
    val ticketMedioPerMonth = _ticketMedioPerMonth.asStateFlow()

    fun init() {
        if (isLoaded) return

        // Leads CRM metrics
        watchGeneratedLeadsPerMonth()
        watchGeneratedLeadsPerClienteTagPerMonth()
        watchOrigemContatoDistribution()

        // Estadia bookings CRM metrics
        watchNewEstadiaBookingsPerMonth()
        watchNewEstadiaBookingsPerClienteTagPerMonth()
        watchNewEstadiaBookingsPerTop3NeighborhoodsPerMonth()

        // Commission invoice CRM metrics
        watchFaturamentoPerMonth()
        watchFaturamentoPerClienteTagPerMonth()
        watchFaturamentoPerTop3NeighborhoodsPerMonth()

        watchTicketMedioPerMonth()

        isLoaded = true
    }

    fun onPause() {
        isLoaded = false
    }

    private fun watchGeneratedLeadsPerMonth() {
        viewModelScope.launch {
            dashboardReadDataSource.watchGeneratedLeadsPerMonth().collectLatest { result ->
                result.onSuccess { leads ->
                    _generatedLeadsPerMonth.update { leads.withMonths(last12Months(), missing = 0) }
                }
            }
        }
    }

    private fun watchGeneratedLeadsPerClienteTagPerMonth() {
        viewModelScope.launch {
            dashboardReadDataSource.watchGeneratedLeadsPerClienteTagPerMonth()
                .collectLatest { result ->
                    result.onSuccess { leads ->
                        _generatedLeadsPerClienteTagPerMonth.update {
                            leads.withMonths(last12Months(), missing = persistentMapOf())
                        }
                    }
                }
        }
    }

    private fun watchOrigemContatoDistribution() {
        viewModelScope.launch {
            dashboardReadDataSource.watchOrigemContatoDistribution().collectLatest { result ->
                result.onSuccess { distribution ->
                    _origemContatoDistribution.update { distribution }
                }
            }
        }
    }

    private fun watchNewEstadiaBookingsPerMonth() {
        viewModelScope.launch {
            dashboardReadDataSource.watchNewEstadiaBookingsPerMonth().collectLatest { result ->
                result.onSuccess { bookings ->
                    _newEstadiaBookingsPerMonth.update {
                        bookings.withMonths(last12Months(), missing = 0)
                    }
                }
            }
        }
    }

    private fun watchNewEstadiaBookingsPerClienteTagPerMonth() {
        viewModelScope.launch {
            dashboardReadDataSource.watchNewEstadiaBookingsPerClienteTagPerMonth()
                .collectLatest { result ->
                    result.onSuccess { bookings ->
                        _newEstadiaBookingsPerClienteTagPerMonth.update {
                            bookings.withMonths(last12Months(), missing = persistentMapOf())
                        }
                    }
                }
        }
    }

    private fun watchNewEstadiaBookingsPerTop3NeighborhoodsPerMonth() {
        viewModelScope.launch {
            dashboardReadDataSource.watchNewEstadiaBookingsPerTop3NeighborhoodsPerMonth()
                .collectLatest { result ->
                    result.onSuccess { bookings ->
                        _newEstadiaBookingsPerTop3NeighborhoodsPerMonth.update {
                            bookings.withMonths(last12Months(), missing = persistentMapOf())
                        }
                    }
                }
        }
    }

    private fun watchFaturamentoPerMonth() {
        viewModelScope.launch {
            dashboardReadDataSource.watchFaturamentoPerMonth().collectLatest { result ->
                result.onSuccess { faturamento ->
                    _faturamentoPerMonth.update {
                        faturamento.withMonths(last12Months(), missing = 0.toDecimal())
                    }
                }
            }
        }
    }

    private fun watchFaturamentoPerClienteTagPerMonth() {
        viewModelScope.launch {
            dashboardReadDataSource.watchFaturamentoPerClienteTagPerMonth()
                .collectLatest { result ->
                    result.onSuccess { faturamento ->
                        _faturamentoPerClienteTagPerMonth.update {
                            faturamento.withMonths(last12Months(), missing = persistentMapOf())
                        }
                    }
                }
        }
    }

    private fun watchFaturamentoPerTop3NeighborhoodsPerMonth() {
        viewModelScope.launch {
            dashboardReadDataSource.watchFaturamentoPerTop3NeighborhoodsPerMonth()
                .collectLatest { result ->
                    result.onSuccess { faturamento ->
                        _faturamentoPerTop3NeighborhoodsPerMonth.update {
                            faturamento.withMonths(last12Months(), missing = persistentMapOf())
                        }
                    }
                }
        }
    }

    private fun watchTicketMedioPerMonth() {
        viewModelScope.launch {
            dashboardReadDataSource.watchTicketMedioPerMonth().collectLatest { result ->
                result.onSuccess { ticketMedio ->
                    _ticketMedioPerMonth.update {
                        ticketMedio.withMonths(last12Months(), missing = 0.toDecimal())
                    }
                }
            }
        }
    }

    private fun last12Months() = dateProvider.now().getLast12Months()
}
