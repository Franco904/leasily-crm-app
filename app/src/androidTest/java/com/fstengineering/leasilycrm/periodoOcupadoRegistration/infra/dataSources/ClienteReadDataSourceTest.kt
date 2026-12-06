package com.fstengineering.leasilycrm.periodoOcupadoRegistration.infra.dataSources

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.core.domain.valueObjects.StatusEstadia
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.models.ClienteReadModel
import com.fstengineering.leasilycrm.testUtils.IntegrationTest
import com.fstengineering.leasilycrm.testUtils.fakes.insertFakeEstadia
import com.fstengineering.leasilycrm.testUtils.fakes.saveFakeCliente
import com.fstengineering.leasilycrm.testUtils.fakes.saveFakeImovelId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.amshove.kluent.shouldBeEqualTo
import org.amshove.kluent.shouldBeInstanceOf
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ClienteReadDataSourceTest : IntegrationTest() {
    private lateinit var sut: ClienteReadDataSource

    @Before
    fun setUp() {
        sut = db.periodoOcupadoRegistrationClienteReadDataSource()
    }

    @Test
    fun deveListarSoClientesSemEstadiaAtivaEmOrdemAlfabeticaQuandoHospedeEhSelecionado(): Unit =
        runBlocking(Dispatchers.Default) {
            val lead = db.saveFakeCliente(name = "Bruno")

            val antigo = db.saveFakeCliente(name = "Alice")
            db.insertFakeEstadia(antigo, db.saveFakeImovelId(), StatusEstadia.CheckOutDone)

            val comEstadiaAtiva = db.saveFakeCliente(name = "Carlos")
            db.insertFakeEstadia(comEstadiaAtiva, db.saveFakeImovelId(), StatusEstadia.Upcoming)

            val result =
                sut.getClientesWithoutEstadiaAtiva(matching = null, currentClienteId = null)

            result.shouldBeInstanceOf<AppResult.Success<*>>().data
                .let { (it as List<*>).filterIsInstance<ClienteReadModel>() }
                .map { it.id } shouldBeEqualTo listOf(antigo, lead)
        }

    @Test
    fun deveIncluirOHospedeDaEstadiaEditadaQuandoHospedeEhSelecionado(): Unit =
        runBlocking(Dispatchers.Default) {
            val comEstadiaAtiva = db.saveFakeCliente(name = "Carlos")
            db.insertFakeEstadia(comEstadiaAtiva, db.saveFakeImovelId(), StatusEstadia.Upcoming)

            val result = sut.getClientesWithoutEstadiaAtiva(
                matching = null,
                currentClienteId = comEstadiaAtiva,
            )

            result.shouldBeInstanceOf<AppResult.Success<*>>().data
                .let { (it as List<*>).filterIsInstance<ClienteReadModel>() }
                .map { it.id } shouldBeEqualTo listOf(comEstadiaAtiva)
        }

    @Test
    fun deveBuscarClientePorIdQuandoEstadiaEhEditada(): Unit = runBlocking(Dispatchers.Default) {
        val clienteId = db.saveFakeCliente(name = "Maria", city = "Palhoça")

        val result = sut.getCliente(clienteId)

        result.shouldBeInstanceOf<AppResult.Success<*>>().data shouldBeEqualTo
            ClienteReadModel(id = clienteId, name = "Maria", city = "Palhoça")
    }
}
