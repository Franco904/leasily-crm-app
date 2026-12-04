package com.fstengineering.leasilycrm.architecture.parsers

import org.amshove.kluent.shouldBeEmpty
import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class GlossaryTest {
    @Nested
    @DisplayName("violations")
    inner class ViolationsTests {
        @Test
        fun `Deve aceitar o glossário quando todo termo segue o formato`() {
            val glossary = """
                # Domínio

                **Fora da seção** sem formato.

                ## Linguagem

                ### Imóveis

                **Sinal** (Imóveis): Valor de reserva.

                **SCV (Single Customer View)**: Visão centralizada.
                _Evitar_: Visão única, Ficha (para Cliente, no app)
                _Alias de código_: `SingleView`, `scvView`

                ### Períodos Ocupados

                **Sinal** (Estadias): Valor transferido.

                **Status da Estadia**:

                - **Aguardando check-in** — nada realizado.

                > Nota solta.

                ## Diálogo de Exemplo

                **Dev**
            """.trimIndent()

            val result = Glossary.violations(glossary)

            result.shouldBeEmpty()
        }

        @Test
        fun `Deve apontar o termo quando ele não tem definição`() {
            val glossary = """
                ## Linguagem

                **Creci**:

                **Diária** Valor por dia.

                **Lead**:
            """.trimIndent()

            val result = Glossary.violations(glossary)

            result shouldBeEqualTo listOf(
                "Termo `Creci` deve ter definição",
                "Termo `Diária` deve ter definição",
                "Termo `Lead` deve ter definição",
            )
        }

        @Test
        fun `Deve apontar a entrada a evitar quando ela não vem separada por vírgula`() {
            val glossary = """
                ## Linguagem

                **Hóspede**: Cliente com Estadia.
                _Evitar_: Inquilino; Locatário, Morador / Ocupante, Visitante ou Convidado,
            """.trimIndent()

            val result = Glossary.violations(glossary)

            result shouldBeEqualTo listOf(
                "`_Evitar_` de `Hóspede` deve separar as entradas por vírgula: `Inquilino; Locatário`",
                "`_Evitar_` de `Hóspede` deve separar as entradas por vírgula: `Morador / Ocupante`",
                "`_Evitar_` de `Hóspede` deve separar as entradas por vírgula: `Visitante ou Convidado`",
                "`_Evitar_` de `Hóspede` deve separar as entradas por vírgula: ``",
            )
        }

        @Test
        fun `Deve apontar o alias quando ele não é um identificador entre crases`() {
            val glossary = """
                ## Linguagem

                **Hóspede**: Cliente com Estadia.
                _Alias de código_: Tenant, `Guest` e `Renter`, `lead tenant`
            """.trimIndent()

            val result = Glossary.violations(glossary)

            result shouldBeEqualTo listOf(
                "Alias de `Hóspede` deve ser um identificador entre crases: `Tenant`",
                "Alias de `Hóspede` deve ser um identificador entre crases: ``Guest` e `Renter``",
                "Alias de `Hóspede` deve ser um identificador entre crases: ``lead tenant``",
            )
        }

        @Test
        fun `Deve apontar o termo quando ele se repete no mesmo contexto`() {
            val glossary = """
                ## Linguagem

                ### Imóveis

                **Sinal**: Valor de reserva.

                **Sinal** (Estadias): Valor transferido.
            """.trimIndent()

            val result = Glossary.violations(glossary)

            result shouldBeEqualTo listOf("Termo `Sinal` não deve se repetir em `Imóveis`")
        }

        @Test
        fun `Deve apontar a entrada a evitar e o alias quando são um termo canônico`() {
            val glossary = """
                ## Linguagem

                **Cliente**: Contato.

                **Origem do contato**: Meio de chegada.

                **Proprietário**: Dono.
                _Evitar_: cliente (para Proprietário)
                _Alias de código_: `OrigemContato`
            """.trimIndent()

            val result = Glossary.violations(glossary)

            result shouldBeEqualTo listOf(
                "`cliente`, de `Proprietário`, não deve ser um termo canônico",
                "`OrigemContato`, de `Proprietário`, não deve ser um termo canônico",
            )
        }

        @Test
        fun `Deve apontar a linha quando o rótulo é desconhecido ou não segue um termo`() {
            val glossary = """
                ## Linguagem

                _Evitar_: Usuário

                **Corretor**: Ator.
                _Evitar:_ Usuário
                *Evitar*: Usuário
            """.trimIndent()

            val result = Glossary.violations(glossary)

            result shouldBeEqualTo listOf(
                "Linha deve usar `_Evitar_:` ou `_Alias de código_:` abaixo de um termo: `_Evitar_: Usuário`",
                "Linha deve usar `_Evitar_:` ou `_Alias de código_:` abaixo de um termo: `_Evitar:_ Usuário`",
                "Linha deve usar `_Evitar_:` ou `_Alias de código_:` abaixo de um termo: `*Evitar*: Usuário`",
            )
        }

        @Test
        fun `Deve apontar o glossário quando não há seção de linguagem`() {
            val result = Glossary.violations("# Domínio")

            result shouldBeEqualTo listOf("Glossário deve ter a seção `## Linguagem` com termos")
        }
    }
}
