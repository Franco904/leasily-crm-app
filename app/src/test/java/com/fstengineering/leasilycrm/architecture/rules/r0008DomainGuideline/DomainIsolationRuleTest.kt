package com.fstengineering.leasilycrm.architecture.rules.r0008DomainGuideline

import com.lemonappdev.konsist.api.Konsist
import org.amshove.kluent.shouldBeEmpty
import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class DomainIsolationRuleTest {
    @Nested
    @DisplayName("violations")
    inner class ViolationsTests {
        @Test
        fun `Deve reportar a marca de fora quando o domínio suspende ou é anotado`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "main",
                "foo/domain/services/Foo",
                """
                object Foo { suspend fun a() = Unit }
                """.trimIndent(),
            )
            plant(
                dir,
                "main",
                "foo/domain/entities/Bar",
                """
                @Parcelize
                @androidx.room.Entity
                class Bar(
                    @field:PrimaryKey val id: Long,
                    @ColumnInfo("a") val a: Long,
                )
                @Serializable class Baz
                @Composable fun c() = Unit
                """.trimIndent(),
            )

            val result = DomainIsolationRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(
                marker("Bar", "@ColumnInfo"),
                marker("Bar", "@Composable"),
                marker("Bar", "@Entity"),
                marker("Bar", "@Parcelize"),
                marker("Bar", "@PrimaryKey"),
                marker("Bar", "@Serializable"),
                marker("Foo", "suspend"),
            )
        }

        @Test
        fun `Deve reportar a porta de saída quando o domínio declara repositório ou fonte de dados`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "main",
                "foo/domain/entities/Foo",
                """
                interface FooRepository
                class BarDataSource
                class Baz { object QuxRepository }
                """.trimIndent(),
            )

            val result = DomainIsolationRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(
                "Foo.kt: `domain/` não deve declarar `BarDataSource`; a persistência é de `infra/`",
                "Foo.kt: `domain/` não deve declarar `FooRepository`; a persistência é de `infra/`",
                "Foo.kt: `domain/` não deve declarar `QuxRepository`; a persistência é de `infra/`",
            )
        }

        @Test
        fun `Deve aceitar a declaração quando é pura ou está fora do domínio`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "main",
                "foo/domain/valueObjects/Foo",
                """
                // suspend
                @JvmInline
                value class Foo(val a: String = "@Entity suspend")
                """.trimIndent(),
            )
            plant(
                dir,
                "main",
                "foo/infra/Bar",
                """
                @Entity class Bar
                interface BarRepository { suspend fun a() }
                """.trimIndent(),
            )

            val result = DomainIsolationRule.violations(scopeOf(dir))

            result.shouldBeEmpty()
        }

        @Test
        fun `Deve reportar o nome qualificado quando o domínio usa biblioteca de fora sem import`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "main",
                "foo/domain/services/Foo",
                """
                object Foo {
                    fun a() = java.io.File("a")
                    fun b() = android.util.Log.d("a", "b")
                    fun c() = kotlinx.coroutines.delay(1)
                }
                """.trimIndent(),
            )

            val result = DomainIsolationRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(
                marker("Foo", "android.util.Log.d"),
                marker("Foo", "java.io.File"),
                marker("Foo", "kotlinx.coroutines.delay"),
            )
        }

        @Test
        fun `Deve aceitar o nome qualificado quando é de biblioteca permitida no domínio`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "main",
                "foo/domain/valueObjects/Foo",
                """
                import java.time.LocalDate
                val a = java.time.LocalDate.MIN
                val b = java.math.BigDecimal.ONE
                val c: kotlinx.collections.immutable.ImmutableList<Long>? = null
                """.trimIndent(),
            )

            val result = DomainIsolationRule.violations(scopeOf(dir))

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

    private fun marker(file: String, marker: String) =
        "$file.kt: o `domain/` deve ser puro, sem `$marker`"
}
