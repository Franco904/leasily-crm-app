package com.fstengineering.leasilycrm.periodoOcupadoDetails.infra.dataSources

import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.core.domain.valueObjects.AppDate
import com.fstengineering.leasilycrm.core.domain.valueObjects.ImovelType
import com.fstengineering.leasilycrm.core.domain.valueObjects.StatusEstadia
import com.fstengineering.leasilycrm.core.domain.valueObjects.toDecimal
import com.fstengineering.leasilycrm.core.infra.dataSources.database.entities.EstadiaFileOrm
import com.fstengineering.leasilycrm.core.infra.dataSources.database.entities.MovimentacaoFinanceiraOrm
import com.fstengineering.leasilycrm.periodoOcupadoDetails.application.models.PeriodoOcupadoReadModel
import com.fstengineering.leasilycrm.testUtils.IntegrationTest
import com.fstengineering.leasilycrm.testUtils.fakes.fakePeriodoOcupadoCheckIn
import com.fstengineering.leasilycrm.testUtils.fakes.insertEstadiaFileOrm
import com.fstengineering.leasilycrm.testUtils.fakes.insertFakePeriodoOcupado
import com.fstengineering.leasilycrm.testUtils.fakes.insertMovimentacaoFinanceiraOrm
import com.fstengineering.leasilycrm.testUtils.fakes.saveFakeCliente
import com.fstengineering.leasilycrm.testUtils.fakes.saveFakeImovelId
import com.fstengineering.leasilycrm.testUtils.fakes.saveFakeImovelWithMainPicture
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.amshove.kluent.shouldBeEqualTo
import org.amshove.kluent.shouldBeInstanceOf
import org.amshove.kluent.shouldBeNull
import org.amshove.kluent.shouldContainSame
import org.amshove.kluent.shouldNotBeNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class PeriodoOcupadoDetailsReadDataSourceTest : IntegrationTest() {
    private lateinit var sut: PeriodoOcupadoDetailsReadDataSource

    @Before
    fun setUp() {
        sut = db.periodoOcupadoDetailsReadDataSource()
    }

    @Test
    fun deveExibirImovelComFotoPrincipalQuandoDetalhesDaEstadiaSaoAbertos(): Unit =
        runBlocking(Dispatchers.Default) {
            val (imovelId, mainPictureUri) = db.saveFakeImovelWithMainPicture()
            val clienteId = db.saveFakeCliente()
            val estadiaId = db.insertFakePeriodoOcupado(imovelId = imovelId, clienteId = clienteId)

            val periodoOcupado = watchPeriodoOcupado(estadiaId)

            periodoOcupado.imovel.id shouldBeEqualTo imovelId
            periodoOcupado.imovel.mainPictureUriString shouldBeEqualTo mainPictureUri
            periodoOcupado.imovel.type shouldBeEqualTo ImovelType.Apartment
        }

    @Test
    fun deveExibirImovelSemFotoQuandoImovelNaoTemFotoPrincipal(): Unit =
        runBlocking(Dispatchers.Default) {
            val estadiaId = db.insertFakePeriodoOcupado(
                imovelId = db.saveFakeImovelId(),
                clienteId = db.saveFakeCliente(),
            )

            watchPeriodoOcupado(estadiaId).imovel.mainPictureUriString.shouldBeNull()
        }

    @Test
    fun deveExibirClienteQuandoDetalhesDaEstadiaSaoAbertos(): Unit =
        runBlocking(Dispatchers.Default) {
            val clienteId = db.saveFakeCliente(name = "Maria", city = "Palhoça")
            val estadiaId = db.insertFakePeriodoOcupado(
                imovelId = db.saveFakeImovelId(),
                clienteId = clienteId,
            )

            val periodoOcupado = watchPeriodoOcupado(estadiaId)

            periodoOcupado.isPeriodoIndisponivel shouldBeEqualTo false

            val cliente = periodoOcupado.cliente.shouldNotBeNull()

            cliente.id shouldBeEqualTo clienteId
            cliente.name shouldBeEqualTo "Maria"
            cliente.city shouldBeEqualTo "Palhoça"
        }

    @Test
    fun deveExibirPeriodoIndisponivelSemClienteQuandoPeriodoNaoTemHospede(): Unit =
        runBlocking(Dispatchers.Default) {
            val estadiaId = db.insertFakePeriodoOcupado(
                imovelId = db.saveFakeImovelId(),
                clienteId = null,
            )

            val periodoOcupado = watchPeriodoOcupado(estadiaId)

            periodoOcupado.isPeriodoIndisponivel shouldBeEqualTo true
            periodoOcupado.cliente.shouldBeNull()
        }

    @Test
    fun deveExibirArquivosQuandoEstadiaTemArquivos(): Unit =
        runBlocking(Dispatchers.Default) {
            val estadiaId = db.insertFakePeriodoOcupado(
                imovelId = db.saveFakeImovelId(),
                clienteId = db.saveFakeCliente(),
            )
            insertEstadiaFile(estadiaId, uri = "content://contrato", name = "contrato.pdf")
            insertEstadiaFile(estadiaId, uri = "content://comprovante", name = "comprovante.png")

            val periodoOcupado = watchPeriodoOcupado(estadiaId)

            periodoOcupado.files.map { it.uriString to it.name } shouldContainSame listOf(
                "content://contrato" to "contrato.pdf",
                "content://comprovante" to "comprovante.png",
            )
        }

    @Test
    fun deveNaoExibirArquivosDeOutraEstadiaQuandoOutraEstadiaTemArquivos(): Unit =
        runBlocking(Dispatchers.Default) {
            val imovelId = db.saveFakeImovelId()
            val clienteId = db.saveFakeCliente()

            val estadiaId = db.insertFakePeriodoOcupado(imovelId = imovelId, clienteId = clienteId)
            val otherEstadiaId = db.insertFakePeriodoOcupado(
                imovelId = imovelId,
                clienteId = clienteId,
            )
            insertEstadiaFile(otherEstadiaId, uri = "content://outra", name = "outra.pdf")

            watchPeriodoOcupado(estadiaId).files shouldBeEqualTo emptyList()
        }

    @Test
    fun deveExibirMovimentacoesFinanceirasQuandoEstadiaTemMovimentacoes(): Unit =
        runBlocking(Dispatchers.Default) {
            val estadiaId = db.insertFakePeriodoOcupado(
                imovelId = db.saveFakeImovelId(),
                clienteId = db.saveFakeCliente(),
            )
            insertMovimentacaoFinanceira(estadiaId, amount = 500, description = "Sinal")
            insertMovimentacaoFinanceira(estadiaId, amount = 1200, description = null)

            val movimentacoes = watchPeriodoOcupado(estadiaId).movimentacoesFinanceiras

            movimentacoes.map { it.amount to it.description } shouldContainSame listOf(
                500.toDecimal() to "Sinal",
                1200.toDecimal() to null,
            )
            movimentacoes.map { it.date }.distinct() shouldBeEqualTo
                listOf(AppDate(LocalDate.of(2030, 1, 10)))
        }

    @Test
    fun deveExibirDadosDaEstadiaQuandoDetalhesDaEstadiaSaoAbertos(): Unit =
        runBlocking(Dispatchers.Default) {
            val estadiaId = db.insertFakePeriodoOcupado(
                imovelId = db.saveFakeImovelId(),
                clienteId = db.saveFakeCliente(),
                guests = 4,
                observations = "Chega de madrugada",
                vehicleMake = "Fiat",
                vehicleColor = "Prata",
                vehicleLicensePlate = "ABC1D23",
                totalPrice = 3000,
                commission = 300,
            )

            val periodoOcupado = watchPeriodoOcupado(estadiaId)

            periodoOcupado.guests shouldBeEqualTo 4
            periodoOcupado.observations shouldBeEqualTo "Chega de madrugada"

            periodoOcupado.vehicleMake shouldBeEqualTo "Fiat"
            periodoOcupado.vehicleColor shouldBeEqualTo "Prata"
            periodoOcupado.vehicleLicensePlate shouldBeEqualTo "ABC1D23"

            periodoOcupado.totalPrice shouldBeEqualTo 3000.toDecimal()
            periodoOcupado.commission shouldBeEqualTo 300.toDecimal()

            periodoOcupado.checkInDateTime shouldBeEqualTo fakePeriodoOcupadoCheckIn
            periodoOcupado.checkInHourMinute shouldBeEqualTo (14 to 30)
            periodoOcupado.checkOutDateTime shouldBeEqualTo fakePeriodoOcupadoCheckIn.plusDays(3)
        }

    @Test
    fun deveExibirCamposOpcionaisNulosQuandoEstadiaNaoTemCamposOpcionais(): Unit =
        runBlocking(Dispatchers.Default) {
            val estadiaId = db.insertFakePeriodoOcupado(
                imovelId = db.saveFakeImovelId(),
                clienteId = db.saveFakeCliente(),
            )

            val periodoOcupado = watchPeriodoOcupado(estadiaId)

            periodoOcupado.observations.shouldBeNull()
            periodoOcupado.guests.shouldBeNull()

            periodoOcupado.vehicleMake.shouldBeNull()
            periodoOcupado.vehicleColor.shouldBeNull()
            periodoOcupado.vehicleLicensePlate.shouldBeNull()
        }

    @Test
    fun deveExibirStatusDaEstadiaQuandoCheckInECheckOutSaoRegistrados(): Unit =
        runBlocking(Dispatchers.Default) {
            val imovelId = db.saveFakeImovelId()
            val clienteId = db.saveFakeCliente()

            val upcomingId = db.insertFakePeriodoOcupado(
                imovelId,
                clienteId,
                status = StatusEstadia.Upcoming,
            )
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

            watchPeriodoOcupado(upcomingId).isCheckInDone shouldBeEqualTo false
            watchPeriodoOcupado(upcomingId).isCheckOutDone shouldBeEqualTo false

            watchPeriodoOcupado(inProgressId).isCheckInDone shouldBeEqualTo true
            watchPeriodoOcupado(inProgressId).isCheckOutDone shouldBeEqualTo false

            watchPeriodoOcupado(finishedId).isCheckInDone shouldBeEqualTo true
            watchPeriodoOcupado(finishedId).isCheckOutDone shouldBeEqualTo true
        }

    @Test
    fun deveEmitirNuloQuandoPeriodoOcupadoNaoExiste(): Unit = runBlocking(Dispatchers.Default) {
        sut.watchPeriodoOcupado(periodoOcupadoId = 999L).first()
            .shouldBeInstanceOf<AppResult.Success<*>>()
            .data.shouldBeNull()
    }

    @Test
    fun deveEmitirNuloQuandoPeriodoOcupadoFoiExcluido(): Unit = runBlocking(Dispatchers.Default) {
        val estadiaId = db.insertFakePeriodoOcupado(
            imovelId = db.saveFakeImovelId(),
            clienteId = db.saveFakeCliente(),
        )
        db.estadiaSharedWriteDataSource().delete(estadiaId)

        sut.watchPeriodoOcupado(estadiaId).first()
            .shouldBeInstanceOf<AppResult.Success<*>>()
            .data.shouldBeNull()
    }

    @Test
    fun deveFalharQuandoImovelDoPeriodoOcupadoFoiExcluido(): Unit =
        runBlocking(Dispatchers.Default) {
            val imovelId = db.saveFakeImovelId()
            val estadiaId = db.insertFakePeriodoOcupado(
                imovelId = imovelId,
                clienteId = db.saveFakeCliente(),
            )
            db.imovelSharedWriteDataSource().delete(imovelId)

            sut.watchPeriodoOcupado(estadiaId).first().shouldBeInstanceOf<AppResult.Error>()
        }

    @Test
    fun deveFalharQuandoClienteDaEstadiaFoiExcluido(): Unit = runBlocking(Dispatchers.Default) {
        val clienteId = db.saveFakeCliente()
        val estadiaId = db.insertFakePeriodoOcupado(
            imovelId = db.saveFakeImovelId(),
            clienteId = clienteId,
        )
        db.clienteWriteDataSource().delete(clienteId)

        sut.watchPeriodoOcupado(estadiaId).first().shouldBeInstanceOf<AppResult.Error>()
    }

    @Test
    fun deveEmitirDeNovoQuandoCheckInEhRegistrado(): Unit = runBlocking(Dispatchers.Default) {
        val estadiaId = db.insertFakePeriodoOcupado(
            imovelId = db.saveFakeImovelId(),
            clienteId = db.saveFakeCliente(),
        )
        sut.watchPeriodoOcupado(estadiaId).test {
            awaitItem()

            db.estadiaSharedWriteDataSource().registerCheckIn(estadiaId)

            val periodoOcupado = awaitItem().shouldBeInstanceOf<AppResult.Success<*>>()
                .data.shouldNotBeNull().shouldBeInstanceOf<PeriodoOcupadoReadModel>()
            periodoOcupado.isCheckInDone shouldBeEqualTo true
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun deveEmitirDeNovoQuandoArquivoEhAdicionadoNaEstadia(): Unit =
        runBlocking(Dispatchers.Default) {
            val estadiaId = db.insertFakePeriodoOcupado(
                imovelId = db.saveFakeImovelId(),
                clienteId = db.saveFakeCliente(),
            )
            sut.watchPeriodoOcupado(estadiaId).test {
                awaitItem()

                insertEstadiaFile(estadiaId, uri = "content://contrato", name = "contrato.pdf")

                val periodoOcupado = awaitItem().shouldBeInstanceOf<AppResult.Success<*>>()
                    .data.shouldNotBeNull().shouldBeInstanceOf<PeriodoOcupadoReadModel>()
                periodoOcupado.files.map { it.name } shouldBeEqualTo listOf("contrato.pdf")
                cancelAndIgnoreRemainingEvents()
            }
        }

    private suspend fun watchPeriodoOcupado(periodoOcupadoId: Long): PeriodoOcupadoReadModel =
        sut.watchPeriodoOcupado(periodoOcupadoId).first()
            .shouldBeInstanceOf<AppResult.Success<*>>()
            .data.shouldNotBeNull().shouldBeInstanceOf<PeriodoOcupadoReadModel>()

    private suspend fun insertEstadiaFile(estadiaId: Long, uri: String, name: String) {
        db.insertEstadiaFileOrm(
            EstadiaFileOrm(
                id = null,
                estadiaFileUri = uri,
                estadiaFileName = name,
                estadiaId = estadiaId,
            )
        )
    }

    private suspend fun insertMovimentacaoFinanceira(
        estadiaId: Long,
        amount: Int,
        description: String?,
    ) {
        db.insertMovimentacaoFinanceiraOrm(
            MovimentacaoFinanceiraOrm(
                id = null,
                transferDate = AppDate(LocalDate.of(2030, 1, 10)),
                amount = amount.toDecimal(),
                description = description,
                estadiaId = estadiaId,
            )
        )
    }
}
