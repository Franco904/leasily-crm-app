package com.fstengineering.leasilycrm.architecture.rules.r0006PresentationGuideline

import com.lemonappdev.konsist.api.Konsist
import org.amshove.kluent.shouldBeEmpty
import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class PresentationModelsRuleTest {
    @Nested
    @DisplayName("violations")
    inner class ViolationsTests {
        @Test
        fun `Deve reportar a declaração quando o model de tela não é estado nem enumeração`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "foo.presentation.models",
                "Foo",
                "data class Foo(val a: Int)\nclass BarUiState\nfun baz() = 1\nval qux = 2\n" +
                    "typealias Quux = Int\nsealed interface UiEvent",
            )

            val result = PresentationModelsRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf("BarUiState", "Foo", "Quux", "UiEvent", "baz", "qux")
                .map { declaration("Foo.kt", it) }
        }

        @Test
        fun `Deve aceitar a declaração quando o model de tela é estado ou enumeração`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "foo.presentation.models.fields",
                "Foo",
                "data class FooUiState(val a: ImmutableList<Int>)\n" +
                    "sealed interface BarUiState { data object Loading : BarUiState }\n" +
                    "data object BazUiState\nenum class FooField { NAME }",
            )
            plant(dir, "core.presentation.models", "UiEvent", "sealed interface UiEvent")
            plant(dir, "foo.presentation.utils", "Helper", "class Helper(var a: List<Int>)")

            val result = PresentationModelsRule.violations(scopeOf(dir))

            result.shouldBeEmpty()
        }

        @Test
        fun `Deve reportar o model quando ele é mutável ou usa coleção mutável`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "foo.presentation.models",
                "FooUiState",
                "data class FooUiState(var a: Int, val b: ArrayList<Int>, val c: List<Int>, " +
                    "val d: Map<Int, Set<Int>> = emptyMap()) { " +
                    "val e get() = a.toString().toList() }",
            )

            val result = PresentationModelsRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf("ArrayList", "List", "Map", "Set", "emptyMap", "toList", "var")
                .map { mutable("FooUiState.kt", it) }
        }

        @Test
        fun `Deve reportar o mapper de tela quando ele devolve coleção que não é imutável`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "foo.presentation.mappers",
                "ReadModelToUiState",
                "fun A.toA(): List<A> = TODO()\n" +
                    "fun B.toB(): ImmutableList<B> = TODO()\n" +
                    "fun C.toC(a: List<C>): C = TODO()\n" +
                    "private fun D.toD(): List<D> = TODO()",
            )

            val result = PresentationModelsRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(
                "ReadModelToUiState.kt: o mapper `toA` deve devolver coleção de " +
                    "`kotlinx.collections.immutable`, não `List<A>`",
            )
        }

        @Test
        fun `Deve reportar o endereço de arquivo quando o model não o guarda como texto`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "foo.presentation.models",
                "FooUiState",
                "import android.net.Uri\ndata class FooUiState(val uri: Uri)",
            )
            plant(
                dir,
                "foo.application.models.dtos",
                "FooReadModel",
                "data class FooReadModel(val uri: android.net.Uri)",
            )

            val result = PresentationModelsRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(uri("FooReadModel.kt"), uri("FooUiState.kt"))
        }

        @Test
        fun `Deve reportar o model de tela quando ele conhece o modelo de leitura ou a infra`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "settings.models",
                "FooUiState",
                "import com.fstengineering.leasilycrm.core.application.models.Settings\n" +
                    "import com.fstengineering.leasilycrm.core.infra.Orm\n" +
                    "data class FooUiState(val a: Int) {\n" +
                    "    companion object { fun from(model: BarReadModel) = FooUiState(1) }\n}",
            )

            val result = PresentationModelsRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(
                "BarReadModel",
                "com.fstengineering.leasilycrm.core.application.models.Settings",
                "com.fstengineering.leasilycrm.core.infra.Orm",
            ).map {
                "FooUiState.kt: o model de tela não deve conhecer `$it`; transforme em " +
                    "`presentation/mappers`"
            }
        }

        @Test
        fun `Deve reportar o model quando ele usa outra coleção instável`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "foo.presentation.models",
                "FooUiState",
                "import com.fstengineering.leasilycrm.core.infra.*\n" +
                    "data class FooUiState(val a: IntArray, val b: kotlin.collections.List<Int>) {\n" +
                    "    val c get() = buildList { add(arrayOf(1)) }\n" +
                    "}\n",
            )

            val result = PresentationModelsRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(
                "FooUiState.kt: o model de tela não deve conhecer " +
                    "`com.fstengineering.leasilycrm.core.infra.*`; transforme em " +
                    "`presentation/mappers`",
            ) + listOf("IntArray", "List", "arrayOf", "buildList")
                .map { mutable("FooUiState.kt", it) }
        }

        @Test
        fun `Deve reportar o mapper de tela quando ele não declara o tipo de retorno`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "foo.presentation.mappers",
                "ReadModelToUiState",
                "fun A.toA() = listOf(this)\n" +
                    "fun B.toB() = BUiState()\n" +
                    "fun C.toC(): CUiState = CUiState()\n" +
                    "private fun D.toD() = DUiState()\n",
            )

            val result = PresentationModelsRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf("toA", "toB").map {
                "ReadModelToUiState.kt: o mapper `$it` deve declarar o tipo de retorno"
            }
        }

        @Test
        fun `Deve reportar o mapper quando ele é propriedade ou está em módulo sem camadas`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "foo.presentation.mappers",
                "ReadModelToUiState",
                "val A.toA get() = listOf(this)\n" +
                    "private val b = 1\n",
            )
            plant(dir, "settings.mappers", "SettingsToUiState", "fun C.toC() = CUiState()")

            val result = PresentationModelsRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(
                "ReadModelToUiState.kt: o mapper `toA` deve ser função, não propriedade",
                "SettingsToUiState.kt: o mapper `toC` deve declarar o tipo de retorno",
            )
        }

        @Test
        fun `Deve reportar o mapper de tela quando ele devolve outra coleção instável`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "foo.presentation.mappers",
                "ReadModelToUiState",
                "fun A.toA(): Array<A> = TODO()\n" +
                    "fun B.toB(): Sequence<B> = TODO()\n" +
                    "fun C.toC(): kotlin.collections.List<C> = TODO()\n",
            )

            val result = PresentationModelsRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(
                "toA" to "Array<A>",
                "toB" to "Sequence<B>",
                "toC" to "kotlin.collections.List<C>",
            ).map { (mapper, type) ->
                "ReadModelToUiState.kt: o mapper `$mapper` deve devolver coleção de `kotlinx.collections.immutable`, não `$type`"
            }
        }
    }

    private fun scopeOf(dir: File) = Konsist.scopeFromExternalDirectory(dir.absolutePath)

    private fun plant(dir: File, pkg: String, name: String, content: String) {
        val full = "com.fstengineering.leasilycrm.$pkg"
        File(dir, "src/main/java/${full.replace('.', '/')}/$name.kt")
            .also { it.parentFile.mkdirs() }
            .writeText("package $full\n\n$content\n")
    }

    private fun declaration(file: String, name: String) =
        "$file: `presentation/models` não deve declarar `$name`; só `data class`, " +
            "`sealed interface` ou `data object` terminados em `UiState`, e `enum class`"

    private fun mutable(file: String, api: String) =
        "$file: o model de tela não deve usar `$api`; use `val` e coleção de " +
            "`kotlinx.collections.immutable`"

    private fun uri(file: String) =
        "$file: o model não deve usar `android.net`; guarde o endereço como `String`"
}
