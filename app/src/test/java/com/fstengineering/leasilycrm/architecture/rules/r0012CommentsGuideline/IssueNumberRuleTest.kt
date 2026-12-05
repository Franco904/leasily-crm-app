package com.fstengineering.leasilycrm.architecture.rules.r0012CommentsGuideline

import org.amshove.kluent.shouldBeEmpty
import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class IssueNumberRuleTest {
    @Nested
    @DisplayName("violations")
    inner class ViolationsTests {
        @Test
        fun `Deve reportar a linha quando o comentário Kotlin cita número de issue`() {
            val source = """
                // ver #104
                val a = 1 /* https://github.com/org/app/issues/7 */

                /**
                 * Migrado na #12.
                 */
                val b = "${'$'}{c /* #9 */}"
            """.trimIndent()

            val result = IssueNumberRule.violations(
                files = mapOf("b/Foo.kt" to source, "a/build.gradle.kts" to "// #1"),
            )

            result shouldBeEqualTo listOf(
                violation(path = "a/build.gradle.kts", line = 1),
                violation(path = "b/Foo.kt", line = 1),
                violation(path = "b/Foo.kt", line = 2),
                violation(path = "b/Foo.kt", line = 5),
                violation(path = "b/Foo.kt", line = 7),
            )
        }

        @Test
        fun `Deve aceitar o Kotlin quando o número está no código ou o comentário cita outra coisa`() {
            val source = """
                val a = "#104"
                val b = "// issues/7"
                val c = ${"\"\"\""} /* #8 */ ${"\"\"\""}
                // cor #00696B, C# 12, item 13.3 e as issues abertas
            """.trimIndent()

            val result = IssueNumberRule.violations(files = mapOf("Foo.kt" to source))

            result.shouldBeEmpty()
        }

        @Test
        fun `Deve reportar o número quando o cerquilha tem até cinco dígitos`() {
            val source = "// #12345\n// cor #000000 e #123456"

            val result = IssueNumberRule.violations(files = mapOf("Foo.kt" to source))

            result shouldBeEqualTo listOf(violation(path = "Foo.kt", line = 1))
        }

        @Test
        fun `Deve reportar uma vez por linha quando o comentário cita mais de um número`() {
            val result = IssueNumberRule.violations(files = mapOf("Foo.kt" to "/* #1, #2 */ // #3"))

            result shouldBeEqualTo listOf(violation(path = "Foo.kt", line = 1))
        }

        @Test
        fun `Deve reportar o comentário Python quando é de linha ou docstring`() {
            val source = listOf(
                "x = 'a'  # ver #1",
                "def f():",
                "    ${TRIPLE}Ver #2.$TRIPLE",
                "    return [  # #3",
                "    ]",
                "r$TRIPLE",
                "Ver #4.",
                TRIPLE,
            ).joinToString(separator = "\n")

            val result = IssueNumberRule.violations(files = mapOf("a.py" to source))

            result shouldBeEqualTo listOf(1, 3, 4, 7).map { violation(path = "a.py", line = it) }
        }

        @Test
        fun `Deve aceitar o Python quando o número está num texto do código`() {
            val source = listOf(
                "a = '#1'",
                "b = \"# issues/2 \\\" #3\"",
                "c = $TRIPLE",
                "# #4",
                TRIPLE,
                "d = f(",
                "    $TRIPLE#5$TRIPLE,",
                ")",
            ).joinToString(separator = "\n")

            val result = IssueNumberRule.violations(files = mapOf("a.py" to source))

            result.shouldBeEmpty()
        }

        @Test
        fun `Deve reportar o comentário quando o arquivo é shell, hook de git ou Makefile`() {
            val source = "#!/bin/sh\necho a # ver #1\ntrue;# #2"

            val result = IssueNumberRule.violations(
                files = mapOf("a.sh" to source, "scripts/githooks/pre-commit" to source, "Makefile" to source),
            )

            result shouldBeEqualTo listOf("Makefile", "a.sh", "scripts/githooks/pre-commit")
                .flatMap { listOf(violation(path = it, line = 2), violation(path = it, line = 3)) }
        }

        @Test
        fun `Deve aceitar o shell quando o cerquilha não abre comentário`() {
            val source = listOf(
                "echo '#1' \"a \\\" #2\" \\\" b#3",
                "echo \$# \${#4} \\ #5",
                "echo \"",
                "#6\"",
            ).joinToString(separator = "\n")

            val result = IssueNumberRule.violations(files = mapOf("a.sh" to source))

            result.shouldBeEmpty()
        }

        @Test
        fun `Deve reportar o comentário shell quando há apóstrofo num heredoc antes`() {
            val source =
                "cat <<-'FIM' # #1\n\td'agua # #2\n\tFIM\n# ver #3\necho 'x'\ncat <<<y\n# ver #7\ny"

            val result = IssueNumberRule.violations(files = mapOf("a.sh" to source))

            result shouldBeEqualTo listOf(1, 4, 7).map { violation(path = "a.sh", line = it) }
        }

        @Test
        fun `Deve reportar o comentário YAML quando há apóstrofo antes na mesma linha ou em outra`() {
            val source = "# ver #1\nname: d'agua # #2 d'oleo\nrun: |\n  echo 'a\n  # #3\n  b'"

            val result =
                IssueNumberRule.violations(files = mapOf("a.yml" to source, "b.yaml" to "# #4"))

            result shouldBeEqualTo
                listOf(1, 2, 5).map { violation(path = "a.yml", line = it) } + violation(path = "b.yaml", line = 1)
        }

        @Test
        fun `Deve aceitar o YAML quando o número está num texto entre aspas`() {
            val source = "name: 'a # #1'\nenv: [\"# #2\"]\nurl: a#3"

            val result = IssueNumberRule.violations(files = mapOf("a.yml" to source))

            result.shouldBeEmpty()
        }

        @Test
        fun `Deve reportar só o comentário quando o arquivo é SQL`() {
            val source =
                "SELECT '-- #1', \"/* #2 */\"; -- ver #3\n/*\n #4\n*/\nSELECT '-- #5', \"/* #6 */\";"

            val result = IssueNumberRule.violations(files = mapOf("a.sql" to source))

            result shouldBeEqualTo listOf(1, 3).map { violation(path = "a.sql", line = it) }
        }

        @Test
        fun `Deve ignorar o arquivo quando o tipo não é coberto`() {
            val result =
                IssueNumberRule.violations(files = mapOf("README.md" to "# #1", "gradlew" to "# #2"))

            result.shouldBeEmpty()
        }
    }

    private fun violation(path: String, line: Int) =
        "$path:$line: o comentário não deve citar número de issue"

    private companion object {
        const val TRIPLE = "\"\"\""
    }
}
