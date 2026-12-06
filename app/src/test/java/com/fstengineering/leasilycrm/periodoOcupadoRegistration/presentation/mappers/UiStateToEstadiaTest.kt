package com.fstengineering.leasilycrm.periodoOcupadoRegistration.presentation.mappers

import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.core.domain.utils.DomainError
import com.fstengineering.leasilycrm.core.domain.utils.ValidationErrors
import com.fstengineering.leasilycrm.core.domain.valueObjects.AppDateTime
import com.fstengineering.leasilycrm.core.domain.valueObjects.AppDecimal
import com.fstengineering.leasilycrm.core.domain.valueObjects.ImovelType
import com.fstengineering.leasilycrm.core.presentation.models.ClienteUiState
import com.fstengineering.leasilycrm.core.presentation.models.ImovelCardUiState
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.domain.entities.Estadia
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.presentation.models.EstadiaFileUiState
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.presentation.models.PeriodoOcupadoFormUiState
import com.fstengineering.leasilycrm.testUtils.faker
import kotlinx.collections.immutable.persistentListOf
import org.amshove.kluent.shouldBeEqualTo
import org.amshove.kluent.shouldBeInstanceOf
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import java.math.BigDecimal
import java.time.LocalDateTime

class UiStateToEstadiaTest {
    @Nested
    @DisplayName("toEstadia")
    inner class ToEstadiaTests {
        @Test
        fun `Deve montar a Estadia com Imóvel, Hóspede, período e arquivos quando os dados são válidos`() {
            val imovelId = faker.random.nextInt(bound = 9999).toLong()
            val clienteId = faker.random.nextInt(bound = 9999).toLong()
            val form = createValidForm().copy(
                imovel = createImovelUiState(imovelId),
                cliente = ClienteUiState(id = clienteId, name = faker.random.nextUUID(), city = null),
                files = persistentListOf(
                    EstadiaFileUiState(id = 3L, uriString = "content://contrato", name = "contrato"),
                ),
            )

            val result = form.toEstadia()

            val estadia = result.shouldBeInstanceOf<AppResult.Success<Estadia>>().data
            estadia.imovelId shouldBeEqualTo imovelId
            estadia.clienteId shouldBeEqualTo clienteId
            estadia.period.checkInDateTime shouldBeEqualTo
                AppDateTime(LocalDateTime.of(2030, 1, 5, 14, 30))
            estadia.period.checkOutDateTime shouldBeEqualTo
                AppDateTime(LocalDateTime.of(2030, 1, 10, 11, 0))
            estadia.files.map { it.id to it.name } shouldBeEqualTo listOf(3L to "contrato")
        }

        @Test
        fun `Deve acumular os erros do arquivo e da Estadia quando ambos são inválidos`() {
            val form = createValidForm().copy(
                cliente = null,
                files = persistentListOf(
                    EstadiaFileUiState(uriString = "", name = "contrato"),
                ),
            )

            val result = form.toEstadia()

            result.shouldBeInstanceOf<AppResult.Error>().error
                .shouldBeInstanceOf<ValidationErrors>().errors shouldBeEqualTo listOf(
                DomainError.EstadiaFileUri.Required,
                DomainError.EstadiaCliente.Required,
            )
        }
    }

    private fun createImovelUiState(id: Long) = ImovelCardUiState(
        id = id,
        mainPictureUriString = null,
        neighborhood = faker.random.nextUUID(),
        streetAddressAndNumber = faker.random.nextUUID(),
        type = ImovelType.Apartment,
    )

    private fun createValidForm() = PeriodoOcupadoFormUiState.Loaded.Estadia(
        id = null,
        createDateTime = null,
        imovel = createImovelUiState(id = 1L),
        cliente = ClienteUiState(id = 2L, name = faker.random.nextUUID(), city = null),
        vehicleMake = null,
        vehicleColor = null,
        vehicleLicensePlate = null,
        guests = 2,
        checkInDateTime = AppDateTime(LocalDateTime.of(2030, 1, 5, 0, 0)),
        checkInTime = 14 to 30,
        checkOutDateTime = AppDateTime(LocalDateTime.of(2030, 1, 10, 0, 0)),
        checkOutTime = 11 to 0,
        isAutoCheckIn = false,
        isAutoCheckOut = false,
        totalPrice = null,
        commission = AppDecimal(BigDecimal("100")),
        files = persistentListOf(),
        observations = null,
    )
}
