package com.fstengineering.leasilycrm.rules.r0013NamingGuideline

import org.amshove.kluent.shouldBeEmpty
import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class QualifiedNameRuleTest {
    private val imports = "Imports.kt" to """
        import android.os.Bundle
        import coil.compose.AsyncImage
        import java.util.Date
    """.trimIndent()

    @Nested
    @DisplayName("violations")
    inner class ViolationsTests {
        @Test
        fun `Deve reportar o tipo quando o corpo o cita pelo nome qualificado`() {
            val source = $$"""
                @java.lang.Deprecated
                class Foo : java.io.Closeable {
                    val a: java.util.List<java.util.UUID>? = null
                    val b = java.util.UUID.randomUUID()
                    val c = save(java.io.File("a"))
                    val d = "${java.time.LocalDate.MIN}"
                    val e = android.R.string.ok
                    val f = coil.request
                        .ImageRequest.Builder()
                    val g = java.util.UUID::randomUUID
                }
            """.trimIndent()

            val result = QualifiedNameRule.violations(files = mapOf(imports, "Foo.kt" to source))

            result shouldBeEqualTo listOf(
                violation("java.lang.Deprecated", line = 1),
                violation("java.io.Closeable", line = 2),
                violation("java.util.List", line = 3),
                violation("java.util.UUID", line = 3),
                violation("java.util.UUID", line = 4),
                violation("java.io.File", line = 5),
                violation("java.time.LocalDate", line = 6),
                violation("android.R", line = 7),
                violation("coil.request.ImageRequest", line = 8),
                violation("java.util.UUID", line = 10),
            )
        }

        @Test
        fun `Deve reportar o tipo uma vez quando a linha o repete`() {
            val source = "val a = java.util.UUID.fromString(java.util.UUID.randomUUID().toString())"

            val result = QualifiedNameRule.violations(files = mapOf(imports, "Foo.kt" to source))

            result shouldBeEqualTo listOf(violation("java.util.UUID", line = 1))
        }

        @Test
        fun `Deve aceitar a cadeia quando ela parte de um nome declarado no arquivo`() {
            val source = """
                class Foo(val android: Device) {
                    fun a(java: Compiler) {
                        val coil = Spring()
                        java.Companion.run()
                        coil.Default.stretch()
                        android.Settings.open()
                    }

                    fun b(value: java.util.UUID) = value
                }
            """.trimIndent()

            val result = QualifiedNameRule.violations(files = mapOf(imports, "Foo.kt" to source))

            result shouldBeEqualTo listOf(violation("java.util.UUID", line = 9))
        }

        @Test
        fun `Deve avaliar o script quando ele cita o nome qualificado`() {
            val source = "val a = java.util.Properties()"

            val result =
                QualifiedNameRule.violations(files = mapOf(imports, "a.gradle.kts" to source))

            result shouldBeEqualTo listOf(violation("java.util.Properties", 1, path = "a.gradle.kts"))
        }

        @Test
        fun `Deve aceitar o nome quando ele está fora do corpo`() {
            val source = """
                package com.a.B

                import java.util.UUID
                import java.io.File as JavaFile

                /** Usa [java.util.UUID]. */
                // java.util.UUID
                val a = "java.util.UUID"
            """.trimIndent()

            val result = QualifiedNameRule.violations(files = mapOf(imports, "Foo.kt" to source))

            result.shouldBeEmpty()
        }

        @Test
        fun `Deve aceitar a cadeia quando ela não parte de um pacote ou não chega a um tipo`() {
            val source = """
                fun a(state: State) {
                    state.java.Foo
                    Outer.Inner.create()
                    kotlin.run { }
                    java.lang.something()
                    ktor.client.Client()
                }
            """.trimIndent()

            val result = QualifiedNameRule.violations(files = mapOf(imports, "Foo.kt" to source))

            result.shouldBeEmpty()
        }
    }

    private fun violation(name: String, line: Int, path: String = "Foo.kt") =
        "$path:$line: o nome qualificado `$name` deve virar `import`"
}
