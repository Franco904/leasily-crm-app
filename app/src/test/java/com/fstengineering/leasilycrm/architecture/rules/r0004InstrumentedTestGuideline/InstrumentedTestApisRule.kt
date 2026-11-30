package com.fstengineering.leasilycrm.architecture.rules.r0004InstrumentedTestGuideline

import com.fstengineering.leasilycrm.architecture.sources.TestSources
import com.lemonappdev.konsist.api.container.KoScope
import com.lemonappdev.konsist.api.declaration.KoFileDeclaration

object InstrumentedTestApisRule {
    private const val BASE_CLASS = "IntegrationTest"
    private const val BASE_FILE =
        "/com/fstengineering/leasilycrm/testUtils/$BASE_CLASS.kt"

    private val databaseLifecycle = mapOf(
        "inMemoryDatabaseBuilder" to Regex("""\binMemoryDatabaseBuilder\b"""),
        "databaseBuilder" to Regex("""\bdatabaseBuilder\b"""),
        "close" to Regex("""\.\s*close\s*\("""),
    )
    private val instrumentationContext =
        Regex("""\b(InstrumentationRegistry|getInstrumentation|targetContext)\b""")
    private val otherCoroutineRunner = Regex(
        """\brunTest\b|\brunBlocking\b(?!\s*(<[^()]*>)?\s*\(\s*Dispatchers\.Default\s*\))""",
    )
    private val rawReadCall = Regex("""\b(rawQuery|query|simpleQueryFor\w+)\s*\(""")
    private val rawReadSql = Regex("""^"+\s*(SELECT|PRAGMA)\b""", RegexOption.IGNORE_CASE)
    private val indexedAccess = Regex(
        """\[\s*\d+\s*]|\.(get|getOrNull|getOrElse)\s*\(\s*\d|\.elementAt\w*\s*\(""",
    )
    private val watchName = Regex("""watch([A-Z]\w*)?""")
    private val endAccess = Regex("""\b(first|firstOrNull|last|lastOrNull)\s*\(\s*\)""")

    /**
     * Avalia o teste instrumentado:
     *
     * - a classe com teste deve estender `IntegrationTest`;
     * - só `IntegrationTest.kt` deve montar o banco e chamar `close` (qualquer `.close(` conta);
     * - o `Context` não deve ser obtido pela instrumentação;
     * - a coroutine só deve rodar em `runBlocking(Dispatchers.Default)`;
     * - o banco não deve ser lido por SQL cru (chamada `query`, `rawQuery` ou `simpleQueryFor…`, ou
     *   texto iniciado por `SELECT` ou `PRAGMA`);
     * - o item não deve ser acessado pela posição (o `first()` direto de `watch…(…)` é permitido).
     *
     * Violações em ordem alfabética, uma mensagem estável por violação; lista vazia = regra
     * respeitada.
     */
    fun violations(scope: KoScope): List<String> = scope.files
        .filter { TestSources.isInstrumented(it) }
        .flatMap { violationsOf(it) }
        .sorted()

    private fun violationsOf(file: KoFileDeclaration): List<String> {
        val name = file.nameWithExtension
        val code = TestSources.code(file).lines()
            .filterNot { it.trimStart().startsWith("import ") }
            .joinToString("\n")

        return baseClassViolations(file) +
            databaseViolations(file, code) +
            instrumentationContext.findAll(code).map { it.value }.distinct().map {
                "$name: teste instrumentado não deve usar `$it`; " +
                    "use `ApplicationProvider.getApplicationContext`"
            } +
            listOfNotNull(
                "$name: coroutine de teste instrumentado só deve rodar em `runBlocking(Dispatchers.Default)`"
                    .takeIf { otherCoroutineRunner.containsMatchIn(code) },
                ("$name: teste instrumentado não deve ler o banco com SQL cru; " +
                    "valide por um DataSource de leitura")
                    .takeIf { readsRawSql(file, code) },
                "$name: teste instrumentado não deve acessar item pela posição; compare sem ordem"
                    .takeIf { accessesByPosition(code) },
            )
    }

    private fun baseClassViolations(file: KoFileDeclaration): List<String> = file
        .classes(includeNested = true)
        .filter { cls ->
            cls.functions(includeNested = false).any { TestSources.isTestFunction(it) } &&
                !cls.hasParentWithName(BASE_CLASS, indirectParents = true)
        }
        .map { "${file.nameWithExtension}: `${it.name}` deve estender `$BASE_CLASS`" }

    private fun databaseViolations(file: KoFileDeclaration, code: String): List<String> {
        if (file.path.endsWith(BASE_FILE)) return emptyList()
        return databaseLifecycle
            .filterValues { it.containsMatchIn(code) }
            .keys
            .map { "${file.nameWithExtension}: `$it` só deve existir em `$BASE_CLASS.kt`" }
    }

    private fun readsRawSql(file: KoFileDeclaration, code: String) =
        rawReadCall.containsMatchIn(code) ||
            TestSources.literals(file).any { rawReadSql.containsMatchIn(it) }

    /** O `first()` de um Flow aberto por `watch…(…)` lê o primeiro valor, não uma posição. */
    private fun accessesByPosition(code: String) = indexedAccess.containsMatchIn(code) ||
        endAccess.findAll(code).any {
            it.groupValues[1] != "first" || !followsWatchCall(code.substring(0, it.range.first))
        }

    private fun followsWatchCall(before: String): Boolean {
        val dotted = before.trimEnd()
        if (!dotted.endsWith('.')) return false
        val receiver = dotted.dropLast(1).removeSuffix("?").trimEnd()
        if (!receiver.endsWith(')')) return false

        var depth = 0
        for (i in receiver.indices.reversed()) {
            when (receiver[i]) {
                ')' -> depth++
                '(' -> if (--depth == 0) {
                    return receiver.substring(0, i).trimEnd()
                        .takeLastWhile { it.isLetterOrDigit() || it == '_' }
                        .matches(watchName)
                }
            }
        }
        return false
    }
}
