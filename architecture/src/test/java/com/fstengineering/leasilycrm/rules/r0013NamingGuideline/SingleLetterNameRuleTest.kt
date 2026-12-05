package com.fstengineering.leasilycrm.rules.r0013NamingGuideline

import org.amshove.kluent.shouldBeEmpty
import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class SingleLetterNameRuleTest {
    @Nested
    @DisplayName("violations")
    inner class ViolationsTests {
        @Test
        fun `Deve reportar o nome de uma letra quando qualquer declaração o usa`() {
            val source = """
                package a

                import b.C as D

                class F(val g: Int) {
                    fun h(l: List<Int>) {
                        val m = 1
                        l.forEach { n -> Unit }
                        for (o in l) Unit
                        try {
                        } catch (p: Exception) {
                        }
                        val (q, r) = 1 to 2
                    }
                }

                object S

                typealias U = Int

                enum class W { X }
            """.trimIndent()

            val result = SingleLetterNameRule.violations(files = mapOf("Foo.kt" to source))

            val expected = listOf(
                "a" to 1, "D" to 3, "F" to 5, "g" to 5, "h" to 6, "l" to 6, "m" to 7, "n" to 8,
                "o" to 9, "p" to 11, "q" to 13, "r" to 13, "S" to 17, "U" to 19, "W" to 21,
                "X" to 21,
            )

            result shouldBeEqualTo expected.map { (name, line) -> violation(name, "Foo.kt:$line") }
        }

        @Test
        fun `Deve reportar o arquivo quando o nome dele tem uma letra`() {
            val result = SingleLetterNameRule.violations(files = mapOf("a/b/Z.kt" to ""))

            result shouldBeEqualTo listOf(violation(name = "Z", location = "a/b/Z.kt"))
        }

        @Test
        fun `Deve aceitar a letra quando ela é índice, erro, valor ou nome descartado`() {
            val source = """
                fun count(e: Throwable, v: Int) {
                    for (i in 0..v) for (j in 0..i) for (k in 0..j) Unit
                    listOf(1 to 2).forEach { (_, total) -> total }
                    listOf(1).forEach { _ -> it() }
                }
            """.trimIndent()

            val result = SingleLetterNameRule.violations(files = mapOf("Foo.kt" to source))

            result.shouldBeEmpty()
        }

        @Test
        fun `Deve aceitar a letra quando ela é parâmetro de tipo`() {
            val source = """
                class Box<T>(val value: T)

                fun <K, V> Map<K, V>.first(): K = keys.first()
            """.trimIndent()

            val result = SingleLetterNameRule.violations(files = mapOf("Foo.kt" to source))

            result.shouldBeEmpty()
        }

        @Test
        fun `Deve aceitar a letra quando ela é usada sem ser declarada`() {
            val source = """
                import android.R

                fun draw(offset: Offset) {
                    // val x = 1
                    save(offset.x, R.string.title, "val y = 2")
                }
            """.trimIndent()

            val result = SingleLetterNameRule.violations(files = mapOf("Foo.kt" to source))

            result.shouldBeEmpty()
        }

        @Test
        fun `Deve reportar o nome quando ele está num comando solto do script`() {
            val source = """
                for (x in listOf(1)) println(x)
            """.trimIndent()

            val result = SingleLetterNameRule.violations(files = mapOf("app.gradle.kts" to source))

            result shouldBeEqualTo listOf(violation(name = "x", location = "app.gradle.kts:1"))
        }

        @Test
        fun `Deve avaliar só os arquivos Kotlin quando recebe outros tipos`() {
            val result = SingleLetterNameRule.violations(
                files = mapOf("app.gradle.kts" to "val x = 1", "b.py" to "x = 1"),
            )

            result shouldBeEqualTo listOf(violation(name = "x", location = "app.gradle.kts:1"))
        }
    }

    private fun violation(name: String, location: String) =
        "$location: o nome de uma letra `$name` deve ser `i`, `j`, `k`, `e` ou `v`"
}
