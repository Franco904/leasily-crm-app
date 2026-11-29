package com.fstengineering.leasilycrm.architecture.rules.r0001CrossCutting

import com.lemonappdev.konsist.api.Konsist
import org.amshove.kluent.shouldBeEmpty
import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class DomainErrorRuleTest {
    @Nested
    @DisplayName("violations")
    inner class ViolationsTests {
        @Test
        fun `Deve reportar o erro quando ele é produzido fora do domínio`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "main",
                "foo/application/Foo",
                """
                fun a() = AppResult.Error(DomainError.Name.Required)
                fun b(x: Int) = when (x) { else -> DomainError.Phone.Required }
                fun c() = listOf(
                    DomainError.Email.Invalid,
                )
                fun d() = DomainError.Amount.entries
                """.trimIndent(),
            )
            plant(
                dir,
                "main",
                "foo/presentation/Bar",
                """
                import com.fstengineering.leasilycrm.core.domain.utils.DomainError.Name.Required
                import com.fstengineering.leasilycrm.core.domain.utils.DomainError as Failure
                """.trimIndent(),
            )

            val result = DomainErrorRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(
                violation("Bar", "import `DomainError as`"),
                violation("Bar", "import `DomainError.Name.Required`"),
                violation("Foo", "`DomainError.Amount.entries`"),
                violation("Foo", "`DomainError.Email.Invalid`"),
                violation("Foo", "`DomainError.Name.Required`"),
                violation("Foo", "`DomainError.Phone.Required`"),
            )
        }

        @Test
        fun `Deve aceitar o erro quando é lido fora do domínio ou produzido nele`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "main",
                "foo/presentation/Foo",
                """
                import com.fstengineering.leasilycrm.core.domain.utils.DomainError
                fun a(error: DomainError) = when (error) {
                    DomainError.Name.Required -> 1
                    DomainError.Phone.Required, DomainError.Email.Invalid,
                    DomainError.Amount.Required,
                    -> 2
                    else -> 3
                }
                fun b(e: DomainError) = e is DomainError.Name || e == DomainError.Phone.Required
                fun c(e: DomainError) = e != DomainError.Phone.Required
                """.trimIndent(),
            )
            plant(
                dir,
                "main",
                "foo/domain/entities/Bar",
                """
                val b = DomainError.Name.Required
                """.trimIndent(),
            )
            plant(
                dir,
                "test",
                "foo/presentation/Baz",
                """
                val c = DomainError.Name.Required
                """.trimIndent(),
            )

            val result = DomainErrorRule.violations(scopeOf(dir))

            result.shouldBeEmpty()
        }

        @Test
        fun `Deve reportar a produção quando o erro é escrito por outro caminho`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "main",
                "foo/application/Aa",
                """
                val a = DomainError.Name
                    .Required
                """.trimIndent(),
            )
            plant(
                dir,
                "main",
                "foo/application/Bb",
                """
                typealias NameError = DomainError.Name
                typealias Failure = DomainError
                """.trimIndent(),
            )
            plant(
                dir,
                "main",
                "foo/application/Cc",
                """
                val a = enumValues<DomainError.Name>()
                val b = DomainError.Phone::valueOf
                """.trimIndent(),
            )

            val result = DomainErrorRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(
                violation("Aa", "`DomainError.Name.Required`"),
                violation("Bb", "`typealias Failure`"),
                violation("Bb", "`typealias NameError`"),
                violation("Cc", "`DomainError.Phone::`"),
                violation("Cc", "`enumValues<DomainError`"),
            )
        }

        @Test
        fun `Deve aceitar a leitura quando o ramo tem guarda, outra condição ou o erro à esquerda`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "main",
                "foo/presentation/Foo",
                """
                fun a(e: DomainError, ok: Boolean) = when (e) {
                    DomainError.Name.Required if ok -> 1
                    DomainError.Phone.Required, is DomainError.Email -> 2
                    else -> 3
                }
                fun b(e: DomainError) = DomainError.Name.Required == e
                """.trimIndent(),
            )

            val result = DomainErrorRule.violations(scopeOf(dir))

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

    private fun violation(file: String, usage: String) =
        "$file.kt: só `domain/` deve produzir `DomainError`, sem $usage"
}
