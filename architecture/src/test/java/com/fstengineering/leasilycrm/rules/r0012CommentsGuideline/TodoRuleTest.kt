package com.fstengineering.leasilycrm.rules.r0012CommentsGuideline

import org.amshove.kluent.shouldBeEmpty
import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class TodoRuleTest {
    @Nested
    @DisplayName("violations")
    inner class ViolationsTests {
        @Test
        fun `Deve reportar a linha quando o comentário de qualquer arquivo registra TODO`() {
            val kotlin = """
                // TODO: tratar o erro
                val a = 1 /* FIXME */

                /**
                 * HACK do emulador.
                 */
                val b = 2
            """.trimIndent()

            val result = TodoRule.violations(
                files = mapOf("b/Foo.kt" to kotlin, "a/ci.yml" to "on: push # XXX revisar"),
            )

            result shouldBeEqualTo listOf(
                commentViolation(path = "a/ci.yml", line = 1),
                commentViolation(path = "b/Foo.kt", line = 1),
                commentViolation(path = "b/Foo.kt", line = 2),
                commentViolation(path = "b/Foo.kt", line = 5),
            )
        }

        @Test
        fun `Deve aceitar o comentário quando o marcador é nome entre crases ou parte de palavra`() {
            val source = """
                /** `TODO` e `TODO()` crasham o app. */
                // todo Imóvel tem Proprietário; MÉTODO, METODO e XXXL não são marcadores
                val a = "TODO: texto"
            """.trimIndent()

            val result = TodoRule.violations(files = mapOf("Foo.kt" to source))

            result.shouldBeEmpty()
        }

        @Test
        fun `Deve reportar o comentário quando ele está em recurso ou arquivo de configuração`() {
            val files = mapOf(
                "a/AndroidManifest.xml" to
                    "<a>\n<!-- TODO: x -->\n<b c=\"TODO\"/><![CDATA[<!-- TODO -->]]></a>",
                "b/gradle.properties" to "# TODO\n! FIXME\nkey=#XXX",
                "c/libs.versions.toml" to
                    "a = \"# TODO\" # HACK\nb = \"\"\"\n\"# TODO\n\"\"\"",
                "d/proguard-rules.pro" to "-keep class a # TODO",
                "e/.gitignore" to "# TODO\n!TODO",
                "f/.editorconfig" to "; TODO\nkey = TODO",
                "g/.git-blame-ignore-revs" to "# TODO",
                "gradlew" to "echo \"# TODO\" # TODO",
                "gradlew.bat" to "@rem TODO\n:: FIXME\necho TODO",
            )

            val result = TodoRule.violations(files)

            result shouldBeEqualTo listOf(
                commentViolation(path = "a/AndroidManifest.xml", line = 2),
                commentViolation(path = "b/gradle.properties", line = 1),
                commentViolation(path = "b/gradle.properties", line = 2),
                commentViolation(path = "c/libs.versions.toml", line = 1),
                commentViolation(path = "d/proguard-rules.pro", line = 1),
                commentViolation(path = "e/.gitignore", line = 1),
                commentViolation(path = "f/.editorconfig", line = 1),
                commentViolation(path = "g/.git-blame-ignore-revs", line = 1),
                commentViolation(path = "gradlew", line = 1),
                commentViolation(path = "gradlew.bat", line = 1),
                commentViolation(path = "gradlew.bat", line = 2),
            )
        }

        @Test
        fun `Deve reportar o arquivo quando o código Kotlin usa a API de TODO`() {
            val result = TodoRule.violations(
                files = mapOf(
                    "a/infra/Foo.kt" to "fun a(): Nothing = TODO()",
                    "b/infra/Bar.kt" to "import kotlin.TODO as Later",
                    "c/Baz.kt" to "val text = \"${'$'}{TODO(\"x\")}\"",
                    "d/Qux.kt" to "fun a(): Nothing = `TODO`()",
                ),
            )

            result shouldBeEqualTo listOf(
                codeViolation(path = "a/infra/Foo.kt"),
                codeViolation(path = "b/infra/Bar.kt"),
                codeViolation(path = "c/Baz.kt"),
                codeViolation(path = "d/Qux.kt"),
            )
        }
    }

    private fun commentViolation(path: String, line: Int) =
        "$path:$line: o comentário não deve registrar TODO"

    private fun codeViolation(path: String) = "$path: o código não deve usar `TODO`"
}
