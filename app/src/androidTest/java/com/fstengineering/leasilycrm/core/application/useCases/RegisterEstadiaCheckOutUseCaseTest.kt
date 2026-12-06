package com.fstengineering.leasilycrm.core.application.useCases

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.core.domain.valueObjects.StatusEstadia
import com.fstengineering.leasilycrm.core.infra.adapters.DatabaseAdapter
import com.fstengineering.leasilycrm.testUtils.IntegrationTest
import com.fstengineering.leasilycrm.testUtils.fakes.insertFakeEstadia
import com.fstengineering.leasilycrm.testUtils.fakes.saveFakeAtendimento
import com.fstengineering.leasilycrm.testUtils.fakes.saveFakeCliente
import com.fstengineering.leasilycrm.testUtils.fakes.saveFakeImovelId
import com.fstengineering.leasilycrm.testUtils.fakes.selectEstadiaStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.amshove.kluent.shouldBeEqualTo
import org.amshove.kluent.shouldBeInstanceOf
import org.amshove.kluent.shouldNotBeNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RegisterEstadiaCheckOutUseCaseTest : IntegrationTest() {
    private lateinit var sut: RegisterEstadiaCheckOutUseCase

    @Before
    fun setUp() {
        sut = RegisterEstadiaCheckOutUseCase(
            databaseAdapter = DatabaseAdapter(db = db),
            estadiaSharedWriteDataSource = db.estadiaSharedWriteDataSource(),
            atendimentoSharedWriteDataSource = db.atendimentoSharedWriteDataSource(),
        )
    }

    @Test
    fun deveFinalizarEstadiaEAtendimentoDoClienteQuandoCheckOutEhRegistrado(): Unit =
        runBlocking(Dispatchers.Default) {
            val clienteId = db.saveFakeCliente()
            val estadiaId = insertEstadia(clienteId, StatusEstadia.CheckInDone)
            db.saveFakeAtendimento(clienteId, isFinished = false)

            sut(estadiaId = estadiaId, clienteId = clienteId)
                .shouldBeInstanceOf<AppResult.Success<*>>()

            db.selectEstadiaStatus(estadiaId) shouldBeEqualTo StatusEstadia.CheckOutDone.id
            isAtendimentoFinished(clienteId) shouldBeEqualTo true
        }

    @Test
    fun deveFinalizarSoAEstadiaQuandoCheckOutEhRegistradoSemCliente(): Unit =
        runBlocking(Dispatchers.Default) {
            val estadiaId = insertEstadia(db.saveFakeCliente(), StatusEstadia.CheckInDone)

            sut(estadiaId = estadiaId, clienteId = null)
                .shouldBeInstanceOf<AppResult.Success<*>>()

            db.selectEstadiaStatus(estadiaId) shouldBeEqualTo StatusEstadia.CheckOutDone.id
        }

    @Test
    fun deveManterEstadiaEmAndamentoQuandoCheckOutEhRegistradoEFinalizarAtendimentoFalha(): Unit =
        runBlocking(Dispatchers.Default) {
            val clienteId = db.saveFakeCliente()
            val estadiaId = insertEstadia(clienteId, StatusEstadia.CheckInDone)
            db.saveFakeAtendimento(clienteId, isFinished = false)

            makeAtendimentoUpdateFail()

            sut(estadiaId = estadiaId, clienteId = clienteId)
                .shouldBeInstanceOf<AppResult.Error>()

            db.selectEstadiaStatus(estadiaId) shouldBeEqualTo StatusEstadia.CheckInDone.id
            isAtendimentoFinished(clienteId) shouldBeEqualTo false
        }

    private suspend fun insertEstadia(clienteId: Long, status: StatusEstadia): Long =
        db.insertFakeEstadia(
            clienteId = clienteId,
            imovelId = db.saveFakeImovelId(),
            status = status,
        )

    private suspend fun isAtendimentoFinished(clienteId: Long): Boolean =
        (db.clienteDetailsReadDataSource().watchCliente(clienteId).first() as AppResult.Success)
            .data.shouldNotBeNull().atendimentos.single().isFinished

    private fun makeAtendimentoUpdateFail() {
        // O trigger faz o banco recusar a atualização, como faria uma violação de constraint
        db.openHelper.writableDatabase.execSQL(
            """
            CREATE TRIGGER fail_atendimento_update BEFORE UPDATE ON atendimentos
            BEGIN SELECT RAISE(ABORT, 'atendimento update failed'); END
            """
        )
    }
}
