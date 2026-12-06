package com.fstengineering.leasilycrm.rules.r0001CrossCutting

import com.lemonappdev.konsist.api.Konsist
import org.amshove.kluent.shouldBeEmpty
import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class ModelInstantiationRuleTest {
    @Nested
    @DisplayName("violations")
    inner class ViolationsTests {
        @Test
        fun `Deve reportar a função quando o corpo dela é só a chamada do construtor de um model`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "main",
                "foo/presentation/Foo",
                "class AViewModel : ViewModel() {\n" +
                    "    private fun a() = AUiState(id = null)\n" +
                    "    private fun b(): BReadModel { return BReadModel(id = 1) }\n" +
                    "    fun c() = AUiState.Loaded.Draft(\n" +
                    "        id = null,\n" +
                    "        name = faker(1),\n" +
                    "    )\n" +
                    "}\n" +
                    "class DUseCase { private fun d(id: Long): DCommandModel = DCommandModel(id) }",
            )

            val result = ModelInstantiationRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(
                "AViewModel" to "a" to "AUiState",
                "AViewModel" to "b" to "BReadModel",
                "AViewModel" to "c" to "AUiState.Loaded.Draft",
                "DUseCase" to "d" to "DCommandModel",
            ).map { (owner, model) -> violation(owner.first, owner.second, model) }
        }

        @Test
        fun `Deve aceitar a função quando o corpo dela faz mais que chamar o construtor`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "main",
                "foo/presentation/Foo",
                "class AViewModel : ViewModel() {\n" +
                    "    private fun a() = AUiState(id = null).copy(name = \"x\")\n" +
                    "    private fun b(): BReadModel { val id = 1; return BReadModel(id) }\n" +
                    "    private fun c() = load(AUiState(id = null))\n" +
                    "    private fun d() = Foo(id = null)\n" +
                    "    private fun e() = AUiState::class\n" +
                    "}",
            )

            val result = ModelInstantiationRule.violations(scopeOf(dir))

            result.shouldBeEmpty()
        }

        @Test
        fun `Deve aceitar a função quando ela tem receptor ou não está num colaborador`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "main",
                "foo/presentation/Foo",
                "fun Foo.toUiState() = AUiState(id = id)\n" +
                    "class AMapper { fun a() = AUiState(id = null) }\n" +
                    "data class AUiState(val id: Long?) {\n" +
                    "    companion object { fun empty(): AUiState = AUiState(id = null) }\n" +
                    "}\n" +
                    "class BUseCase { private fun Foo.b() = AUiState(id = id) }",
            )

            val result = ModelInstantiationRule.violations(scopeOf(dir))

            result.shouldBeEmpty()
        }

        @Test
        fun `Deve aceitar a função quando ela está num teste`(@TempDir dir: File) {
            plant(
                dir,
                "test",
                "foo/presentation/FooTest",
                "class AViewModel { private fun a() = AUiState(id = null) }",
            )

            val result = ModelInstantiationRule.violations(scopeOf(dir))

            result.shouldBeEmpty()
        }
    }

    private fun scopeOf(dir: File) = Konsist.scopeFromExternalDirectory(dir.absolutePath)

    private fun plant(dir: File, sourceSet: String, path: String, content: String) {
        val pkg = "com.fstengineering.leasilycrm." +
            path.substringBeforeLast('/').replace('/', '.')

        File(dir, "src/$sourceSet/$path.kt")
            .also { it.parentFile.mkdirs() }
            .writeText("package $pkg\n\n$content\n")
    }

    private fun violation(collaborator: String, function: String, model: String) =
        "Foo.kt: a função `$function` de `$collaborator` só instancia `$model`; declare-a no " +
            "`companion object` do model"
}
