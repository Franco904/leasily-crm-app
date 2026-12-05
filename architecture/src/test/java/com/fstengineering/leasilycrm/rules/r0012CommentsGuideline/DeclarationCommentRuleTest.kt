package com.fstengineering.leasilycrm.rules.r0012CommentsGuideline

import org.amshove.kluent.shouldBeEmpty
import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class DeclarationCommentRuleTest {
    @Nested
    @DisplayName("violations")
    inner class ViolationsTests {
        @Test
        fun `Deve reportar a linha quando o comentário vem logo acima de uma declaração`() {
            val source = """
                // arquivo
                package a

                // importação
                import b.C

                // classe
                @OptIn(C::class)
                internal data class D(val e: Int)

                /* contrato */
                interface F

                // objeto
                // em duas linhas
                private object G {
                    // função
                    override suspend fun h() = Unit

                    // companheiro
                    companion object {}
                }
            """.trimIndent()

            val result = DeclarationCommentRule.violations(files = mapOf("Foo.kt" to source))

            result shouldBeEqualTo listOf(1, 4, 7, 11, 14, 15, 17, 20).map { violation(line = it) }
        }

        @Test
        fun `Deve aceitar o comentário quando ele não está logo acima de uma declaração`() {
            val source = """
                // region cadastro
                // em duas linhas

                /** Contrato. */
                fun a() {
                    // porquê
                    val b = 1

                    // outro porquê
                    save(b)
                } // fim

                class C {
                    // porquê
                    private val d = 2 // detalhe
                    fun e() = d
                }
            """.trimIndent()

            val result = DeclarationCommentRule.violations(files = mapOf("Foo.kt" to source))

            result.shouldBeEmpty()
        }

        @Test
        fun `Deve aceitar o comentário quando o que vem abaixo é expressão anônima`() {
            val source = """
                fun a() {
                    // porquê
                    object : Runnable { override fun run() = Unit }.run()

                    // porquê
                    object {}.hashCode()

                    // porquê
                    fun(x: Int) = x
                }
            """.trimIndent()

            val result = DeclarationCommentRule.violations(files = mapOf("Foo.kt" to source))

            result.shouldBeEmpty()
        }

        @Test
        fun `Deve avaliar só os arquivos Kotlin quando recebe outros tipos`() {
            val result = DeclarationCommentRule.violations(
                files = mapOf("a.gradle.kts" to "// x\nfun a() = 1", "b.py" to "# x\nclass B: pass"),
            )

            result shouldBeEqualTo listOf(violation(line = 1, path = "a.gradle.kts"))
        }
    }

    private fun violation(line: Int, path: String = "Foo.kt") =
        "$path:$line: o comentário acima da declaração deve ser KDoc ou virar nome"
}
