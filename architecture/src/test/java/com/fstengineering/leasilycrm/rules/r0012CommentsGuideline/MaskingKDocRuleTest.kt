package com.fstengineering.leasilycrm.rules.r0012CommentsGuideline

import com.lemonappdev.konsist.api.Konsist
import org.amshove.kluent.shouldBeEmpty
import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class MaskingKDocRuleTest {
    @Nested
    @DisplayName("violations")
    inner class ViolationsTests {
        @Test
        fun `Deve reportar a função quando ela é visível, mascara a falha e não tem KDoc`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "main",
                "foo/infra/Foo",
                "fun a() = maskFailure(fallback = 0) { 1 }\n" +
                    "// não é KDoc\n" +
                    "internal fun b() { ExceptionLogger.logMasked(\"x\") }\n" +
                    "class C { fun d() = maskFailure<Int> (0) { 1 } }\n" +
                    "object E { fun f() { fun g() = logMasked(\"y\") } }",
            )

            val result = MaskingKDocRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf("a", "b", "d", "f").map { violation(function = it) }
        }

        @Test
        fun `Deve reportar a propriedade quando o objeto anônimo dela mascara a falha`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "main",
                "foo/infra/Foo",
                "val a = object : Runnable { override fun run() { logMasked(\"x\") } }\n" +
                    "class B { private val c = object { fun d() = maskFailure(0) { 1 } } }\n" +
                    "val e = maskFailure(fallback = 0) { 1 }",
            )

            val result = MaskingKDocRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf("a", "c").map { propertyViolation(property = it) }
        }

        @Test
        fun `Deve aceitar a função quando ela declara a degradação ou não é visível`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "main",
                "foo/infra/Foo",
                "/** `0` quando a leitura falha. */\n" +
                    "fun a() = maskFailure(fallback = 0) { 1 }\n" +
                    "private fun b() = logMasked(\"x\")\n" +
                    "open class C { protected fun d() = logMasked(\"x\") }\n" +
                    "fun e() = \"logMasked(\" // maskFailure(\n" +
                    "fun f() = unmaskFailure(0)\n" +
                    "object G { fun logMasked(message: String) = Unit }",
            )

            val result = MaskingKDocRule.violations(scopeOf(dir))

            result.shouldBeEmpty()
        }

        @Test
        fun `Deve aceitar a função sem KDoc quando ela está num teste`(@TempDir dir: File) {
            plant(dir, "test", "foo/infra/FooTest", "fun a() = maskFailure(fallback = 0) { 1 }")

            val result = MaskingKDocRule.violations(scopeOf(dir))

            result.shouldBeEmpty()
        }
    }

    private fun scopeOf(dir: File) = Konsist.scopeFromExternalDirectory(dir.absolutePath)

    private fun plant(dir: File, sourceSet: String, path: String, content: String) {
        val pkg = "com.fstengineering.leasilycrm." +
            path.substringBeforeLast('/').replace('/', '.')

        File(dir, "src/$sourceSet/$path.kt")
            .also { it.parentFile.mkdirs() }
            .writeText("package $pkg\n\n$content\n")
    }

    private fun violation(function: String) =
        "Foo.kt: a função `$function` mascara a falha e deve declarar a degradação no KDoc"

    private fun propertyViolation(property: String) =
        "Foo.kt: a propriedade `$property` não deve mascarar a falha em objeto anônimo"
}
