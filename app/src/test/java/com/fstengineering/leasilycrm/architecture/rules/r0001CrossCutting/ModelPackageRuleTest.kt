package com.fstengineering.leasilycrm.architecture.rules.r0001CrossCutting

import com.lemonappdev.konsist.api.Konsist
import org.amshove.kluent.shouldBeEmpty
import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class ModelPackageRuleTest {
    @Nested
    @DisplayName("violations")
    inner class ViolationsTests {
        @Test
        fun `Deve reportar o model quando o sufixo não bate com o pacote`(@TempDir dir: File) {
            plant(
                dir,
                "foo/infra/Foo",
                "class FooReadModel\ninterface FooCommandModel\nobject FooQueryModel\n" +
                    "typealias FooUiState = Int",
            )
            plant(dir, "foo/presentation/Bar", "class Bar { class BarOrm }")

            val result = ModelPackageRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(
                "Bar.kt: `BarOrm` deve ficar em `infra/`",
                "Foo.kt: `FooCommandModel` deve ficar em `application/models`",
                "Foo.kt: `FooQueryModel` deve ficar em `application/models`",
                "Foo.kt: `FooReadModel` deve ficar em `application/models`",
                "Foo.kt: `FooUiState` deve ficar em `presentation/`",
            )
        }

        @Test
        fun `Deve aceitar o model quando o sufixo bate com o pacote`(@TempDir dir: File) {
            plant(dir, "foo/application/models/Foo", "class FooReadModel")
            plant(dir, "core/infra/entities/Bar", "class BarOrm")
            plant(dir, "foo/presentation/models/Baz", "class BazUiState")
            plant(dir, "settings/models/Qux", "sealed interface QuxUiState")

            val result = ModelPackageRule.violations(scopeOf(dir))

            result.shouldBeEmpty()
        }
    }

    private fun scopeOf(dir: File) = Konsist.scopeFromExternalDirectory(dir.absolutePath)

    private fun plant(dir: File, path: String, content: String) {
        val pkg = "com.fstengineering.leasilycrm." + path.substringBeforeLast('/').replace('/', '.')
        File(dir, "src/main/$path.kt")
            .also { it.parentFile.mkdirs() }
            .writeText("package $pkg\n\n$content\n")
    }
}
