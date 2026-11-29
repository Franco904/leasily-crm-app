package com.fstengineering.leasilycrm.imovelRegistration.presentation.models

import com.fstengineering.leasilycrm.core.domain.valueObjects.AppDate
import com.fstengineering.leasilycrm.core.domain.valueObjects.toDecimal
import com.fstengineering.leasilycrm.core.presentation.models.ImovelPriceUiState
import org.amshove.kluent.shouldBeEqualTo
import org.amshove.kluent.shouldBeNull
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import java.time.LocalDate

class ImovelPriceDraftFormUiStateTest {
    private val sut = ImovelPriceDraftFormUiState(
        id = 1L,
        startDate = AppDate(LocalDate.of(2030, 1, 10)),
        endDate = AppDate(LocalDate.of(2030, 1, 20)),
        amount = 300.toDecimal(),
    )

    @Nested
    @DisplayName("toSavedUiState")
    inner class ToSavedUiStateTests {
        @Test
        fun `Deve devolver o preço salvo quando o formulário está completo`() {
            val result = sut.toSavedUiState()

            result shouldBeEqualTo ImovelPriceUiState(
                id = 1L,
                startDate = AppDate(LocalDate.of(2030, 1, 10)),
                endDate = AppDate(LocalDate.of(2030, 1, 20)),
                amount = 300.toDecimal(),
            )
        }

        @Test
        fun `Deve devolver nulo quando falta a data inicial`() {
            sut.copy(startDate = null).toSavedUiState().shouldBeNull()
        }

        @Test
        fun `Deve devolver nulo quando falta a data final`() {
            sut.copy(endDate = null).toSavedUiState().shouldBeNull()
        }

        @Test
        fun `Deve devolver nulo quando falta o valor`() {
            sut.copy(amount = null).toSavedUiState().shouldBeNull()
        }
    }

    @Nested
    @DisplayName("fromSavedUiState")
    inner class FromSavedUiStateTests {
        @Test
        fun `Deve preencher o formulário quando o preço já está salvo`() {
            val saved = ImovelPriceUiState(
                id = 1L,
                startDate = AppDate(LocalDate.of(2030, 1, 10)),
                endDate = AppDate(LocalDate.of(2030, 1, 20)),
                amount = 300.toDecimal(),
            )

            val result = ImovelPriceDraftFormUiState.fromSavedUiState(saved)

            result shouldBeEqualTo sut
        }
    }
}
