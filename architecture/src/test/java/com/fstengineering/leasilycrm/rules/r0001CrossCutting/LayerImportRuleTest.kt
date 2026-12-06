package com.fstengineering.leasilycrm.rules.r0001CrossCutting

import com.lemonappdev.konsist.api.Konsist
import org.amshove.kluent.shouldBeEmpty
import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class LayerImportRuleTest {
    @Nested
    @DisplayName("violations")
    inner class ViolationsTests {
        @Test
        fun `Deve reportar o import quando o domínio depende de fora dele`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "foo.domain.entities",
                "Foo",
                "android.net.Uri",
                "kotlinx.coroutines.flow.Flow",
                "$ROOT.R",
                "$ROOT.foo.application.models.FooReadModel",
            )

            val result = LayerImportRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(
                "android.net.Uri",
                "$ROOT.R",
                "$ROOT.foo.application.models.FooReadModel",
                "kotlinx.coroutines.flow.Flow",
            ).map { forbidden("Foo.kt", "domain", it) }.sorted()
        }

        @Test
        fun `Deve reportar o import quando a camada depende da apresentação ou do banco`(
            @TempDir dir: File,
        ) {
            plant(dir, "foo.application.useCases", "A", "$ROOT.core.presentation.utils.a")
            plant(dir, "foo.infra.mappers", "B", "$ROOT.core.presentation.utils.b")

            plant(dir, "foo.presentation", "C", "$ROOT.core.infra.api.CorretorApi")
            plant(dir, "foo.presentation", "D", "$ROOT.core.infra.dataSources.FooOrm")
            plant(dir, "foo.application.useCases", "E", "$ROOT.core.infra.projections.FooProjection")

            val result = LayerImportRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(
                forbidden("A.kt", "application", "$ROOT.core.presentation.utils.a"),
                forbidden("B.kt", "infra", "$ROOT.core.presentation.utils.b"),
                forbidden("C.kt", "presentation", "$ROOT.core.infra.api.CorretorApi"),
                forbidden("D.kt", "presentation", "$ROOT.core.infra.dataSources.FooOrm"),
                forbidden("E.kt", "application", "$ROOT.core.infra.projections.FooProjection"),
            )
        }

        @Test
        fun `Deve aceitar o import quando ele segue a matriz de camadas`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "foo.domain.providers.interfaces",
                "A",
                "java.time.LocalDate",
                "kotlinx.collections.immutable.ImmutableList",
                "$ROOT.core.domain.utils.AppResult",
            )
            plant(
                dir,
                "foo.presentation",
                "B",
                "$ROOT.R",
                "$ROOT.core.infra.adapters.CredentialManagerAdapter",
                "$ROOT.core.infra.localStorage.FooLocalStorage",
                "io.ktor.http.Url",
            )
            plant(dir, "foo.infra", "C", "$ROOT.core.infra.dataSources.FooOrm")
            plant(dir, "foo.di", "D", "$ROOT.core.presentation.utils.a")
            plant(dir, "foo.infra", "E", "$ROOT.foo.application.models.FooReadModel")

            val result = LayerImportRule.violations(scopeOf(dir))

            result.shouldBeEmpty()
        }

        @Test
        fun `Deve reportar o import quando o módulo sem camadas é a origem ou o alvo`(
            @TempDir dir: File,
        ) {
            plant(dir, "settings", "A", "$ROOT.core.infra.api.CorretorApi")
            plant(dir, "home", "B", "$ROOT.core.infra.dataSources.FooOrm")

            plant(dir, "foo.infra", "C", "$ROOT.settings.SettingsViewModel")
            plant(dir, "settings.di", "D", "$ROOT.core.infra.api.CorretorApi")

            val result = LayerImportRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(
                forbidden("A.kt", "presentation", "$ROOT.core.infra.api.CorretorApi"),
                forbidden("B.kt", "presentation", "$ROOT.core.infra.dataSources.FooOrm"),
                forbidden("C.kt", "infra", "$ROOT.settings.SettingsViewModel"),
            )
        }

        @Test
        fun `Deve reportar o import quando a infra depende da aplicação além dos models`(
            @TempDir dir: File,
        ) {
            plant(dir, "foo.infra", "A", "$ROOT.foo.application.useCases.FooUseCase")
            plant(dir, "foo.infra", "B", "$ROOT.core.application.services.FooService")

            val result = LayerImportRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(
                forbidden("A.kt", "infra", "$ROOT.foo.application.useCases.FooUseCase"),
                forbidden("B.kt", "infra", "$ROOT.core.application.services.FooService"),
            )
        }

        @Test
        fun `Deve reportar o pacote quando o arquivo da aplicação está fora do conjunto`(
            @TempDir dir: File,
        ) {
            plant(dir, "foo.application", "Loose")
            plant(dir, "foo.application.repositories", "FooRepository")
            plant(dir, "foo.application.useCases", "FooUseCase")

            val result = LayerImportRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf("FooRepository.kt", "Loose.kt").map {
                "$it: o arquivo de `application/` deve ficar em `models`, `useCases`, " +
                    "`services`, `mappers`"
            }
        }

        @Test
        fun `Deve reportar o pacote quando o arquivo do domínio está fora do conjunto`(
            @TempDir dir: File,
        ) {
            plant(dir, "foo.domain", "Loose")
            plant(dir, "foo.domain.models", "Model")

            val result = LayerImportRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf("Loose.kt", "Model.kt").map {
                "$it: o arquivo de `domain/` deve ficar em `entities`, `valueObjects`, " +
                    "`services`, `providers`, `utils`, `constants`"
            }
        }
    }

    private fun scopeOf(dir: File) = Konsist.scopeFromExternalDirectory(dir.absolutePath)

    private fun plant(dir: File, pkg: String, name: String, vararg imports: String) {
        val full = "$ROOT.$pkg"
        File(dir, "src/main/java/${full.replace('.', '/')}/$name.kt")
            .also { it.parentFile.mkdirs() }
            .writeText("package $full\n\n" + imports.joinToString("") { "import $it\n" })
    }

    private fun forbidden(file: String, layer: String, imported: String) =
        "$file: `$layer/` não deve importar `$imported`"

    private companion object {
        const val ROOT = "com.fstengineering.leasilycrm"
    }
}
