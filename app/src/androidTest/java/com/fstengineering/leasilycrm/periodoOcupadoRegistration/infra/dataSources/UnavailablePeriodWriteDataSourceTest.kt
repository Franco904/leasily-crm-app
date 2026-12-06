package com.fstengineering.leasilycrm.periodoOcupadoRegistration.infra.dataSources

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.core.domain.valueObjects.AppDateTime
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.models.PeriodoOcupadoReadModel
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.models.UnavailablePeriodReadModel
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.domain.entities.UnavailablePeriod
import com.fstengineering.leasilycrm.testUtils.IntegrationTest
import com.fstengineering.leasilycrm.testUtils.faker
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
    fun deveSalvarPeriodoIndisponivelComImovelEObservacoesQuandoPeriodoIndisponivelEhCadastrado(): Unit =
        runBlocking(Dispatchers.Default) {
            val imovelId = db.saveFakeImovelId()
            val id = faker.random.nextInt(bound = 9999).toLong() + 1
            val observations = faker.random.nextUUID()
            val unavailablePeriod =
                createUnavailablePeriod(imovelId = imovelId, id = id, observations = observations)

            sut.save(unavailablePeriod).shouldBeInstanceOf<AppResult.Success<*>>()

            val stored = getUnavailablePeriod(id)
            stored.imovel.id shouldBeEqualTo imovelId
            stored.observations shouldBeEqualTo observations

            stored.checkInDateTime shouldBeEqualTo unavailablePeriod.period.checkInDateTime
            stored.checkOutDateTime shouldBeEqualTo unavailablePeriod.period.checkOutDateTime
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
            val id = faker.random.nextInt(bound = 9999).toLong() + 1
            sut.save(createUnavailablePeriod(imovelId = imovelId, id = id))
                .shouldBeInstanceOf<AppResult.Success<*>>()
            val updated = createUnavailablePeriod(
                imovelId = imovelId,
                id = id,
                checkIn = fakePeriodoOcupadoCheckIn.plusDays(10),
                observations = "Depois",
            )

            sut.save(updated).shouldBeInstanceOf<AppResult.Success<*>>()

            val stored = getUnavailablePeriod(id)
            stored.observations shouldBeEqualTo "Depois"
            stored.checkInDateTime shouldBeEqualTo updated.period.checkInDateTime

            getPeriodosOcupados(imovelId).size shouldBeEqualTo 1
        }

    @Test
    fun deveFalharQuandoPeriodoIndisponivelEhSalvoComImovelInexistente(): Unit =
        runBlocking(Dispatchers.Default) {
            val unavailablePeriod = createUnavailablePeriod(imovelId = 987_654L, id = null)

            sut.save(unavailablePeriod).shouldBeInstanceOf<AppResult.Error>()
        }

    // endregion

    private fun createUnavailablePeriod(
        imovelId: Long,
        id: Long?,
        checkIn: AppDateTime = fakePeriodoOcupadoCheckIn,
        observations: String? = faker.random.nextUUID(),
    ): UnavailablePeriod = UnavailablePeriod.parse(
        id = id,
        createDateTime = null,
        imovelId = imovelId,
        checkInDateTime = checkIn,
        checkOutDateTime = checkIn.plusDays(3),
        observations = observations,
    ).shouldBeInstanceOf<AppResult.Success<UnavailablePeriod>>().data

    private suspend fun getUnavailablePeriod(id: Long): UnavailablePeriodReadModel =
        db.periodoOcupadoRegistrationReadDataSource().getUnavailablePeriod(id)
            .shouldBeInstanceOf<AppResult.Success<UnavailablePeriodReadModel>>().data

    private suspend fun getPeriodosOcupados(imovelId: Long): List<PeriodoOcupadoReadModel> =
        db.periodoOcupadoRegistrationReadDataSource().getPeriodosOcupados(imovelId)
            .shouldBeInstanceOf<AppResult.Success<List<PeriodoOcupadoReadModel>>>().data
}
