package com.fstengineering.leasilycrm.dashboard.infra.dataSources

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.core.domain.valueObjects.AppDateTime
import com.fstengineering.leasilycrm.core.domain.valueObjects.AppDecimal
import com.fstengineering.leasilycrm.core.domain.valueObjects.CalendarMonthYear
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
import org.amshove.kluent.shouldContainSame
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.math.BigDecimal
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneOffset

@RunWith(AndroidJUnit4::class)
class DashboardReadDataSourceTest : IntegrationTest() {
    private lateinit var sut: DashboardReadDataSource

    private val today = LocalDate.now(ZoneOffset.UTC)

    @Before
    fun setUp() {
        sut = db.dashboardReadDataSource()

        runBlocking(Dispatchers.Default) { seedScenario() }
    }

    // region Leads gerados

    @Test
    fun deveContarLeadsGeradosPorMesQuandoClientesExcluidosEAntigosExistem(): Unit =
        runBlocking(Dispatchers.Default) {
            val result = sut.watchGeneratedLeadsPerMonth().first().dataOrFail()

            result shouldHaveSameEntriesAs mapOf(
                monthsAgo(0) to 2,
                monthsAgo(1) to 2,
                monthsAgo(2) to 1,
            )
        }

    @Test
    fun deveContarLeadsGeradosPorTagPorMesQuandoClienteSemTagExiste(): Unit =
        runBlocking(Dispatchers.Default) {
            val result = sut.watchGeneratedLeadsPerClienteTagPerMonth().first().dataOrFail()

            result shouldHaveSameEntriesAs mapOf(
                monthsAgo(0) to mapOf("VIP" to 2),
                monthsAgo(1) to mapOf("VIP" to 1, "Indicação" to 1),
            )
        }

    @Test
    fun deveDistribuirOrigemDoContatoEmPercentualQuandoHaClientesQueNaoSaoLead(): Unit =
        runBlocking(Dispatchers.Default) {
            val result = sut.watchOrigemContatoDistribution().first().dataOrFail()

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
            val result = sut.watchNewEstadiaBookingsPerMonth().first().dataOrFail()

            result shouldHaveSameEntriesAs mapOf(
                monthsAgo(0) to 3,
                monthsAgo(1) to 10,
            )
        }

    @Test
    fun deveContarNovasReservasPorTagPorMesQuandoClientesTemTag(): Unit =
        runBlocking(Dispatchers.Default) {
            val result = sut.watchNewEstadiaBookingsPerClienteTagPerMonth().first().dataOrFail()

            result shouldHaveSameEntriesAs mapOf(
                monthsAgo(0) to mapOf("VIP" to 3),
                monthsAgo(1) to mapOf("VIP" to 10),
            )
        }

    @Test
    fun deveContarNovasReservasDosTop3BairrosPorMesQuandoHaQuatroBairros(): Unit =
        runBlocking(Dispatchers.Default) {
            val result =
                sut.watchNewEstadiaBookingsPerTop3NeighborhoodsPerMonth().first().dataOrFail()

            result shouldHaveSameEntriesAs mapOf(
                monthsAgo(0) to mapOf("Centro" to 2, "Praia" to 1),
                monthsAgo(1) to mapOf("Praia" to 4, "Norte" to 3, "Sul" to 2),
            )
        }

    // endregion

    // region Faturamento

    @Test
    fun deveSomarFaturamentoPorMesQuandoEstadiaSemComissaoExiste(): Unit =
        runBlocking(Dispatchers.Default) {
            val result = sut.watchFaturamentoPerMonth().first().dataOrFail()

            result.mapValues { it.value.doubleValue } shouldHaveSameEntriesAs mapOf(
                monthsAgo(0) to 400.0,
                monthsAgo(1) to 1000.0,
            )
        }

    @Test
    fun deveSomarFaturamentoPorTagPorMesQuandoClientesTemTag(): Unit =
        runBlocking(Dispatchers.Default) {
            val result = sut.watchFaturamentoPerClienteTagPerMonth().first().dataOrFail()

            result.mapValues { (_, perTag) -> perTag.mapValues { it.value.doubleValue } } shouldHaveSameEntriesAs
                mapOf(
                    monthsAgo(0) to mapOf("VIP" to 400.0),
                    monthsAgo(1) to mapOf("VIP" to 1000.0),
                )
        }

    @Test
    fun deveSomarFaturamentoDosTop3BairrosPorMesQuandoHaQuatroBairros(): Unit =
        runBlocking(Dispatchers.Default) {
            val result =
                sut.watchFaturamentoPerTop3NeighborhoodsPerMonth().first().dataOrFail()

            result.mapValues { (_, perNeighborhood) ->
                perNeighborhood.mapValues { it.value.doubleValue }
            } shouldHaveSameEntriesAs mapOf(
                monthsAgo(0) to mapOf("Centro" to 400.0),
                monthsAgo(1) to mapOf("Praia" to 400.0, "Norte" to 300.0, "Sul" to 200.0),
            )
        }

    // endregion

    // region Ticket médio

    @Test
    fun deveCalcularTicketMedioPorMesQuandoEstadiaSemComissaoExiste(): Unit =
        runBlocking(Dispatchers.Default) {
            val result = sut.watchTicketMedioPerMonth().first().dataOrFail()

            result.mapValues { it.value.doubleValue } shouldHaveSameEntriesAs mapOf(
                monthsAgo(0) to 200.0,
                monthsAgo(1) to 100.0,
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
            ClienteSeed(id = 1, tag = "VIP", origemContato = "Instagram", monthsAgo = 0),
            ClienteSeed(id = 2, tag = "VIP", origemContato = "Instagram", monthsAgo = 1),
            ClienteSeed(id = 3, tag = "Indicação", origemContato = "WhatsApp", monthsAgo = 1),
            ClienteSeed(id = 4, tag = null, origemContato = null, monthsAgo = 2),
            ClienteSeed(
                id = 5,
                tag = "VIP",
                origemContato = "Instagram",
                monthsAgo = 0,
                isDeleted = true,
            ),
            ClienteSeed(id = 6, tag = "Indicação", origemContato = "Instagram", monthsAgo = 14),
            ClienteSeed(id = 7, tag = "VIP", origemContato = "WhatsApp", monthsAgo = 0),
        ).forEach { insertCliente(it) }

        // Mês atual: 3 reservas do Cliente 1, uma sem comissão.
        insertEstadia(clienteId = 1, imovelId = centro, monthsAgo = 0, comissao = "100")
        insertEstadia(clienteId = 1, imovelId = centro, monthsAgo = 0, comissao = "300")
        insertEstadia(clienteId = 1, imovelId = praia, monthsAgo = 0, comissao = null)

        // Mês anterior: 10 reservas do Cliente 2, 4+3+2+1 por bairro.
        mapOf(praia to 4, norte to 3, sul to 2, centro to 1).forEach { (imovelId, count) ->
            repeat(count) {
                insertEstadia(clienteId = 2, imovelId = imovelId, monthsAgo = 1, comissao = "100")
            }
        }

        // Fora do cálculo: Período indisponível, Estadia excluída e Estadia anterior à janela.
        insertEstadia(clienteId = null, imovelId = praia, monthsAgo = 0, comissao = null)
        insertEstadia(clienteId = 1, imovelId = centro, monthsAgo = 0, comissao = "999", isDeleted = true)
        insertEstadia(clienteId = 1, imovelId = centro, monthsAgo = 14, comissao = "555")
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
                origemContato = seed.origemContato,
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
        comissao: String?,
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
                comissao = comissao?.let { AppDecimal(BigDecimal(it)) },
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

    private infix fun <K, V> Map<K, V>.shouldHaveSameEntriesAs(expected: Map<K, V>) {
        entries shouldContainSame expected.entries
    }

    private fun <T> AppResult<T>.dataOrFail(): T =
        shouldBeInstanceOf<AppResult.Success<T>>().data

    private data class ClienteSeed(
        val id: Long,
        val tag: String?,
        val origemContato: String?,
        val monthsAgo: Long,
        val isDeleted: Boolean = false,
    )
}
