package com.fstengineering.leasilycrm.rules.r0013NamingGuideline

import org.amshove.kluent.shouldBeEmpty
import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class PrepositionRuleTest {
    private val glossary = """
        ## Linguagem

        **Taxa de limpeza**: Valor.

        **Grupo de KPIs**: Agrupamento.

        **Valor pendente no check-in**: Parcela.

        **Valor total da estadia**: Soma.

        **Comissão da estadia**: Retenção.

        **Origem do contato**: Meio.

        **Notificação de check-in/check-out**: Alerta.

        **Registro de entrada/saída no Imóvel**: Evento.

        **Sinal** (Imóveis): Reserva.

        ## Diálogo

        **Dono do imóvel**: fora da seção.
    """.trimIndent()

    @Nested
    @DisplayName("violations")
    inner class ViolationsTests {
        @Test
        fun `Deve reportar o nome quando ele leva o termo com a preposição`() {
            val source = """
                class TaxaDeLimpeza
                val novaTaxaDeLimpezaTotal = 1
                val TAXA_DE_LIMPEZA = 2
                class GrupoDeKPIs
                fun getValorPendenteNoCheckin() = 3
                val taxaDeLímpeza = 4
            """.trimIndent()

            val result = PrepositionRule.violations(files = mapOf("Foo.kt" to source), glossary)

            result shouldBeEqualTo listOf(
                violation("TaxaDeLimpeza", "Taxa de limpeza", location = "Foo.kt:1"),
                violation("novaTaxaDeLimpezaTotal", "Taxa de limpeza", location = "Foo.kt:2"),
                violation("TAXA_DE_LIMPEZA", "Taxa de limpeza", location = "Foo.kt:3"),
                violation("GrupoDeKPIs", "Grupo de KPIs", location = "Foo.kt:4"),
                violation(
                    "getValorPendenteNoCheckin",
                    "Valor pendente no check-in",
                    location = "Foo.kt:5",
                ),
                violation("taxaDeLímpeza", "Taxa de limpeza", location = "Foo.kt:6"),
            )
        }

        @Test
        fun `Deve reportar o nome quando o termo vai ao plural ou flexiona a preposição`() {
            val source = """
                val taxasDeLimpeza = 1
                val taxaDeLimpezas = 2
                val taxaDaLimpeza = 3
                val grupoDeKpi = 4
                val origensDoContato = 5
                val comissoesDaEstadia = 6
                val valoresTotaisDaEstadia = 7
                val valorPendenteEmCheckIn = 8
            """.trimIndent()

            val result = PrepositionRule.violations(files = mapOf("Foo.kt" to source), glossary)

            result shouldBeEqualTo listOf(
                violation("taxasDeLimpeza", "Taxa de limpeza", location = "Foo.kt:1"),
                violation("taxaDeLimpezas", "Taxa de limpeza", location = "Foo.kt:2"),
                violation("taxaDaLimpeza", "Taxa de limpeza", location = "Foo.kt:3"),
                violation("grupoDeKpi", "Grupo de KPIs", location = "Foo.kt:4"),
                violation("origensDoContato", "Origem do contato", location = "Foo.kt:5"),
                violation("comissoesDaEstadia", "Comissão da estadia", location = "Foo.kt:6"),
                violation("valoresTotaisDaEstadia", "Valor total da estadia", location = "Foo.kt:7"),
                violation(
                    "valorPendenteEmCheckIn",
                    "Valor pendente no check-in",
                    location = "Foo.kt:8",
                ),
            )
        }

        @Test
        fun `Deve reportar o nome quando ele usa um dos lados do termo com barra`() {
            val source = """
                val notificacaoDeCheckIn = 1
                val notificacaoDeCheckOut = 2
                val notificacaoDeCheckInCheckOut = 3
                val registroDeEntradaSaidaNoImovel = 4
            """.trimIndent()

            val result = PrepositionRule.violations(files = mapOf("Foo.kt" to source), glossary)

            val term = "Notificação de check-in/check-out"
            result shouldBeEqualTo listOf(
                violation("notificacaoDeCheckIn", term, location = "Foo.kt:1"),
                violation("notificacaoDeCheckOut", term, location = "Foo.kt:2"),
                violation("notificacaoDeCheckInCheckOut", term, location = "Foo.kt:3"),
                violation(
                    "registroDeEntradaSaidaNoImovel",
                    "Registro de entrada/saída no Imóvel",
                    location = "Foo.kt:4",
                ),
            )
        }

        @Test
        fun `Deve reportar o arquivo e o pacote quando o nome deles leva a preposição`() {
            val path = "a/TaxaDeLimpeza.kt"
            val source = "package a.taxadelimpeza"

            val result = PrepositionRule.violations(files = mapOf(path to source), glossary)

            result shouldBeEqualTo listOf(
                violation("TaxaDeLimpeza", "Taxa de limpeza", location = path),
                violation("taxadelimpeza", "Taxa de limpeza", location = "$path:1"),
            )
        }

        @Test
        fun `Deve aceitar o nome quando ele omite a preposição ou usa outras palavras`() {
            val source = """
                class TaxaLimpeza(val valorPendenteCheckIn: Int)
                val dataDeEntrada = 1
                val taxaDeLimpa = 2
                val maxTaxaDe = 3
                val donoDoImovel = 4
                val taxaParaLimpeza = 5
                val valorPendenteDoCheckIn = 6
                val notificacaoCheckIn = 7
                val sinal = 8
            """.trimIndent()

            val result = PrepositionRule.violations(files = mapOf("Foo.kt" to source), glossary)

            result.shouldBeEmpty()
        }

        @Test
        fun `Deve aceitar a preposição quando ela está na descrição do teste`() {
            val source = """
                class FooTest {
                    @Test
                    fun deveExibirATaxaDeLimpezaQuandoHaEstadia() = Unit
                }
            """.trimIndent()

            val result = PrepositionRule.violations(files = mapOf("FooTest.kt" to source), glossary)

            result.shouldBeEmpty()
        }
    }

    private fun violation(name: String, term: String, location: String) =
        "$location: o nome `$name` deve omitir a preposição de `$term`"
}
