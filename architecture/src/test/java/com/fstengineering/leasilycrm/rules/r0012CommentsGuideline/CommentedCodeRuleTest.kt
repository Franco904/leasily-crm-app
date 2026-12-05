package com.fstengineering.leasilycrm.rules.r0012CommentsGuideline

import org.amshove.kluent.shouldBeEmpty
import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class CommentedCodeRuleTest {
    @Nested
    @DisplayName("violations")
    inner class ViolationsTests {
        @Test
        fun `Deve reportar cada linha quando o comentário tem forma de código`() {
            val source = listOf(
                "// val period = estadia.period",
                "// private var count: Int",
                "// val (a, b) = pair",
                "// val state by viewModel.state",
                "// private suspend fun <T> List<T>.save(item: T) {",
                "// if (hasOverbooking) {",
                "// } else if (a) {",
                "// for (item in items) {",
                "// while (a) b()",
                "// when {",
                "// return",
                "// return@forEach",
                "// return AppResult.Error(error)",
                "// import java.util.UUID",
                "// import a.b.* ",
                "// @Composable",
                "// @get:Rule(order = 1)",
                "// }",
                "// })",
            ).joinToString(separator = "\n")

            val result = CommentedCodeRule.violations(files = mapOf("Foo.kt" to source))

            result shouldBeEqualTo (1..19).map { violation(line = it) }
        }

        @Test
        fun `Deve reportar a linha quando o código tem modificador, genérico ou expressão`() {
            val source = listOf(
                "// open fun save(item: Item) {",
                "// private inline fun save() {",
                "// override open val a: Int",
                "// fun <T : Comparable<T>> sort(a: T)",
                "// fun Map<String, Int>.total() = 0",
                "// val List<String>.second: String",
                "// return !isValid",
                "// return a?.b",
                "// return \"abc\"",
                "// return listOf<Int>()",
                "// @Test fun a() {",
                "// @androidx.room.Transaction",
            ).joinToString(separator = "\n")

            val result = CommentedCodeRule.violations(files = mapOf("Foo.kt" to source))

            result shouldBeEqualTo (1..12).map { violation(line = it) }
        }

        @Test
        fun `Deve reportar a linha do bloco quando ele guarda código`() {
            val source = "fun a() {\n    /*\n     * explica\n     * val b = 1\n     */\n}"

            val result = CommentedCodeRule.violations(files = mapOf("Foo.kt" to source))

            result shouldBeEqualTo listOf(violation(line = 4))
        }

        @Test
        fun `Deve aceitar o comentário quando ele é prosa que cita palavra do Kotlin`() {
            val source = listOf(
                "// import que permitiria ler o relógio por outro nome",
                "// val é imutável; fun interface tem um método",
                "// if sem chaves, for sem índice",
                "// return antecipado evita o aninhamento",
                "// @Transaction garante a atomicidade",
                "// (a) primeiro caso; chave `}` no meio",
                "/** val exemplo = 1 */",
                "val a = \"// val b = 1\"",
            ).joinToString(separator = "\n")

            val result = CommentedCodeRule.violations(files = mapOf("Foo.kt" to source))

            result.shouldBeEmpty()
        }
    }

    private fun violation(line: Int) = "Foo.kt:$line: o código comentado deve ser removido"
}
