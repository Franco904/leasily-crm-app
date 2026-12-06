package com.fstengineering.leasilycrm.core.infra.adapters

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.core.domain.utils.ApplicationError
import com.fstengineering.leasilycrm.core.domain.valueObjects.StatusEstadia
import com.fstengineering.leasilycrm.testUtils.IntegrationTest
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
class DatabaseAdapterTest : IntegrationTest() {
    private lateinit var sut: DatabaseAdapter

    @Before
    fun setUp() {
        sut = DatabaseAdapter(db = db)
    }

    @Test
    fun deveConfirmarEscritasQuandoBlocoDevolveSucesso(): Unit =
        runBlocking(Dispatchers.Default) {
            val estadiaId = insertEstadia(StatusEstadia.CheckInDone)

            val result = sut.transaction {
                db.estadiaSharedWriteDataSource().registerCheckOut(estadiaId)
            }

            result.shouldBeInstanceOf<AppResult.Success<*>>()
            statusOf(estadiaId) shouldBeEqualTo StatusEstadia.CheckOutDone.id
        }

    @Test
    fun deveDesfazerEscritasQuandoBlocoDevolveErro(): Unit =
        runBlocking(Dispatchers.Default) {
            val estadiaId = insertEstadia(StatusEstadia.CheckInDone)

            val result = sut.transaction {
                db.estadiaSharedWriteDataSource().registerCheckOut(estadiaId)

                AppResult.Error(error = ApplicationError.Unknown)
            }

            result shouldBeEqualTo AppResult.Error(error = ApplicationError.Unknown)
            statusOf(estadiaId) shouldBeEqualTo StatusEstadia.CheckInDone.id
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
