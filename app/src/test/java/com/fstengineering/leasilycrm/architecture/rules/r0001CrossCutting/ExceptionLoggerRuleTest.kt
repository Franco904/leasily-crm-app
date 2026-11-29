package com.fstengineering.leasilycrm.architecture.rules.r0001CrossCutting

import com.lemonappdev.konsist.api.Konsist
import org.amshove.kluent.shouldBeEmpty
import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class ExceptionLoggerRuleTest {
    @Nested
    @DisplayName("violations")
    inner class ViolationsTests {
        @Test
        fun `Deve reportar o registro de falha quando está fora da infra`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "main",
                "foo/presentation/Foo",
                "fun a(e: Exception) = ExceptionLogger.log(e)",
            )
            plant(dir, "main", "foo/domain/Bar", "import a.ExceptionLogger as Logger")

            val result = ExceptionLoggerRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(
                violation("Bar"),
                violation("Foo"),
            )
        }

        @Test
        fun `Deve aceitar o registro de falha quando está na infra ou é o backend`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "main",
                "core/infra/utils/Foo",
                "fun a(e: Exception) = ExceptionLogger.log(e)",
            )
            plant(
                dir,
                "main",
                "core/di/modules/Bar",
                "val a = single<ExceptionLoggerBackend> { backend }",
            )
            plant(dir, "test", "foo/presentation/Baz", "val a = ExceptionLogger")

            val result = ExceptionLoggerRule.violations(scopeOf(dir))

            result.shouldBeEmpty()
        }
    }

    private fun scopeOf(dir: File) = Konsist.scopeFromExternalDirectory(dir.absolutePath)

    private fun plant(dir: File, sourceSet: String, path: String, content: String) {
        val pkg = "com.fstengineering.leasilycrm." + path.substringBeforeLast('/').replace('/', '.')
        File(dir, "src/$sourceSet/$path.kt")
            .also { it.parentFile.mkdirs() }
            .writeText("package $pkg\n\n$content\n")
    }

    private fun violation(file: String) =
        "$file.kt: só `infra/` deve usar o `ExceptionLogger`"
}
