package com.fstengineering.leasilycrm.architecture.rules.r0008DomainGuideline

import com.lemonappdev.konsist.api.Konsist
import org.amshove.kluent.shouldBeEmpty
import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class DomainServiceRuleTest {
    @Nested
    @DisplayName("violations")
    inner class ViolationsTests {
        @Test
        fun `Deve reportar a declaração quando o serviço de domínio não é um objeto`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "main",
                "foo/domain/services/FooService",
                """
                class FooService
                interface BarService
                fun a() = 1
                val b = 2
                """.trimIndent(),
            )

            val result = DomainServiceRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(
                "FooService.kt: `domain/services` deve declarar no topo só `object`, não `BarService`",
                "FooService.kt: `domain/services` deve declarar no topo só `object`, não `FooService`",
                "FooService.kt: `domain/services` deve declarar no topo só `object`, não `a`",
                "FooService.kt: `domain/services` deve declarar no topo só `object`, não `b`",
            )
        }

        @Test
        fun `Deve reportar o teste quando substitui o serviço de domínio`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "main",
                "foo/domain/services/FooService",
                """
                object FooService
                """.trimIndent(),
            )
            plant(
                dir,
                "test",
                "foo/AaTest",
                """
                val a = mockkObject(FooService)
                """.trimIndent(),
            )
            plant(
                dir,
                "test",
                "foo/BbTest",
                """
                val b = spyk(FooService, recordPrivateCalls = true)
                """.trimIndent(),
            )
            plant(
                dir,
                "androidTest",
                "foo/CcTest",
                """
                val c = mockk<FooService>()
                """.trimIndent(),
            )
            plant(
                dir,
                "test",
                "foo/DdTest",
                """
                val d: FooService = mockk()
                """.trimIndent(),
            )
            plant(
                dir,
                "test",
                "foo/EeTest",
                """
                @MockK
                lateinit var e: FooService
                """.trimIndent(),
            )

            val result = DomainServiceRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(
                "AaTest.kt: `FooService` é serviço de domínio e deve ser executado, não mockado",
                "BbTest.kt: `FooService` é serviço de domínio e deve ser executado, não mockado",
                "CcTest.kt: `FooService` é serviço de domínio e deve ser executado, não mockado",
                "DdTest.kt: `FooService` é serviço de domínio e deve ser executado, não mockado",
                "EeTest.kt: `FooService` é serviço de domínio e deve ser executado, não mockado",
            )
        }

        @Test
        fun `Deve aceitar o serviço quando é objeto e o teste o executa`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "main",
                "foo/domain/services/FooService",
                """
                object FooService {
                    private const val LIMIT = 1
                    fun a(): Int {
                        var count = 0
                        val seen = mutableListOf<Int>()
                        return count
                    }
                }
                """.trimIndent(),
            )
            plant(
                dir,
                "test",
                "foo/AaTest",
                """
                val a = FooService.a()
                val b = mockk<Other>()
                // mockkObject(FooService)
                """.trimIndent(),
            )
            plant(
                dir,
                "main",
                "foo/application/BarService",
                """
                class BarService { var a = 0 }
                """.trimIndent(),
            )

            val result = DomainServiceRule.violations(scopeOf(dir))

            result.shouldBeEmpty()
        }

        @Test
        fun `Deve aceitar o teste quando o mock anotado é de outro tipo`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "main",
                "foo/domain/services/FooService",
                """
                object FooService
                """.trimIndent(),
            )
            plant(
                dir,
                "test",
                "foo/AaTest",
                """
                @MockK
                lateinit var a: Other
                fun b(service: FooService) = Unit
                """.trimIndent(),
            )

            val result = DomainServiceRule.violations(scopeOf(dir))

            result.shouldBeEmpty()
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
