package com.fstengineering.leasilycrm.architecture.rules.r0002CommonTestGuideline

import com.lemonappdev.konsist.api.Konsist
import org.amshove.kluent.shouldBeEmpty
import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class TestMocksRuleTest {
    @Nested
    @DisplayName("violations")
    inner class ViolationsTests {
        @Test
        fun `Deve reportar o mock quando o tipo do projeto não é parâmetro do alvo`(
            @TempDir dir: File,
        ) {
            plantSut(dir)
            plant(
                dir,
                "test",
                "FooTest",
                "import $ROOT.bar.Entity\n" +
                    "class FooTest {\n" +
                    "    private val a: Entity = mockk()\n" +
                    "    private val b = mockk<Local>(relaxed = true)\n" +
                    "    @MockK\n" +
                    "    private lateinit var c: Other\n" +
                    "}\n",
            )

            val result = TestMocksRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf("Entity", "Local", "Other").map {
                "FooTest.kt: `$it` não deve ser mockado: o teste só substitui o que o alvo " +
                    "recebe no construtor"
            }
        }

        @Test
        fun `Deve reportar o mock quando o tipo não está escrito`(
            @TempDir dir: File,
        ) {
            plantSut(dir)
            plant(
                dir,
                "test",
                "FooTest",
                "class FooTest {\n" +
                    "    private val sut = Foo(dependency = mockk())\n" +
                    "}\n",
            )

            val result = TestMocksRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(
                "FooTest.kt: o `mockk` deve declarar o tipo, em `mockk<T>()` ou na propriedade",
            )
        }

        @Test
        fun `Deve reportar o mock quando o tipo se esconde em apelido, genérico ou classe aninhada`(
            @TempDir dir: File,
        ) {
            plant(dir, "main", "Foo", "class Foo { data class Event(val a: Local) }\nclass Local<T>\n")
            plant(
                dir,
                "test",
                "FooTest",
                "import $ROOT.foo.Local as External\n" +
                    "class FooTest {\n" +
                    "    private val a: Local<() -> Unit> = mockk()\n" +
                    "    private val b = mockk<External>()\n" +
                    "    private val c = mockkClass(Local::class)\n" +
                    "}\n",
            )

            val result = TestMocksRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(
                "FooTest.kt: `External` não deve ser mockado: o teste só substitui o que o alvo " +
                    "recebe no construtor",
                "FooTest.kt: `Local` não deve ser mockado: o teste só substitui o que o alvo " +
                    "recebe no construtor",
                "FooTest.kt: o `mockk` deve declarar o tipo, em `mockk<T>()` ou na propriedade",
            )
        }

        @Test
        fun `Deve aceitar o mock quando ele é fronteira do alvo ou externo ao projeto`(
            @TempDir dir: File,
        ) {
            plantSut(dir)
            plant(
                dir,
                "test",
                "FooTest",
                "import android.content.Context\n" +
                    "class FooTest {\n" +
                    "    private val a: Dependency = mockk(relaxUnitFun = true)\n" +
                    "    private val b: Callback<Int> =\n" +
                    "        mockk()\n" +
                    "    private val c = mockk<Context>()\n" +
                    "    private val d: suspend () -> Unit = mockk()\n" +
                    "    private val e: Argument = mockk()\n" +
                    "    private lateinit var f: Dependency\n" +
                    "    fun setUp() { f = mockk() }\n" +
                    "    // mockk<Local>()\n" +
                    "}\n",
            )

            val result = TestMocksRule.violations(scopeOf(dir))

            result.shouldBeEmpty()
        }
    }

    private fun scopeOf(dir: File) = Konsist.scopeFromExternalDirectory(dir.absolutePath)

    private fun plantSut(dir: File) = plant(
        dir,
        "main",
        "Foo",
        "class Foo(private val dependency: Dependency, private val callback: Callback<Int>?)\n" +
            "fun helper(argument: Argument) { }\n" +
            "class Dependency\n" +
            "interface Callback<T>\n" +
            "class Argument\n" +
            "class Local\n" +
            "object Other\n",
    )

    private fun plant(dir: File, sourceSet: String, name: String, content: String) {
        val full = "$ROOT.foo"
        File(dir, "src/$sourceSet/java/${full.replace('.', '/')}/$name.kt")
            .also { it.parentFile.mkdirs() }
            .writeText("package $full\n\n$content\n")
    }

    private companion object {
        const val ROOT = "com.fstengineering.leasilycrm"
    }
}
