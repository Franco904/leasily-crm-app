package com.fstengineering.leasilycrm.rules.r0010InterfaceDesignGuideline

import com.lemonappdev.konsist.api.Konsist
import org.amshove.kluent.shouldBeEmpty
import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class InterfaceRuleTest {
    @Nested
    @DisplayName("violations")
    inner class ViolationsTests {
        @Test
        fun `Deve reportar a interface quando ela tem menos de 2 implementações`(
            @TempDir dir: File,
        ) {
            plant(dir, "main", "foo/infra/Alone", "interface Alone { fun a() }")
            plant(dir, "main", "foo/infra/AloneImplementation", "class AloneThing : Alone")
            plant(dir, "main", "foo/infra/Unused", "interface Unused")

            val result = InterfaceRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(
                "`Alone` é interface com 1 implementação(ões) e deve ter 2 ou mais; senão, " +
                    "deve ser classe concreta",
                "`Unused` é interface com 0 implementação(ões) e deve ter 2 ou mais; senão, " +
                    "deve ser classe concreta",
            )
        }

        @Test
        fun `Deve aceitar a interface quando ela tem 2 implementações em qualquer source set`(
            @TempDir dir: File,
        ) {
            plant(dir, "main", "foo/infra/Storage", "interface Storage<T> { fun a() }")
            plant(dir, "main", "foo/infra/PlainStorage", "class PlainStorage : Storage<String>")
            plant(dir, "androidTest", "foo/infra/FakeStorage", "object FakeStorage : Storage<Int>")

            plant(dir, "main", "foo/infra/Clock", "interface Clock")
            plant(dir, "main", "foo/infra/SystemClock", "class SystemClock : Clock")
            plant(dir, "main", "foo/infra/Use", "val fake = object : Clock {}")

            val result = InterfaceRule.violations(scopeOf(dir))

            result.shouldBeEmpty()
        }

        @Test
        fun `Deve aceitar a interface quando ela é sealed ou Dao`(
            @TempDir dir: File,
        ) {
            plant(dir, "main", "foo/infra/Event", "sealed interface Event")
            plant(dir, "main", "foo/infra/FooDao", "@Dao\ninterface FooDao")

            val result = InterfaceRule.violations(scopeOf(dir))

            result.shouldBeEmpty()
        }

        @Test
        fun `Deve reportar o nome quando a declaração termina em Impl`(
            @TempDir dir: File,
        ) {
            plant(dir, "main", "foo/infra/FooImpl", "class FooImpl")
            plant(dir, "main", "foo/infra/BarImpl", "object BarImpl")

            val result = InterfaceRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(
                "`BarImpl` não deve terminar em `Impl`",
                "`FooImpl` não deve terminar em `Impl`",
            )
        }
    }

    private fun scopeOf(dir: File) = Konsist.scopeFromExternalDirectory(dir.absolutePath)

    private fun plant(dir: File, sourceSet: String, path: String, content: String) {
        val pkg = "com.fstengineering.leasilycrm." + path.substringBeforeLast('/').replace('/', '.')
        File(dir, "src/$sourceSet/$path.kt")
            .also { it.parentFile.mkdirs() }
            .writeText("package $pkg\n\n$content\n")
    }
}
