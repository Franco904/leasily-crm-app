package com.fstengineering.leasilycrm.occupiedPeriods.infra.dataSources

import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.core.domain.valueObjects.ImovelType
import com.fstengineering.leasilycrm.core.domain.valueObjects.StatusEstadia
import com.fstengineering.leasilycrm.occupiedPeriods.application.models.PeriodoOcupadoListReadModel
import com.fstengineering.leasilycrm.testUtils.IntegrationTest
import com.fstengineering.leasilycrm.testUtils.fakes.fakePeriodoOcupadoCheckIn
import com.fstengineering.leasilycrm.testUtils.fakes.insertFakePeriodoOcupado
import com.fstengineering.leasilycrm.testUtils.fakes.saveFakeCliente
import com.fstengineering.leasilycrm.testUtils.fakes.saveFakeImovelId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.amshove.kluent.shouldBeEqualTo
import org.amshove.kluent.shouldBeInstanceOf
import org.amshove.kluent.shouldBeNull
import org.amshove.kluent.shouldContainSame
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class OccupiedPeriodsReadDataSourceTest : IntegrationTest() {
    private lateinit var sut: OccupiedPeriodsReadDataSource

    @Before
    fun setUp() {
        sut = db.occupiedPeriodsReadDataSource()
    }

    @Test
    fun deveListarListaVaziaQuandoNaoHaPeriodosOcupados(): Unit = runBlocking(Dispatchers.Default) {
        watchPeriodosOcupados() shouldBeEqualTo emptyList()
    }

    @Test
    fun deveExibirClienteEImovelDaEstadiaQuandoEstadiaEListada(): Unit =
        runBlocking(Dispatchers.Default) {
            val clienteId = db.saveFakeCliente(name = "Maria")
            val imovelId = db.saveFakeImovelId()
            val estadiaId = db.insertFakePeriodoOcupado(imovelId, clienteId)

            val estadia = watchPeriodosOcupados().single()

            estadia.id shouldBeEqualTo estadiaId
            estadia.clienteId shouldBeEqualTo clienteId
            estadia.clienteName shouldBeEqualTo "Maria"

            estadia.imovelType shouldBeEqualTo ImovelType.Apartment
            estadia.isUnavailablePeriod shouldBeEqualTo false
        }

    @Test
    fun deveExibirBairroDoImovelQuandoEstadiaEListada(): Unit = runBlocking(Dispatchers.Default) {
        val imovelId = db.saveFakeImovelId()
        db.insertFakePeriodoOcupado(imovelId, db.saveFakeCliente())

        watchPeriodosOcupados().single().imovelNeighborhood shouldBeEqualTo
            db.imovelDao().getById(imovelId).imovel.neighborhood
    }

    @Test
    fun deveExibirPeriodoIndisponivelSemClienteQuandoPeriodoNaoTemHospede(): Unit =
        runBlocking(Dispatchers.Default) {
            val periodoId = db.insertFakePeriodoOcupado(db.saveFakeImovelId(), clienteId = null)

            val periodoIndisponivel = watchPeriodosOcupados().single()

            periodoIndisponivel.id shouldBeEqualTo periodoId
            periodoIndisponivel.isUnavailablePeriod shouldBeEqualTo true
            periodoIndisponivel.clienteName.shouldBeNull()
        }

    @Test
    fun deveExibirHorariosDeCheckInECheckOutQuandoPeriodoOcupadoEListado(): Unit =
        runBlocking(Dispatchers.Default) {
            db.insertFakePeriodoOcupado(db.saveFakeImovelId(), db.saveFakeCliente())

            val estadia = watchPeriodosOcupados().single()

            estadia.checkInDateTime shouldBeEqualTo fakePeriodoOcupadoCheckIn
            estadia.checkInHourMinute shouldBeEqualTo (14 to 30)

            estadia.checkOutDateTime shouldBeEqualTo fakePeriodoOcupadoCheckIn.plusDays(3)
            estadia.checkOutHourMinute shouldBeEqualTo (14 to 30)
        }

    @Test
    fun deveExibirStatusDaEstadiaQuandoCheckInECheckOutSaoRegistrados(): Unit =
        runBlocking(Dispatchers.Default) {
            val imovelId = db.saveFakeImovelId()
            val clienteId = db.saveFakeCliente()

            val upcomingId = db.insertFakePeriodoOcupado(imovelId, clienteId)
            val inProgressId = db.insertFakePeriodoOcupado(
                imovelId,
                clienteId,
                status = StatusEstadia.CheckInDone,
            )
            val finishedId = db.insertFakePeriodoOcupado(
                imovelId,
                clienteId,
                status = StatusEstadia.CheckOutDone,
            )

            val statusById = watchPeriodosOcupados()
                .associate { it.id to (it.isCheckInDone to it.isCheckOutDone) }

            statusById[upcomingId] shouldBeEqualTo (false to false)
            statusById[inProgressId] shouldBeEqualTo (true to false)
            statusById[finishedId] shouldBeEqualTo (true to true)
        }

    @Test
    fun deveListarTodosOsPeriodosOcupadosQuandoHaEstadiasEPeriodosIndisponiveis(): Unit =
        runBlocking(Dispatchers.Default) {
            val imovelId = db.saveFakeImovelId()
            val estadiaId = db.insertFakePeriodoOcupado(imovelId, db.saveFakeCliente())
            val periodoIndisponivelId = db.insertFakePeriodoOcupado(imovelId, clienteId = null)

            watchPeriodosOcupados().map { it.id } shouldContainSame
                listOf(estadiaId, periodoIndisponivelId)
        }

    @Test
    fun deveNaoListarPeriodoOcupadoQuandoPeriodoOcupadoEExcluido(): Unit =
        runBlocking(Dispatchers.Default) {
            val imovelId = db.saveFakeImovelId()
            val clienteId = db.saveFakeCliente()

            val keptId = db.insertFakePeriodoOcupado(imovelId, clienteId)
            val deletedId = db.insertFakePeriodoOcupado(imovelId, clienteId)
            db.estadiaSharedWriteDataSource().delete(deletedId)

            watchPeriodosOcupados().map { it.id } shouldBeEqualTo listOf(keptId)
        }

    @Test
    fun deveListarEstadiaSemNomeDoClienteQuandoClienteEExcluido(): Unit =
        runBlocking(Dispatchers.Default) {
            val clienteId = db.saveFakeCliente(name = "Maria")
            val estadiaId = db.insertFakePeriodoOcupado(db.saveFakeImovelId(), clienteId)
            db.clienteWriteDataSource().delete(clienteId)

            val estadia = watchPeriodosOcupados().single()

            estadia.id shouldBeEqualTo estadiaId
            estadia.clienteName.shouldBeNull()
        }

    @Test
    fun deveListarEstadiaSemDadosDoImovelQuandoImovelEExcluido(): Unit =
        runBlocking(Dispatchers.Default) {
            val imovelId = db.saveFakeImovelId()
            val estadiaId = db.insertFakePeriodoOcupado(imovelId, db.saveFakeCliente())
            db.imovelSharedWriteDataSource().delete(imovelId)

            val estadia = watchPeriodosOcupados().single()

            estadia.id shouldBeEqualTo estadiaId
            estadia.imovelType.shouldBeNull()
            estadia.imovelNeighborhood.shouldBeNull()
        }

    @Test
    fun deveEmitirDeNovoQuandoCheckInEhRegistrado(): Unit = runBlocking(Dispatchers.Default) {
        val estadiaId = db.insertFakePeriodoOcupado(db.saveFakeImovelId(), db.saveFakeCliente())
        sut.watchPeriodosOcupados().test {
            awaitItem()

            db.estadiaSharedWriteDataSource().registerCheckIn(estadiaId)

            awaitItem().listed().single().isCheckInDone shouldBeEqualTo true
            cancelAndIgnoreRemainingEvents()
        }
    }

    private suspend fun watchPeriodosOcupados(): List<PeriodoOcupadoListReadModel> =
        sut.watchPeriodosOcupados().first().listed()

    private fun AppResult<List<PeriodoOcupadoListReadModel>>.listed():
        List<PeriodoOcupadoListReadModel> = shouldBeInstanceOf<AppResult.Success<*>>().data
        .shouldBeInstanceOf<List<*>>()
        .filterIsInstance<PeriodoOcupadoListReadModel>()
}
