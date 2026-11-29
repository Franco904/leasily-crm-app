package com.fstengineering.leasilycrm.architecture.rules.r0002CommonTestGuideline

import com.lemonappdev.konsist.api.Konsist
import org.amshove.kluent.shouldBeEmpty
import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class TestImportsRuleTest {
    @Nested
    @DisplayName("violations")
    inner class ViolationsTests {
        @Test
        fun `Deve aceitar o teste quando cada nível importa o seu JUnit e o kluent`(@TempDir dir: File) {
            plant(
                dir, "test", "FooTest",
                "org.junit.jupiter.api.Test",
                "org.junit.jupiter.api.io.TempDir",
                "org.junit.jupiter.api.extension.ExtendWith",
                "org.amshove.kluent.shouldBeEqualTo",
            )
            plant(
                dir, "androidTest", "BarTest",
                "org.junit.Test",
                "org.junit.Before",
                "org.junit.runner.RunWith",
                "androidx.test.ext.junit.runners.AndroidJUnit4",
                "org.amshove.kluent.shouldBeEqualTo",
            )

            val result = TestImportsRule.violations(scopeOf(dir))

            result.shouldBeEmpty()
        }

        @Test
        fun `Deve reportar o teste de unidade quando importa asserção fora do kluent`(@TempDir dir: File) {
            val imports = listOf(
                "com.google.common.truth.Truth",
                "junit.framework.TestCase",
                "kotlin.test.assertEquals",
                "org.assertj.core.api.Assertions",
                "org.hamcrest.MatcherAssert",
                "org.junit.Assert",
                "org.junit.jupiter.api.Assertions",
                "org.junit.jupiter.api.assertThrows",
            )
            plant(dir, "test", "FooTest", *imports.toTypedArray())

            val result = TestImportsRule.violations(scopeOf(dir))

            result shouldBeEqualTo imports.map { "FooTest.kt: teste não deve importar `$it` (asserções só kluent)" }
        }

        @Test
        fun `Deve reportar o teste instrumentado quando importa asserção fora do kluent`(@TempDir dir: File) {
            val imports = listOf(
                "androidx.test.ext.truth.content.IntentSubject",
                "junit.framework.TestCase",
                "kotlin.test.assertEquals",
                "org.junit.Assert.assertEquals",
                "org.junit.Assume",
            )
            plant(dir, "androidTest", "FooTest", *imports.toTypedArray())

            val result = TestImportsRule.violations(scopeOf(dir))

            result shouldBeEqualTo imports.map { "FooTest.kt: teste não deve importar `$it` (asserções só kluent)" }
        }

        @Test
        fun `Deve reportar o teste de unidade quando importa JUnit 4`(@TempDir dir: File) {
            plant(dir, "test", "FooTest", "org.junit.Test", "org.junit.runner.RunWith")

            val result = TestImportsRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(
                "FooTest.kt: teste de unidade não deve importar `org.junit.Test` (só JUnit 5)",
                "FooTest.kt: teste de unidade não deve importar `org.junit.runner.RunWith` (só JUnit 5)",
            )
        }

        @Test
        fun `Deve reportar o teste instrumentado quando importa JUnit 5`(@TempDir dir: File) {
            plant(dir, "androidTest", "FooTest", "org.junit.jupiter.api.Test", "org.junit.jupiter.api.Nested")

            val result = TestImportsRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(
                "FooTest.kt: teste instrumentado não deve importar `org.junit.jupiter.api.Nested` (só JUnit 4)",
                "FooTest.kt: teste instrumentado não deve importar `org.junit.jupiter.api.Test` (só JUnit 4)",
            )
        }

        @Test
        fun `Deve ignorar o arquivo quando ele não é de teste`(@TempDir dir: File) {
            plant(dir, "main", "Foo", "org.junit.Assert")

            val result = TestImportsRule.violations(scopeOf(dir))

            result.shouldBeEmpty()
        }

        @Test
        fun `Deve ignorar o import quando ele aparece só em comentário ou texto`(@TempDir dir: File) {
            plant(dir, "test", "FooTest", body = "// import org.junit.Assert\nval text = \"import org.junit.Assert\"")

            val result = TestImportsRule.violations(scopeOf(dir))

            result.shouldBeEmpty()
        }

        @Test
        fun `Deve reportar o teste quando importa por curinga um pacote com asserção`(@TempDir dir: File) {
            plant(dir, "androidTest", "BarTest", "org.junit.*", "kotlin.test.*")
            plant(dir, "test", "FooTest", "org.junit.*", "org.junit.jupiter.api.*")

            val result = TestImportsRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(
                "BarTest.kt: teste não deve importar `kotlin.test.*` (asserções só kluent)",
                "BarTest.kt: teste não deve importar `org.junit.*` (asserções só kluent)",
                "FooTest.kt: teste não deve importar `org.junit.*` (asserções só kluent)",
                "FooTest.kt: teste não deve importar `org.junit.jupiter.api.*` (asserções só kluent)",
            )
        }

        @Test
        fun `Deve reportar o teste de unidade quando importa suposições do JUnit 5`(@TempDir dir: File) {
            plant(dir, "test", "FooTest", "org.junit.jupiter.api.Assumptions")

            val result = TestImportsRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(
                "FooTest.kt: teste não deve importar `org.junit.jupiter.api.Assumptions` (asserções só kluent)",
            )
        }

        @Test
        fun `Deve reportar em ordem alfabética quando há mais de uma violação`(@TempDir dir: File) {
            plant(dir, "test", "ZetaTest", "org.junit.Test")
            plant(dir, "androidTest", "AlfaTest", "kotlin.test.assertTrue")

            val result = TestImportsRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(
                "AlfaTest.kt: teste não deve importar `kotlin.test.assertTrue` (asserções só kluent)",
                "ZetaTest.kt: teste de unidade não deve importar `org.junit.Test` (só JUnit 5)",
            )
        }
    }

    private fun scopeOf(dir: File) = Konsist.scopeFromExternalDirectory(dir.absolutePath)

    private fun plant(
        dir: File,
        sourceSet: String,
        fileName: String,
        vararg imports: String,
        body: String = "class $fileName",
    ) {
        File(dir, "src/$sourceSet/$fileName.kt")
            .also { it.parentFile.mkdirs() }
            .writeText("${imports.joinToString("\n") { "import $it" }}\n\n$body\n")
    }
}
