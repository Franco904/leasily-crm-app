package com.fstengineering.leasilycrm.periodoOcupadoRegistration.infra.mappers

import com.fstengineering.leasilycrm.core.domain.valueObjects.AppDateTime
import com.fstengineering.leasilycrm.core.domain.valueObjects.AppDecimal
import com.fstengineering.leasilycrm.core.domain.valueObjects.ImovelType
import com.fstengineering.leasilycrm.core.infra.dataSources.database.entities.EstadiaOrm
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.models.ClienteReadModel
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.application.models.PeriodoOcupadoReadModel
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.infra.projections.EstadiaClienteProjection
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.infra.projections.EstadiaFileProjection
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.infra.projections.EstadiaRegistrationProjection
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.infra.projections.ImovelPictureProjection
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.infra.projections.ImovelProjection
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.infra.projections.PeriodoIndisponivelRegistrationProjection
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.infra.projections.PeriodoOcupadoImovelProjection
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.infra.projections.PeriodoOcupadoProjection
import com.fstengineering.leasilycrm.testUtils.faker
import kotlinx.collections.immutable.persistentSetOf
import org.amshove.kluent.invoking
import org.amshove.kluent.shouldBeEqualTo
import org.amshove.kluent.shouldThrow
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import java.math.BigDecimal
import java.time.LocalDateTime

class InfraToReadModelTest {
    @Nested
    @DisplayName("toReadModel")
    inner class ToReadModelTests {
        @Test
        fun `Deve montar a Estadia com Imóvel, foto principal, Hóspede e arquivos quando a Estadia é lida`() {
            val mainPictureUri = faker.random.nextUUID()
            val projection = createProjection(
                imovel = createImovel(
                    files = listOf(
                        ImovelPictureProjection(uriString = faker.random.nextUUID(), isMainPicture = false),
                        ImovelPictureProjection(uriString = mainPictureUri, isMainPicture = true),
                    ),
                ),
                files = listOf(
                    EstadiaFileProjection(id = 4L, uriString = "content://contrato", name = "contrato"),
                ),
            )

            val result = projection.toReadModel()

            result.imovel?.mainPictureUriString shouldBeEqualTo mainPictureUri
            result.imovel?.type shouldBeEqualTo ImovelType.Apartment

            result.cliente shouldBeEqualTo ClienteReadModel(id = 2L, name = "Maria", city = "Palhoça")
            result.files?.map { it.name } shouldBeEqualTo listOf("contrato")
            result.guests shouldBeEqualTo 3
        }

        @Test
        fun `Deve falhar quando a Estadia é lida, dado que o Imóvel foi excluído`() {
            val projection = createProjection(imovel = createImovel(isDeleted = true))

            invoking { projection.toReadModel() } shouldThrow IllegalArgumentException::class
        }

        @Test
        fun `Deve falhar quando a Estadia é lida, dado que o Hóspede foi excluído`() {
            val projection = createProjection(
                cliente = EstadiaClienteProjection(
                    id = 2L,
                    name = "Maria",
                    city = null,
                    isDeleted = true,
                ),
            )

            invoking { projection.toReadModel() } shouldThrow IllegalArgumentException::class
        }

        @Test
        fun `Deve montar o Imóvel sem datas ocupadas quando o Imóvel é lido`() {
            val projection = ImovelProjection(
                id = 1L,
                typeId = ImovelType.House.id,
                neighborhood = "Centro",
                streetAddress = "Rua A",
                number = 10,
                mainPictureUriString = "content://principal",
            )

            val result = projection.toReadModel()

            result.type shouldBeEqualTo ImovelType.House
            result.mainPictureUriString shouldBeEqualTo "content://principal"
            result.occupiedDates shouldBeEqualTo persistentSetOf()
        }

        @Test
        fun `Deve montar o período do Imóvel com o check-in e o check-out quando o período é lido`() {
            val checkIn = AppDateTime(LocalDateTime.of(2030, 1, 5, 14, 0))
            val projection = PeriodoOcupadoProjection(
                estadiaId = 9L,
                checkInDateTime = checkIn,
                checkOutDateTime = checkIn.plusDays(3),
            )

            val result = projection.toReadModel()

            result shouldBeEqualTo PeriodoOcupadoReadModel(
                estadiaId = 9L,
                checkInDateTime = checkIn,
                checkOutDateTime = checkIn.plusDays(3),
            )
        }

        @Test
        fun `Deve montar o Período indisponível com Imóvel, foto principal, período e observações quando é lido`() {
            val mainPictureUri = faker.random.nextUUID()
            val checkIn = AppDateTime(LocalDateTime.of(2030, 1, 5, 12, 0))
            val projection = createPeriodoIndisponivelProjection(
                imovel = createImovel(
                    files = listOf(
                        ImovelPictureProjection(uriString = faker.random.nextUUID(), isMainPicture = false),
                        ImovelPictureProjection(uriString = mainPictureUri, isMainPicture = true),
                    ),
                ),
                checkIn = checkIn,
                observations = "Manutenção",
            )

            val result = projection.toReadModel()

            result.id shouldBeEqualTo 9L
            result.imovel.id shouldBeEqualTo 1L
            result.imovel.mainPictureUriString shouldBeEqualTo mainPictureUri

            result.checkInDateTime shouldBeEqualTo checkIn
            result.checkOutDateTime shouldBeEqualTo checkIn.plusDays(2)
            result.observations shouldBeEqualTo "Manutenção"
        }

        @Test
        fun `Deve falhar quando o Período indisponível é lido, dado que o Imóvel foi excluído`() {
            val projection =
                createPeriodoIndisponivelProjection(imovel = createImovel(isDeleted = true))

            invoking { projection.toReadModel() } shouldThrow IllegalArgumentException::class
        }

        @Test
        fun `Deve falhar quando o Período indisponível é lido, dado que o Imóvel não existe`() {
            val projection = createPeriodoIndisponivelProjection(imovel = null)

            invoking { projection.toReadModel() } shouldThrow IllegalArgumentException::class
        }
    }

    private fun createImovel(
        isDeleted: Boolean = false,
        files: List<ImovelPictureProjection> = emptyList(),
    ) = PeriodoOcupadoImovelProjection(
        id = 1L,
        typeId = ImovelType.Apartment.id,
        neighborhood = faker.random.nextUUID(),
        streetAddress = faker.random.nextUUID(),
        number = null,
        isDeleted = isDeleted,
        files = files,
    )

    private fun createPeriodoIndisponivelProjection(
        imovel: PeriodoOcupadoImovelProjection? = createImovel(),
        checkIn: AppDateTime = AppDateTime(LocalDateTime.of(2030, 1, 5, 12, 0)),
        observations: String? = null,
    ) = PeriodoIndisponivelRegistrationProjection(
        periodoIndisponivel = EstadiaOrm(
            id = 9L,
            createDateTime = checkIn,
            updateDateTime = checkIn,
            vehicleMake = null,
            vehicleColor = null,
            vehicleLicensePlate = null,
            guests = null,
            checkInDateTime = checkIn,
            checkOutDateTime = checkIn.plusDays(2),
            isAutoCheckIn = null,
            isAutoCheckOut = null,
            totalPrice = null,
            commission = null,
            observations = observations,
            isDeleted = false,
            status = null,
            imovelId = 1L,
            clienteId = null,
            contractVersion = 1,
        ),
        imovel = imovel,
    )

    private fun createProjection(
        imovel: PeriodoOcupadoImovelProjection = createImovel(),
        cliente: EstadiaClienteProjection = EstadiaClienteProjection(
            id = 2L,
            name = "Maria",
            city = "Palhoça",
            isDeleted = false,
        ),
        files: List<EstadiaFileProjection> = emptyList(),
    ): EstadiaRegistrationProjection {
        val checkIn = AppDateTime(LocalDateTime.of(2030, 1, 5, 14, 0))

        return EstadiaRegistrationProjection(
            estadia = EstadiaOrm(
                id = 9L,
                createDateTime = checkIn,
                updateDateTime = checkIn,
                vehicleMake = null,
                vehicleColor = null,
                vehicleLicensePlate = null,
                guests = 3,
                checkInDateTime = checkIn,
                checkOutDateTime = checkIn.plusDays(3),
                isAutoCheckIn = false,
                isAutoCheckOut = false,
                totalPrice = null,
                commission = AppDecimal(BigDecimal("100")),
                observations = null,
                isDeleted = false,
                status = null,
                imovelId = imovel.id,
                clienteId = cliente.id,
                contractVersion = 1,
            ),
            files = files,
            imovel = imovel,
            cliente = cliente,
        )
    }
}
