package com.fstengineering.leasilycrm.architecture.rules.r0010InterfaceDesignGuideline

import com.lemonappdev.konsist.api.Konsist
import org.amshove.kluent.shouldBeEmpty
import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class GlobalStateRuleTest {
    @Nested
    @DisplayName("violations")
    inner class ViolationsTests {
        @Test
        fun `Deve reportar a propriedade quando o objeto guarda estado mutável`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "main",
                "foo/infra/Foo",
                """
                object Aa { var a = 0 }
                data object Bb { val b = mutableListOf<Int>() }
                class Cc { companion object { lateinit var c: String } }
                class Dd { object Ee { val d = AtomicLong(0) } }
                object Ff { val e: MutableStateFlow<Int> = flow }
                object Gg { val f by lazy { HashMap<Int, Int>() } }
                """.trimIndent(),
            )

            val result = GlobalStateRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf("a", "b", "c", "d", "e", "f").map { global("Foo", it) }
        }

        @Test
        fun `Deve reportar a propriedade quando o topo do arquivo guarda estado mutável`(
            @TempDir dir: File,
        ) {
            plant(dir, "main", "foo/infra/Foo", "private var a = 0\nval b = arrayOf(1)")
            plant(dir, "test", "foo/BarTest", "private val c = AtomicInteger()")
            plant(dir, "androidTest", "foo/BazTest", "lateinit var d: String")

            val result = GlobalStateRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(
                global("BarTest", "c"),
                global("BazTest", "d"),
                global("Foo", "a"),
                global("Foo", "b"),
            )
        }

        @Test
        fun `Deve reportar a propriedade quando guarda coleção que muda`(@TempDir dir: File) {
            plant(
                dir,
                "main",
                "foo/infra/Foo",
                """
                object Foo {
                    val a = HashMap<Long, Long>()
                    val b = hashMapOf<Long, Long>()
                    val c = source.toMutableList()
                    val d = StringBuilder()
                    val e: LinkedHashSet<Long> = source
                }
                """.trimIndent(),
            )

            val result = GlobalStateRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf("a", "b", "c", "d", "e").map { global("Foo", it) }
        }

        @Test
        fun `Deve reportar a propriedade quando a enumeração guarda estado mutável`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "main",
                "foo/infra/Foo",
                """
                enum class Aa { A; var a = 0 }
                enum class Bb(var b: Int) { B(1) }
                class Cc { enum class Dd(val c: MutableList<Int>) { D(source) } }
                enum class Ee(val d: Int) { E(1) }
                """.trimIndent(),
            )

            val result = GlobalStateRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf("a", "b", "c").map { global("Foo", it) }
        }

        @Test
        fun `Deve reportar a propriedade quando guarda objeto anônimo com variável`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "main",
                "foo/infra/Foo",
                """
                val a = object { var count = 0 }
                object Bar { val b: Any = object : Base() { private var count = 0 } }
                val c = object : Runnable {
                    override fun run() {
                        var count = 0
                    }
                }
                """.trimIndent(),
            )

            val result = GlobalStateRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf("a", "b").map { global("Foo", it) }
        }

        @Test
        fun `Deve reportar a propriedade quando guarda coleção ordenada ou concorrente`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "main",
                "foo/infra/Foo",
                """
                object Foo {
                    val a = TreeMap<Int, Int>()
                    val b = TreeSet<Int>()
                    val c = PriorityQueue<Int>()
                    val d = ConcurrentLinkedQueue<Int>()
                    val e = LinkedBlockingDeque<Int>()
                    val f = CopyOnWriteArraySet<Int>()
                    val g: SnapshotStateList<Int> = source
                    val h: SnapshotStateMap<Int, Int> = source
                }
                """.trimIndent(),
            )

            val result = GlobalStateRule.violations(scopeOf(dir))

            result shouldBeEqualTo
                listOf("a", "b", "c", "d", "e", "f", "g", "h").map { global("Foo", it) }
        }

        @Test
        fun `Deve aceitar a propriedade quando é de extensão`(@TempDir dir: File) {
            plant(
                dir,
                "main",
                "foo/infra/Foo",
                """
                var Receiver.stateName by StateNameKey
                val MutableList<Int>.lastOrZero: Int get() = lastOrNull() ?: 0
                object Bar { var Receiver.other by OtherKey }
                """.trimIndent(),
            )

            val result = GlobalStateRule.violations(scopeOf(dir))

            result.shouldBeEmpty()
        }

        @Test
        fun `Deve aceitar a propriedade quando o estado é imutável ou pertence a uma instância`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "main",
                "foo/infra/Foo",
                """
                private const val LIMIT = 1
                val a = listOf(1)
                class Bar(var b: Int) {
                    var c = 0
                    val d = mutableListOf<Int>()
                }
                object Baz {
                    val e: List<Int> = emptyList()
                    val f: Int
                        get() {
                            var count = 0
                            return count
                        }
                    fun g() {
                        var count = 0
                        val seen = mutableListOf<Int>()
                    }
                }
                fun h() = object : Runnable { var i = 0 }
                // var j = 0
                val k = "var l = mutableListOf()"
                """.trimIndent(),
            )

            val result = GlobalStateRule.violations(scopeOf(dir))

            result.shouldBeEmpty()
        }

        @Test
        fun `Deve aceitar a propriedade quando só o nome cita estado mutável`(@TempDir dir: File) {
            plant(
                dir,
                "main",
                "foo/infra/Foo",
                """
                object Foo {
                    val isMutable = false
                    private val mutableOfAll: Regex = pattern
                    val String.asMutableList: Int get() = length
                }
                """.trimIndent(),
            )

            val result = GlobalStateRule.violations(scopeOf(dir))

            result.shouldBeEmpty()
        }
    }

    private fun global(file: String, property: String) =
        "$file.kt: `$property` é estado mutável global; guarde-o numa instância criada no ponto " +
            "de composição"

    private fun scopeOf(dir: File) = Konsist.scopeFromExternalDirectory(dir.absolutePath)

    private fun plant(dir: File, sourceSet: String, path: String, content: String) {
        val pkg = "com.fstengineering.leasilycrm." + path.substringBeforeLast('/').replace('/', '.')
        File(dir, "src/$sourceSet/$path.kt")
            .also { it.parentFile.mkdirs() }
            .writeText("package $pkg\n\n$content\n")
    }
}
