package com.fstengineering.leasilycrm.profile.domain.entities

import com.fstengineering.leasilycrm.core.domain.utils.AppResult
import com.fstengineering.leasilycrm.core.domain.utils.DomainError
import com.fstengineering.leasilycrm.core.domain.utils.ValidationErrors
import com.fstengineering.leasilycrm.testUtils.faker
import kotlinx.collections.immutable.persistentListOf
import org.amshove.kluent.shouldBeEqualTo
import org.amshove.kluent.shouldBeInstanceOf
import org.amshove.kluent.shouldBeNull
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class CorretorTest {
    @Nested
    @DisplayName("parse")
    inner class ParseTests {
        @Test
        fun `Deve aceitar o perfil quando o Corretor o salva, dado que não informou nome nem Creci`() {
            val result = Corretor.parse(name = null, creciNumber = null)

            val corretor = result.shouldBeInstanceOf<AppResult.Success<*>>()
                .data.shouldBeInstanceOf<Corretor>()
            corretor.name.shouldBeNull()
            corretor.creci.shouldBeNull()
        }

        @Test
        fun `Deve rejeitar o perfil com os dois erros de campo quando o Corretor o salva, dado que nome excede 100 caracteres e Creci excede 8`() {
            val result = Corretor.parse(
                name = randomString(minLength = 101),
                creciNumber = randomString(minLength = 9),
            )

            result shouldBeEqualTo AppResult.Error(
                ValidationErrors(
                    persistentListOf(
                        DomainError.Name.LengthIsGreaterThan100Chars,
                        DomainError.Creci.LengthIsGreaterThan8Chars,
                    ),
                ),
            )
        }
    }

    private fun randomString(minLength: Int): String =
        "x".repeat(minLength + faker.random.nextInt(bound = 50))
}
