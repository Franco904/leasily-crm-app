package com.fstengineering.leasilycrm.periodoOcupadoRegistration.presentation.mappers

import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.core.domain.utils.DomainError
import com.fstengineering.leasilycrm.core.domain.utils.ValidationErrors
import com.fstengineering.leasilycrm.core.domain.valueObjects.AppDateTime
import com.fstengineering.leasilycrm.core.domain.valueObjects.ImovelType
import com.fstengineering.leasilycrm.core.presentation.models.ImovelCardUiState
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.domain.entities.PeriodoIndisponivel
import com.fstengineering.leasilycrm.periodoOcupadoRegistration.presentation.models.PeriodoOcupadoFormUiState
import com.fstengineering.leasilycrm.testUtils.faker
import org.amshove.kluent.shouldBeEqualTo
import org.amshove.kluent.shouldBeInstanceOf
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import java.time.LocalDateTime

class UiStateToPeriodoIndisponivelTest {
    @Nested
    @DisplayName("toPeriodoIndisponivel")
    inner class ToPeriodoIndisponivelTests {
        @Test
        fun `Deve montar o Período indisponível com Imóvel, período e observações quando os dados são válidos`() {
            val imovelId = faker.random.nextInt(bound = 9999).toLong()
            val form = createValidForm().copy(
                imovel = createImovelUiState(imovelId),
                observations = "Manutenção",
            )

            val result = form.toPeriodoIndisponivel()

            val periodoIndisponivel =
                result.shouldBeInstanceOf<AppResult.Success<PeriodoIndisponivel>>().data
            periodoIndisponivel.imovelId shouldBeEqualTo imovelId
            periodoIndisponivel.period.checkInDateTime shouldBeEqualTo
                AppDateTime(LocalDateTime.of(2030, 1, 5, 12, 0))
            periodoIndisponivel.period.checkOutDateTime shouldBeEqualTo
                AppDateTime(LocalDateTime.of(2030, 1, 10, 12, 0))
            periodoIndisponivel.observations shouldBeEqualTo "Manutenção"
        }

        @Test
        fun `Deve devolver erro de Imóvel obrigatório quando o Imóvel não foi informado`() {
            val form = createValidForm().copy(imovel = null)

            val result = form.toPeriodoIndisponivel()

            result.shouldBeInstanceOf<AppResult.Error>().error
                .shouldBeInstanceOf<ValidationErrors>().errors shouldBeEqualTo
                listOf(DomainError.EstadiaImovel.Required)
        }

        @Test
        fun `Deve devolver erro de período obrigatório quando o período não foi informado`() {
            val form = createValidForm().copy(checkInDateTime = null, checkOutDateTime = null)

            val result = form.toPeriodoIndisponivel()

            result.shouldBeInstanceOf<AppResult.Error>().error
                .shouldBeInstanceOf<ValidationErrors>().errors shouldBeEqualTo
                listOf(DomainError.EstadiaPeriod.Required)
        }
    }

    private fun createImovelUiState(id: Long) = ImovelCardUiState(
        id = id,
        mainPictureUriString = null,
        neighborhood = faker.random.nextUUID(),
        streetAddressAndNumber = faker.random.nextUUID(),
        type = ImovelType.Apartment,
    )

    private fun createValidForm() = PeriodoOcupadoFormUiState.Loaded.PeriodoIndisponivel(
        id = null,
        createDateTime = null,
        imovel = createImovelUiState(id = 1L),
        checkInDateTime = AppDateTime(LocalDateTime.of(2030, 1, 5, 0, 0)),
        checkOutDateTime = AppDateTime(LocalDateTime.of(2030, 1, 10, 0, 0)),
        observations = null,
    )
}
