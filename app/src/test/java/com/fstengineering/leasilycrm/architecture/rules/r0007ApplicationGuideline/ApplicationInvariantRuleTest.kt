package com.fstengineering.leasilycrm.architecture.rules.r0007ApplicationGuideline

import com.lemonappdev.konsist.api.Konsist
import org.amshove.kluent.shouldBeEmpty
import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class ApplicationInvariantRuleTest {
    @Nested
    @DisplayName("violations")
    inner class ViolationsTests {
        @Test
        fun `Deve reportar o erro quando a aplicação valida invariante`(
            @TempDir dir: File,
        ) {
            plant(dir, "application/useCases/Foo", "val a = DomainError.Foo")
            plant(
                dir,
                "application/services/Bar",
                "val b = DomainError.Foo(ValidationErrors(x))",
            )

            val result = ApplicationInvariantRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(
                violation("Bar", "DomainError"),
                violation("Bar", "ValidationErrors"),
                violation("Foo", "DomainError"),
            )
        }

        @Test
        fun `Deve reportar o erro quando a validação fica no mapper ou no model`(
            @TempDir dir: File,
        ) {
            plant(dir, "application/mappers/Bar", "val a = ValidationErrors()")
            plant(dir, "application/models/Foo", "class Foo(a: DomainError)")

            val result = ApplicationInvariantRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(
                violation("Bar", "ValidationErrors"),
                violation("Foo", "DomainError"),
            )
        }

        @Test
        fun `Deve aceitar o repasse de erro quando a aplicação só orquestra`(@TempDir dir: File) {
            plant(
                dir,
                "application/useCases/Foo",
                "// DomainError\nfun a(r: AppResult<Unit>) = r.fold(\n" +
                    "    onError = { return AppResult.Error(error = it) },\n" +
                    "    onSuccess = { log.info(\"ValidationErrors\") },\n)",
            )
            plant(dir, "domain/services/Baz", "val c = DomainError.Foo")

            val result = ApplicationInvariantRule.violations(scopeOf(dir))

            result.shouldBeEmpty()
        }
    }

    private fun scopeOf(dir: File) = Konsist.scopeFromExternalDirectory(dir.absolutePath)

    private fun plant(dir: File, path: String, content: String) {
        val pkg = "com.fstengineering.leasilycrm.foo." +
            path.substringBeforeLast('/').replace('/', '.')
        File(dir, "src/main/$path.kt")
            .also { it.parentFile.mkdirs() }
            .writeText("package $pkg\n\n$content\n")
    }

    private fun violation(file: String, api: String) =
        "$file.kt: `application/` deve delegar a validação ao domínio, sem `$api`"
}
