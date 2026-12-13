package com.fstengineering.leasilycrm.rules.naming

import org.amshove.kluent.shouldBeEmpty
import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class GlossaryVocabularyRuleTest {
    private val glossary = """
        ## Linguagem

        ### Autenticação

        **Corretor**: Ator autenticado.
        _Evitar_: Usuário
        _Alias de código_: `User`

        ### Atendimento

        **Origem do contato**: Meio pelo qual o Lead chegou.
        _Evitar_: Canal de contato, Origem
        _Alias de código_: `contactOrigin`, `ContactChannel`

        ### Períodos Ocupados

        **Estadia**: Período Ocupado com Hóspede.
        _Alias de código_: `Stay`

        **Movimentação financeira**: Registro de uma transferência.
        _Alias de código_: `StayTransfer`

        **Hóspede**: Cliente com Estadia ativa.
        _Evitar_: Inquilino
    """.trimIndent()

    @Nested
    @DisplayName("violations")
    inner class ViolationsTests {
        @Test
        fun `Deve reportar o nome quando ele tem uma entrada a evitar de uma só palavra`() {
            val source = """
                class InquilinoCard
                val usuarioAtual = 1
                fun origem() = 2
            """.trimIndent()

            val result = violations("app/src/main/Foo.kt" to source)

            result shouldBeEqualTo listOf(
                avoided(line = 1, name = "InquilinoCard", word = "Inquilino", term = "Hóspede"),
                avoided(line = 2, name = "usuarioAtual", word = "Usuário", term = "Corretor"),
                avoided(line = 3, name = "origem", word = "Origem", term = "Origem do contato"),
            )
        }

        @Test
        fun `Deve reportar a palavra quando ela está no plural, no meio do nome ou em maiúsculas`() {
            val source = """
                val todosUsuarios = 1
                val donoInquilinoId = 2
                val MAX_USUARIO = 3
            """.trimIndent()

            val result = violations("app/src/main/Foo.kt" to source)

            result shouldBeEqualTo listOf(
                avoided(line = 1, name = "todosUsuarios", word = "Usuário", term = "Corretor"),
                avoided(line = 2, name = "donoInquilinoId", word = "Inquilino", term = "Hóspede"),
                avoided(line = 3, name = "MAX_USUARIO", word = "Usuário", term = "Corretor"),
            )
        }

        @Test
        fun `Deve reportar a palavra quando ela tem plural irregular ou dígito no fim`() {
            val source = """
                val origensLead = 1
                val usuario2 = 2
            """.trimIndent()

            val result = violations("app/src/main/Foo.kt" to source)

            result shouldBeEqualTo listOf(
                avoided(
                    line = 1,
                    name = "origensLead",
                    word = "Origem",
                    term = "Origem do contato",
                ),
                avoided(line = 2, name = "usuario2", word = "Usuário", term = "Corretor"),
            )
        }

        @Test
        fun `Deve reportar o nome do arquivo e o pacote quando eles têm a palavra a evitar`() {
            val path = "app/src/main/UsuarioList.kt"

            val result = violations(path to "package a.usuario")

            result shouldBeEqualTo listOf(
                "$path: o nome `UsuarioList` não deve ter a palavra `Usuário`, que o glossário " +
                    "manda evitar; use o termo `Corretor`",
                "$path:1: o nome `usuario` não deve ter a palavra `Usuário`, que o glossário " +
                    "manda evitar; use o termo `Corretor`",
            )
        }

        @Test
        fun `Deve aceitar o alias de código quando o glossário o documenta`() {
            val source = """
                class StayRepository(val userId: String) {
                    fun getStay(): Stay = TODO()
                }
            """.trimIndent()

            val result = violations("app/src/main/Foo.kt" to source)

            result.shouldBeEmpty()
        }

        @Test
        fun `Deve aceitar a entrada a evitar quando o nome usa o termo canônico dela`() {
            val source = """
                class OrigemContato
                val origemContatoFiltro = 1
                fun getOrigensContato() = 2
            """.trimIndent()

            val result = violations("app/src/main/Foo.kt" to source)

            result.shouldBeEmpty()
        }

        @Test
        fun `Deve aceitar o nome quando ele usa o termo em português`() {
            val source = """
                class EstadiaRepository(val corretorId: String) {
                    fun getHospede(): Estadia = TODO()
                }
            """.trimIndent()

            val result = violations("app/src/main/Foo.kt" to source)

            result.shouldBeEmpty()
        }

        @Test
        fun `Deve aceitar o nome quando a entrada a evitar é só parte de outra palavra`() {
            val result = violations("app/src/main/Foo.kt" to "val usuariosql = 1")

            result.shouldBeEmpty()
        }

        @Test
        fun `Deve aceitar o nome quando a entrada a evitar tem mais de uma palavra`() {
            val result = violations("app/src/main/Foo.kt" to "val canalDeContato = 1")

            result.shouldBeEmpty()
        }

        @Test
        fun `Deve aceitar o vocabulário quando ele está na descrição do teste, em português`() {
            val source = """
                class FooTest {
                    @Test
                    fun `Deve reportar o usuário quando a stay termina`() = Unit
                }
            """.trimIndent()

            val result = violations("app/src/test/FooTest.kt" to source)

            result.shouldBeEmpty()
        }
    }

    private fun violations(file: Pair<String, String>) =
        GlossaryVocabularyRule.violations(files = mapOf(file), glossary = glossary)

    private fun avoided(line: Int, name: String, word: String, term: String) =
        "${location(line)}: o nome `$name` não deve ter a palavra `$word`, que o glossário " +
            "manda evitar; use o termo `$term`"

    private fun location(line: Int?) = "app/src/main/Foo.kt:$line"
}
