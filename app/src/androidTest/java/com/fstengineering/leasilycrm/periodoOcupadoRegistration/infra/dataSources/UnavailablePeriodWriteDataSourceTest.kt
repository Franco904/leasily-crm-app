package com.fstengineering.leasilycrm.periodoOcupadoRegistration.infra.dataSources

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.core.domain.valueObjects.AppDateTime
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.models.PeriodoOcupadoReadModel
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.domain.entities.UnavailablePeriod
import com.fstengineering.leasilycrm.testUtils.IntegrationTest
import com.fstengineering.leasilycrm.testUtils.fakes.fakePeriodoOcupadoCheckIn
import com.fstengineering.leasilycrm.testUtils.fakes.saveFakeImovelId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.amshove.kluent.shouldBeEqualTo
import org.amshove.kluent.shouldBeInstanceOf
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class UnavailablePeriodWriteDataSourceTest : IntegrationTest() {
    private lateinit var sut: UnavailablePeriodWriteDataSource

    @Before
    fun setUp() {
        sut = db.unavailablePeriodWriteDataSource()
    }

    // region save

    @Test
    fun deveSalvarPeriodoIndisponivelQuandoPeriodoIndisponivelEhCadastrado(): Unit =
        runBlocking(Dispatchers.Default) {
            val imovelId = db.saveFakeImovelId()
            val unavailablePeriod = createUnavailablePeriod(imovelId = imovelId, id = 7L)

            sut.save(unavailablePeriod).shouldBeInstanceOf<AppResult.Success<*>>()

            getPeriodosOcupados(imovelId).map { it.estadiaId } shouldBeEqualTo listOf(7L)
        }

    @Test
    fun deveSalvarPeriodoIndisponivelComIdGeradoQuandoPeriodoIndisponivelNaoTemId(): Unit =
        runBlocking(Dispatchers.Default) {
            val imovelId = db.saveFakeImovelId()

            sut.save(createUnavailablePeriod(imovelId = imovelId, id = null))
                .shouldBeInstanceOf<AppResult.Success<*>>()

            getPeriodosOcupados(imovelId).size shouldBeEqualTo 1
        }

    @Test
    fun deveAtualizarPeriodoIndisponivelQuandoSalvoComMesmoId(): Unit =
        runBlocking(Dispatchers.Default) {
            val imovelId = db.saveFakeImovelId()
            val laterCheckIn = fakePeriodoOcupadoCheckIn.plusDays(10)
            sut.save(createUnavailablePeriod(imovelId = imovelId, id = 7L))
                .shouldBeInstanceOf<AppResult.Success<*>>()

            sut.save(createUnavailablePeriod(imovelId = imovelId, id = 7L, checkIn = laterCheckIn))
                .shouldBeInstanceOf<AppResult.Success<*>>()

            val stored = getPeriodosOcupados(imovelId).single()
            stored.estadiaId shouldBeEqualTo 7L
            stored.checkInDateTime shouldBeEqualTo laterCheckIn.withHourMinute(12, 0)
        }

    @Test
    fun deveFalharQuandoPeriodoIndisponivelEhSalvoComImovelInexistente(): Unit =
        runBlocking(Dispatchers.Default) {
            val unavailablePeriod = createUnavailablePeriod(imovelId = 987_654L, id = 7L)

            sut.save(unavailablePeriod).shouldBeInstanceOf<AppResult.Error>()
        }

    // endregion

    private fun createUnavailablePeriod(
        imovelId: Long,
        id: Long?,
        checkIn: AppDateTime = fakePeriodoOcupadoCheckIn,
    ): UnavailablePeriod = UnavailablePeriod.parse(
        id = id,
        createDateTime = null,
        imovelId = imovelId,
        checkInDateTime = checkIn,
        checkOutDateTime = checkIn.plusDays(3),
        observations = "Manutenção",
    ).shouldBeInstanceOf<AppResult.Success<UnavailablePeriod>>().data

    private suspend fun getPeriodosOcupados(imovelId: Long): List<PeriodoOcupadoReadModel> =
        db.periodoOcupadoRegistrationReadDataSource().getPeriodosOcupados(imovelId)
            .shouldBeInstanceOf<AppResult.Success<List<PeriodoOcupadoReadModel>>>().data
}
