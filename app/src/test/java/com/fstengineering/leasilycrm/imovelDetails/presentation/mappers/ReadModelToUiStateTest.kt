package com.fstengineering.leasilycrm.imovelDetails.presentation.mappers

import com.fstengineering.leasilycrm.core.domain.valueObjects.AppDecimal
import com.fstengineering.leasilycrm.testUtils.faker
import com.fstengineering.leasilycrm.testUtils.fakes.createFakeImovelReadModel
import org.amshove.kluent.shouldBeEqualTo
import org.amshove.kluent.shouldBeNull
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import java.math.BigDecimal

class ReadModelToUiStateTest {
    @Nested
    @DisplayName("toUiState")
    inner class ToUiStateTests {
        @Test
        fun `Deve exibir a Taxa de limpeza incluída e o valor quando os detalhes são carregados, dado que o Imóvel cobra Taxa de limpeza`() {
            val taxaLimpeza =
                AppDecimal(BigDecimal.valueOf(faker.random.nextLong(bound = 999999), 2))
            val imovel = createFakeImovelReadModel(
                taxaLimpeza = taxaLimpeza,
                hasTaxaLimpezaIncluded = true,
            )

            val result = imovel.toUiState()

            result.taxaLimpeza shouldBeEqualTo taxaLimpeza
            result.hasTaxaLimpezaIncluded shouldBeEqualTo true
        }

        @Test
        fun `Deve exibir a Taxa de limpeza não incluída e sem valor quando os detalhes são carregados, dado que o Imóvel não cobra Taxa de limpeza`() {
            val imovel = createFakeImovelReadModel(
                taxaLimpeza = null,
                hasTaxaLimpezaIncluded = false,
            )

            val result = imovel.toUiState()

            result.taxaLimpeza.shouldBeNull()
            result.hasTaxaLimpezaIncluded shouldBeEqualTo false
        }
    }
}
