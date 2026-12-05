package com.fstengineering.leasilycrm.rules.r0012CommentsGuideline

import org.amshove.kluent.shouldBeEmpty
import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class HiddenKDocRuleTest {
    @Nested
    @DisplayName("violations")
    inner class ViolationsTests {
        @Test
        fun `Deve reportar a linha quando a declaração privada ou protegida tem KDoc`() {
            val source = """
                /** Classe. */
                private class A(
                    /** Parâmetro. */
                    private val b: Int,
                ) {
                    /**
                     * Função.
                     */

                    @Query("SELECT (1)")
                    @get:Rule
                    protected open suspend fun c() = Unit

                    /** Construtor. */
                    @Inject private constructor() : this(b = 1)

                    /** Constante. */
                    // detalhe
                    private const val D = 1
                }
            """.trimIndent()

            val result = HiddenKDocRule.violations(files = mapOf("Foo.kt" to source))

            result shouldBeEqualTo listOf(1, 3, 6, 14, 17).map { violation(line = it) }
        }

        @Test
        fun `Deve reportar a linha quando a anotação tem lista ou genérico antes da declaração`() {
            val source = """
                /** Lista. */
                @field:[Json Rule]
                private val a = 1

                /** Genérico. */
                @Serializer<Foo>
                private val b = 2
            """.trimIndent()

            val result = HiddenKDocRule.violations(files = mapOf("Foo.kt" to source))

            result shouldBeEqualTo listOf(1, 5).map { violation(line = it) }
        }

        @Test
        fun `Deve aceitar o KDoc quando a declaração documentada é visível`() {
            val source = """
                /** Classe. */
                @OptIn(Api::class)
                class A(private val b: Int) {
                    /** Propriedade. */
                    var c = 0
                        private set

                    /** Função. */
                    internal fun d() = "/** e */ private"

                    // privada, sem KDoc
                    private val f = 1

                    /* bloco */
                    private val g = 2
                }
            """.trimIndent()

            val result = HiddenKDocRule.violations(files = mapOf("Foo.kt" to source))

            result.shouldBeEmpty()
        }
    }

    private fun violation(line: Int) =
        "Foo.kt:$line: declaração `private` ou `protected` não deve ter KDoc"
}
