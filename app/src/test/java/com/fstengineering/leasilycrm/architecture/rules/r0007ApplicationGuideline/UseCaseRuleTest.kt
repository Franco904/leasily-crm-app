package com.fstengineering.leasilycrm.architecture.rules.r0007ApplicationGuideline

import com.lemonappdev.konsist.api.Konsist
import org.amshove.kluent.shouldBeEmpty
import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class UseCaseRuleTest {
    @Nested
    @DisplayName("violations")
    inner class ViolationsTests {
        @Test
        fun `Deve aceitar o caso de uso quando tem um ponto de entrada e o formato da camada`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "WriteFooUseCase",
                """
                class WriteFooUseCase(private val dataSource: FooWriteDataSource) {
                    suspend operator fun invoke(id: Long, name: String?, other: Foo) =
                        save(id)

                    private fun save(id: Long) = dataSource.save(id)
                }
                """,
            )

            val result = UseCaseRule.violations(scopeOf(dir))

            result.shouldBeEmpty()
        }

        @Test
        fun `Deve reportar o caso de uso quando está fora do seu pacote`(@TempDir dir: File) {
            plant(
                dir,
                "ReadFooUseCase",
                "class ReadFooUseCase { operator fun invoke() = Unit }",
                "services",
            )

            val result = UseCaseRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(
                "ReadFooUseCase.kt: `ReadFooUseCase` deve ficar em `application/useCases`",
            )
        }

        @Test
        fun `Deve reportar a declaração quando o pacote de casos de uso guarda outra coisa`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "Foo",
                """
                interface ReadFooUseCase
                object WatchFooUseCase
                class FooMapper
                fun toFoo() = Unit
                val foo = 1
                typealias Bar = Int
                """,
            )

            val result = UseCaseRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(
                "Bar", "FooMapper", "ReadFooUseCase", "WatchFooUseCase", "foo", "toFoo",
            ).map { stranger(it) }
        }

        @Test
        fun `Deve reportar o caso de uso quando a classe não é concreta e sem supertipo`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "ReadFooUseCase",
                "class ReadFooUseCase : Reader { operator fun invoke() = Unit }",
            )
            plant(
                dir,
                "SignFooUseCase",
                "abstract class SignFooUseCase { operator fun invoke() = Unit }",
            )

            val result = UseCaseRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf("ReadFooUseCase", "SignFooUseCase").map {
                "$it.kt: `$it` deve ser classe concreta sem supertipo"
            }
        }

        @Test
        fun `Deve reportar o caso de uso quando não tem exatamente um ponto de entrada público`(
            @TempDir dir: File,
        ) {
            plant(dir, "ReadFooUseCase", "class ReadFooUseCase { private fun load() = Unit }")
            plant(
                dir,
                "SignFooUseCase",
                "class SignFooUseCase { operator fun invoke() = Unit\n" +
                    " fun undo() = Unit }",
            )
            plant(
                dir,
                "UndoFooUseCase",
                "class UndoFooUseCase { operator fun invoke() = Unit\n" +
                    " companion object { fun of() = 1 } }",
            )
            plant(
                dir,
                "WatchFooUseCase",
                "class WatchFooUseCase(val source: Source) { operator fun invoke() = Unit }",
            )

            val result = UseCaseRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(
                "ReadFooUseCase", "SignFooUseCase", "UndoFooUseCase", "WatchFooUseCase",
            ).map {
                "$it.kt: `$it` $SINGLE_INVOKE"
            }
        }

        @Test
        fun `Deve reportar o caso de uso quando é data class ou expõe membro pelo objeto interno`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "ReadFooUseCase",
                "data class ReadFooUseCase(private val a: A) { operator fun invoke() = a }",
            )
            plant(
                dir,
                "SignFooUseCase",
                "class SignFooUseCase { operator fun invoke() = Unit\n" +
                    " companion object { val cache = 1 } }",
            )
            plant(
                dir,
                "UndoFooUseCase",
                "class UndoFooUseCase { operator fun invoke() = Unit\n" +
                    " class Input\n private class Step }",
            )

            val result = UseCaseRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(
                "ReadFooUseCase.kt: `ReadFooUseCase` deve ser classe concreta sem supertipo",
                "SignFooUseCase.kt: `SignFooUseCase` $SINGLE_INVOKE",
                "UndoFooUseCase.kt: `application/useCases` deve declarar só classe `*UseCase`, " +
                    "não `Input`",
            )
        }

        @Test
        fun `Deve reportar a declaração quando fica em subpacote dos casos de uso`(
            @TempDir dir: File,
        ) {
            plant(dir, "Foo", "class FooMapper\nfun toFoo() = Unit", "useCases.helpers")

            val result = UseCaseRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf("FooMapper", "toFoo").map { stranger(it) }
        }

        @Test
        fun `Deve reportar o caso de uso quando o ponto de entrada não é o operador invoke`(
            @TempDir dir: File,
        ) {
            plant(dir, "ReadFooUseCase", "class ReadFooUseCase { fun invoke() = Unit }")
            plant(dir, "SignFooUseCase", "class SignFooUseCase { fun sign() = Unit }")
            plant(dir, "UndoFooUseCase", "class UndoFooUseCase { operator fun get(a: Int) = a }")

            val result = UseCaseRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(
                "ReadFooUseCase", "SignFooUseCase", "UndoFooUseCase",
            ).map {
                "$it.kt: `$it` $SINGLE_INVOKE"
            }
        }

        @Test
        fun `Deve reportar o caso de uso quando o ponto de entrada recebe quatro parâmetros`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "ReadFooUseCase",
                "class ReadFooUseCase {\n" +
                    "    operator fun invoke(a: Long, b: Foo, c: Int, d: Bar) = Unit\n}",
            )

            val result = UseCaseRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(
                "ReadFooUseCase.kt: `invoke` deve receber um único `CommandModel` ou " +
                    "`QueryModel` no lugar de 4 ou mais parâmetros",
            )
        }

        @Test
        fun `Deve reportar o caso de uso quando o model não é o único parâmetro`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "ReadFooUseCase",
                "class ReadFooUseCase { operator fun invoke(a: FooQueryModel?, b: Long) = Unit }",
            )
            plant(
                dir,
                "WriteFooUseCase",
                "class WriteFooUseCase { operator fun invoke(a: FooCommandModel) = Unit }",
            )

            val result = UseCaseRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(
                "ReadFooUseCase.kt: `invoke` deve receber o `CommandModel` ou `QueryModel` " +
                    "como único parâmetro",
            )
        }

        @Test
        fun `Deve reportar o caso de uso quando o verbo está fora do conjunto`(@TempDir dir: File) {
            plant(dir, "GetFooUseCase", "class GetFooUseCase { operator fun invoke() = Unit }")
            plant(
                dir,
                "ReaderFooUseCase",
                "class ReaderFooUseCase { operator fun invoke() = Unit }",
            )

            val result = UseCaseRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf("GetFooUseCase", "ReaderFooUseCase").map {
                "$it.kt: `$it` deve começar por `Read`, `Write`, `Watch`, `Register`, `Undo` " +
                    "ou `Sign`"
            }
        }
    }

    private companion object {
        const val SINGLE_INVOKE =
            "deve ter como única função pública um `operator fun invoke`, sem propriedade pública"
    }

    private fun stranger(name: String) =
        "Foo.kt: `application/useCases` deve declarar só classe `*UseCase`, não `$name`"

    private fun scopeOf(dir: File) = Konsist.scopeFromExternalDirectory(dir.absolutePath)

    private fun plant(dir: File, name: String, content: String, folder: String = "useCases") {
        val pkg = "com.fstengineering.leasilycrm.foo.application.$folder"
        File(dir, "src/main/$name.kt")
            .also { it.parentFile.mkdirs() }
            .writeText("package $pkg\n\n${content.trimIndent()}\n")
    }
}
