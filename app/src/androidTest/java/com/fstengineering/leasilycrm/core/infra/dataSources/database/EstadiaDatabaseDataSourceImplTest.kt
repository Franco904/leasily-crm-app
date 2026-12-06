package com.fstengineering.leasilycrm.core.infra.dataSources.database

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.core.domain.valueObjects.AppDateTime
import com.fstengineering.leasilycrm.core.domain.valueObjects.StatusEstadia
import com.fstengineering.leasilycrm.core.infra.dataSources.database.entities.EstadiaOrm
import com.fstengineering.leasilycrm.core.infra.dataSources.database.entities.compounds.EstadiaCheckInCheckOutCountsProjection
import com.fstengineering.leasilycrm.testUtils.IntegrationTest
import com.fstengineering.leasilycrm.testUtils.faker
import com.fstengineering.leasilycrm.testUtils.fakes.createFakeImovel
import com.fstengineering.leasilycrm.testUtils.fakes.saveFakeProprietario
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.amshove.kluent.shouldBeEqualTo
import org.amshove.kluent.shouldBeInstanceOf
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDateTime

@RunWith(AndroidJUnit4::class)
class EstadiaDatabaseDataSourceImplTest : IntegrationTest() {
    private lateinit var sut: EstadiaDatabaseDataSourceImpl

    private val today = AppDateTime(LocalDateTime.of(2026, 3, 10, 10, 0))

    @Before
    fun setUp() {
        appDateTimeProvider.currentDateTime = today
        sut =
            EstadiaDatabaseDataSourceImpl(dao = db.estadiaDao(), dateTimeProvider = appDateTimeProvider)
    }

    // region watchAllPastCheckInCheckOutNotDoneCounts

    @Test
    fun deveContarEstadiasAguardandoCheckInQuandoCheckInEHojeOuJaPassou(): Unit =
        runBlocking(Dispatchers.Default) {
            val imovelId = insertImovel()

            insertEstadia(imovelId, StatusEstadia.Upcoming, checkIn = today.minusDays(1))
            insertEstadia(imovelId, StatusEstadia.Upcoming, checkIn = today.withHourMinute(22, 0))
            insertEstadia(imovelId, StatusEstadia.Upcoming, checkIn = today.plusDays(1))

            val result = sut.watchAllPastCheckInCheckOutNotDoneCounts().first()

            result.shouldBeInstanceOf<AppResult.Success<*>>().data shouldBeEqualTo
                EstadiaCheckInCheckOutCountsProjection(
                    estadiasAbleToCheckInCount = 2,
                    estadiasAbleToCheckOutCount = 0,
                )
        }

    @Test
    fun deveContarEstadiasEmAndamentoAptasACheckOutQuandoCheckOutEHojeOuJaPassou(): Unit =
        runBlocking(Dispatchers.Default) {
            val imovelId = insertImovel()
            insertEstadia(
                imovelId,
                StatusEstadia.CheckInDone,
                checkIn = today.minusDays(5),
                checkOut = today.withHourMinute(11, 0),
            )
            insertEstadia(
                imovelId,
                StatusEstadia.CheckInDone,
                checkIn = today.minusDays(5),
                checkOut = today.plusDays(2),
            )
            insertEstadia(
                imovelId,
                StatusEstadia.CheckOutDone,
                checkIn = today.minusDays(5),
                checkOut = today.minusDays(1),
            )

            val result = sut.watchAllPastCheckInCheckOutNotDoneCounts().first()

            result.shouldBeInstanceOf<AppResult.Success<*>>().data shouldBeEqualTo
                EstadiaCheckInCheckOutCountsProjection(
                    estadiasAbleToCheckInCount = 0,
                    estadiasAbleToCheckOutCount = 1,
                )
        }

    // endregion

    private suspend fun insertImovel(): Long {
        val imovelId = faker.random.nextInt(bound = 9999).toLong() + 1
        val imovel = createFakeImovel(proprietarioId = db.saveFakeProprietario(), id = imovelId)
        db.imovelWriteDataSource().save(imovel).shouldBeInstanceOf<AppResult.Success<*>>()

        return imovelId
    }

    private suspend fun insertEstadia(
        imovelId: Long,
        status: StatusEstadia,
        checkIn: AppDateTime,
        checkOut: AppDateTime = checkIn.plusDays(3),
    ) {
        sut.insertOrUpdate(
            EstadiaOrm(
                id = null,
                createDateTime = today,
                updateDateTime = today,
                vehicleMake = null,
                vehicleColor = null,
                vehicleLicensePlate = null,
                guests = null,
                checkInDateTime = checkIn,
                checkOutDateTime = checkOut,
                isAutoCheckIn = null,
                isAutoCheckOut = null,
                totalPrice = null,
                commission = null,
                observations = null,
                isDeleted = false,
                status = status.id,
                imovelId = imovelId,
                clienteId = null,
                contractVersion = 1,
            )
        )
    }
}
