package com.fstengineering.leasilycrm.rules.r0014CodeLayoutGuideline

import org.amshove.kluent.shouldBeEmpty
import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class FormatterSuppressionRuleTest {
    @Nested
    @DisplayName("violations")
    inner class ViolationsTests {
        @Test
        fun `Deve reportar a linha quando a anotação suprime regra do formatador`() {
            val files = mapOf(
                "app/src/main/a/Foo.kt" to """
                    @file:Suppress("ktlint")

                    fun a() {
                        @Suppress("UNCHECKED_CAST", "ktlint:standard:indent")
                        run { }
                    }

                    @kotlin.Suppress(names = ["UnusedImport"])
                    val b = 1
                """.trimIndent(),
                "app/src/main/b/Bar.kt" to """
                    @[JvmStatic SuppressWarnings(
                        "RemoveCurlyBracesFromTemplate",
                    )]
                    val c = ""${'"'}ktlint""${'"'}

                    @`Suppress`(""${'"'}ktlint:suppress-all-rules""${'"'})
                    val d = 1

                    @Suppress(":)", "ktlint")
                    val e = 1
                """.trimIndent(),
            )

            val result = FormatterSuppressionRule.violations(files)

            result shouldBeEqualTo listOf(
                violation(path = "app/src/main/a/Foo.kt", line = 1, name = "ktlint"),
                violation(path = "app/src/main/a/Foo.kt", line = 4, name = "ktlint:standard:indent"),
                violation(path = "app/src/main/a/Foo.kt", line = 8, name = "UnusedImport"),
                violation(
                    path = "app/src/main/b/Bar.kt",
                    line = 1,
                    name = "RemoveCurlyBracesFromTemplate",
                ),
                violation(path = "app/src/main/b/Bar.kt", line = 6, name = "ktlint:suppress-all-rules"),
                violation(path = "app/src/main/b/Bar.kt", line = 9, name = "ktlint"),
            )
        }

        @Test
        fun `Deve reportar a linha quando o comentário desliga o formatador`() {
            val files = mapOf(
                "app/src/test/a/Foo.kt" to """
                    // @formatter:off
                    val a = 1

                    /*
                     * @formatter:off
                     */
                    val b = "// @formatter:off"
                    // o marcador `@formatter:off` não deve existir
                """.trimIndent(),
            )

            val result = FormatterSuppressionRule.violations(files)

            result shouldBeEqualTo listOf(
                violation(path = "app/src/test/a/Foo.kt", line = 1, name = "@formatter:off"),
                violation(path = "app/src/test/a/Foo.kt", line = 5, name = "@formatter:off"),
            )
        }

        @Test
        fun `Deve aceitar o arquivo quando a supressão não alcança o formatador`() {
            val files = mapOf(
                "app/src/main/a/Foo.kt" to """
                    // @Suppress("ktlint") desligaria a regra
                    val a = "@Suppress(\"ktlint\")"

                    @Suppress("UNCHECKED_CAST", "DEPRECATION")
                    val b = listOf("ktlint")

                    @SuppressLint("MissingPermission")
                    val c = "UnusedImport"

                    @Suppress
                    fun d(e: String = "ktlint") = e

                    val f = "Suppress(" + "ktlint"
                """.trimIndent(),
                "docs/x.md" to "@Suppress(\"ktlint\")",
            )

            val result = FormatterSuppressionRule.violations(files)

            result.shouldBeEmpty()
        }
    }

    private fun violation(path: String, line: Int, name: String) =
        "$path:$line: o código não deve suprimir o formatador (`$name`)"
}
