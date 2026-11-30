package com.fstengineering.leasilycrm.architecture.rules.r0002CommonTestGuideline

import com.fstengineering.leasilycrm.architecture.sources.TestSources
import com.lemonappdev.konsist.api.container.KoScope
import com.lemonappdev.konsist.api.declaration.KoFileDeclaration

object TestApisRule {
    private val bannedApis = listOf(
        Regex("""\b(un)?mockk(Static|Object|Constructor)\b"""),
        Regex("""\b(atLeast|atMost)(?=\s*=)"""),
        Regex("""\b(co)?[vV]erify(Order|Sequence)\b"""),
        Regex("""import (java\.lang\.reflect|kotlin\.reflect\.(full|jvm))\.[\w.*]+"""),
        Regex(
            """@(?:\w+:)?(?:[\w.]+\.)?""" +
                """(BeforeAll|AfterAll|BeforeClass|AfterClass|ClassRule|TestInstance)\b""",
        ),
        Regex("""\b(getDeclared\w+|setAccessible)\b"""),
    )

    private val languageAssertion = Regex("""(?<![.\w])assert(?=\s*[({])""")

    private val launchedCollectors = listOf(
        Regex(
            """\b(collect|collectLatest|collectIndexed|launchIn|stateIn|shareIn|produceIn|""" +
                """observeForever|LiveData|MutableLiveData|Observer|CompletableFuture)\b""",
        ),
    )
    private val uiEventsOutsideTurbine =
        Regex("""\buiEvents\b(?!\s*\.test\s*[({])""")

    private val dispatcherSwaps = listOf(
        Regex("""\b(StandardTestDispatcher|setMain|resetMain|MainDispatcherExtension)\b"""),
    )

    private val randomSources = listOf(
        Regex("""\bkotlin\.random\.(\w+|\*)"""),
        Regex("""\bjava\.util\.Random\b"""),
        Regex("""\bThreadLocalRandom\b"""),
        Regex("""\brandomUUID\b"""),
        Regex("""\bRandom\.next"""),
        Regex("""\b(SecureRandom|SplittableRandom)\b"""),
        Regex("""\b(Math|Uuid)\.random\b"""),
    )

    /**
     * Avalia o código de teste:
     *
     * - não deve usar mock estático, de objeto ou de construtor;
     * - não deve verificar chamadas por limite (`atLeast`, `atMost`) nem ordem (`verifyOrder`,
     *   `verifySequence`);
     * - não deve usar reflection;
     * - não deve usar ciclo de vida por classe (`@BeforeAll`, `@AfterAll`, `@BeforeClass`,
     *   `@AfterClass`, `@ClassRule`, `@TestInstance`);
     * - não deve usar coletor lançado, `LiveData` nem `CompletableFuture`;
     * - deve ler `uiEvents` só por `uiEvents.test`;
     * - não deve usar o `assert` da linguagem;
     * - só o pacote `testUtils` deve usar fonte de aleatoriedade;
     * - só o pacote `testUtils` deve trocar o dispatcher.
     *
     * Violações em ordem alfabética, uma mensagem estável por violação; lista vazia = regra
     * respeitada.
     */
    fun violations(scope: KoScope): List<String> = scope.files
        .filter { TestSources.isTest(it) }
        .flatMap { file ->
            val name = file.nameWithExtension
            val apis = usedApis(file, bannedApis).map { "$name: teste não deve usar `$it`" }
            val collectors = usedApis(file, launchedCollectors).map {
                "$name: teste não deve usar `$it`; observe o Flow com Turbine"
            }
            val events = if (uiEventsOutsideTurbine.containsMatchIn(TestSources.code(file))) {
                listOf(
                    "$name: teste não deve ler `uiEvents` fora do Turbine; use `uiEvents.test { }`",
                )
            } else {
                emptyList()
            }
            val assertions = usedApis(file, listOf(languageAssertion)).map {
                "$name: teste não deve usar `$it`; asserte com o kluent"
            }
            apis + collectors + events + assertions + testUtilsOnlyViolations(file)
        }
        .sorted()

    private fun testUtilsOnlyViolations(file: KoFileDeclaration): List<String> {
        if (TestSources.isTestUtils(file)) return emptyList()
        val name = file.nameWithExtension
        val random = usedApis(file, randomSources).map {
            "$name: teste não deve usar `$it`; gere o valor pelo `faker` de testUtils"
        }
        val dispatchers = usedApis(file, dispatcherSwaps).map {
            "$name: teste não deve usar `$it`; anote a classe com `@ViewModelTest`"
        }
        return random + dispatchers
    }

    private fun usedApis(file: KoFileDeclaration, apis: List<Regex>): List<String> {
        val code = TestSources.code(file)
        return apis.flatMap { api -> api.findAll(code).map { it.value } }.distinct()
    }
}
