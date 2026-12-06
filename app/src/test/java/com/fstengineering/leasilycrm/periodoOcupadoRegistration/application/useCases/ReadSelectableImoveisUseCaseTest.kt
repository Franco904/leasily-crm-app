package com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.useCases

import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.core.domain.utils.ApplicationError
import com.fstengineering.leasilycrm.core.domain.valueObjects.AppDate
import com.fstengineering.leasilycrm.core.domain.valueObjects.AppDateTime
import com.fstengineering.leasilycrm.core.domain.valueObjects.ImovelType
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.models.ImovelReadModel
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.models.PeriodoOcupadoReadModel
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.infra.dataSources.ImovelReadDataSource
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.infra.dataSources.PeriodoOcupadoRegistrationReadDataSource
import com.fstengineering.leasilycrm.testUtils.faker
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentSetOf
import kotlinx.coroutines.test.runTest
import org.amshove.kluent.shouldBeEqualTo
import org.amshove.kluent.shouldBeInstanceOf
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.time.LocalDateTime

class ReadSelectableImoveisUseCaseTest {
    private val imovelReadDataSourceMock: ImovelReadDataSource = mockk(relaxUnitFun = true)
    private val periodoOcupadoRegistrationReadDataSourceMock: PeriodoOcupadoRegistrationReadDataSource =
        mockk(relaxUnitFun = true)

    private val sut = ReadSelectableImoveisUseCase(
        imovelReadDataSource = imovelReadDataSourceMock,
        periodoOcupadoRegistrationReadDataSource = periodoOcupadoRegistrationReadDataSourceMock,
    )

    private val estadiaId = faker.random.nextLong(bound = 9999) + 1
    private val otherEstadiaId = estadiaId + 1
    private val busyImovel = createImovel(id = faker.random.nextLong(bound = 9999) + 1)
    private val freeImovel = createImovel(id = busyImovel.id + 1)

    @Nested
    @DisplayName("invoke")
    inner class InvokeTests {
        @Test
        fun `Deve devolver as datas ocupadas de cada Imóvel quando os Imóveis são selecionados`() =
            runTest {
                coEvery { imovelReadDataSourceMock.getImoveis("centro") } returns
                    AppResult.Success(listOf(busyImovel, freeImovel))
                coEvery {
                    periodoOcupadoRegistrationReadDataSourceMock.getPeriodosOcupados(busyImovel.id)
                } returns AppResult.Success(
                    listOf(createPeriodoOcupado(otherEstadiaId, checkIn = 20, checkOut = 23)),
                )
                coEvery {
                    periodoOcupadoRegistrationReadDataSourceMock.getPeriodosOcupados(freeImovel.id)
                } returns AppResult.Success(emptyList())

                val result = sut(matching = "centro", estadiaId = null)

                val imoveis = result
                    .shouldBeInstanceOf<AppResult.Success<ImmutableList<ImovelReadModel>>>().data
                imoveis.map { it.id } shouldBeEqualTo listOf(busyImovel.id, freeImovel.id)
                imoveis[0].occupiedDates shouldBeEqualTo persistentSetOf(
                    AppDate(LocalDate.of(2030, 1, 21)),
                    AppDate(LocalDate.of(2030, 1, 22)),
                )
                imoveis[1].occupiedDates shouldBeEqualTo persistentSetOf()
            }

        @Test
        fun `Deve ignorar o período da própria Estadia nas datas ocupadas quando a Estadia é editada`() =
            runTest {
                coEvery { imovelReadDataSourceMock.getImoveis(null) } returns
                    AppResult.Success(listOf(busyImovel))
                coEvery {
                    periodoOcupadoRegistrationReadDataSourceMock.getPeriodosOcupados(busyImovel.id)
                } returns AppResult.Success(
                    listOf(createPeriodoOcupado(estadiaId, checkIn = 20, checkOut = 23)),
                )

                val result = sut(matching = null, estadiaId = estadiaId)

                result.shouldBeInstanceOf<AppResult.Success<ImmutableList<ImovelReadModel>>>()
                    .data.single().occupiedDates shouldBeEqualTo persistentSetOf()
            }

        @Test
        fun `Deve informar falha quando os Imóveis são selecionados, dado que o armazenamento local falha ao listar os Imóveis`() =
            runTest {
                coEvery { imovelReadDataSourceMock.getImoveis(null) } returns
                    AppResult.Error(ApplicationError.Unknown)

                val result = sut(matching = null, estadiaId = null)

                result shouldBeEqualTo AppResult.Error(ApplicationError.Unknown)
            }

        @Test
        fun `Deve informar falha quando os Imóveis são selecionados, dado que o armazenamento local falha ao ler os períodos do Imóvel`() =
            runTest {
                coEvery { imovelReadDataSourceMock.getImoveis(null) } returns
                    AppResult.Success(listOf(busyImovel))
                coEvery {
                    periodoOcupadoRegistrationReadDataSourceMock.getPeriodosOcupados(busyImovel.id)
                } returns AppResult.Error(ApplicationError.Unknown)

                val result = sut(matching = null, estadiaId = null)

                result shouldBeEqualTo AppResult.Error(ApplicationError.Unknown)
            }
    }

    private fun createPeriodoOcupado(id: Long, checkIn: Int, checkOut: Int) =
        PeriodoOcupadoReadModel(
            estadiaId = id,
            checkInDateTime = AppDateTime(LocalDateTime.of(2030, 1, checkIn, 12, 0)),
            checkOutDateTime = AppDateTime(LocalDateTime.of(2030, 1, checkOut, 12, 0)),
        )

    private fun createImovel(id: Long) = ImovelReadModel(
        id = id,
        type = ImovelType.Apartment,
        neighborhood = faker.random.nextUUID(),
        streetAddress = faker.random.nextUUID(),
        number = null,
        mainPictureUriString = null,
        occupiedDates = persistentSetOf(),
    )
}
