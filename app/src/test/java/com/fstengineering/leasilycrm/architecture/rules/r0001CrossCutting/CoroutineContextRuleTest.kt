package com.fstengineering.leasilycrm.architecture.rules.r0001CrossCutting

import com.lemonappdev.konsist.api.Konsist
import org.amshove.kluent.shouldBeEmpty
import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class CoroutineContextRuleTest {
    @Nested
    @DisplayName("violations")
    inner class ViolationsTests {
        @Test
        fun `Deve reportar a troca de contexto quando está fora da infra e da injeção`(
            @TempDir dir: File,
        ) {
            plant(dir, "main", "foo/application/useCases/Foo", "fun a() = withContext(io) { }")
            plant(dir, "main", "foo/presentation/Bar", "val b = Dispatchers.IO")

            plant(
                dir,
                "main",
                "foo/application/services/Qux",
                "class Qux(io: CoroutineDispatcher) {\n" +
                    "    fun a() = runBlocking { flow.flowOn(pool.asCoroutineDispatcher()) }\n}",
            )

            val result = CoroutineContextRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(
                violation("Bar", "Dispatchers"),
                violation("Foo", "withContext"),
                violation("Qux", "CoroutineDispatcher"),
                violation("Qux", "asCoroutineDispatcher"),
                violation("Qux", "flowOn"),
                violation("Qux", "runBlocking"),
            )
        }

        @Test
        fun `Deve aceitar a troca de contexto quando está na infra, na injeção ou no teste`(
            @TempDir dir: File,
        ) {
            plant(dir, "main", "foo/infra/dataSources/Foo", "fun a() = withContext(io) { }")
            plant(dir, "main", "core/di/modules/Bar", "val b = Dispatchers.IO")
            plant(dir, "test", "foo/presentation/Baz", "val c = Dispatchers.IO")
            plant(dir, "main", "foo/presentation/Qux", "// Dispatchers.IO\nval d = \"withContext\"")

            val result = CoroutineContextRule.violations(scopeOf(dir))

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
        "$file.kt: `$api` deve ficar em `infra/` ou `di/`"
}
