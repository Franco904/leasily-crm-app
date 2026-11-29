package com.fstengineering.leasilycrm.architecture.rules.r0005ViewModelTestGuideline

import com.lemonappdev.konsist.api.Konsist
import org.amshove.kluent.shouldBeEmpty
import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class UnitTestViewModelRuleTest {
    @Nested
    @DisplayName("violations")
    inner class ViolationsTests {
        @Test
        fun `Deve reportar o teste quando o SUT mantém o estado de uma tela e falta a anotação`(
            @TempDir dir: File,
        ) {
            plantSubject(dir, "class Foo : ViewModel()")
            plantTest(dir, annotation = "")

            val result = UnitTestViewModelRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(MISSING)
        }

        @Test
        fun `Deve aceitar o teste de tela quando ele tem a anotação`(@TempDir dir: File) {
            plantSubject(dir, "class Foo : ViewModel()")
            plantTest(dir, annotation = "@ViewModelTest")

            val result = UnitTestViewModelRule.violations(scopeOf(dir))

            result.shouldBeEmpty()
        }

        @Test
        fun `Deve aceitar o teste quando o SUT não mantém o estado de uma tela`(@TempDir dir: File) {
            plantSubject(dir, "class Foo : Base()")
            plantTest(dir, annotation = "")

            val result = UnitTestViewModelRule.violations(scopeOf(dir))

            result.shouldBeEmpty()
        }

        @Test
        fun `Deve ignorar a classe auxiliar quando o arquivo do teste declara outra`(
            @TempDir dir: File,
        ) {
            plantSubject(dir, "class Foo : ViewModel()")
            plantTest(dir, annotation = "@ViewModelTest", extra = "class Auxiliar")

            val result = UnitTestViewModelRule.violations(scopeOf(dir))

            result.shouldBeEmpty()
        }

        @Test
        fun `Deve ignorar o arquivo quando ele não é de teste de unidade`(@TempDir dir: File) {
            plantSubject(dir, "class Foo : ViewModel()")
            plantTest(dir, annotation = "", sourceSet = "androidTest")

            val result = UnitTestViewModelRule.violations(scopeOf(dir))

            result.shouldBeEmpty()
        }
    }

    private fun scopeOf(dir: File) = Konsist.scopeFromExternalDirectory(dir.absolutePath)

    private fun plantSubject(dir: File, declaration: String) {
        plant(dir, "src/main/Foo.kt", "package $PACKAGE\n\n$declaration")
    }

    private fun plantTest(
        dir: File,
        annotation: String,
        extra: String = "",
        sourceSet: String = "test",
    ) {
        plant(
            dir,
            "src/$sourceSet/FooTest.kt",
            "package $PACKAGE\n\n$annotation\nclass FooTest {\n" +
                "    @Test\n    fun deveFazer() {}\n}\n$extra",
        )
    }

    private fun plant(dir: File, path: String, content: String) {
        File(dir, path).also { it.parentFile.mkdirs() }.writeText(content + "\n")
    }

    private companion object {
        const val PACKAGE = "com.fstengineering.leasilycrm.core.presentation"
        const val MISSING =
            "FooTest.kt: `FooTest` testa um ViewModel e deve ter a anotação `@ViewModelTest`"
    }
}
