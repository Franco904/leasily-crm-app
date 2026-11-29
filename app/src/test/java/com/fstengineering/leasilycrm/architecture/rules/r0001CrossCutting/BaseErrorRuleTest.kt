package com.fstengineering.leasilycrm.architecture.rules.r0001CrossCutting

import com.lemonappdev.konsist.api.Konsist
import org.amshove.kluent.shouldBeEmpty
import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class BaseErrorRuleTest {
    @Nested
    @DisplayName("violations")
    inner class ViolationsTests {
        @Test
        fun `Deve reportar o erro quando foge do catálogo`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "main",
                "foo/domain/Foo",
                """
                |sealed interface FooError : BaseError
                |
                |val a = object : BaseError {}
                """.trimMargin(),
            )
            plant(
                dir,
                "main",
                "core/domain/utils/ApplicationError",
                """
                |enum class ApplicationError(val message: String) : BaseError
                """.trimMargin(),
            )
            plant(
                dir,
                "main",
                "core/domain/utils/ValidationErrors",
                """
                |data class ValidationErrors(val cause: Throwable) : Exception(), BaseError
                """.trimMargin(),
            )

            plant(
                dir,
                "main",
                "core/domain/utils/BaseError",
                """
                |sealed interface BaseError { val reason: String }
                """.trimMargin(),
            )
            plant(
                dir,
                "main",
                "bar/domain/Bar",
                """
                |import a.BaseError as Base
                |
                |class BarError : com.fstengineering.leasilycrm.core.domain.utils.BaseError
                |
                |object QuxError : BaseError
                |
                |class Wrapper {
                |    sealed interface DomainError : BaseError
                |}
                |
                |val b = object : Serializable, BaseError {}
                """.trimMargin(),
            )

            val result = BaseErrorRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(
                violation(
                    "ApplicationError",
                    "o erro não carrega mensagem nem causa, sem `message`",
                ),
                violation("Bar", "`BaseError` só tem os subtipos do catálogo, sem `BarError`"),
                violation("Bar", "`BaseError` só tem os subtipos do catálogo, sem `DomainError`"),
                violation("Bar", "`BaseError` só tem os subtipos do catálogo, sem `QuxError`"),
                violation("Bar", "`BaseError` só tem os subtipos do catálogo, sem `import as`"),
                violation("Bar", "`BaseError` só tem os subtipos do catálogo, sem `object`"),
                violation("BaseError", "o erro não carrega mensagem nem causa, sem `reason`"),
                violation("Foo", "`BaseError` só tem os subtipos do catálogo, sem `FooError`"),
                violation("Foo", "`BaseError` só tem os subtipos do catálogo, sem `object`"),
                violation(
                    "ValidationErrors",
                    "o erro não carrega mensagem nem causa, sem `Exception`",
                ),
                violation(
                    "ValidationErrors",
                    "o erro não carrega mensagem nem causa, sem `Throwable`",
                ),
                violation("ValidationErrors", "o erro não carrega mensagem nem causa, sem `cause`"),
            )
        }

        @Test
        fun `Deve aceitar o erro quando é do catálogo`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "main",
                "core/domain/utils/ApplicationError",
                "enum class ApplicationError : BaseError { Unknown }",
            )
            plant(
                dir,
                "main",
                "core/domain/utils/DomainError",
                """
                |sealed interface DomainError : BaseError {
                |    enum class Name : DomainError { Empty }
                |}
                """.trimMargin(),
            )
            plant(
                dir,
                "main",
                "core/domain/utils/ValidationErrors",
                "data class ValidationErrors(val errors: List<DomainError>) : BaseError",
            )
            plant(
                dir,
                "main",
                "foo/presentation/Foo",
                "data class Foo(val error: BaseError, val message: String)",
            )

            val result = BaseErrorRule.violations(scopeOf(dir))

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

    private fun violation(file: String, reason: String) =
        "$file.kt: $reason"
}
