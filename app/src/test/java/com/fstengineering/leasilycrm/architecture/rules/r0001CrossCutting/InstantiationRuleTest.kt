package com.fstengineering.leasilycrm.architecture.rules.r0001CrossCutting

import com.lemonappdev.konsist.api.Konsist
import org.amshove.kluent.shouldBeEmpty
import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class InstantiationRuleTest {
    @Nested
    @DisplayName("violations")
    inner class ViolationsTests {
        @Test
        fun `Deve reportar o colaborador quando é criado fora da injeção`(@TempDir dir: File) {
            val types = listOf(
                "AaUseCase", "BbService", "CcDataSource", "DdAdapter", "EeRepository", "FfStore",
                "GgGateway", "HhProvider", "IiLocalStorage", "JjSharedStorage", "KkWorker", "LlApi",
                "MmStorage",
            )
            types.forEach { plant(dir, "main", "foo/infra/$it", "class $it") }
            plant(
                dir,
                "main",
                "foo/presentation/FooViewModel",
                types.mapIndexed { index, it -> "val a$index = $it()" }.joinToString("\n"),
            )

            val result = InstantiationRule.violations(scopeOf(dir))

            result shouldBeEqualTo types.map { created("FooViewModel", it) }
        }

        @Test
        fun `Deve reportar a criação quando usa outra forma de construir`(@TempDir dir: File) {
            plant(
                dir,
                "main",
                "foo/infra/Types",
                """
                class AaAdapter<T>
                class BbAdapter
                class CcAdapter
                class DdAdapter
                class EeAdapter
                """.trimIndent(),
            )
            plant(
                dir,
                "main",
                "foo/presentation/FooScreen",
                """
                import com.fstengineering.leasilycrm.foo.infra.BbAdapter as Other
                val a = AaAdapter<Map<Int, Int>>()
                val c = source.map(::CcAdapter)
                fun d(x: DdAdapter = DdAdapter()) = x
                val e = cached ?: EeAdapter()
                """.trimIndent(),
            )

            val result = InstantiationRule.violations(scopeOf(dir))

            val expected = listOf("AaAdapter", "BbAdapter", "CcAdapter", "DdAdapter", "EeAdapter")
            result shouldBeEqualTo expected.map { created("FooScreen", it) }
        }

        @Test
        fun `Deve reportar a criação quando contorna a chamada simples`(@TempDir dir: File) {
            plant(
                dir,
                "main",
                "foo/infra/Types",
                """
                class AaService
                class BbService
                class CcService
                class DdService
                class EeService
                open class FfService
                class GgService<T>
                """.trimIndent(),
            )
            plant(
                dir,
                "main",
                "foo/presentation/FooScreen",
                """
                typealias Other = AaService
                val b = BbService { now() }
                val c = use(CcService { now() })
                fun d(): Any { return DdService { now() } }
                val e = flag ?: EeService()
                val f = object : FfService() {}
                val g = GgService<() -> Unit>()
                """.trimIndent(),
            )

            val result = InstantiationRule.violations(scopeOf(dir))

            val expected = listOf("Aa", "Bb", "Cc", "Dd", "Ee", "Ff", "Gg")
            result shouldBeEqualTo expected.map { created("FooScreen", "${it}Service") }
        }

        @Test
        fun `Deve aceitar a declaração quando o nome não é uma criação`(@TempDir dir: File) {
            plant(
                dir,
                "main",
                "foo/infra/Types",
                """
                open class BaseService
                abstract class RootService
                interface Marker
                class Mixed : Marker, RootService()
                class FooAdapter(val a: Int)
                data class BarStore(val a: Int)
                class Child : BaseService()
                class Other :
                    BaseService() {
                    val b: FooAdapter get() { return source }
                }
                fun c(value: Any): FooAdapter {
                    if (value is FooAdapter) { return value }
                    return source
                }
                """.trimIndent(),
            )

            val result = InstantiationRule.violations(scopeOf(dir))

            result.shouldBeEmpty()
        }

        @Test
        fun `Deve aceitar a criação quando está na injeção ou no composition root`(
            @TempDir dir: File,
        ) {
            plant(dir, "main", "foo/infra/FooAdapter", "class FooAdapter")
            plant(dir, "main", "foo/di/FooModule", "val a = FooAdapter()")
            plant(dir, "main", "core/di/modules/AdapterModule", "val b = FooAdapter()")
            plant(dir, "main", "LeasilyCrmApplication", "val c = FooAdapter()")

            val result = InstantiationRule.violations(scopeOf(dir))

            result.shouldBeEmpty()
        }

        @Test
        fun `Deve aceitar o uso quando não cria um colaborador do projeto`(@TempDir dir: File) {
            plant(
                dir,
                "main",
                "foo/infra/Types",
                """
                abstract class BaseAdapter
                class FooAdapter : BaseAdapter()
                interface BarProvider
                class BazModel
                """.trimIndent(),
            )
            plant(
                dir,
                "main",
                "foo/presentation/FooScreen",
                """
                val a: FooAdapter = koinInject<FooAdapter>()
                val b = FooAdapter::class
                val c = LibraryAdapter()
                val d = BazModel()
                val e = "FooAdapter()"
                val f = rememberFooAdapter()
                // FooAdapter()
                """.trimIndent(),
            )
            plant(dir, "test", "foo/FooAdapterTest", "val sut = FooAdapter()")
            plant(dir, "androidTest", "foo/BarTest", "val sut = FooAdapter()")

            val result = InstantiationRule.violations(scopeOf(dir))

            result.shouldBeEmpty()
        }
    }

    private fun created(file: String, type: String) =
        "$file.kt: `$type` deve ser criado só na injeção; receba-o pelo construtor"

    private fun scopeOf(dir: File) = Konsist.scopeFromExternalDirectory(dir.absolutePath)

    private fun plant(dir: File, sourceSet: String, path: String, content: String) {
        val folder = path.substringBeforeLast('/', "").replace('/', '.')
        val pkg = listOf("com.fstengineering.leasilycrm", folder)
            .filter { it.isNotEmpty() }
            .joinToString(".")
        File(dir, "src/$sourceSet/$path.kt")
            .also { it.parentFile.mkdirs() }
            .writeText("package $pkg\n\n$content\n")
    }
}
