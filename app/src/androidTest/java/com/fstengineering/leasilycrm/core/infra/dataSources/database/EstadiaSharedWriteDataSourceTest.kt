package com.fstengineering.leasilycrm.core.infra.dataSources.database

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.core.domain.valueObjects.StatusEstadia
import com.fstengineering.leasilycrm.testUtils.IntegrationTest
import com.fstengineering.leasilycrm.testUtils.fakes.existsEstadiaNotDeleted
import com.fstengineering.leasilycrm.testUtils.fakes.insertFakeEstadia
import com.fstengineering.leasilycrm.testUtils.fakes.saveFakeCliente
import com.fstengineering.leasilycrm.testUtils.fakes.saveFakeImovelId
import com.fstengineering.leasilycrm.testUtils.fakes.selectEstadiaStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.amshove.kluent.shouldBeEqualTo
import org.amshove.kluent.shouldBeInstanceOf
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class EstadiaSharedWriteDataSourceTest : IntegrationTest() {
    private lateinit var sut: EstadiaSharedWriteDataSource

    @Before
    fun setUp() {
        sut = db.estadiaSharedWriteDataSource()
    }

    @Test
    fun deveTransicionarParaEmAndamentoQuandoRegistraCheckIn(): Unit =
        runBlocking(Dispatchers.Default) {
            val estadiaId = insertEstadia(StatusEstadia.Upcoming)

            sut.registerCheckIn(estadiaId).shouldBeInstanceOf<AppResult.Success<*>>()

            statusOf(estadiaId) shouldBeEqualTo StatusEstadia.CheckInDone.id
        }

    @Test
    fun deveVoltarParaAguardandoCheckInQuandoDesfazCheckIn(): Unit =
        runBlocking(Dispatchers.Default) {
            val estadiaId = insertEstadia(StatusEstadia.CheckInDone)

            sut.undoRegisterCheckIn(estadiaId).shouldBeInstanceOf<AppResult.Success<*>>()

            statusOf(estadiaId) shouldBeEqualTo StatusEstadia.Upcoming.id
        }

    @Test
    fun deveTransicionarParaFinalizadaQuandoRegistraCheckOut(): Unit =
        runBlocking(Dispatchers.Default) {
            val estadiaId = insertEstadia(StatusEstadia.CheckInDone)

            sut.registerCheckOut(estadiaId).shouldBeInstanceOf<AppResult.Success<*>>()

            statusOf(estadiaId) shouldBeEqualTo StatusEstadia.CheckOutDone.id
        }

    @Test
    fun deveVoltarParaEmAndamentoQuandoDesfazCheckOut(): Unit =
        runBlocking(Dispatchers.Default) {
            val estadiaId = insertEstadia(StatusEstadia.CheckOutDone)

            sut.undoRegisterCheckOut(estadiaId).shouldBeInstanceOf<AppResult.Success<*>>()

            statusOf(estadiaId) shouldBeEqualTo StatusEstadia.CheckInDone.id
        }

    @Test
    fun deveExcluirEstadiaQuandoDeleta(): Unit =
        runBlocking(Dispatchers.Default) {
            val estadiaId = insertEstadia(StatusEstadia.Upcoming)

            sut.delete(estadiaId).shouldBeInstanceOf<AppResult.Success<*>>()

            db.existsEstadiaNotDeleted(estadiaId) shouldBeEqualTo false
        }

    private suspend fun insertEstadia(status: StatusEstadia): Long =
        db.insertFakeEstadia(
            clienteId = db.saveFakeCliente(),
            imovelId = db.saveFakeImovelId(),
            status = status,
        )

    private suspend fun statusOf(estadiaId: Long): Int? =
        db.selectEstadiaStatus(estadiaId)
}
