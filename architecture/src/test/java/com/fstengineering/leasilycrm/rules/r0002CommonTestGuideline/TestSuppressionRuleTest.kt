package com.fstengineering.leasilycrm.rules.r0002CommonTestGuideline

import org.amshove.kluent.shouldBeEmpty
import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class TestSuppressionRuleTest {
    @Nested
    @DisplayName("violations")
    inner class ViolationsTests {
        @Test
        fun `Deve reportar a anotação quando o fonte de teste suprime aviso ou desliga teste`() {
            val files = mapOf(
                "app/src/test/a/FooTest.kt" to """
                    @file:Suppress("UNCHECKED_CAST")

                    @Disabled("quebrado")
                    class FooTest
                """.trimIndent(),
                "app/src/androidTest/b/BarTest.kt" to """
                    @SuppressLint("x")
                    @org.junit.Ignore
                    @SdkSuppress(minSdkVersion = 30)
                    @RequiresDevice
                    class BarTest
                """.trimIndent(),
                "architecture/src/test/c/BazTest.kt" to """
                    @[SuppressWarnings("x") DisabledOnOs(OS.MAC)]
                    class BazTest {
                        @EnabledIfEnvironmentVariable(named = "A", matches = "b")
                        fun a() = Unit
                    }
                """.trimIndent(),
                "codeLayout/src/test/d/QuxTest.kt" to """
                    import org.junit.jupiter.api.Disabled as Off
                    typealias Skip = org.junit.Ignore

                    @`Suppress`("x")
                    class QuxTest
                """.trimIndent(),
            )

            val result = TestSuppressionRule.violations(files)

            result shouldBeEqualTo listOf(
                violation(path = "app/src/androidTest/b/BarTest.kt", name = "Ignore"),
                violation(path = "app/src/androidTest/b/BarTest.kt", name = "RequiresDevice"),
                violation(path = "app/src/androidTest/b/BarTest.kt", name = "SdkSuppress"),
                violation(path = "app/src/androidTest/b/BarTest.kt", name = "SuppressLint"),
                violation(path = "app/src/test/a/FooTest.kt", name = "Disabled"),
                violation(path = "app/src/test/a/FooTest.kt", name = "Suppress"),
                violation(path = "architecture/src/test/c/BazTest.kt", name = "DisabledOnOs"),
                violation(
                    path = "architecture/src/test/c/BazTest.kt",
                    name = "EnabledIfEnvironmentVariable",
                ),
                violation(path = "architecture/src/test/c/BazTest.kt", name = "SuppressWarnings"),
                violation(path = "codeLayout/src/test/d/QuxTest.kt", name = "Disabled"),
                violation(path = "codeLayout/src/test/d/QuxTest.kt", name = "Ignore"),
                violation(path = "codeLayout/src/test/d/QuxTest.kt", name = "Suppress"),
            )
        }

        @Test
        fun `Deve reportar o arquivo quando o fonte de teste pula teste por suposição do JUnit`() {
            val files = mapOf(
                "app/src/test/a/FooTest.kt" to """
                    import org.junit.jupiter.api.Assumptions.assumeTrue

                    fun a() = assumeTrue(false)
                """.trimIndent(),
                "app/src/androidTest/b/BarTest.kt" to
                    "fun a() = org.junit.Assume.assumeTrue(false)",
                "architecture/src/test/c/BazTest.kt" to "fun a() = Assumptions.abort<Unit>()",
                "codeLayout/src/test/d/QuxTest.kt" to "import org.junit.`Assume` as Premise",
            )

            val result = TestSuppressionRule.violations(files)

            result shouldBeEqualTo listOf(
                assumptionViolation(path = "app/src/androidTest/b/BarTest.kt", api = "Assume"),
                assumptionViolation(path = "app/src/test/a/FooTest.kt", api = "Assumptions"),
                assumptionViolation(
                    path = "architecture/src/test/c/BazTest.kt",
                    api = "Assumptions",
                ),
                assumptionViolation(path = "codeLayout/src/test/d/QuxTest.kt", api = "Assume"),
            )
        }

        @Test
        fun `Deve aceitar o arquivo quando é de produção ou só cita a API em comentário e texto`() {
            val files = mapOf(
                "app/src/main/a/Foo.kt" to "@Suppress(\"UNCHECKED_CAST\")\nfun a() = Unit",
                "app/src/test/b/BarTest.kt" to """
                    // @Disabled e Assumptions não existem aqui
                    val a = "@Suppress(\"x\")"
                    val ignored = Enabled(Ignore.NONE)

                    @DisplayName("Assume")
                    class BarTest
                """.trimIndent(),
                "app/src/test/c/notas.md" to "@Disabled",
            )

            val result = TestSuppressionRule.violations(files)

            result.shouldBeEmpty()
        }
    }

    private fun violation(path: String, name: String) = "$path: o teste não deve usar `$name`"

    private fun assumptionViolation(path: String, api: String) =
        "$path: o teste não deve pular por suposição do JUnit (`$api`)"
}
