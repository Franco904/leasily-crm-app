package com.fstengineering.leasilycrm.clienteDetails.infra.dataSources

import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import com.fstengineering.leasilycrm.clienteDetails.application.models.ClienteReadModel
import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.core.domain.valueObjects.ImovelCharacteristic
import com.fstengineering.leasilycrm.core.domain.valueObjects.StatusEstadia
import com.fstengineering.leasilycrm.testUtils.IntegrationTest
import com.fstengineering.leasilycrm.testUtils.fakes.insertFakeEstadia
import com.fstengineering.leasilycrm.testUtils.fakes.saveFakeAtendimento
import com.fstengineering.leasilycrm.testUtils.fakes.saveFakeCliente
import com.fstengineering.leasilycrm.testUtils.fakes.saveFakeImovelId
import com.fstengineering.leasilycrm.testUtils.fakes.saveFakeImovelWithMainPicture
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.amshove.kluent.shouldBeEqualTo
import org.amshove.kluent.shouldBeInstanceOf
import org.amshove.kluent.shouldBeNull
import org.amshove.kluent.shouldNotBeNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ClienteDetailsReadDataSourceTest : IntegrationTest() {
    private lateinit var sut: ClienteDetailsReadDataSource

    @Before
    fun setUp() {
        sut = db.clienteDetailsReadDataSource()
    }

    @Test
    fun deveExibirDadosDeContatoQuandoDetalhesDoClienteSaoAbertos(): Unit =
        runBlocking(Dispatchers.Default) {
            val clienteId = db.saveFakeCliente(name = "Maria", city = "Palhoça", tag = "VIP")

            val cliente = watchCliente(clienteId)

            cliente.name shouldBeEqualTo "Maria"
            cliente.city shouldBeEqualTo "Palhoça"
            cliente.tag shouldBeEqualTo "VIP"

            cliente.isLead shouldBeEqualTo true
            cliente.isOld shouldBeEqualTo false
        }

    @Test
    fun deveExibirDocumentoEOrigemDoContatoQuandoDetalhesDoClienteSaoAbertos(): Unit =
        runBlocking(Dispatchers.Default) {
            val clienteId = db.saveFakeCliente(
                identityDocument = "123.456.789-00",
                origemContato = "Instagram",
            )

            val cliente = watchCliente(clienteId)

            cliente.identityDocument shouldBeEqualTo "123.456.789-00"
            cliente.origemContato shouldBeEqualTo "Instagram"
        }

    @Test
    fun deveExibirAtendimentoAtualEEstadiasPassadasQuandoClienteTemHistorico(): Unit =
        runBlocking(Dispatchers.Default) {
            val clienteId = db.saveFakeCliente()
            val atendimentoId = db.saveFakeAtendimento(clienteId, isFinished = false)
            val estadiaId =
                db.insertFakeEstadia(clienteId, db.saveFakeImovelId(), StatusEstadia.CheckOutDone)

            val cliente = watchCliente(clienteId)

            cliente.atendimentos.single().id shouldBeEqualTo atendimentoId
            cliente.atendimentos.single().isFinished shouldBeEqualTo false

            cliente.estadias.single().id shouldBeEqualTo estadiaId
            cliente.estadias.single().isCheckOutDone shouldBeEqualTo true
            cliente.isLead shouldBeEqualTo true
        }

    @Test
    fun deveMarcarClienteComoHospedeAntigoQuandoSoTemEstadiasFinalizadas(): Unit =
        runBlocking(Dispatchers.Default) {
            val clienteId = db.saveFakeCliente()
            db.insertFakeEstadia(clienteId, db.saveFakeImovelId(), StatusEstadia.CheckOutDone)

            val cliente = watchCliente(clienteId)

            cliente.isOld shouldBeEqualTo true
            cliente.isLead shouldBeEqualTo false
        }

    @Test
    fun deveDeixarDeExibirAtendimentoQuandoAtendimentoEExcluido(): Unit =
        runBlocking(Dispatchers.Default) {
            val clienteId = db.saveFakeCliente()
            val atendimentoId = db.saveFakeAtendimento(clienteId, isFinished = false)

            db.atendimentoSharedWriteDataSource().delete(atendimentoId)
                .shouldBeInstanceOf<AppResult.Success<*>>()

            watchCliente(clienteId).atendimentos shouldBeEqualTo emptyList()
        }

    @Test
    fun deveEmitirNuloQuandoClienteFoiExcluido(): Unit = runBlocking(Dispatchers.Default) {
        val clienteId = db.saveFakeCliente()
        db.clienteWriteDataSource().delete(clienteId)

        sut.watchCliente(clienteId).first()
            .shouldBeInstanceOf<AppResult.Success<*>>()
            .data.shouldBeNull()
    }

    @Test
    fun deveEmitirDeNovoQuandoInteracaoEhRegistradaNoAtendimento(): Unit =
        runBlocking(Dispatchers.Default) {
            val clienteId = db.saveFakeCliente()
            val atendimentoId = db.saveFakeAtendimento(clienteId, isFinished = false)
            sut.watchCliente(clienteId).test {
                awaitItem()

                db.saveFakeAtendimento(
                    clienteId,
                    id = atendimentoId,
                    interacoesTitles = listOf("Ligação")
                )

                val cliente = awaitItem().shouldBeInstanceOf<AppResult.Success<*>>()
                    .data.shouldNotBeNull().shouldBeInstanceOf<ClienteReadModel>()
                cliente.atendimentos.single().interacoes.map { it.title } shouldBeEqualTo
                    listOf("Ligação")
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun deveExibirFotoDoImovelEnviadoEPreferenciasDoAtendimentoQuandoAtendimentoTemImovelEnviado(): Unit =
        runBlocking(Dispatchers.Default) {
            val clienteId = db.saveFakeCliente()
            val atendimentoId = db.saveFakeAtendimento(clienteId, isFinished = false)
            val (imovelId, mainPictureUri) = db.saveFakeImovelWithMainPicture()
            db.saveFakeAtendimento(
                clienteId,
                id = atendimentoId,
                imoveisEnviadosIds = listOf(imovelId),
                preferredNeighborhoods = listOf("Campeche"),
                preferredImovelCharacteristics = listOf(ImovelCharacteristic.Balcony),
            )

            val atendimento = watchCliente(clienteId).atendimentos.single()

            atendimento.imoveisEnviados.single().mainPictureUriString shouldBeEqualTo mainPictureUri
            atendimento.preferredNeighborhoods shouldBeEqualTo listOf("Campeche")
            atendimento.preferredImovelCharacteristics shouldBeEqualTo
                listOf(ImovelCharacteristic.Balcony)
        }

    @Test
    fun deveNaoExibirImovelEnviadoQuandoImovelEExcluido(): Unit =
        runBlocking(Dispatchers.Default) {
            val clienteId = db.saveFakeCliente()
            val atendimentoId = db.saveFakeAtendimento(clienteId, isFinished = false)

            val keptImovelId = db.saveFakeImovelId()
            val deletedImovelId = db.saveFakeImovelId()
            db.saveFakeAtendimento(
                clienteId,
                id = atendimentoId,
                imoveisEnviadosIds = listOf(keptImovelId, deletedImovelId),
            )
            db.imovelSharedWriteDataSource().delete(deletedImovelId)
                .shouldBeInstanceOf<AppResult.Success<*>>()

            val cliente = watchCliente(clienteId)

            cliente.atendimentos.single().imoveisEnviados.map { it.id } shouldBeEqualTo
                listOf(keptImovelId)
        }

    @Test
    fun deveNaoExibirEstadiaQuandoEstadiaEExcluida(): Unit =
        runBlocking(Dispatchers.Default) {
            val clienteId = db.saveFakeCliente()
            val imovelId = db.saveFakeImovelId()
            val keptEstadiaId =
                db.insertFakeEstadia(clienteId, imovelId, StatusEstadia.CheckOutDone)
            val deletedEstadiaId =
                db.insertFakeEstadia(clienteId, imovelId, StatusEstadia.CheckOutDone)
            db.estadiaSharedWriteDataSource().delete(deletedEstadiaId)

            val cliente = watchCliente(clienteId)

            cliente.estadias.map { it.id } shouldBeEqualTo listOf(keptEstadiaId)
        }

    private suspend fun watchCliente(clienteId: Long): ClienteReadModel =
        sut.watchCliente(clienteId).first()
            .shouldBeInstanceOf<AppResult.Success<*>>()
            .data.shouldNotBeNull().shouldBeInstanceOf<ClienteReadModel>()
}
