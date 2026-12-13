package com.fstengineering.leasilycrm.core.infra.localStorage.plain

import com.fstengineering.leasilycrm.testUtils.faker
import kotlinx.coroutines.test.runTest
import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import java.io.ByteArrayOutputStream

class PlainPreferencesSerializerTest {
    private val sut = PlainPreferencesSerializer

    private val orderTypeId = faker.random.nextInt(bound = 9999)

    @Nested
    @DisplayName("writeTo")
    inner class WriteToTests {
        @Test
        fun `Deve manter a chave já gravada quando a ordenação de Hóspedes é guardada`() = runTest {
            val output = ByteArrayOutputStream()

            sut.writeTo(PlainPreferences(hospedesOrderTypeId = orderTypeId), output)

            output.toString() shouldBeEqualTo """{"tenantsOrderTypeId":$orderTypeId}"""
        }
    }

    @Nested
    @DisplayName("readFrom")
    inner class ReadFromTests {
        @Test
        fun `Deve recuperar a ordenação de Hóspedes quando ela já está gravada no aparelho`() =
            runTest {
                val input = """{"tenantsOrderTypeId":$orderTypeId}""".byteInputStream()

                val result = sut.readFrom(input)

                result shouldBeEqualTo PlainPreferences(hospedesOrderTypeId = orderTypeId)
            }
    }
}
