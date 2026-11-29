package com.fstengineering.leasilycrm.architecture.rules.r0008DomainGuideline

import com.lemonappdev.konsist.api.Konsist
import org.amshove.kluent.shouldBeEmpty
import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class DomainModelRuleTest {
    @Nested
    @DisplayName("violations")
    inner class ViolationsTests {
        @Test
        fun `Deve aceitar o modelo quando só nasce pela factory validante`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "main",
                "foo/domain/entities/Foo",
                """
                class Foo private constructor(val a: Long) {
                    companion object {
                        fun parse(a: Long): AppResult<Foo> {
                            val errors = mutableListOf<DomainError>()
                            return AppResult.Success(Foo(a))
                        }
                    }
                }
                enum class Kind { A }
                sealed interface Shape
                """.trimIndent(),
            )
            plant(
                dir,
                "main",
                "foo/domain/valueObjects/Bar",
                """
                data class Bar(val a: Long)
                enum class Baz { A; companion object { fun fromId(id: Long) = A } }
                sealed class Qux(val id: Long) {
                    class Quux private constructor() : Qux(1) {
                        companion object { fun parse(): AppResult<Quux> = TODO() }
                    }
                    companion object { fun parse(): AppResult<Qux> = TODO() }
                }
                """.trimIndent(),
            )
            plant(
                dir,
                "main",
                "foo/presentation/Corge",
                """
                data class Corge(var a: MutableList<Long>)
                """.trimIndent(),
            )

            val result = DomainModelRule.violations(scopeOf(dir))

            result.shouldBeEmpty()
        }

        @Test
        fun `Deve reportar a entidade quando há outra porta de construção`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "main",
                "foo/domain/entities/Foo",
                """
                data class Foo private constructor(val a: Long) {
                    companion object { fun parse(a: Long): AppResult<Foo> = TODO() }
                }
                class Bar(val a: Long) {
                    private constructor() : this(0)
                    companion object { fun parse(): AppResult<Bar> = TODO() }
                }
                class Baz private constructor() {
                    companion object { fun parse(): Baz = Baz() }
                }
                class Qux private constructor()
                """.trimIndent(),
            )

            val result = DomainModelRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(
                shape("Foo", "Bar", PRIVATE_CONSTRUCTOR),
                shape("Foo", "Bar", SECONDARY),
                shape("Foo", "Baz", FACTORY),
                shape("Foo", "Foo", DATA),
                shape("Foo", "Qux", FACTORY),
            )
        }

        @Test
        fun `Deve reportar o Value Object quando declara factory e há outra porta de construção`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "main",
                "foo/domain/valueObjects/Foo",
                """
                data class Foo(val a: Long) {
                    companion object { fun parse(a: Long): AppResult<Foo> = TODO() }
                }
                enum class Bar { A; companion object { fun parse(id: Long) = A } }
                """.trimIndent(),
            )

            val result = DomainModelRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(
                shape("Foo", "Bar", FACTORY),
                shape("Foo", "Foo", PRIVATE_CONSTRUCTOR),
                shape("Foo", "Foo", DATA),
            )
        }

        @Test
        fun `Deve aceitar o var quando é local de função`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "main",
                "foo/domain/entities/Foo",
                """
                class Foo private constructor(val a: Long) {
                    val next: Long
                        get() {
                            var count = a
                            return count
                        }

                    init {
                        var checked = a
                    }

                    fun total(): Long {
                        var sum = 0L
                        return sum
                    }

                    companion object {
                        fun parse(a: Long): AppResult<Foo> {
                            var normalized = a
                            return AppResult.Success(Foo(normalized))
                        }
                    }
                }
                """.trimIndent(),
            )

            val result = DomainModelRule.violations(scopeOf(dir))

            result.shouldBeEmpty()
        }

        @Test
        fun `Deve reportar o modelo quando a propriedade é var, em qualquer nível`(
            @TempDir dir: File,
        ) {
            val declarations = listOf(
                "class Aa { var a = 0 }",
                "class Bb { private var a: Long = 0 }",
                "class Cc { companion object { var a = 0 } }",
                "class Dd { class Nested { var a = 0 } }",
                "interface Ee { var a: Long }",
                "var topLevel = 0",
                "data class Gg(private var a: Long)",
                "class Hh { lateinit var a: String }",
            )
            val names = listOf("Aa", "Bb", "Cc", "Dd", "Ee", "Ff", "Gg", "Hh")
            names.zip(declarations).forEach { (name, declaration) ->
                plant(dir, "main", "foo/domain/valueObjects/$name", declaration)
            }

            val result = DomainModelRule.violations(scopeOf(dir))

            result shouldBeEqualTo names.map { mutability(it) }
        }

        @Test
        fun `Deve reportar o modelo quando é mutável`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "main",
                "foo/domain/entities/Foo",
                """
                class Foo private constructor(var a: Long) {
                    companion object { fun parse(): AppResult<Foo> = TODO() }
                }
                """.trimIndent(),
            )
            plant(
                dir,
                "main",
                "foo/domain/valueObjects/Bar",
                """
                data class Bar(val a: MutableList<Long>)
                """.trimIndent(),
            )
            plant(
                dir,
                "main",
                "foo/domain/valueObjects/Baz",
                """
                class Baz { val a = mutableListOf<Long>() }
                """.trimIndent(),
            )
            plant(
                dir,
                "main",
                "foo/domain/valueObjects/Qux",
                """
                class Qux { companion object { val a: LongArray = longArrayOf() } }
                """.trimIndent(),
            )

            val result = DomainModelRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(
                mutability("Bar"),
                mutability("Baz"),
                mutability("Foo"),
                mutability("Qux"),
            )
        }

        @Test
        fun `Deve reportar o import quando a entidade referencia o objeto de outro módulo`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "main",
                "foo/domain/entities/Foo",
                """
                import com.fstengineering.leasilycrm.bar.domain.entities.Bar
                import com.fstengineering.leasilycrm.foo.domain.entities.Baz
                """.trimIndent(),
            )

            val result = DomainModelRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(
                "Foo.kt: a entidade deve referenciar a de outro módulo por identidade, sem importar `Bar`",
            )
        }

        @Test
        fun `Deve reportar o modelo quando guarda coleção que muda`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "main",
                "foo/domain/valueObjects/Aa",
                """
                class Aa(val source: List<Long>) { val a = source.toMutableList() }
                """.trimIndent(),
            )
            plant(
                dir,
                "main",
                "foo/domain/valueObjects/Bb",
                """
                class Bb(val a: HashMap<Long, Long>)
                """.trimIndent(),
            )
            plant(
                dir,
                "main",
                "foo/domain/valueObjects/Cc",
                """
                interface Cc { val a: ArrayDeque<Long> }
                """.trimIndent(),
            )

            val result = DomainModelRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(
                mutability("Aa"),
                mutability("Bb"),
                mutability("Cc"),
            )
        }

        @Test
        fun `Deve reportar o subtipo quando escapa da factory do tipo selado`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "main",
                "foo/domain/valueObjects/Foo",
                """
                sealed class Foo(val id: Long) {
                    class Bar(val a: Long) : Foo(1)
                    data object Baz : Foo(2)
                    companion object { fun parse(): AppResult<Foo> = TODO() }
                }
                class Qux(val a: Long) : Foo(3)
                """.trimIndent(),
            )

            val result = DomainModelRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(
                shape("Foo", "Bar", PRIVATE_CONSTRUCTOR),
                shape("Foo", "Qux", PRIVATE_CONSTRUCTOR),
            )
        }

        @Test
        fun `Deve reportar o modelo quando outra função do companion o constrói`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "main",
                "foo/domain/entities/Foo",
                """
                class Foo private constructor() {
                    companion object {
                        fun parse(): AppResult<Foo> = TODO()
                        fun restore(): Foo = Foo()
                    }
                }
                class Bar private constructor() {
                    companion object {
                        fun parse(): AppResult<Bar> = TODO()
                        fun create() = Bar()
                    }
                }
                """.trimIndent(),
            )
            plant(
                dir,
                "main",
                "foo/domain/valueObjects/Baz",
                """
                class Baz(val a: Long) {
                    companion object { fun create(a: Long): AppResult<Baz> = TODO() }
                }
                """.trimIndent(),
            )

            val result = DomainModelRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(
                shape("Baz", "Baz", OTHER_DOOR),
                shape("Baz", "Baz", PRIVATE_CONSTRUCTOR),
                shape("Baz", "Baz", FACTORY),
                shape("Foo", "Bar", OTHER_DOOR),
                shape("Foo", "Foo", OTHER_DOOR),
            )
        }

        @Test
        fun `Deve reportar a entidade de outro módulo quando é citada sem import`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "main",
                "foo/domain/entities/Foo",
                """
                typealias A = com.fstengineering.leasilycrm.bar.domain.entities.Bar
                """.trimIndent(),
            )
            plant(
                dir,
                "main",
                "foo/domain/entities/Baz",
                """
                import com.fstengineering.leasilycrm.bar.domain.entities.*
                """.trimIndent(),
            )

            val result = DomainModelRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(
                "Baz.kt: a entidade deve referenciar a de outro módulo por identidade, sem importar `*`",
                "Foo.kt: a entidade deve referenciar a de outro módulo por identidade, sem importar `Bar`",
            )
        }

        @Test
        fun `Deve aceitar a propriedade calculada quando usa estado mutável local`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "main",
                "foo/domain/valueObjects/Foo",
                """
                class Foo {
                    val a: Int
                        get() {
                            var count = 0
                            val seen = mutableListOf<Int>()
                            return count
                        }
                    val b: Int get() = mutableListOf<Int>().size
                }
                """.trimIndent(),
            )

            val result = DomainModelRule.violations(scopeOf(dir))

            result.shouldBeEmpty()
        }

        @Test
        fun `Deve reportar o modelo quando a propriedade guarda ou expõe estado mutável`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "main",
                "foo/domain/valueObjects/Aa",
                """
                class Aa {
                    val a = mutableListOf<Int>()
                }
                """.trimIndent(),
            )
            plant(
                dir,
                "main",
                "foo/domain/valueObjects/Bb",
                """
                class Bb {
                    val a: MutableList<Int> get() = cache
                }
                """.trimIndent(),
            )
            plant(
                dir,
                "main",
                "foo/domain/valueObjects/Cc",
                """
                class Cc {
                    val a by lazy { mutableListOf<Int>() }
                }
                """.trimIndent(),
            )
            plant(
                dir,
                "main",
                "foo/domain/valueObjects/Dd",
                """
                class Dd {
                    val a: List<Int> = mutableListOf()
                        get() = field.toList()
                }
                """.trimIndent(),
            )

            val result = DomainModelRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf("Aa", "Bb", "Cc", "Dd").map { mutability(it) }
        }
    }

    private fun scopeOf(dir: File) = Konsist.scopeFromExternalDirectory(dir.absolutePath)

    private fun plant(dir: File, sourceSet: String, path: String, content: String) {
        val pkg = "com.fstengineering.leasilycrm." + path.substringBeforeLast('/').replace('/', '.')
        File(dir, "src/$sourceSet/$path.kt")
            .also { it.parentFile.mkdirs() }
            .writeText("package $pkg\n\n$content\n")
    }

    private fun shape(file: String, name: String, requirement: String) =
        "$file.kt: `$name` $requirement"

    private fun mutability(file: String) =
        "$file.kt: entidade e Value Object devem ser imutáveis: sem propriedade `var` nem de " +
            "coleção mutável"

    private companion object {
        const val DATA = "não deve ser `data class`: o `copy` escapa da factory"
        const val PRIVATE_CONSTRUCTOR = "deve ter construtor primário privado"
        const val SECONDARY = "não deve ter construtor secundário"
        const val OTHER_DOOR = "deve se construir no `companion object` só pelo `parse`"
        const val FACTORY = "deve ter no `companion object` um `parse` que retorna `AppResult` dele"
    }
}
