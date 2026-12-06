package com.fstengineering.leasilycrm.dashboard.presentation

import app.cash.turbine.test
import com.fstengineering.leasilycrm.core.domain.providers.interfaces.AppDateProvider
import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.core.domain.valueObjects.AppDate
import com.fstengineering.leasilycrm.core.domain.valueObjects.CalendarMonthYear
import com.fstengineering.leasilycrm.core.domain.valueObjects.toDecimal
import com.fstengineering.leasilycrm.dashboard.infra.dataSources.DashboardReadDataSource
import com.fstengineering.leasilycrm.testUtils.annotations.ViewModelTest
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import java.time.LocalDate

@ViewModelTest
class DashboardViewModelTest {
    private val dashboardReadDataSourceMock: DashboardReadDataSource = mockk(relaxUnitFun = true)
    private val dateProviderMock: AppDateProvider = mockk(relaxUnitFun = true)

    private val sut = DashboardViewModel(
        dashboardReadDataSource = dashboardReadDataSourceMock,
        dateProvider = dateProviderMock,
    )

    private val march2026 = CalendarMonthYear(month = 3, year = 2026)
    private val february2026 = CalendarMonthYear(month = 2, year = 2026)
    private val april2025 = CalendarMonthYear(month = 4, year = 2025)

    @BeforeEach
    fun setUp() {
        every { dateProviderMock.now() } returns AppDate(LocalDate.of(2026, 3, 15))
        every { dashboardReadDataSourceMock.watchGeneratedLeadsPerMonth() } returns
            flowOf(AppResult.Success(persistentMapOf()))
        every { dashboardReadDataSourceMock.watchGeneratedLeadsPerClienteTagPerMonth() } returns
            flowOf(AppResult.Success(persistentMapOf()))
        every { dashboardReadDataSourceMock.watchOrigemContatoDistribution() } returns
            flowOf(AppResult.Success(persistentMapOf()))
        every { dashboardReadDataSourceMock.watchNewEstadiaBookingsPerMonth() } returns
            flowOf(AppResult.Success(persistentMapOf()))
        every { dashboardReadDataSourceMock.watchNewEstadiaBookingsPerClienteTagPerMonth() } returns
            flowOf(AppResult.Success(persistentMapOf()))
        every { dashboardReadDataSourceMock.watchNewEstadiaBookingsPerTop3NeighborhoodsPerMonth() } returns
            flowOf(AppResult.Success(persistentMapOf()))
        every { dashboardReadDataSourceMock.watchFaturamentoPerMonth() } returns
            flowOf(AppResult.Success(persistentMapOf()))
        every { dashboardReadDataSourceMock.watchFaturamentoPerClienteTagPerMonth() } returns
            flowOf(AppResult.Success(persistentMapOf()))
        every { dashboardReadDataSourceMock.watchFaturamentoPerTop3NeighborhoodsPerMonth() } returns
            flowOf(AppResult.Success(persistentMapOf()))
        every { dashboardReadDataSourceMock.watchTicketMedioPerMonth() } returns
            flowOf(AppResult.Success(persistentMapOf()))
    }

    @Nested
    @DisplayName("init")
    inner class InitTests {
        @Test
        fun `Deve exibir os 12 meses com zero nos meses sem Lead gerado quando a tela é aberta`() =
            runTest {
                every { dashboardReadDataSourceMock.watchGeneratedLeadsPerMonth() } returns
                    flowOf(AppResult.Success(persistentMapOf(february2026 to 4)))
                sut.generatedLeadsPerMonth.test {
                    awaitItem() shouldBeEqualTo persistentMapOf()

                    sut.init()

                    val leadsPerMonth = awaitItem()
                    leadsPerMonth.size shouldBeEqualTo 12

                    leadsPerMonth[february2026] shouldBeEqualTo 4
                    leadsPerMonth[march2026] shouldBeEqualTo 0
                    leadsPerMonth[april2025] shouldBeEqualTo 0
                }
            }

        @Test
        fun `Deve exibir os 12 meses sem tag quando a tela é aberta, dado que nenhum Cliente tem tag`() =
            runTest {
                every { dashboardReadDataSourceMock.watchGeneratedLeadsPerClienteTagPerMonth() } returns
                    flowOf(AppResult.Success(persistentMapOf(march2026 to persistentMapOf("VIP" to 2))))
                sut.init()

                val leadsPerTag = sut.generatedLeadsPerClienteTagPerMonth.value

                leadsPerTag.size shouldBeEqualTo 12
                leadsPerTag[march2026] shouldBeEqualTo persistentMapOf("VIP" to 2)
                leadsPerTag[february2026] shouldBeEqualTo persistentMapOf()
            }

        @Test
        fun `Deve exibir Faturamento e Ticket médio zerados nos meses sem Estadia quando a tela é aberta`() =
            runTest {
                every { dashboardReadDataSourceMock.watchFaturamentoPerMonth() } returns
                    flowOf(AppResult.Success(persistentMapOf(march2026 to 400.toDecimal())))
                every { dashboardReadDataSourceMock.watchTicketMedioPerMonth() } returns
                    flowOf(AppResult.Success(persistentMapOf(march2026 to 200.toDecimal())))
                sut.init()

                sut.faturamentoPerMonth.value[march2026] shouldBeEqualTo 400.toDecimal()
                sut.faturamentoPerMonth.value[february2026] shouldBeEqualTo 0.toDecimal()

                sut.ticketMedioPerMonth.value[march2026] shouldBeEqualTo 200.toDecimal()
                sut.ticketMedioPerMonth.value[february2026] shouldBeEqualTo 0.toDecimal()
            }

        @Test
        fun `Deve exibir a distribuição de Origem do contato como veio quando a tela é aberta`() =
            runTest {
                val distribution =
                    persistentMapOf<String?, Double>("Instagram" to 75.0, null to 25.0)
                every { dashboardReadDataSourceMock.watchOrigemContatoDistribution() } returns
                    flowOf(AppResult.Success(distribution))
                sut.init()

                sut.origemContatoDistribution.value shouldBeEqualTo distribution
            }

        @Test
        fun `Deve carregar os KPIs uma única vez quando a tela é aberta mais de uma vez`() =
            runTest {
                sut.init()
                sut.init()

                verify(exactly = 1) { dashboardReadDataSourceMock.watchGeneratedLeadsPerMonth() }
            }
    }

    @Nested
    @DisplayName("onPause")
    inner class OnPauseTests {
        @Test
        fun `Deve parar de atualizar os KPIs quando a tela é pausada`() = runTest {
            val leadsPerMonth =
                MutableSharedFlow<AppResult<ImmutableMap<CalendarMonthYear, Int>>>()
            every { dashboardReadDataSourceMock.watchGeneratedLeadsPerMonth() } returns leadsPerMonth
            sut.init()
            leadsPerMonth.emit(AppResult.Success(persistentMapOf(march2026 to 1)))

            sut.onPause()
            leadsPerMonth.emit(AppResult.Success(persistentMapOf(march2026 to 9)))

            sut.generatedLeadsPerMonth.value[march2026] shouldBeEqualTo 1
        }

        @Test
        fun `Deve carregar os KPIs de novo quando a tela volta, dado que ela foi pausada`() =
            runTest {
                sut.init()

                sut.onPause()
                sut.init()

                verify(exactly = 2) { dashboardReadDataSourceMock.watchGeneratedLeadsPerMonth() }
            }
    }
}
