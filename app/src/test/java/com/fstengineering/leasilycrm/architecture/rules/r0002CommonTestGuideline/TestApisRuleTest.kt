package com.fstengineering.leasilycrm.architecture.rules.r0002CommonTestGuideline

import com.lemonappdev.konsist.api.Konsist
import org.amshove.kluent.shouldBeEmpty
import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class TestApisRuleTest {
    @Nested
    @DisplayName("violations")
    inner class ViolationsTests {
        @Test
        fun `Deve aceitar o teste quando usa só APIs permitidas`(@TempDir dir: File) {
            plant(
                dir,
                "src/test/Planted.kt",
                """
                import io.mockk.coVerify
                import io.mockk.mockk

                class Planted {
                    val dependencyMock: Any = mockk(relaxUnitFun = true)
                    fun deveFazer() {
                        coVerify(exactly = 1) { dependencyMock.hashCode() }
                        val type = Planted::class.java
                    }
                }
                """.trimIndent(),
            )

            val result = TestApisRule.violations(scopeOf(dir))

            result.shouldBeEmpty()
        }

        @Test
        fun `Deve reportar o teste quando instrumenta o bytecode com mockk estático`(@TempDir dir: File) {
            val apis = listOf(
                "mockkStatic", "mockkObject", "mockkConstructor",
                "unmockkStatic", "unmockkObject", "unmockkConstructor",
            )
            apis.forEach { plant(dir, "src/test/$it.kt", "import io.mockk.$it\n\nclass Planted") }

            val result = TestApisRule.violations(scopeOf(dir))

            result shouldBeEqualTo apis.map { "$it.kt: teste não deve usar `$it`" }.sorted()
        }

        @Test
        fun `Deve reportar o teste quando verifica a contagem com limite aberto`(@TempDir dir: File) {
            val apis = listOf("atLeast", "atMost")
            apis.forEach {
                plant(dir, "src/androidTest/$it.kt", "class Planted { fun f() = verify($it = 2) { } }")
            }

            val result = TestApisRule.violations(scopeOf(dir))

            result shouldBeEqualTo apis.map { "$it.kt: teste não deve usar `$it`" }.sorted()
        }

        @Test
        fun `Deve reportar o teste quando verifica a ordem das chamadas`(@TempDir dir: File) {
            val apis = listOf("verifyOrder", "verifySequence", "coVerifyOrder", "coVerifySequence")
            apis.forEach { plant(dir, "src/test/$it.kt", "class Planted { fun f() = $it { } }") }

            val result = TestApisRule.violations(scopeOf(dir))

            result shouldBeEqualTo apis.map { "$it.kt: teste não deve usar `$it`" }.sorted()
        }

        @Test
        fun `Deve reportar o teste quando compartilha estado entre testes pelo ciclo de classe`(
            @TempDir dir: File,
        ) {
            val annotations = listOf(
                "@BeforeAll", "@AfterAll", "@BeforeClass", "@AfterClass", "@ClassRule", "@TestInstance",
            )
            annotations.forEach {
                plant(dir, "src/test/${it.drop(1)}.kt", "class Planted { $it fun f() {} }")
            }

            val result = TestApisRule.violations(scopeOf(dir))

            result shouldBeEqualTo annotations.map { "${it.drop(1)}.kt: teste não deve usar `$it`" }
                .sorted()
        }

        @Test
        fun `Deve aceitar o teste quando usa a preparação por teste`(@TempDir dir: File) {
            plant(
                dir,
                "src/test/Planted.kt",
                "class Planted { @BeforeEach fun a() {} @AfterEach fun b() {} @Before fun c() {} @After fun d() {} }",
            )

            val result = TestApisRule.violations(scopeOf(dir))

            result.shouldBeEmpty()
        }

        @Test
        fun `Deve aceitar a anotação quando o nome só começa com o de uma proibida`(@TempDir dir: File) {
            plant(
                dir,
                "src/test/Planted.kt",
                "class Planted { @BeforeAllCustom fun a() {} @TestInstanceCustom fun b() {} }",
            )

            val result = TestApisRule.violations(scopeOf(dir))

            result.shouldBeEmpty()
        }

        @Test
        fun `Deve reportar o teste quando importa reflection`(@TempDir dir: File) {
            val imports = listOf(
                "import java.lang.reflect.Field",
                "import kotlin.reflect.full.memberProperties",
                "import kotlin.reflect.jvm.isAccessible",
            )
            imports.forEachIndexed { index, import ->
                plant(dir, "src/test/Planted$index.kt", "$import\n\nclass Planted")
            }

            val result = TestApisRule.violations(scopeOf(dir))

            result shouldBeEqualTo imports.mapIndexed { index, import ->
                "Planted$index.kt: teste não deve usar `$import`"
            }
        }

        @Test
        fun `Deve reportar o teste quando acessa membro privado por reflection`(@TempDir dir: File) {
            plant(
                dir,
                "src/test/Planted.kt",
                "class Planted { fun f() = Planted::class.java.getDeclaredField(\"x\") }",
            )

            val result = TestApisRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf("Planted.kt: teste não deve usar `getDeclaredField`")
        }

        @Test
        fun `Deve reportar o teste quando torna acessível um membro privado`(@TempDir dir: File) {
            plant(dir, "src/test/Planted.kt", "class Planted { fun f(field: Any) = field.setAccessible(true) }")

            val result = TestApisRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf("Planted.kt: teste não deve usar `setAccessible`")
        }

        @Test
        fun `Deve aceitar o teste quando um nome só começa com o limite aberto`(@TempDir dir: File) {
            plant(dir, "src/test/Planted.kt", "class Planted { fun atLeastOne() = atMostTwo(1) }")

            val result = TestApisRule.violations(scopeOf(dir))

            result.shouldBeEmpty()
        }

        @Test
        fun `Deve reportar uma vez cada API quando ela aparece mais de uma vez no arquivo`(
            @TempDir dir: File,
        ) {
            plant(dir, "src/test/Planted.kt", "class Planted { fun f() { verifyOrder { }; verifyOrder { } } }")

            val result = TestApisRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf("Planted.kt: teste não deve usar `verifyOrder`")
        }

        @Test
        fun `Deve ignorar o arquivo quando ele não é de teste`(@TempDir dir: File) {
            plant(dir, "src/main/Planted.kt", "class Planted { fun f() = verifyOrder { } }")

            val result = TestApisRule.violations(scopeOf(dir))

            result.shouldBeEmpty()
        }

        @Test
        fun `Deve reportar a API proibida quando o arquivo está no pacote de testes de arquitetura`(
            @TempDir dir: File
        ) {
            plant(
                dir,
                "src/test/Planted.kt",
                "package com.fstengineering.leasilycrm.architecture.rules\n\n" +
                    "class Planted { fun f() = verifyOrder { } }",
            )

            val result = TestApisRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf("Planted.kt: teste não deve usar `verifyOrder`")
        }

        @Test
        fun `Deve ignorar a API quando ela só aparece em comentário ou texto`(@TempDir dir: File) {
            plant(
                dir,
                "src/test/Planted.kt",
                "// verifyOrder foi removido\n" +
                    "/* mockkStatic\n   verifySequence */\n" +
                    "/** atLeast = 1 */\n" +
                    "class Planted {\n" +
                    "    val a = \"mockkObject\"\n" +
                    "    val b = \"\"\"\n        import java.lang.reflect.Field\n        verifyOrder { }\n    \"\"\"\n" +
                    "    val c = \"aspas \\\" escapadas mockkStatic\"\n" +
                    "}",
            )

            val result = TestApisRule.violations(scopeOf(dir))

            result.shouldBeEmpty()
        }

        @Test
        fun `Deve reportar a API quando ela aparece depois de um texto na mesma linha`(@TempDir dir: File) {
            plant(
                dir,
                "src/test/Planted.kt",
                "class Planted { val a = \"texto\"; fun f() = verifyOrder { } }",
            )

            val result = TestApisRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf("Planted.kt: teste não deve usar `verifyOrder`")
        }

        @Test
        fun `Deve reportar o teste quando gera valor aleatório sem o faker`(@TempDir dir: File) {
            val sources = mapOf(
                "Kotlin" to ("import kotlin.random.Random" to "kotlin.random.Random"),
                "Java" to ("import java.util.Random" to "java.util.Random"),
                "Thread" to ("val n = ThreadLocalRandom.current()" to "ThreadLocalRandom"),
                "Uuid" to ("val id = UUID.randomUUID()" to "randomUUID"),
                "Default" to ("val n = Random.nextInt()" to "Random.next"),
                "Wildcard" to ("import kotlin.random.*" to "kotlin.random.*"),
                "Math" to ("val n = Math.random()" to "Math.random"),
                "Secure" to ("val n = SecureRandom()" to "SecureRandom"),
                "Splittable" to ("val n = SplittableRandom()" to "SplittableRandom"),
                "Kmp" to ("val id = Uuid.random()" to "Uuid.random"),
            )
            sources.forEach { (name, source) ->
                plant(dir, "src/androidTest/$name.kt", source.first)
            }

            val result = TestApisRule.violations(scopeOf(dir))

            result shouldBeEqualTo sources.map { (name, source) ->
                "$name.kt: teste não deve usar `${source.second}`; gere o valor pelo `faker` de testUtils"
            }.sorted()
        }

        @Test
        fun `Deve aceitar a fonte de aleatoriedade quando o arquivo é da infra de teste`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "src/test/Faker.kt",
                "package com.fstengineering.leasilycrm.testUtils\n\n" +
                    "import kotlin.random.Random\n\nval id = UUID.randomUUID()",
            )

            val result = TestApisRule.violations(scopeOf(dir))

            result.shouldBeEmpty()
        }

        @Test
        fun `Deve reportar o teste quando a anotação de ciclo de classe tem alvo ou nome completo`(
            @TempDir dir: File,
        ) {
            plant(dir, "src/test/Target.kt", "class Planted { @get:ClassRule val rule = 1 }")
            plant(dir, "src/test/Qualified.kt", "class Planted { @org.junit.BeforeClass fun f() {} }")

            val result = TestApisRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(
                "Qualified.kt: teste não deve usar `@org.junit.BeforeClass`",
                "Target.kt: teste não deve usar `@get:ClassRule`",
            )
        }

        @Test
        fun `Deve reportar o teste quando usa a asserção da linguagem`(@TempDir dir: File) {
            plant(dir, "src/androidTest/Planted.kt", "fun f() { assert(result == 1) }")

            val result = TestApisRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf("Planted.kt: teste não deve usar `assert`; asserte com o kluent")
        }

        @Test
        fun `Deve aceitar o teste quando gera o valor pelo faker`(@TempDir dir: File) {
            plant(
                dir,
                "src/test/Planted.kt",
                "fun f() { val n = faker.random.nextInt(bound = 9); sut.assert(n); assertThat(n) }",
            )

            val result = TestApisRule.violations(scopeOf(dir))

            result.shouldBeEmpty()
        }

        @Test
        fun `Deve reportar o teste quando lança um coletor fora do controle do teste`(
            @TempDir dir: File,
        ) {
            val apis = listOf(
                "collect", "collectLatest", "collectIndexed", "launchIn", "stateIn", "shareIn",
                "produceIn", "observeForever", "LiveData", "MutableLiveData", "Observer",
                "CompletableFuture",
            )
            apis.forEach { plant(dir, "src/test/$it.kt", "class Planted { fun f() = flow.$it() }") }
            plant(dir, "src/androidTest/Instrumented.kt", "fun f() = flow.collect { }")

            val result = TestApisRule.violations(scopeOf(dir))

            result shouldBeEqualTo (apis.map { "$it.kt" to it } + ("Instrumented.kt" to "collect"))
                .map { (file, api) ->
                    "$file: teste não deve usar `$api`; observe o Flow com Turbine"
                }
                .sorted()
        }

        @Test
        fun `Deve aceitar o teste quando lê o fluxo sem coletor lançado`(@TempDir dir: File) {
            plant(
                dir,
                "src/test/Planted.kt",
                """
                fun f() {
                    flow.first()
                    flow.toList()
                    flow.take(2).onEach { }
                    rule.collectAsState()
                    val observer: ContentObserver? = null
                    sut.uiEvents.test { awaitItem() }
                    sut.uiEvents.test(timeout = 1.seconds) { awaitItem() }
                    sut.uiEvents
                        .test { awaitItem() }
                }
                """.trimIndent(),
            )

            val result = TestApisRule.violations(scopeOf(dir))

            result.shouldBeEmpty()
        }

        @Test
        fun `Deve reportar o teste quando lê os eventos de interface fora do Turbine`(
            @TempDir dir: File,
        ) {
            val reads = mapOf(
                "First" to "sut.uiEvents.first()",
                "Alias" to "val events = sut.uiEvents",
                "Similar" to "sut.uiEvents.testIn(this)",
            )
            reads.forEach { (name, read) ->
                plant(dir, "src/test/$name.kt", "fun f() { $read }")
            }

            val result = TestApisRule.violations(scopeOf(dir))

            result shouldBeEqualTo reads.keys.sorted().map {
                "$it.kt: teste não deve ler `uiEvents` fora do Turbine; use `uiEvents.test { }`"
            }
        }

        @Test
        fun `Deve reportar o teste quando troca o dispatcher fora da infra de teste`(
            @TempDir dir: File,
        ) {
            val apis = listOf(
                "StandardTestDispatcher", "setMain", "resetMain", "MainDispatcherExtension",
            )
            apis.forEach { plant(dir, "src/test/$it.kt", "class Planted { val a = $it() }") }

            val result = TestApisRule.violations(scopeOf(dir))

            result shouldBeEqualTo apis.map {
                "$it.kt: teste não deve usar `$it`; anote a classe com `@ViewModelTest`"
            }.sorted()
        }

        @Test
        fun `Deve aceitar a troca do dispatcher quando o arquivo é da infra de teste`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "src/test/Extension.kt",
                "package com.fstengineering.leasilycrm.testUtils.extensions\n\n" +
                    "class MainDispatcherExtension {\n" +
                    "    fun f() = Dispatchers.setMain(StandardTestDispatcher())\n}",
            )

            val result = TestApisRule.violations(scopeOf(dir))

            result.shouldBeEmpty()
        }

        @Test
        fun `Deve reportar em ordem alfabética quando há mais de uma violação`(@TempDir dir: File) {
            plant(dir, "src/androidTest/Zeta.kt", "class Zeta { fun f() = verifyOrder { } }")
            plant(dir, "src/test/Alfa.kt", "class Alfa { fun f() = verifySequence { } }")

            val result = TestApisRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(
                "Alfa.kt: teste não deve usar `verifySequence`",
                "Zeta.kt: teste não deve usar `verifyOrder`",
            )
        }
    }

    private fun scopeOf(dir: File) = Konsist.scopeFromExternalDirectory(dir.absolutePath)

    private fun plant(dir: File, path: String, content: String) {
        File(dir, path).also { it.parentFile.mkdirs() }.writeText(content + "\n")
    }
}
