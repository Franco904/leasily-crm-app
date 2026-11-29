package com.fstengineering.leasilycrm.architecture.rules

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
        fun `Deve reportar a API quando a aplicação valida invariante`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "application/useCases/Foo",
                "fun a(x: Int?) { requireNotNull(x); require (x > 0) { }; check(true) }",
            )
            plant(
                dir,
                "application/services/Bar",
                "fun b(): Nothing = throw DomainError.Foo(ValidationErrors(error(\"x\")))\n" +
                    "fun c(x: Int?) = checkNotNull<Int>(x)",
            )

            val result = ApplicationInvariantRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(
                violation("Bar", "DomainError"),
                violation("Bar", "ValidationErrors"),
                violation("Bar", "checkNotNull"),
                violation("Bar", "error"),
                violation("Bar", "throw"),
                violation("Foo", "check"),
                violation("Foo", "requireNotNull"),
                violation("Foo", "require"),
            )
        }

        @Test
        fun `Deve reportar a API quando a validação fica no mapper ou no model`(
            @TempDir dir: File,
        ) {
            plant(dir, "application/mappers/Bar", "val a = ValidationErrors()")
            plant(dir, "application/models/Foo", "class Foo(a: Int) { init { require(a > 0) } }")

            val result = ApplicationInvariantRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(
                violation("Bar", "ValidationErrors"),
                violation("Foo", "require"),
            )
        }

        @Test
        fun `Deve aceitar o repasse de erro quando a aplicação só orquestra`(@TempDir dir: File) {
            plant(
                dir,
                "application/useCases/Foo",
                "// throw\nfun a(r: AppResult<Unit>) = r.fold(\n" +
                    "    onError = { return AppResult.Error(error = it) },\n" +
                    "    onSuccess = { log.error(\"require(x)\") },\n)",
            )
            plant(
                dir,
                "application/services/Qux",
                "suspend fun check(): Boolean = policy.check(1)\n" +
                    "fun d() = activity.require { }",
            )
            plant(dir, "infra/mappers/Bar", "fun b(x: Int?) = requireNotNull(x)")
            plant(dir, "domain/services/Baz", "fun c(x: Int?) = requireNotNull(x)")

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
