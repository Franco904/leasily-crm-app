package com.fstengineering.leasilycrm.rules.presentation

import com.lemonappdev.konsist.api.Konsist
import org.amshove.kluent.shouldBeEmpty
import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class ThemeTokenRuleTest {
    @Nested
    @DisplayName("violations")
    inner class ViolationsTests {
        @Test
        fun `Deve reportar o estilo de texto quando a UI o constrói fora do tema`(
            @TempDir dir: File,
        ) {
            plant(dir, "foo.presentation", "Foo", "val a = TextStyle(color = c)\n")

            val result = ThemeTokenRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(
                "Foo.kt:3: `TextStyle(` não deve ser criado fora do tema: use " +
                    "`MaterialTheme.typography.<token>`, com `.copy(...)` se precisar",
            )
        }

        @Test
        fun `Deve aceitar o estilo quando a UI usa token do tema ou o estilo fica no tema`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "foo.presentation",
                "Foo",
                "val a = MaterialTheme.typography.titleMedium.copy(color = c)\n" +
                    "val b = \"TextStyle(\" // TextStyle(\n",
            )
            plant(dir, "core.presentation.theme", "Bar", "val a = TextStyle(color = c)\n")

            val result = ThemeTokenRule.violations(scopeOf(dir))

            result.shouldBeEmpty()
        }
    }

    private fun scopeOf(dir: File) = Konsist.scopeFromExternalDirectory(dir.absolutePath)

    private fun plant(dir: File, subpackage: String, name: String, content: String) {
        val full = "com.fstengineering.leasilycrm.$subpackage"
        File(dir, "src/main/java/${full.replace('.', '/')}/$name.kt")
            .also { it.parentFile.mkdirs() }
            .writeText("package $full\n\n$content\n")
    }
}
