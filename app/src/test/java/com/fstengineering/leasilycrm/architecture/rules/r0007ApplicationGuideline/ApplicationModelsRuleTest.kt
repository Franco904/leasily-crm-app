package com.fstengineering.leasilycrm.architecture.rules.r0007ApplicationGuideline

import com.lemonappdev.konsist.api.Konsist
import org.amshove.kluent.shouldBeEmpty
import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class ApplicationModelsRuleTest {
    @Nested
    @DisplayName("violations")
    inner class ViolationsTests {
        @Test
        fun `Deve aceitar o model quando é imutável, mesmo com comportamento`(@TempDir dir: File) {
            plant(
                dir,
                "models",
                """
                data class FooReadModel(val id: Long) {
                    val isNew: Boolean get() = id == 0L
                    val label: String by lazy { id.toString() }
                    fun next(): Long = id + 1
                    class Nested
                    companion object { fun create(): FooReadModel = FooReadModel(0) }
                }
                data class FooCommandModel(val a: A, val b: B, val c: C, val d: L<BarCommandModel>)
                data class BarCommandModel(val a: Long)
                """.trimIndent(),
            )
            plant(dir, "mappers", "fun toFoo() = Unit")

            val result = ApplicationModelsRule.violations(scopeOf(dir))

            result.shouldBeEmpty()
        }

        @Test
        fun `Deve reportar a declaração de topo quando não é classe com sufixo`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "models",
                """
                data class FooArgs(val id: Long)
                interface BarReadModel
                object BazReadModel
                fun toBar(): Unit = Unit
                val qux = 1
                typealias Alias = Int
                """.trimIndent(),
            )

            val result = ApplicationModelsRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(
                "Alias", "BarReadModel", "BazReadModel", "FooArgs", "qux", "toBar",
            ).map {
                "Foo.kt: `application/models` deve declarar no topo só classe `*ReadModel`, " +
                    "`*CommandModel` ou `*QueryModel`, não `$it`"
            }
        }

        @Test
        fun `Deve reportar o model quando é mutável`(@TempDir dir: File) {
            plant(dir, "models", "data class FooReadModel(var id: Long)")

            val result = ApplicationModelsRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(mutability())
        }

        @Test
        fun `Deve reportar o model quando guarda coleção mutável ou array`(@TempDir dir: File) {
            listOf("MutableList<A>", "IntArray", "ArrayList<A>").forEachIndexed { index, type ->
                plant(File(dir, "$index"), "models", "class FooReadModel(val a: $type)")
            }
            plant(File(dir, "3"), "models", "class FooReadModel { val a: List<A> = mutableListOf<A>() }")

            val result = ApplicationModelsRule.violations(scopeOf(dir))

            result shouldBeEqualTo List(4) { mutability() }
        }

        @Test
        fun `Deve reportar o model de entrada quando tem menos de quatro propriedades`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "models",
                """
                data class FooCommandModel(val a: Long, val b: Long, val c: Long)
                data class BarQueryModel(val a: Long, val self: BarQueryModel?)
                data class BazReadModel(val a: Long)
                """.trimIndent(),
            )

            val result = ApplicationModelsRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf("BarQueryModel", "FooCommandModel").map {
                "Foo.kt: `$it` tem menos de 4 propriedades; passe-as como parâmetros do `invoke`"
            }
        }

        @Test
        fun `Deve reportar o model quando devolve ou guarda o lado de erro`(@TempDir dir: File) {
            plant(
                dir,
                "models",
                """
                data class FooReadModel(val failure: BaseError?, val cause: ApplicationError?) {
                    fun parse(): AppResult<Unit> = TODO()
                    fun load(): Result<Unit> = runCatching { }
                }
                data class SignInResultReadModel(val id: Long)
                """.trimIndent(),
            )

            val result = ApplicationModelsRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(
                "AppResult", "ApplicationError", "BaseError", "Result", "runCatching",
            ).map { "Foo.kt: o model de aplicação não deve devolver lado de erro, sem `$it`" }
        }

        @Test
        fun `Deve reportar a função do model quando não declara o tipo de retorno`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "models",
                """
                data class FooReadModel(val id: Long) {
                    fun cliente() = Cliente.parse(id)
                    fun log() { println(id) }
                    companion object { fun create() = FooReadModel(0) }
                }
                """.trimIndent(),
            )

            val result = ApplicationModelsRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf("cliente", "create", "log").map {
                "Foo.kt: a função `$it` do model deve declarar o tipo de retorno"
            }
        }

        @Test
        fun `Deve reportar a propriedade do model quando não declara o tipo`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "models",
                """
                data class FooReadModel(val id: Long) {
                    val cliente get() = Cliente.parse(id)
                    val label by lazy { id.toString() }
                    private val zero = 0
                    fun sum(): Long {
                        val local = id
                        return local
                    }
                    companion object { val empty = FooReadModel(0) }
                }
                """.trimIndent(),
            )

            val result = ApplicationModelsRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf("cliente", "empty", "label", "zero").map {
                "Foo.kt: a propriedade `$it` do model deve declarar o tipo"
            }
        }

        @Test
        fun `Deve reportar o arquivo quando fica em subpacote dos models`(@TempDir dir: File) {
            plant(dir, "models/dtos", "data class FooReadModel(val id: Long)")

            val result = ApplicationModelsRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(
                "Foo.kt: o arquivo deve ficar direto em `application/models`, sem subpacote",
            )
        }
    }

    private fun mutability() =
        "Foo.kt: o model de aplicação deve ser imutável: sem `var`, coleção mutável nem array"

    private fun scopeOf(dir: File) = Konsist.scopeFromExternalDirectory(dir.absolutePath)

    private fun plant(dir: File, folder: String, content: String) {
        val pkg = "com.fstengineering.leasilycrm.foo.application." + folder.replace('/', '.')
        File(dir, "src/main/$folder/Foo.kt")
            .also { it.parentFile.mkdirs() }
            .writeText("package $pkg\n\n$content\n")
    }
}
