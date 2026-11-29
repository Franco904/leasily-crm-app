package com.fstengineering.leasilycrm.architecture.rules.r0006PresentationGuideline

import com.lemonappdev.konsist.api.Konsist
import org.amshove.kluent.shouldBeEmpty
import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class InternalVisibilityRuleTest {
    @Nested
    @DisplayName("violations")
    inner class ViolationsTests {
        @Test
        fun `Deve reportar o arquivo quando restringe a visibilidade ao módulo`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "foo.presentation",
                "A",
                "internal class A { var b = 1\n" +
                    " internal set }\n",
            )
            plant(
                dir,
                "foo.presentation",
                "B",
                "internal @Composable\n" +
                    "fun b() { }\n",
            )

            val result = InternalVisibilityRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(forbidden("A.kt"), forbidden("B.kt"))
        }

        @Test
        fun `Deve aceitar o arquivo quando a palavra não é um modificador`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "foo.presentation",
                "A",
                "// internal class\n" +
                    "val a = \"internal fun\"\n" +
                    "val b = R.drawable.internal\n" +
                    "fun c(internal: Int) = internal + 1\n",
            )

            val result = InternalVisibilityRule.violations(scopeOf(dir))

            result.shouldBeEmpty()
        }

        @Test
        fun `Deve reportar o arquivo quando restringe a classe interna`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "foo.presentation",
                "A",
                "class A { internal inner class B }\n",
            )

            val result = InternalVisibilityRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(forbidden("A.kt"))
        }
    }

    private fun scopeOf(dir: File) = Konsist.scopeFromExternalDirectory(dir.absolutePath)

    private fun plant(dir: File, pkg: String, name: String, content: String) {
        val full = "com.fstengineering.leasilycrm.$pkg"
        File(dir, "src/main/java/${full.replace('.', '/')}/$name.kt")
            .also { it.parentFile.mkdirs() }
            .writeText("package $full\n\n$content\n")
    }

    private fun forbidden(file: String) =
        "$file: `internal` não deve ser usado; o app é um módulo só: use público ou `private`"
}
