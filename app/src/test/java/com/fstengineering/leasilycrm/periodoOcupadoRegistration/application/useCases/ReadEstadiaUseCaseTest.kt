package com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.useCases

import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.core.domain.utils.ApplicationError
import com.fstengineering.leasilycrm.core.domain.valueObjects.AppDate
import com.fstengineering.leasilycrm.core.domain.valueObjects.AppDateTime
import com.fstengineering.leasilycrm.core.domain.valueObjects.ImovelType
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.models.EstadiaReadModel
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.models.ImovelReadModel
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.models.PeriodoOcupadoReadModel
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.infra.dataSources.PeriodoOcupadoRegistrationReadDataSource
import com.fstengineering.leasilycrm.testUtils.faker
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.collections.immutable.persistentSetOf
import kotlinx.coroutines.test.runTest
import org.amshove.kluent.shouldBeEqualTo
import org.amshove.kluent.shouldBeInstanceOf
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.time.LocalDateTime

class ReadEstadiaUseCaseTest {
    private val periodoOcupadoRegistrationReadDataSourceMock: PeriodoOcupadoRegistrationReadDataSource =
        mockk(relaxUnitFun = true)

    private val sut = ReadEstadiaUseCase(
        periodoOcupadoRegistrationReadDataSource = periodoOcupadoRegistrationReadDataSourceMock,
    )

    private val estadiaId = faker.random.nextLong(bound = 9999) + 1
    private val otherEstadiaId = estadiaId + 1
    private val imovelId = faker.random.nextLong(bound = 9999) + 1

    @Nested
    @DisplayName("invoke")
    inner class InvokeTests {
        @Test
        fun `Deve devolver Estadia vazia sem consultar o armazenamento quando a Estadia é cadastrada`() =
            runTest {
                val result = sut(estadiaId = null)

                val estadia = result.shouldBeInstanceOf<AppResult.Success<EstadiaReadModel>>().data
                estadia.id shouldBeEqualTo null
                estadia.imovel shouldBeEqualTo null

                estadia.cliente shouldBeEqualTo null
                estadia.files shouldBeEqualTo null

                coVerify(exactly = 0) {
                    periodoOcupadoRegistrationReadDataSourceMock.getEstadia(any())
                }
            }

        @Test
        fun `Deve devolver só as datas ocupadas por outros períodos do Imóvel quando a Estadia é editada`() =
            runTest {
                coEvery { periodoOcupadoRegistrationReadDataSourceMock.getEstadia(estadiaId) } returns
                    AppResult.Success(createEstadiaReadModel())
                coEvery {
                    periodoOcupadoRegistrationReadDataSourceMock.getPeriodosOcupados(imovelId)
                } returns AppResult.Success(
                    listOf(
                        createPeriodoOcupado(estadiaId, checkIn = 5, checkOut = 10),
                        createPeriodoOcupado(otherEstadiaId, checkIn = 20, checkOut = 24),
                    ),
                )

                val result = sut(estadiaId = estadiaId)

                val estadia = result.shouldBeInstanceOf<AppResult.Success<EstadiaReadModel>>().data
                estadia.imovel?.occupiedDates shouldBeEqualTo persistentSetOf(
                    AppDate(LocalDate.of(2030, 1, 21)),
                    AppDate(LocalDate.of(2030, 1, 22)),
                    AppDate(LocalDate.of(2030, 1, 23)),
                )
            }

        @Test
        fun `Deve informar falha quando a Estadia é editada, dado que o armazenamento local falha ao ler a Estadia`() =
            runTest {
                coEvery { periodoOcupadoRegistrationReadDataSourceMock.getEstadia(estadiaId) } returns
                    AppResult.Error(ApplicationError.Unknown)

                val result = sut(estadiaId = estadiaId)

                result shouldBeEqualTo AppResult.Error(ApplicationError.Unknown)
            }

        @Test
        fun `Deve informar falha quando a Estadia é editada, dado que o armazenamento local falha ao ler os períodos do Imóvel`() =
            runTest {
                coEvery { periodoOcupadoRegistrationReadDataSourceMock.getEstadia(estadiaId) } returns
                    AppResult.Success(createEstadiaReadModel())
                coEvery {
                    periodoOcupadoRegistrationReadDataSourceMock.getPeriodosOcupados(imovelId)
                } returns AppResult.Error(ApplicationError.Unknown)

                val result = sut(estadiaId = estadiaId)

                result shouldBeEqualTo AppResult.Error(ApplicationError.Unknown)
            }
    }

    private fun createPeriodoOcupado(id: Long, checkIn: Int, checkOut: Int) =
        PeriodoOcupadoReadModel(
            estadiaId = id,
            checkInDateTime = AppDateTime(LocalDateTime.of(2030, 1, checkIn, 12, 0)),
            checkOutDateTime = AppDateTime(LocalDateTime.of(2030, 1, checkOut, 12, 0)),
        )

    private fun createEstadiaReadModel() = EstadiaReadModel(
        id = estadiaId,
        createDateTime = null,
        imovel = ImovelReadModel(
            id = imovelId,
            type = ImovelType.Apartment,
            neighborhood = faker.random.nextUUID(),
            streetAddress = faker.random.nextUUID(),
            number = null,
            mainPictureUriString = null,
            occupiedDates = persistentSetOf(),
        ),
        cliente = null,
        vehicleMake = null,
        vehicleColor = null,
        vehicleLicensePlate = null,
        guests = 2,
        checkInDateTime = null,
        checkOutDateTime = null,
        isAutoCheckIn = false,
        isAutoCheckOut = false,
        totalPrice = null,
        commission = null,
        files = null,
        observations = null,
    )
}
