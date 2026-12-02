package com.fstengineering.leasilycrm.architecture.rules.r0011ErrorHandlingGuideline

import com.lemonappdev.konsist.api.Konsist
import org.amshove.kluent.shouldBeEmpty
import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class GenericCatchRuleTest {
    @Nested
    @DisplayName("violations")
    inner class ViolationsTests {
        @Test
        fun `Deve reportar a captura genérica quando está fora da borda`(@TempDir dir: File) {
            plant(
                dir,
                "main",
                "foo/infra/adapters/Foo",
                """
                |fun a() {
                |    try { b() } catch (e: Exception) { }
                |}
                """.trimMargin(),
            )
            plant(
                dir,
                "test",
                "foo/Bar",
                """
                |fun a() {
                |    try { b() } catch (
                |        e: java.lang.RuntimeException,
                |    ) { }
                |}
                """.trimMargin(),
            )
            plant(dir, "main", "foo/presentation/Baz", "fun a() = flow.catch { }")
            plant(dir, "main", "foo/presentation/Qux", "fun Flow<Int>.a() = catch { }")
            plant(dir, "main", "foo/presentation/Quux", "import java.lang.Exception as Failure")
            plant(dir, "main", "foo/infra/Corge", "typealias Failure = RuntimeException")
            plant(dir, "main", "foo/infra/utils/BoundaryUtils", "fun a() = flow.catch(action)")

            plant(dir, "main", "foo/presentation/Waldo", "val a = flow::catch")

            val result = GenericCatchRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(
                violation("Bar", "RuntimeException"),
                violation("Baz", ".catch"),
                violation("BoundaryUtils", ".catch"),
                violation("Corge", "typealias"),
                violation("Foo", "Exception"),
                violation("Quux", "import as"),
                violation("Qux", "catch"),
                violation("Waldo", ".catch"),
            )
        }

        @Test
        fun `Deve aceitar a captura quando é específica ou está na borda`(@TempDir dir: File) {
            plant(
                dir,
                "main",
                "core/infra/utils/BoundaryUtils",
                """
                |import kotlinx.coroutines.flow.catch
                |
                |fun a() {
                |    try { b() } catch (e: Exception) { }
                |    flow.catch { }
                |}
                """.trimMargin(),
            )
            plant(
                dir,
                "main",
                "foo/infra/adapters/Foo",
                """
                |// catch (e: Exception)
                |val a = "flow.catch { }"
                |fun b() {
                |    try { c() } catch (e: IOException) { }
                |    try { c() } catch (_: ActivityNotFoundException) { }
                |    flow.catchException { }
                |}
                |import java.lang.IllegalStateException as Failure
                """.trimMargin(),
            )

            val result = GenericCatchRule.violations(scopeOf(dir))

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
        "$file.kt: só `BoundaryUtils.kt` deve capturar a exceção genérica, sem `$api`"
}
