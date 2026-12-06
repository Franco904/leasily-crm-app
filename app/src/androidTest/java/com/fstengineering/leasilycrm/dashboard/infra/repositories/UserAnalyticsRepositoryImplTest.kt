package com.fstengineering.leasilycrm.dashboard.infra.repositories

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fstengineering.leasilycrm.core.domain.providers.interfaces.AppDateProvider
import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.core.domain.valueObjects.AppDate
import com.fstengineering.leasilycrm.core.domain.valueObjects.AppDateTime
import com.fstengineering.leasilycrm.core.domain.valueObjects.AppDecimal
import com.fstengineering.leasilycrm.core.domain.valueObjects.CalendarMonthYear
import com.fstengineering.leasilycrm.core.infra.dataSources.database.UserAnalyticsDatabaseDataSourceImpl
import com.fstengineering.leasilycrm.core.infra.dataSources.database.entities.ClienteOrm
import com.fstengineering.leasilycrm.core.infra.dataSources.database.entities.EstadiaOrm
import com.fstengineering.leasilycrm.testUtils.IntegrationTest
import com.fstengineering.leasilycrm.testUtils.fakes.createFakeImovel
import com.fstengineering.leasilycrm.testUtils.fakes.insertClienteOrm
import com.fstengineering.leasilycrm.testUtils.fakes.insertEstadiaOrm
import com.fstengineering.leasilycrm.testUtils.fakes.saveFakeProprietario
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.amshove.kluent.shouldBeEqualTo
import org.amshove.kluent.shouldBeInstanceOf
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.math.BigDecimal
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneOffset

@RunWith(AndroidJUnit4::class)
class UserAnalyticsRepositoryImplTest : IntegrationTest() {
    private lateinit var sut: UserAnalyticsRepositoryImpl

    private val today = LocalDate.now(ZoneOffset.UTC)

    @Before
    fun setUp() {
        sut = UserAnalyticsRepositoryImpl(
            databaseDataSource = UserAnalyticsDatabaseDataSourceImpl(db.userAnalyticsDao()),
            dateProvider = object : AppDateProvider {
                override fun now() = AppDate(today)
            },
        )

        runBlocking(Dispatchers.Default) { seedScenario() }
    }

    // region Leads gerados

    @Test
    fun deveContarLeadsGeradosPorMesQuandoClientesExcluidosEAntigosExistem(): Unit =
        runBlocking(Dispatchers.Default) {
            val result = sut.watchGeneratedLeadsPerMonth().first().dataOrFail()

            result shouldBeEqualTo last12Months(
                0 to 2,
                1 to 2,
                2 to 1,
                default = 0,
            )
        }

    @Test
    fun deveContarLeadsGeradosPorTagPorMesQuandoClienteSemTagExiste(): Unit =
        runBlocking(Dispatchers.Default) {
            val result = sut.watchGeneratedLeadsPerTenantTagPerMonth().first().dataOrFail()

            result shouldBeEqualTo last12Months(
                0 to mapOf("VIP" to 2),
                1 to mapOf("VIP" to 1, "Indicação" to 1),
                default = emptyMap(),
            )
        }

    @Test
    fun deveDistribuirOrigemDoContatoEmPercentualQuandoHaClientesQueNaoSaoLead(): Unit =
        runBlocking(Dispatchers.Default) {
            val result = sut.watchLeadContactChannelDistribution().first().dataOrFail()

            result shouldBeEqualTo mapOf(
                null to 25.0,
                "Instagram" to 25.0,
                "WhatsApp" to 50.0,
            )
        }

    // endregion

    // region Reservas de Estadia

    @Test
    fun deveContarNovasReservasPorMesQuandoPeriodoIndisponivelEEstadiaExcluidaExistem(): Unit =
        runBlocking(Dispatchers.Default) {
            val result = sut.watchNewStayBookingsPerMonth().first().dataOrFail()

            result shouldBeEqualTo last12Months(
                0 to 3,
                1 to 10,
                default = 0,
            )
        }

    @Test
    fun deveContarNovasReservasPorTagPorMesQuandoClientesTemTag(): Unit =
        runBlocking(Dispatchers.Default) {
            val result = sut.watchNewStayBookingsPerTenantTagPerMonth().first().dataOrFail()

            result shouldBeEqualTo last12Months(
                0 to mapOf("VIP" to 3),
                1 to mapOf("VIP" to 10),
                default = emptyMap(),
            )
        }

    @Test
    fun deveContarNovasReservasDosTop3BairrosPorMesQuandoHaQuatroBairros(): Unit =
        runBlocking(Dispatchers.Default) {
            val result = sut.watchNewStayBookingsPerTop3NeighborhoodsPerMonth().first().dataOrFail()

            result shouldBeEqualTo last12Months(
                0 to mapOf("Centro" to 2, "Praia" to 1),
                1 to mapOf("Praia" to 4, "Norte" to 3, "Sul" to 2),
                default = emptyMap(),
            )
        }

    // endregion

    // region Faturamento

    @Test
    fun deveSomarFaturamentoPorMesQuandoEstadiaSemComissaoExiste(): Unit =
        runBlocking(Dispatchers.Default) {
            val result = sut.watchCommissionInvoicePerMonth().first().dataOrFail()

            result.mapValues { it.value.doubleValue } shouldBeEqualTo last12Months(
                0 to 400.0,
                1 to 1000.0,
                default = 0.0,
            )
        }

    @Test
    fun deveSomarFaturamentoPorTagPorMesQuandoClientesTemTag(): Unit =
        runBlocking(Dispatchers.Default) {
            val result = sut.watchCommissionInvoicePerTenantTagPerMonth().first().dataOrFail()

            result.mapValues { (_, perTag) -> perTag.mapValues { it.value.doubleValue } } shouldBeEqualTo
                last12Months(
                    0 to mapOf("VIP" to 400.0),
                    1 to mapOf("VIP" to 1000.0),
                    default = emptyMap(),
                )
        }

    @Test
    fun deveSomarFaturamentoDosTop3BairrosPorMesQuandoHaQuatroBairros(): Unit =
        runBlocking(Dispatchers.Default) {
            val result =
                sut.watchCommissionInvoicePerTop3NeighborhoodsPerMonth().first().dataOrFail()

            result.mapValues { (_, perNeighborhood) ->
                perNeighborhood.mapValues { it.value.doubleValue }
            } shouldBeEqualTo last12Months(
                0 to mapOf("Centro" to 400.0),
                1 to mapOf("Praia" to 400.0, "Norte" to 300.0, "Sul" to 200.0),
                default = emptyMap(),
            )
        }

    // endregion

    // region Ticket médio

    @Test
    fun deveCalcularTicketMedioPorMesQuandoEstadiaSemComissaoExiste(): Unit =
        runBlocking(Dispatchers.Default) {
            val result = sut.watchAverageTicketPerMonth().first().dataOrFail()

            result.mapValues { it.value.doubleValue } shouldBeEqualTo last12Months(
                0 to 200.0,
                1 to 100.0,
                default = 0.0,
            )
        }

    // endregion

    private suspend fun seedScenario() {
        val proprietarioId = db.saveFakeProprietario(proprietarioId = 1L)
        val imoveisIds = listOf("Centro", "Praia", "Norte", "Sul")
            .mapIndexed { index, neighborhood ->
                val id = index + 1L

                db.imovelWriteDataSource()
                    .save(
                        createFakeImovel(
                            proprietarioId = proprietarioId,
                            id = id,
                            neighborhood = neighborhood
                        )
                    )
                    .shouldBeInstanceOf<AppResult.Success<*>>()

                neighborhood to id
            }
            .toMap()
        val (centro, praia, norte, sul) = listOf("Centro", "Praia", "Norte", "Sul")
            .map { imoveisIds.getValue(it) }

        // Clientes: 1 e 2 têm Estadia (não são Lead); 5 está excluído; 6 é anterior à janela.
        listOf(
            ClienteSeed(id = 1, tag = "VIP", origin = "Instagram", monthsAgo = 0),
            ClienteSeed(id = 2, tag = "VIP", origin = "Instagram", monthsAgo = 1),
            ClienteSeed(id = 3, tag = "Indicação", origin = "WhatsApp", monthsAgo = 1),
            ClienteSeed(id = 4, tag = null, origin = null, monthsAgo = 2),
            ClienteSeed(id = 5, tag = "VIP", origin = "Instagram", monthsAgo = 0, isDeleted = true),
            ClienteSeed(id = 6, tag = "Indicação", origin = "Instagram", monthsAgo = 14),
            ClienteSeed(id = 7, tag = "VIP", origin = "WhatsApp", monthsAgo = 0),
        ).forEach { insertCliente(it) }

        // Mês atual: 3 reservas do Cliente 1, uma sem comissão.
        insertEstadia(clienteId = 1, imovelId = centro, monthsAgo = 0, commission = "100")
        insertEstadia(clienteId = 1, imovelId = centro, monthsAgo = 0, commission = "300")
        insertEstadia(clienteId = 1, imovelId = praia, monthsAgo = 0, commission = null)

        // Mês anterior: 10 reservas do Cliente 2, 4+3+2+1 por bairro.
        mapOf(praia to 4, norte to 3, sul to 2, centro to 1).forEach { (imovelId, count) ->
            repeat(count) {
                insertEstadia(clienteId = 2, imovelId = imovelId, monthsAgo = 1, commission = "100")
            }
        }

        // Fora do cálculo: Período indisponível, Estadia excluída e Estadia anterior à janela.
        insertEstadia(clienteId = null, imovelId = praia, monthsAgo = 0, commission = null)
        insertEstadia(clienteId = 1, imovelId = centro, monthsAgo = 0, commission = "999", isDeleted = true)
        insertEstadia(clienteId = 1, imovelId = centro, monthsAgo = 14, commission = "555")
    }

    private fun insertCliente(seed: ClienteSeed) {
        val createDateTime = createdAt(seed.monthsAgo)

        db.insertClienteOrm(
            ClienteOrm(
                id = seed.id,
                createDateTime = createDateTime,
                updateDateTime = createDateTime,
                tag = seed.tag,
                name = "Cliente ${seed.id}",
                city = null,
                identityDocument = null,
                phone = null,
                email = null,
                contactOrigin = seed.origin,
                observations = null,
                isDeleted = seed.isDeleted,
                contractVersion = 1,
            )
        )
    }

    private fun insertEstadia(
        clienteId: Long?,
        imovelId: Long,
        monthsAgo: Long,
        commission: String?,
        isDeleted: Boolean = false,
    ) {
        val createDateTime = createdAt(monthsAgo)

        db.insertEstadiaOrm(
            EstadiaOrm(
                id = null,
                createDateTime = createDateTime,
                updateDateTime = createDateTime,
                vehicleMake = null,
                vehicleColor = null,
                vehicleLicensePlate = null,
                guests = 2,
                checkInDateTime = createDateTime,
                checkOutDateTime = createDateTime.plusDays(3),
                isAutoCheckIn = false,
                isAutoCheckOut = false,
                totalPrice = null,
                commission = commission?.let { AppDecimal(BigDecimal(it)) },
                observations = null,
                isDeleted = isDeleted,
                status = clienteId?.let { if (it == 1L) 2 else 0 },
                imovelId = imovelId,
                clienteId = clienteId,
                contractVersion = 1,
            )
        )
    }

    private fun createdAt(monthsAgo: Long): AppDateTime {
        // Dia 15 ao meio-dia, longe das bordas do mês.
        val dateTime = LocalDateTime.of(today.year, today.monthValue, 15, 12, 0)

        return AppDateTime(dateTime.minusMonths(monthsAgo))
    }

    private fun monthsAgo(monthsAgo: Long): CalendarMonthYear {
        val date = today.withDayOfMonth(15).minusMonths(monthsAgo)

        return CalendarMonthYear(month = date.monthValue, year = date.year)
    }

    private fun <T> last12Months(
        vararg values: Pair<Int, T>,
        default: T
    ): Map<CalendarMonthYear, T> {
        val byMonth = values.toMap()

        return (0..11).associate { monthsAgo(it.toLong()) to (byMonth[it] ?: default) }
    }

    private fun <T> AppResult<T>.dataOrFail(): T =
        shouldBeInstanceOf<AppResult.Success<T>>().data

    private data class ClienteSeed(
        val id: Long,
        val tag: String?,
        val origin: String?,
        val monthsAgo: Long,
        val isDeleted: Boolean = false,
    )
}
