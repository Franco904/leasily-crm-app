package com.fstengineering.leasilycrm.architecture.rules.r0006PresentationGuideline

import com.lemonappdev.konsist.api.Konsist
import org.amshove.kluent.shouldBeEmpty
import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class ViewModelBaseRuleTest {
    @Nested
    @DisplayName("violations")
    inner class ViolationsTests {
        @Test
        fun `Deve reportar o arquivo quando usa a base presa à aplicação`(@TempDir dir: File) {
            plant(dir, "src/main/Foo.kt", "class Foo(app: Application) : AndroidViewModel(app)")
            plant(dir, "src/test/Bar.kt", "import androidx.lifecycle.AndroidViewModel")

            val result = ViewModelBaseRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(violation("Bar.kt"), violation("Foo.kt"))
        }

        @Test
        fun `Deve aceitar o arquivo quando usa a base independente da aplicação`(@TempDir dir: File) {
            plant(
                dir,
                "src/main/Foo.kt",
                "// AndroidViewModel não existe\n" +
                    "class Foo : ViewModel() { val a = \"AndroidViewModel\" }",
            )

            val result = ViewModelBaseRule.violations(scopeOf(dir))

            result.shouldBeEmpty()
        }
    }

    private fun scopeOf(dir: File) = Konsist.scopeFromExternalDirectory(dir.absolutePath)

    private fun plant(dir: File, path: String, content: String) {
        File(dir, path).also { it.parentFile.mkdirs() }.writeText(content + "\n")
    }

    private fun violation(file: String) =
        "$file: `AndroidViewModel` não deve ser usado; estenda `ViewModel`"
}
