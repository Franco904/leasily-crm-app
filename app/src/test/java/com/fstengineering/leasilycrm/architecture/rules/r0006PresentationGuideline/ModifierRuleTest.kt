package com.fstengineering.leasilycrm.architecture.rules.r0006PresentationGuideline

import com.lemonappdev.konsist.api.Konsist
import org.amshove.kluent.shouldBeEmpty
import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class ModifierRuleTest {
    @Nested
    @DisplayName("violations")
    inner class ViolationsTests {
        @Test
        fun `Deve reportar o encadeamento quando duas chamadas dividem a linha`(
            @TempDir dir: File,
        ) {
            plant(dir, "Inline", "val a = Modifier.fillMaxWidth().padding(1.dp)\n")
            plant(
                dir,
                "HeadLine",
                "val a = modifier.weight(1f)\n" +
                    "    .padding(1.dp)\n",
            )
            plant(
                dir,
                "Shared",
                "val a = Modifier\n" +
                    "    .fillMaxWidth().padding(1.dp)\n",
            )

            val result = ModifierRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(
                chain("HeadLine.kt", 3),
                chain("Inline.kt", 3),
                chain("Shared.kt", 4),
            )
        }

        @Test
        fun `Deve reportar a vírgula quando ela fecha um encadeamento multilinha`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "Foo",
                "fun a() = Box(\n" +
                    "    modifier = Modifier\n" +
                    "        .padding(1.dp)\n" +
                    "        .clickable { a(1, 2) },\n" +
                    ")\n",
            )

            val result = ModifierRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(
                "Foo.kt:6: o encadeamento multilinha de `Modifier` não deve terminar com vírgula",
            )
        }

        @Test
        fun `Deve reportar o argumento quando modifier não é o último da chamada`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "Foo",
                "fun a() = Box(\n" +
                    "    modifier = Modifier.padding(1.dp),\n" +
                    "    contentAlignment = Alignment.Center,\n" +
                    ")\n",
            )

            val result = ModifierRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(
                "Foo.kt:4: `modifier` deve ser o último argumento da chamada",
            )
        }

        @Test
        fun `Deve aceitar o Modifier quando o encadeamento segue o formato`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "Foo",
                "fun a(modifier: Modifier = Modifier, b: Int = 1) {\n" +
                    "    val modifier = other\n" +
                    "    Box(a = 1, modifier = Modifier.padding(horizontal = 1.dp, vertical = 2.dp),)\n" +
                    "    Box(\n" +
                    "        modifier = modifier\n" +
                    "            .fillMaxWidth()\n" +
                    "            .clickable {\n" +
                    "                onClick(a, b)\n" +
                    "            }\n" +
                    "    ) { }\n" +
                    "    // Modifier.a().b()\n" +
                    "}\n",
            )

            val result = ModifierRule.violations(scopeOf(dir))

            result.shouldBeEmpty()
        }
    }

    private fun scopeOf(dir: File) = Konsist.scopeFromExternalDirectory(dir.absolutePath)

    private fun plant(dir: File, name: String, content: String) {
        val full = "com.fstengineering.leasilycrm.foo.presentation"
        File(dir, "src/main/java/${full.replace('.', '/')}/$name.kt")
            .also { it.parentFile.mkdirs() }
            .writeText("package $full\n\n$content\n")
    }

    private fun chain(file: String, line: Int) =
        "$file:$line: cada chamada do encadeamento de `Modifier` deve ficar na sua linha"
}
