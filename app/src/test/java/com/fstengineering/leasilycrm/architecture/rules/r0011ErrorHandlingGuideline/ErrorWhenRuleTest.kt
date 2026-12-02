package com.fstengineering.leasilycrm.architecture.rules.r0011ErrorHandlingGuideline

import com.lemonappdev.konsist.api.Konsist
import org.amshove.kluent.shouldBeEmpty
import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class ErrorWhenRuleTest {
    @Nested
    @DisplayName("violations")
    inner class ViolationsTests {
        @Test
        fun `Deve reportar o 'else' quando o 'when' ramifica sobre o erro`(@TempDir dir: File) {
            plant(
                dir,
                "Foo",
                """
                |fun a() = when (error) {
                |    is ApplicationError -> 1
                |    else -> 2
                |}
                """.trimMargin(),
            )
            plant(
                dir,
                "Bar",
                """
                |fun a() = when (val e = result.error()) {
                |    ApplicationError.Timeout,
                |    ApplicationError.NoInternet,
                |    -> { 1 }
                |    else -> { 2 }
                |}
                """.trimMargin(),
            )
            plant(
                dir,
                "Baz",
                """
                |fun a() = when {
                |    ready && error is core.DomainError.Name -> 1
                |    else -> 2
                |}
                """.trimMargin(),
            )
            plant(
                dir,
                "Qux",
                """
                |fun a() = when (x) {
                |    1 -> when (error) {
                |        is ValidationErrors -> 1
                |        else -> 2
                |    }
                |    2 -> 3
                |}
                """.trimMargin(),
            )
            plant(dir, "Quux", "fun a() = when (e) { is BaseError -> 1; else -> 2 }")

            plant(
                dir,
                "Corge",
                """
                |fun a() = when (e) {
                |    is ApplicationError -> 1 // c
                |    else -> 2
                |}
                """.trimMargin(),
            )
            plant(
                dir,
                "Grault",
                """
                |fun a() = when {
                |    b && error == ApplicationError.Unknown -> 1
                |    else -> 2
                |}
                """.trimMargin(),
            )

            val result = ErrorWhenRule.violations(scopeOf(dir))

            val files = listOf("Bar", "Baz", "Corge", "Foo", "Grault", "Quux", "Qux")
            result shouldBeEqualTo files.map(::violation)
        }

        @Test
        fun `Deve aceitar o 'when' quando lista os casos ou não ramifica sobre o erro`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "Foo",
                """
                |fun a() = when (error) {
                |    is ApplicationError -> if (b) 1 else 2
                |    is DomainError, is ValidationErrors -> 3
                |}
                """.trimMargin(),
            )
            plant(
                dir,
                "Bar",
                """
                |fun a() = when (status) {
                |    Status.Done -> show(
                |        first,
                |        ApplicationError.Unknown,
                |    )
                |    Status.Open -> { fail(ApplicationError.Unknown) }
                |    else -> ApplicationError.Unknown
                |}
                """.trimMargin(),
            )
            plant(
                dir,
                "Baz",
                """
                |fun a() = when (x) {
                |    1 -> when (error) {
                |        is ApplicationError -> 1
                |    }
                |    else -> 2
                |}
                """.trimMargin(),
            )
            plant(dir, "Qux", "// when (error) { is DomainError -> 1; else -> 2 }")
            plant(
                dir,
                "Quux",
                """
                |fun a() = when (error) {
                |    is ApplicationError -> 1
                |}
                |
                |fun b() = when (x) {
                |    else -> 2
                |}
                """.trimMargin(),
            )

            val result = ErrorWhenRule.violations(scopeOf(dir))

            result.shouldBeEmpty()
        }
    }

    private fun scopeOf(dir: File) = Konsist.scopeFromExternalDirectory(dir.absolutePath)

    private fun plant(dir: File, name: String, content: String) {
        File(dir, "src/main/foo/$name.kt")
            .also { it.parentFile.mkdirs() }
            .writeText("package com.fstengineering.leasilycrm.foo\n\n$content\n")
    }

    private fun violation(file: String) =
        "$file.kt: o `when` sobre o erro deve listar os casos, sem `else`"
}
