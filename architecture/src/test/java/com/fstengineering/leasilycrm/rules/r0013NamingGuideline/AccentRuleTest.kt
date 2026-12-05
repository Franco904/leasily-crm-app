package com.fstengineering.leasilycrm.rules.r0013NamingGuideline

import org.amshove.kluent.shouldBeEmpty
import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class AccentRuleTest {
    private val violation = "deve usar só ASCII, sem acento nem cedilha"

    @Nested
    @DisplayName("violations")
    inner class ViolationsTests {
        @Test
        fun `Deve reportar o nome quando ele tem acento ou cedilha`() {
            val source = """
                package a.imóveis

                class Comissao(val preço: Int) {
                    fun `calcula comissão`() = preço

                    @Test
                    fun deveCalcularComissao() {
                        val diária = 1
                    }
                }
            """.trimIndent()

            val result = AccentRule.violations(files = mapOf("Foo.kt" to source))

            result shouldBeEqualTo listOf(
                name("imóveis", line = 1),
                name("preço", line = 3),
                name("calcula comissão", line = 4),
                name("diária", line = 8),
            )
        }

        @Test
        fun `Deve reportar o caminho uma vez quando ele tem acento, em qualquer tipo de arquivo`() {
            val result = AccentRule.violations(
                files = mapOf("docs/decisão.md" to "", "a/Comissão.kt" to "", "b/ok.png" to ""),
            )

            result shouldBeEqualTo listOf(path("a/Comissão.kt"), path("docs/decisão.md"))
        }

        @Test
        fun `Deve reportar o caminho quando ele tem outro caractere fora do ASCII`() {
            val result = AccentRule.violations(files = mapOf("a → b.md" to ""))

            result shouldBeEqualTo listOf(path("a → b.md"))
        }

        @Test
        fun `Deve aceitar o acento quando ele está na descrição do teste`() {
            val source = """
                class FooTest {
                    @Test
                    fun `Deve calcular a comissão quando há diária`() = Unit

                    @org.junit.jupiter.params.ParameterizedTest
                    fun deveExibirOcupação() = Unit
                }
            """.trimIndent()

            val result = AccentRule.violations(files = mapOf("FooTest.kt" to source))

            result.shouldBeEmpty()
        }

        @Test
        fun `Deve aceitar o acento quando ele está em comentário, texto ou conteúdo de arquivo`() {
            val result = AccentRule.violations(
                files = mapOf(
                    "Foo.kt" to "/** Comissão. */\nfun commission() = \"Comissão\" // diária",
                    "README.md" to "# Imóveis",
                ),
            )

            result.shouldBeEmpty()
        }
    }

    private fun name(name: String, line: Int) =
        "Foo.kt:$line: o nome `$name` $violation"

    private fun path(path: String) = "$path: o caminho $violation"
}
