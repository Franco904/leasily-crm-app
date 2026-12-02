package com.fstengineering.leasilycrm.architecture.rules.r0011ErrorHandlingGuideline

import com.lemonappdev.konsist.api.Konsist
import org.amshove.kluent.shouldBeEmpty
import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class DebugLogRuleTest {
    @Nested
    @DisplayName("violations")
    inner class ViolationsTests {
        @Test
        fun `Deve reportar o log quando pode rodar fora do debug`(@TempDir dir: File) {
            plant(dir, "main", "Foo", """fun a() { Log.e("t", "m"); Log.e("t", "n") }""")
            plant(
                dir,
                "main",
                "Bar",
                """fun a() { if (!BuildConfig.DEBUG) return; Log.d("t", "m") }""",
            )
            plant(
                dir,
                "main",
                "Baz",
                """
                |fun a() {
                |    if (BuildConfig.DEBUG) {
                |        b()
                |    } else {
                |        android.util.Log.w("t", "m")
                |    }
                |}
                """.trimMargin(),
            )
            plant(
                dir,
                "main",
                "Qux",
                """
                |fun a() {
                |    if (BuildConfig.DEBUG) b()
                |    Log.i("t", "m")
                |}
                """.trimMargin(),
            )
            plant(
                dir,
                "main",
                "Quux",
                """fun a() { if (BuildConfig.DEBUG || b) Log.v("t", "m") }""",
            )
            plant(dir, "main", "Corge", "import android.util.Log as Logger")
            plant(dir, "main", "Grault", "import android.util.Log.e")
            plant(dir, "main", "Garply", "val a = b.map(Log::d)")
            plant(
                dir,
                "main",
                "Waldo",
                "fun a(e: Throwable) { if (BuildConfig.DEBUG) e.printStackTrace() }",
            )
            plant(dir, "main", "Fred", """fun a() { println("m"); print("m") }""")
            plant(dir, "main", "Plugh", """fun a() = System.out.write(1)""")

            plant(dir, "main", "Xyzzy", "fun a() = b.forEach(::println)")
            plant(dir, "main", "Thud", "import kotlin.io.println as show")
            plant(dir, "main", "Nope", "fun a() = kotlin.io.print(b)")
            plant(dir, "main", "Wibble", "import android.util.Log.*")
            plant(dir, "main", "Wobble", "typealias Logger = android.util.Log")

            val result = DebugLogRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(
                violation("Bar", "Log.d"),
                violation("Baz", "Log.w"),
                violation("Corge", "import android.util.Log as"),
                violation("Foo", "Log.e"),
                violation("Fred", "print"),
                violation("Fred", "println"),
                violation("Garply", "Log::d"),
                violation("Grault", "import android.util.Log.e"),
                violation("Nope", "kotlin.io.print"),
                violation("Plugh", "System.out"),
                violation("Quux", "Log.v"),
                violation("Qux", "Log.i"),
                violation("Thud", "kotlin.io.println"),
                violation("Waldo", "printStackTrace"),
                violation("Wibble", "import android.util.Log.*"),
                violation("Wobble", "typealias Logger = android.util.Log"),
                violation("Xyzzy", "::println"),
            )
        }

        @Test
        fun `Deve aceitar o log quando só roda em debug`(@TempDir dir: File) {
            plant(
                dir,
                "main",
                "Foo",
                """
                |import android.util.Log
                |
                |// Log.e("t", "m")
                |val a = "println()"
                |fun b() {
                |    if (BuildConfig.DEBUG) Log.e("t", "m")
                |    if (BuildConfig.DEBUG)
                |        android.util.Log.d("t", "m")
                |    if (BuildConfig.DEBUG) {
                |        items.forEach { Log.i("t", it) }
                |    }
                |    if (com.fstengineering.leasilycrm.BuildConfig.DEBUG) Log.w("t", "m")
                |    sheet.print()
                |    list.map(sheet::print)
                |    ExceptionLogger.log(error)
                |}
                """.trimMargin(),
            )
            plant(dir, "test", "Bar", """fun a() = println("m")""")

            val result = DebugLogRule.violations(scopeOf(dir))

            result.shouldBeEmpty()
        }
    }

    private fun scopeOf(dir: File) = Konsist.scopeFromExternalDirectory(dir.absolutePath)

    private fun plant(dir: File, sourceSet: String, name: String, content: String) {
        File(dir, "src/$sourceSet/foo/$name.kt")
            .also { it.parentFile.mkdirs() }
            .writeText("package com.fstengineering.leasilycrm.foo\n\n$content\n")
    }

    private fun violation(file: String, api: String) =
        "$file.kt: o log só deve rodar em debug, sem `$api`"
}
