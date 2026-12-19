package com.fstengineering.leasilycrm.imovelDetails.presentation.mappers

import com.fstengineering.leasilycrm.core.domain.valueObjects.AppDecimal
import com.fstengineering.leasilycrm.core.domain.valueObjects.ImovelType
import com.fstengineering.leasilycrm.imovelDetails.application.models.ImovelReadModel
import com.fstengineering.leasilycrm.testUtils.faker
import kotlinx.collections.immutable.persistentListOf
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
            val imovel = createImovelReadModel(
                taxaLimpeza = taxaLimpeza,
                hasTaxaLimpezaIncluded = true,
            )

            val result = imovel.toUiState()

            result.taxaLimpeza shouldBeEqualTo taxaLimpeza
            result.hasTaxaLimpezaIncluded shouldBeEqualTo true
        }

        @Test
        fun `Deve exibir a Taxa de limpeza não incluída e sem valor quando os detalhes são carregados, dado que o Imóvel não cobra Taxa de limpeza`() {
            val imovel = createImovelReadModel(
                taxaLimpeza = null,
                hasTaxaLimpezaIncluded = false,
            )

            val result = imovel.toUiState()

            result.taxaLimpeza.shouldBeNull()
            result.hasTaxaLimpezaIncluded shouldBeEqualTo false
        }
    }

    private fun createImovelReadModel(
        taxaLimpeza: AppDecimal?,
        hasTaxaLimpezaIncluded: Boolean,
    ) = ImovelReadModel(
        id = faker.random.nextLong(bound = 9999),
        type = ImovelType.Apartment,
        neighborhood = faker.random.nextUUID(),
        streetAddress = faker.random.nextUUID(),
        cepPostalCode = null,
        number = null,
        addressLine2 = null,
        parkingSpotNumber = null,
        parkingBasementLevelNumber = null,
        hobbyBoxNumber = null,
        bedroomsCount = 0,
        enSuitesCount = 0,
        doubleBedsCount = 0,
        singleBedsCount = 0,
        bathroomsCount = 0,
        parkingSpotsCount = 0,
        airConditionersCount = 0,
        maxHospedesCount = 0,
        seaProximityTypeId = null,
        distanceToSea = null,
        includedItems = null,
        hasIncludedItems = false,
        characteristics = persistentListOf(),
        taxaLimpeza = taxaLimpeza,
        hasTaxaLimpezaIncluded = hasTaxaLimpezaIncluded,
        prices = persistentListOf(),
        files = persistentListOf(),
        observations = null,
    )
}
