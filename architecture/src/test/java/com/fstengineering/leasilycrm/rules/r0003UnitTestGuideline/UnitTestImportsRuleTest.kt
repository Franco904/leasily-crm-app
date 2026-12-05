package com.fstengineering.leasilycrm.rules.r0003UnitTestGuideline

import com.lemonappdev.konsist.api.Konsist
import org.amshove.kluent.shouldBeEmpty
import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class UnitTestImportsRuleTest {
    @Nested
    @DisplayName("violations")
    inner class ViolationsTests {
        @Test
        fun `Deve reportar o teste quando importa interface Android`(@TempDir dir: File) {
            val imports = listOf(
                "androidx.activity.ComponentActivity",
                "androidx.compose.ui.Modifier",
                "androidx.fragment.app.Fragment",
                "androidx.navigation.NavController",
            )
            plant(dir, "$ROOT.core.presentation", "FooTest", imports = imports)
            plant(dir, "$ROOT.core.presentation", "BarTest", imports = listOf("androidx.compose.*"))

            val result = UnitTestImportsRule.violations(scopeOf(dir))

            result shouldBeEqualTo (imports.map { "FooTest.kt" to it } +
                ("BarTest.kt" to "androidx.compose"))
                .map { (file, import) ->
                    "$file: teste de unidade não deve importar `$import` " +
                        "(interface só em androidTest)"
                }
                .sorted()
        }

        @Test
        fun `Deve aceitar o teste quando importa androidx fora da interface`(@TempDir dir: File) {
            plant(
                dir, "$ROOT.core.infra", "FooTest",
                imports = listOf(
                    "androidx.datastore.core.CorruptionException",
                    "androidx.navigationevent.NavigationEvent",
                ),
            )

            val result = UnitTestImportsRule.violations(scopeOf(dir))

            result.shouldBeEmpty()
        }

        @Test
        fun `Deve aceitar o teste quando só importa bibliotecas de teste e código de produção`(
            @TempDir dir: File,
        ) {
            plant(
                dir, "$ROOT.core.domain.valueObjects", "FooTest",
                imports = listOf(
                    "org.junit.jupiter.api.Test",
                    "org.junit.jupiter.api.Nested",
                    "org.amshove.kluent.shouldBeEqualTo",
                    "$ROOT.core.domain.utils.AppResult",
                ),
            )

            val result = UnitTestImportsRule.violations(scopeOf(dir))

            result.shouldBeEmpty()
        }

        @Test
        fun `Deve reportar o teste de domínio quando importa android, androidx ou mockk`(
            @TempDir dir: File,
        ) {
            plant(
                dir, "$ROOT.core.domain.valueObjects", "FooTest",
                imports = listOf("android.net.Uri", "androidx.compose.ui.Modifier", "io.mockk.mockk"),
            )

            val result = UnitTestImportsRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(
                "FooTest.kt: teste de domínio não deve importar `android.net.Uri` (android, androidx, mockk, infra, application, presentation)",
                "FooTest.kt: teste de domínio não deve importar `androidx.compose.ui.Modifier` (android, androidx, mockk, infra, application, presentation)",
                "FooTest.kt: teste de domínio não deve importar `io.mockk.mockk` (android, androidx, mockk, infra, application, presentation)",
            )
        }

        @Test
        fun `Deve reportar o teste de domínio quando importa as camadas infra, application ou presentation`(
            @TempDir dir: File,
        ) {
            plant(
                dir, "$ROOT.core.domain.valueObjects", "FooTest",
                imports = listOf(
                    "$ROOT.imovelRegistration.infra.mappers.toReadModel",
                    "$ROOT.core.application.models.Bar",
                    "$ROOT.core.presentation.models.Baz",
                    "$ROOT.core.domain.utils.AppResult",
                ),
            )

            val result = UnitTestImportsRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(
                "FooTest.kt: teste de domínio não deve importar `$ROOT.core.application.models.Bar` (android, androidx, mockk, infra, application, presentation)",
                "FooTest.kt: teste de domínio não deve importar `$ROOT.core.presentation.models.Baz` (android, androidx, mockk, infra, application, presentation)",
                "FooTest.kt: teste de domínio não deve importar `$ROOT.imovelRegistration.infra.mappers.toReadModel` (android, androidx, mockk, infra, application, presentation)",
            )
        }

        @Test
        fun `Deve aceitar o teste fora do domínio quando importa mockk e as camadas infra e application`(
            @TempDir dir: File,
        ) {
            plant(
                dir, "$ROOT.core.application.useCases", "FooTest",
                imports = listOf("io.mockk.mockk", "$ROOT.core.infra.utils.onDatabase"),
            )

            val result = UnitTestImportsRule.violations(scopeOf(dir))

            result.shouldBeEmpty()
        }

        @Test
        fun `Deve aceitar o teste de domínio quando importa biblioteca externa com pacote infra ou application`(
            @TempDir dir: File,
        ) {
            plant(
                dir, "$ROOT.core.domain.valueObjects", "FooTest",
                imports = listOf("kotlinx.collections.immutable.persistentListOf", "com.externa.infra.Bar", "org.x.application.Baz"),
            )

            val result = UnitTestImportsRule.violations(scopeOf(dir))

            result.shouldBeEmpty()
        }

        @Test
        fun `Deve reportar o teste quando importa Room ou o banco do app`(@TempDir dir: File) {
            plant(
                dir, "$ROOT.core.infra.utils", "FooTest",
                imports = listOf("androidx.room.Room", "$ROOT.core.infra.dataSources.database.AppDatabase"),
            )

            val result = UnitTestImportsRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(
                "FooTest.kt: teste de unidade não deve importar `androidx.room.Room` (banco só em androidTest)",
                "FooTest.kt: teste de unidade não deve importar `$ROOT.core.infra.dataSources.database.AppDatabase` (banco só em androidTest)",
            )
        }

        @Test
        fun `Deve aplicar a regra ao teste de arquitetura quando ele importa o banco`(
            @TempDir dir: File,
        ) {
            plant(
                File(dir, "architecture"),
                "$ROOT.rules",
                "FooRuleTest",
                imports = listOf("androidx.room.Room"),
            )

            val result = UnitTestImportsRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf("FooRuleTest.kt: teste de unidade não deve importar `androidx.room.Room` (banco só em androidTest)")
        }

        @Test
        fun `Deve ignorar o import quando ele aparece só em comentário ou texto`(@TempDir dir: File) {
            plant(
                dir, "$ROOT.core.domain.utils", "FooTest", imports = emptyList(),
                body = "// import android.net.Uri\nval text = \"import org.junit.Assert\"",
            )

            val result = UnitTestImportsRule.violations(scopeOf(dir))

            result.shouldBeEmpty()
        }

        @Test
        fun `Deve ignorar o teste instrumentado quando ele importa o banco`(@TempDir dir: File) {
            plant(
                dir, "$ROOT.core.infra", "FooTest", sourceSet = "androidTest",
                imports = listOf("androidx.room.Room"),
            )

            val result = UnitTestImportsRule.violations(scopeOf(dir))

            result.shouldBeEmpty()
        }

        @Test
        fun `Deve reportar em ordem alfabética quando há mais de uma violação`(@TempDir dir: File) {
            plant(dir, "$ROOT.core.utils", "ZetaTest", imports = listOf("androidx.room.Room"))
            plant(dir, "$ROOT.core.utils", "AlfaTest", imports = listOf("androidx.room.Dao"))

            val result = UnitTestImportsRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(
                "AlfaTest.kt: teste de unidade não deve importar `androidx.room.Dao` (banco só em androidTest)",
                "ZetaTest.kt: teste de unidade não deve importar `androidx.room.Room` (banco só em androidTest)",
            )
        }
    }

    private fun scopeOf(dir: File) = Konsist.scopeFromExternalDirectory(dir.absolutePath)

    private fun plant(
        dir: File,
        pkg: String,
        fileName: String,
        imports: List<String> = emptyList(),
        sourceSet: String = "test",
        body: String = "class $fileName",
    ) {
        File(dir, "src/$sourceSet/${pkg.replace('.', '/')}/$fileName.kt")
            .also { it.parentFile.mkdirs() }
            .writeText("package $pkg\n\n${imports.joinToString("\n") { "import $it" }}\n\n$body\n")
    }

    private companion object {
        const val ROOT = "com.fstengineering.leasilycrm"
    }
}
