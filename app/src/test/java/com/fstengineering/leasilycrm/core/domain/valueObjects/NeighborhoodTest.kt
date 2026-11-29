package com.fstengineering.leasilycrm.core.domain.valueObjects

import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.core.domain.utils.DomainError
import org.amshove.kluent.shouldBeEqualTo
import org.amshove.kluent.shouldBeInstanceOf
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class NeighborhoodTest {
    @Nested
    @DisplayName("parse")
    inner class ParseTests {
        @Test
        fun `Deve aceitar o bairro quando informado`() {
            val result = Neighborhood.parse("Campeche")

            result.shouldBeInstanceOf<AppResult.Success<Neighborhood>>()
            (result as AppResult.Success).data.value shouldBeEqualTo "Campeche"
        }

        @Test
        fun `Deve rejeitar o bairro como obrigatório quando está em branco ou ausente`() {
            val results = listOf(null, "", "   ").map { Neighborhood.parse(it) }

            results shouldBeEqualTo List(3) {
                AppResult.Error(DomainError.Neighborhood.Required)
            }
        }
    }
}
