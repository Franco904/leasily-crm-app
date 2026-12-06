package com.fstengineering.leasilycrm.rules.r0001CrossCutting

import com.lemonappdev.konsist.api.Konsist
import org.amshove.kluent.shouldBeEmpty
import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class MapperRuleTest {
    @Nested
    @DisplayName("violations")
    inner class ViolationsTests {
        @Test
        fun `Deve reportar a declaração quando o mapper foge do formato`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "main",
                "foo/infra/mappers/Foo",
                """
                |object FooMapper
                |
                |fun build(a: Int) = a
                """.trimMargin(),
            )
            plant(
                dir,
                "main",
                "foo/presentation/Bar",
                """
                |fun Foo.toBarUiState() = Unit
                |
                |private fun Foo.toReadModel() = Unit
                """.trimMargin(),
            )

            plant(
                dir,
                "main",
                "foo/infra/mappers/Qux",
                """
                |class QuxMapper
                |
                |interface QuxMapping
                |
                |typealias QuxConverter = (Int) -> Int
                |
                |val quxConverter: QuxConverter = { it }
                """.trimMargin(),
            )
            plant(
                dir,
                "main",
                "foo/presentation/Baz",
                """
                |fun Foo.toBarCommandModel() = Unit
                |
                |fun Foo.toBarQueryModel() = Unit
                |
                |fun Foo.toBarOrm() = Unit
                |
                |fun List<Foo>.toUiStates() = Unit
                |
                |fun Foo.toUiStateList() = Unit
                """.trimMargin(),
            )

            val result = MapperRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(
                violation("Bar", "`toBarUiState` converte model e deve ficar em `mappers/`"),
                violation("Bar", "`toReadModel` converte model e deve ficar em `mappers/`"),
                violation("Baz", "`toBarCommandModel` converte model e deve ficar em `mappers/`"),
                violation("Baz", "`toBarOrm` converte model e deve ficar em `mappers/`"),
                violation("Baz", "`toBarQueryModel` converte model e deve ficar em `mappers/`"),
                violation("Baz", "`toUiStateList` converte model e deve ficar em `mappers/`"),
                violation("Baz", "`toUiStates` converte model e deve ficar em `mappers/`"),
                violation(
                    "Foo",
                    shape("FooMapper"),
                ),
                violation("Foo", shape("build")),
                violation(
                    "Qux",
                    shape("QuxConverter"),
                ),
                violation(
                    "Qux",
                    shape("QuxMapper"),
                ),
                violation(
                    "Qux",
                    shape("QuxMapping"),
                ),
                violation(
                    "Qux",
                    shape("quxConverter"),
                ),
            )
        }

        @Test
        fun `Deve reportar o nome quando o mapper não se chama pelo tipo do retorno`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "main",
                "foo/infra/mappers/Foo",
                """
                |fun Foo.toLocalDataModel(): FooOrm = FooOrm()
                |
                |fun List<Foo>.toIntervals(): ImmutableList<FooInterval> = persistentListOf()
                """.trimMargin(),
            )

            val result = MapperRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(
                violation("Foo", "`toIntervals` deve se chamar `toFooInterval`"),
                violation("Foo", "`toLocalDataModel` deve se chamar `toFooOrm`"),
            )
        }

        @Test
        fun `Deve aceitar o nome quando o mapper segue o tipo do retorno ou o sufixo do model`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "main",
                "foo/infra/mappers/Foo",
                """
                |fun Foo.toBar(): Bar = Bar()
                |
                |fun List<Foo>.toBars(): List<Bar> = emptyList()
                |
                |fun Foo.toLoaded(): FooUiState.Loaded = FooUiState.Loaded()
                |
                |fun Foo.toAtendimento(): AppResult<Atendimento> = AppResult.Success(Atendimento())
                |
                |fun Foo.toReadModel(): FooReadModel = FooReadModel()
                |
                |private fun Foo.toAnything(): Bar = Bar()
                """.trimMargin(),
            )

            val result = MapperRule.violations(scopeOf(dir))

            result.shouldBeEmpty()
        }

        @Test
        fun `Deve aceitar o mapper quando é extension function em mappers`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "main",
                "foo/infra/mappers/Foo",
                """
                |fun Foo.toFooOrm() = Unit
                |
                |private fun <T> List<T>.toBar() = Unit
                |
                |private fun build(a: Int) = a
                |
                |private class Builder
                |
                |private object Cache
                |
                |private interface Mapping
                |
                |private typealias Converter = (Int) -> Int
                |
                |private val converter: Converter = { it }
                """.trimMargin(),
            )
            plant(
                dir,
                "main",
                "foo/presentation/Bar",
                """
                |fun Long.toFormattedDate() = Unit
                |
                |class Baz {
                |    fun Foo.toUiState() = Unit
                |}
                """.trimMargin(),
            )
            plant(dir, "test", "foo/presentation/Qux", "fun Foo.toBarUiState() = Unit")

            val result = MapperRule.violations(scopeOf(dir))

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

    private fun shape(name: String) =
        "`$name` não cabe em `mappers/`: o que não é `private` deve ser extension function"

    private fun violation(file: String, reason: String) =
        "$file.kt: $reason"
}
