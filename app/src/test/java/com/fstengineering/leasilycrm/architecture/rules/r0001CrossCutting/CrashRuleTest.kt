package com.fstengineering.leasilycrm.architecture.rules.r0001CrossCutting

import com.lemonappdev.konsist.api.Konsist
import org.amshove.kluent.shouldBeEmpty
import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class CrashRuleTest {
    @Nested
    @DisplayName("violations")
    inner class ViolationsTests {
        @Test
        fun `Deve reportar o operador quando qualquer código afirma que não há nulo`(
            @TempDir dir: File,
        ) {
            plant(dir, "main", "foo/infra/Foo", "fun a(x: Int?) = x!!")
            plant(dir, "test", "foo/domain/Bar", "fun b(x: Int?) = x!!.inc()")
            plant(dir, "androidTest", "foo/presentation/Baz", "val c = d.single()!!")

            val result = CrashRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(
                notNullViolation("Bar"),
                notNullViolation("Baz"),
                notNullViolation("Foo"),
            )
        }

        @Test
        fun `Deve reportar a API quando o código quebra fora da infra`(@TempDir dir: File) {
            plant(
                dir,
                "main",
                "foo/domain/Foo",
                "fun a(x: Int?) { requireNotNull(x); require (x > 0) { }; check(true) }",
            )
            plant(
                dir,
                "main",
                "foo/presentation/Bar",
                "fun b(): Nothing = throw error(\"x\")\n" +
                    "fun c(x: Int?) = checkNotNull<Int>(x)\n" +
                    "fun d(): Nothing = TODO()",
            )
            plant(
                dir,
                "test",
                "foo/application/Baz",
                "fun e(x: List<Int?>) = x.map(::requireNotNull)\n" +
                    "fun f() = kotlin.check(true)",
            )

            val result = CrashRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(
                crashViolation("Bar", "TODO"),
                crashViolation("Bar", "checkNotNull"),
                crashViolation("Bar", "error"),
                crashViolation("Bar", "throw"),
                crashViolation("Baz", "check"),
                crashViolation("Baz", "requireNotNull"),
                crashViolation("Foo", "check"),
                crashViolation("Foo", "requireNotNull"),
                crashViolation("Foo", "require"),
            )
        }

        @Test
        fun `Deve reportar o uso quando ele fica na expressão de um texto`(@TempDir dir: File) {
            plant(
                dir,
                "main",
                "foo/presentation/Foo",
                "fun a(x: Int?) = \"a ${'$'}{x!!} b\"\n" +
                    "fun b(x: Int?) = \"c ${'$'}{x.let { requireNotNull(it) }}\"",
            )

            val result = CrashRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(
                notNullViolation("Foo"),
                crashViolation("Foo", "requireNotNull"),
            )
        }

        @Test
        fun `Deve reportar o uso quando a expressão interpolada tem um texto`(@TempDir dir: File) {
            plant(dir, "main", "foo/domain/Bar", "val a = \"${'$'}{m[\"k\"]!!}\"")
            plant(
                dir,
                "main",
                "foo/domain/Baz",
                "val a = \"${'$'}{x.joinToString(\", \") { it }!!}\"",
            )
            plant(
                dir,
                "main",
                "foo/domain/Foo",
                "val a = \"${'$'}{f('}') ?: error(\"y\")}\"\n" +
                    "val b = \"\"\"c ${'$'}{x ?: \"${'$'}{requireNotNull(y)}\"} d\"\"\"",
            )

            val result = CrashRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(
                notNullViolation("Bar"),
                notNullViolation("Baz"),
                crashViolation("Foo", "error"),
                crashViolation("Foo", "requireNotNull"),
            )
        }

        @Test
        fun `Deve reportar a API quando ela é importada de kotlin`(@TempDir dir: File) {
            plant(
                dir,
                "main",
                "foo/domain/Foo",
                "import kotlin.requireNotNull as ensure\nimport kotlin.error\n" +
                    "val a = ensure(x)\nval b = xs.map(kotlin::checkNotNull)",
            )

            val result = CrashRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(
                crashViolation("Foo", "checkNotNull"),
                crashViolation("Foo", "error"),
                crashViolation("Foo", "requireNotNull"),
            )
        }

        @Test
        fun `Deve reportar o uso quando o arquivo fica no source set de um flavor`(
            @TempDir dir: File,
        ) {
            plant(dir, "dev", "foo/presentation/Foo", "val a = x!!")

            val result = CrashRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(notNullViolation("Foo"))
        }

        @Test
        fun `Deve reportar a API quando o pacote infra está dentro de outra camada`(
            @TempDir dir: File,
        ) {
            plant(dir, "main", "foo/presentation/infra/Foo", "val a: Nothing = throw e")

            val result = CrashRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(crashViolation("Foo", "throw"))
        }

        @Test
        fun `Deve aceitar a API quando o crash fica na infra`(@TempDir dir: File) {
            plant(dir, "main", "foo/infra/mappers/Foo", "fun a(x: Int?) = requireNotNull(x)")
            plant(dir, "test", "core/infra/utils/Bar", "fun b(): Nothing = throw Exception()")

            val result = CrashRule.violations(scopeOf(dir))

            result.shouldBeEmpty()
        }

        @Test
        fun `Deve aceitar o nome quando ele não é a API de crash`(@TempDir dir: File) {
            plant(
                dir,
                "main",
                "foo/presentation/Foo",
                "// throw x!!\nfun a() = log.error(\"require(x) ou y!!\")\n" +
                    "suspend fun check(): Boolean = policy.check(1)\n" +
                    "@Throws(Exception::class) fun `deve usar throw`(error: Int) = error != 1\n" +
                    "val b = state::error\nval c = if (check < 3) 1 else 2\n" +
                    "val d = \"\\${'$'}{x!!} ${'$'}{\"y!!\"}\"\n" +
                    "/* /* a */ x!! */ val e = '\"'",
            )

            val result = CrashRule.violations(scopeOf(dir))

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

    private fun notNullViolation(file: String) =
        "$file.kt: o nulo deve ser tratado, sem `!!`"

    private fun crashViolation(file: String, api: String) =
        "$file.kt: só `infra/` deve lançar crash, sem `$api`"
}
