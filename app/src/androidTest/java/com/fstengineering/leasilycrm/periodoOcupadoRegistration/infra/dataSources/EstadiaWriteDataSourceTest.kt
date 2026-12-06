package com.fstengineering.leasilycrm.periodoOcupadoRegistration.infra.dataSources

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.models.EstadiaReadModel
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.models.PeriodoOcupadoReadModel
import com.fstengineering.leasilycrm.testUtils.IntegrationTest
import com.fstengineering.leasilycrm.testUtils.fakes.createFakeEstadia
import com.fstengineering.leasilycrm.testUtils.fakes.saveFakeCliente
import com.fstengineering.leasilycrm.testUtils.fakes.saveFakeEstadia
import com.fstengineering.leasilycrm.testUtils.fakes.saveFakeImovelId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.amshove.kluent.shouldBeEqualTo
import org.amshove.kluent.shouldBeInstanceOf
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class EstadiaWriteDataSourceTest : IntegrationTest() {
    private lateinit var sut: EstadiaWriteDataSource

    @Before
    fun setUp() {
        sut = db.estadiaWriteDataSource()
    }

    // region save

    @Test
    fun deveSalvarEstadiaComArquivosQuandoEstadiaEhCadastrada(): Unit =
        runBlocking(Dispatchers.Default) {
            val imovelId = db.saveFakeImovelId()
            val clienteId = db.saveFakeCliente()
            val estadia = createFakeEstadia(
                imovelId = imovelId,
                clienteId = clienteId,
                id = 5L,
                fileNames = listOf("contrato"),
            )

            sut.save(estadia).shouldBeInstanceOf<AppResult.Success<*>>()

            val stored = getEstadia(5L)

            stored.imovel?.id shouldBeEqualTo imovelId
            stored.cliente?.id shouldBeEqualTo clienteId
            stored.files?.map { it.name } shouldBeEqualTo listOf("contrato")
        }

    @Test
    fun deveSalvarEstadiaComIdGeradoQuandoEstadiaNaoTemId(): Unit =
        runBlocking(Dispatchers.Default) {
            val imovelId = db.saveFakeImovelId()
            val estadia = createFakeEstadia(
                imovelId = imovelId,
                clienteId = db.saveFakeCliente(),
                id = null,
                fileNames = listOf("contrato"),
            )

            sut.save(estadia).shouldBeInstanceOf<AppResult.Success<*>>()

            db.periodoOcupadoRegistrationReadDataSource().getPeriodosOcupados(imovelId)
                .shouldBeInstanceOf<AppResult.Success<List<PeriodoOcupadoReadModel>>>()
                .data.size shouldBeEqualTo 1
        }

    @Test
    fun deveAtualizarEstadiaQuandoSalvaComMesmoId(): Unit =
        runBlocking(Dispatchers.Default) {
            val imovelId = db.saveFakeImovelId()
            val clienteId = db.saveFakeCliente()
            val estadiaId = db.saveFakeEstadia(imovelId, clienteId, observations = "Antes")

            db.saveFakeEstadia(imovelId, clienteId, id = estadiaId, observations = "Depois")

            getEstadia(estadiaId).observations shouldBeEqualTo "Depois"
        }

    @Test
    fun deveFalharQuandoEstadiaEhSalvaComImovelInexistente(): Unit =
        runBlocking(Dispatchers.Default) {
            val estadia = createFakeEstadia(
                imovelId = 987_654L,
                clienteId = db.saveFakeCliente(),
                id = 5L,
            )

            sut.save(estadia).shouldBeInstanceOf<AppResult.Error>()
        }

    // endregion

    private suspend fun getEstadia(estadiaId: Long): EstadiaReadModel =
        db.periodoOcupadoRegistrationReadDataSource().getEstadia(estadiaId)
            .shouldBeInstanceOf<AppResult.Success<EstadiaReadModel>>().data
}
