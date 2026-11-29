package com.fstengineering.leasilycrm.architecture.rules.r0001CrossCutting

import com.lemonappdev.konsist.api.Konsist
import org.amshove.kluent.shouldBeEmpty
import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class ExceptionCatchRuleTest {
    @Nested
    @DisplayName("violations")
    inner class ViolationsTests {
        @Test
        fun `Deve reportar a captura quando está no domínio, na aplicação ou no banco`(
            @TempDir dir: File,
        ) {
            plant(dir, "main", "foo/domain/entities/Foo", "fun a() = runCatching { b() }")
            plant(
                dir,
                "main",
                "foo/application/useCases/Bar",
                """
                |fun a() {
                |    try { b() } finally { }
                |}
                """.trimMargin(),
            )
            plant(
                dir,
                "main",
                "foo/infra/dataSources/Baz",
                """
                |@Dao
                |abstract class Baz {
                |    fun a() = flow.catch { }
                |}
                """.trimMargin(),
            )

            plant(
                dir,
                "main",
                "foo/application/Qux",
                """
                |fun <T> Flow<T>.safe(value: T) = catch { emit(value) }
                """.trimMargin(),
            )
            plant(
                dir,
                "main",
                "foo/infra/dataSources/Quux",
                """
                |@Dao
                |interface Quux {
                |    fun a() = runCatching { b() }
                |}
                """.trimMargin(),
            )

            val result = ExceptionCatchRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(
                violation("Bar", "try"),
                violation("Baz", ".catch"),
                violation("Foo", "runCatching"),
                violation("Quux", "runCatching"),
                violation("Qux", "catch"),
            )
        }

        @Test
        fun `Deve aceitar a captura quando está na apresentação ou no resto da infra`(
            @TempDir dir: File,
        ) {
            plant(dir, "main", "foo/infra/adapters/Foo", "fun a() = runCatching { b() }")
            plant(dir, "main", "foo/presentation/Bar", "fun a() = flow.catch { }")
            plant(
                dir,
                "main",
                "foo/application/useCases/Baz",
                """
                |// try { }
                |val a = "runCatching"
                |fun b() = flow.catchException { }
                """.trimMargin(),
            )
            plant(dir, "test", "foo/domain/Qux", "fun a() = runCatching { b() }")

            val result = ExceptionCatchRule.violations(scopeOf(dir))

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

    private fun violation(file: String, api: String) =
        "$file.kt: a exceção de biblioteca é capturada na infra, sem `$api`"
}
