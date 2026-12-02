package com.fstengineering.leasilycrm.architecture.rules.r0011ErrorHandlingGuideline

import com.lemonappdev.konsist.api.Konsist
import org.amshove.kluent.shouldBeEmpty
import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class UnrecoverableCatchRuleTest {
    @Nested
    @DisplayName("violations")
    inner class ViolationsTests {
        @Test
        fun `Deve reportar a captura quando alcança o que é irrecuperável`(@TempDir dir: File) {
            plant(dir, "main", "core/infra/utils/BoundaryUtils", "fun a() = runCatching { b() }")
            plant(dir, "test", "foo/Foo", "import kotlin.runCatching as attempt")
            plant(dir, "main", "foo/infra/Bar", catching("Throwable"))
            plant(dir, "main", "foo/infra/Baz", catching("java.lang.Error"))
            plant(dir, "androidTest", "foo/Qux", catching("OutOfMemoryError"))
            plant(dir, "main", "foo/infra/Quux", catching("SecurityException"))
            val securityType = "java.security.GeneralSecurityException"
            plant(dir, "main", "foo/infra/Corge", catching(securityType))
            plant(dir, "main", "foo/infra/Grault", "import java.lang.Throwable as Failure")
            plant(dir, "main", "foo/infra/Garply", "typealias Failure = SecurityException")

            plant(dir, "main", "foo/infra/Waldo", "typealias Failure = java.lang.LinkageError")
            plant(dir, "main", "foo/infra/Wibble", "typealias Failure = VirtualMachineError")

            plant(dir, "main", "foo/infra/Wobble", "fun a() = b.mapCatching { c() }")
            plant(dir, "main", "foo/infra/Xyzzy", "fun a() = b.recoverCatching { c() }")

            val result = UnrecoverableCatchRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(
                violation("Bar", "Throwable"),
                violation("Baz", "Error"),
                violation("BoundaryUtils", "runCatching"),
                violation("Corge", "GeneralSecurityException"),
                violation("Foo", "runCatching"),
                violation("Garply", "typealias"),
                violation("Grault", "import as"),
                violation("Quux", "SecurityException"),
                violation("Qux", "OutOfMemoryError"),
                violation("Waldo", "typealias"),
                violation("Wibble", "typealias"),
                violation("Wobble", "mapCatching"),
                violation("Xyzzy", "recoverCatching"),
            )
        }

        @Test
        fun `Deve aceitar a captura quando a falha é recuperável`(@TempDir dir: File) {
            plant(
                dir,
                "main",
                "foo/infra/Foo",
                """
                |import com.fstengineering.leasilycrm.core.domain.utils.DomainError as Failure
                |
                |// runCatching
                |val a = "catch (e: Throwable)"
                |fun b(error: Throwable) {
                |    try { c() } catch (e: KeyPermanentlyInvalidatedException) { }
                |    try { c() } catch (cancellation: CancellationException) { }
                |    flow.catchException { }
                |}
                """.trimMargin(),
            )

            val result = UnrecoverableCatchRule.violations(scopeOf(dir))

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

    private fun catching(type: String) = "fun a() { try { b() } catch (e: $type) { } }"

    private fun violation(file: String, api: String) =
        "$file.kt: o irrecuperável não deve ser capturado, sem `$api`"
}
