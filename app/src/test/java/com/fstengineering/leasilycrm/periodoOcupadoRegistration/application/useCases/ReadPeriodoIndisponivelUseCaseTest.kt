package com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.useCases

import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.core.domain.utils.ApplicationError
import com.fstengineering.leasilycrm.core.domain.valueObjects.AppDate
import com.fstengineering.leasilycrm.core.domain.valueObjects.AppDateTime
import com.fstengineering.leasilycrm.core.domain.valueObjects.ImovelType
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.models.ImovelReadModel
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.models.PeriodoIndisponivelReadModel
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.models.PeriodoOcupadoReadModel
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.infra.dataSources.PeriodoOcupadoRegistrationReadDataSource
import com.fstengineering.leasilycrm.testUtils.faker
import io.mockk.coEvery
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

class ReadPeriodoIndisponivelUseCaseTest {
    private val periodoOcupadoRegistrationReadDataSourceMock: PeriodoOcupadoRegistrationReadDataSource =
        mockk(relaxUnitFun = true)

    private val sut = ReadPeriodoIndisponivelUseCase(
        periodoOcupadoRegistrationReadDataSource = periodoOcupadoRegistrationReadDataSourceMock,
    )

    private val periodoIndisponivelId = faker.random.nextLong(bound = 9999) + 1
    private val otherPeriodoOcupadoId = periodoIndisponivelId + 1
    private val imovelId = faker.random.nextLong(bound = 9999) + 1

    @Nested
    @DisplayName("invoke")
    inner class InvokeTests {
        @Test
        fun `Deve devolver só as datas ocupadas por outros períodos do Imóvel quando o Período indisponível é editado`() =
            runTest {
                coEvery {
                    periodoOcupadoRegistrationReadDataSourceMock
                        .getPeriodoIndisponivel(periodoIndisponivelId)
                } returns AppResult.Success(createPeriodoIndisponivelReadModel())
                coEvery {
                    periodoOcupadoRegistrationReadDataSourceMock.getPeriodosOcupados(imovelId)
                } returns AppResult.Success(
                    listOf(
                        createPeriodoOcupado(periodoIndisponivelId, checkIn = 5, checkOut = 10),
                        createPeriodoOcupado(otherPeriodoOcupadoId, checkIn = 20, checkOut = 24),
                    ),
                )

                val result = sut(periodoIndisponivelId = periodoIndisponivelId)

                val periodoIndisponivel = result
                    .shouldBeInstanceOf<AppResult.Success<PeriodoIndisponivelReadModel>>().data
                periodoIndisponivel.imovel.occupiedDates shouldBeEqualTo persistentSetOf(
                    AppDate(LocalDate.of(2030, 1, 21)),
                    AppDate(LocalDate.of(2030, 1, 22)),
                    AppDate(LocalDate.of(2030, 1, 23)),
                )
            }

        @Test
        fun `Deve informar falha quando o Período indisponível é editado, dado que o armazenamento local falha ao ler o Período indisponível`() =
            runTest {
                coEvery {
                    periodoOcupadoRegistrationReadDataSourceMock
                        .getPeriodoIndisponivel(periodoIndisponivelId)
                } returns AppResult.Error(ApplicationError.Unknown)

                val result = sut(periodoIndisponivelId = periodoIndisponivelId)

                result shouldBeEqualTo AppResult.Error(ApplicationError.Unknown)
            }

        @Test
        fun `Deve informar falha quando o Período indisponível é editado, dado que o armazenamento local falha ao ler os períodos do Imóvel`() =
            runTest {
                coEvery {
                    periodoOcupadoRegistrationReadDataSourceMock
                        .getPeriodoIndisponivel(periodoIndisponivelId)
                } returns AppResult.Success(createPeriodoIndisponivelReadModel())
                coEvery {
                    periodoOcupadoRegistrationReadDataSourceMock.getPeriodosOcupados(imovelId)
                } returns AppResult.Error(ApplicationError.Unknown)

                val result = sut(periodoIndisponivelId = periodoIndisponivelId)

                result shouldBeEqualTo AppResult.Error(ApplicationError.Unknown)
            }
    }

    private fun createPeriodoOcupado(id: Long, checkIn: Int, checkOut: Int) =
        PeriodoOcupadoReadModel(
            estadiaId = id,
            checkInDateTime = AppDateTime(LocalDateTime.of(2030, 1, checkIn, 12, 0)),
            checkOutDateTime = AppDateTime(LocalDateTime.of(2030, 1, checkOut, 12, 0)),
        )

    private fun createPeriodoIndisponivelReadModel() = PeriodoIndisponivelReadModel(
        id = periodoIndisponivelId,
        createDateTime = AppDateTime(LocalDateTime.of(2030, 1, 1, 12, 0)),
        imovel = ImovelReadModel(
            id = imovelId,
            type = ImovelType.Apartment,
            neighborhood = faker.random.nextUUID(),
            streetAddress = faker.random.nextUUID(),
            number = null,
            mainPictureUriString = null,
            occupiedDates = persistentSetOf(),
        ),
        checkInDateTime = AppDateTime(LocalDateTime.of(2030, 1, 5, 12, 0)),
        checkOutDateTime = AppDateTime(LocalDateTime.of(2030, 1, 10, 12, 0)),
        observations = null,
    )
}
