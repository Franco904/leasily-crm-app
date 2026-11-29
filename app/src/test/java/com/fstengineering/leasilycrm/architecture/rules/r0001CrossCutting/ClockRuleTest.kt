package com.fstengineering.leasilycrm.architecture.rules.r0001CrossCutting

import com.lemonappdev.konsist.api.Konsist
import org.amshove.kluent.shouldBeEmpty
import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class ClockRuleTest {
    @Nested
    @DisplayName("violations")
    inner class ViolationsTests {
        @Test
        fun `Deve reportar a leitura quando a produção lê o relógio fora dos provedores`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "main",
                "foo/presentation/Foo",
                """
                fun a() = java.time.LocalDate.now()
                fun b() = LocalDateTime :: now
                fun c() = Calendar.getInstance()
                fun d() = System.currentTimeMillis()
                """.trimIndent(),
            )
            plant(
                dir,
                "main",
                "core/domain/valueObjects/Bar",
                """
                import java.util.Date
                import java.util.GregorianCalendar

                fun e() = Date()
                fun f() = GregorianCalendar()
                fun g() = Clock.systemUTC()
                fun h() = "${'$'}{Instant.now()}"
                fun i() = Clock.System.now()
                """.trimIndent(),
            )

            val result = ClockRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(
                violation("Bar", "Clock.System"),
                violation("Bar", "Clock.systemUTC"),
                violation("Bar", "Date()"),
                violation("Bar", "GregorianCalendar()"),
                violation("Bar", "Instant.now"),
                violation("Foo", "Calendar.getInstance"),
                violation("Foo", "LocalDateTime::now"),
                violation("Foo", "System.currentTimeMillis"),
                violation("Foo", "java.time.LocalDate.now"),
            )
        }

        @Test
        fun `Deve reportar o import quando ele permite ler o relógio por outro nome`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "main",
                "foo/infra/Foo",
                """
                import java.time.LocalDate.now
                import java.time.LocalTime as Time
                import java.util.Calendar.getInstance
                """.trimIndent(),
            )

            val result = ClockRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(
                violation("Foo", "import java.time.LocalDate.now"),
                violation("Foo", "import java.time.LocalTime as"),
                violation("Foo", "import java.util.Calendar.getInstance"),
            )
        }

        @Test
        fun `Deve aceitar o relógio quando está no provedor, no teste ou vem do provedor injetado`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "main",
                "core/domain/providers/Foo",
                """
                fun a() = LocalDate.now()
                """.trimIndent(),
            )
            plant(
                dir,
                "test",
                "foo/domain/Bar",
                """
                fun b() = LocalDate.now()
                """.trimIndent(),
            )
            plant(
                dir,
                "main",
                "foo/presentation/Baz",
                """
                // LocalDate.now()
                fun c() = dateProvider.now()
                fun d() = AppDate(date)
                fun e(x: AppDateProvider) = x::now
                fun f() = "Calendar.getInstance()"
                fun g() = AppDate.of(1, 2, 3).toDate()
                import java.time.LocalDate
                """.trimIndent(),
            )

            val result = ClockRule.violations(scopeOf(dir))

            result.shouldBeEmpty()
        }

        @Test
        fun `Deve reportar a leitura quando usa outro nome ou outro calendário`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "main",
                "foo/presentation/Aa",
                """
                import java.util.Date as Moment
                import java.time.Clock as Time
                import java.time.LocalDate.*
                """.trimIndent(),
            )
            plant(
                dir,
                "main",
                "foo/presentation/Bb",
                """
                val a = Clock::systemUTC
                val b = ThaiBuddhistDate.now()
                """.trimIndent(),
            )
            plant(
                dir,
                "main",
                "foo/presentation/Cc",
                """
                val a = AppDateProviderImpl().now()
                val b = AppDateTimeProviderImpl()
                """.trimIndent(),
            )

            val result = ClockRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(
                violation("Aa", "import java.time.Clock as"),
                violation("Aa", "import java.time.LocalDate.*"),
                violation("Aa", "import java.util.Date as"),
                violation("Bb", "Clock::systemUTC"),
                violation("Bb", "ThaiBuddhistDate.now"),
                violation("Cc", "AppDateProviderImpl()"),
                violation("Cc", "AppDateTimeProviderImpl()"),
            )
        }

        @Test
        fun `Deve aceitar o provedor quando é criado na injeção ou como padrão da composição`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "main",
                "core/di/modules/Foo",
                """
                val a = AppDateProviderImpl()
                """.trimIndent(),
            )
            plant(
                dir,
                "main",
                "core/presentation/utils/Bar",
                """
                val a = staticCompositionLocalOf<AppDateProvider> { AppDateProviderImpl() }
                val b = staticCompositionLocalOf<AppTimeProvider> {
                    AppTimeProviderImpl()
                }
                """.trimIndent(),
            )

            val result = ClockRule.violations(scopeOf(dir))

            result.shouldBeEmpty()
        }

        @Test
        fun `Deve aceitar o nome quando é de uma classe do projeto`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "main",
                "foo/presentation/Foo",
                """
                class Date
                class GregorianCalendar()
                fun a() = Date()
                fun b() = GregorianCalendar()
                """.trimIndent(),
            )
            plant(
                dir,
                "main",
                "foo/presentation/Bar",
                """
                import com.fstengineering.leasilycrm.foo.presentation.Date

                fun c() = Date()
                """.trimIndent(),
            )

            val result = ClockRule.violations(scopeOf(dir))

            result.shouldBeEmpty()
        }

        @Test
        fun `Deve reportar a data atual quando o nome é qualificado`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "main",
                "foo/presentation/Foo",
                """
                fun a() = java.util.Date()
                fun b() = java.util.GregorianCalendar()
                """.trimIndent(),
            )

            val result = ClockRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(
                violation("Foo", "java.util.Date()"),
                violation("Foo", "java.util.GregorianCalendar()"),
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

    private fun violation(file: String, api: String) =
        "$file.kt: só `core/domain/providers/` deve ler o relógio, sem `$api`"
}
