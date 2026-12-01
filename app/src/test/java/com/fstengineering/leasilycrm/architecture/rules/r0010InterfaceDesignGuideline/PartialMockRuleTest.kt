package com.fstengineering.leasilycrm.architecture.rules.r0010InterfaceDesignGuideline

import com.lemonappdev.konsist.api.Konsist
import org.amshove.kluent.shouldBeEmpty
import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class PartialMockRuleTest {
    @Nested
    @DisplayName("violations")
    inner class ViolationsTests {
        @Test
        fun `Deve reportar o teste quando usa mock parcial`(@TempDir dir: File) {
            plant(dir, "test", "foo/AaTest", "val a = spyk(Foo())")
            plant(dir, "test", "foo/BbTest", "@SpyK\nlateinit var b: Foo")
            plant(dir, "androidTest", "foo/CcTest", "val c = answers { callOriginal() }")
            plant(
                dir,
                "androidTest",
                "foo/DdTest",
                "import io.mockk.spyk as other\nval d = other()",
            )
            plant(dir, "test", "foo/EeTest", "val e = answers { invocation.originalCall() }")
            plant(dir, "test", "foo/FfTest", "val f = \"valor \${spyk(Foo()).a}\"")

            val result = PartialMockRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(
                partial("AaTest", "spyk"),
                partial("BbTest", "SpyK"),
                partial("CcTest", "callOriginal"),
                partial("DdTest", "spyk"),
                partial("EeTest", "originalCall"),
                partial("FfTest", "spyk"),
            )
        }

        @Test
        fun `Deve aceitar o arquivo quando o teste não usa mock parcial`(@TempDir dir: File) {
            plant(
                dir,
                "test",
                "foo/AaTest",
                """
                val a = mockk<Foo>(relaxUnitFun = true)
                // spyk(a)
                val b = "callOriginal"
                val spykes = 1
                fun `Deve evitar spyk quando testa`() = Unit
                """.trimIndent(),
            )
            plant(dir, "main", "foo/Bar", "fun callOriginal() = Unit")

            val result = PartialMockRule.violations(scopeOf(dir))

            result.shouldBeEmpty()
        }
    }

    private fun partial(file: String, api: String) =
        "$file.kt: teste não deve usar `$api`; use o objeto de verdade ou um `mockk` da fronteira"

    private fun scopeOf(dir: File) = Konsist.scopeFromExternalDirectory(dir.absolutePath)

    private fun plant(dir: File, sourceSet: String, path: String, content: String) {
        val pkg = "com.fstengineering.leasilycrm." + path.substringBeforeLast('/').replace('/', '.')
        File(dir, "src/$sourceSet/$path.kt")
            .also { it.parentFile.mkdirs() }
            .writeText("package $pkg\n\n$content\n")
    }
}
