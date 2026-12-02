package com.fstengineering.leasilycrm.architecture.rules.r0011ErrorHandlingGuideline

import com.fstengineering.leasilycrm.architecture.sources.ExecutableCode
import com.fstengineering.leasilycrm.architecture.sources.ProductionSources
import com.lemonappdev.konsist.api.container.KoScope

object DebugLogRule {
    private const val DEBUG_IF = """\bif\s*\(\s*(?:\w+\.)*BuildConfig\s*\.\s*DEBUG\s*\)"""
    private val call = Regex(
        """(?:\bandroid\.util\.)?\bLog\s*\.\s*(?:v|d|i|w|e|wtf|println)(?=\s*\()""",
    )
    private val guard = Regex("""$DEBUG_IF\s*$""")
    private val guardedBlock = Regex("""$DEBUG_IF\s*\{""")
    private val banned = listOf(
        Regex("""\bimport\s+android\.util\.Log(?:\s+as\b|\.(?:\w+|\*))"""),
        Regex("""\btypealias\s+\w+\s*=\s*(?:android\.util\.)?Log\b"""),
        Regex("""\bLog\s*::\s*\w+"""),
        Regex("""\bprintStackTrace\b"""),
        Regex("""(?<![.\w])(?<!fun )(?:println|print)(?=\s*\()"""),
        Regex("""\bkotlin\.io\.(?:println|print)\b"""),
        Regex("""(?<![\w)\]}?>])::(?:println|print)\b"""),
        Regex("""\bSystem\s*\.\s*(?:out|err)\b"""),
    )

    /**
     * Avalia o código de produção, porque o log de release expõe dado no aparelho:
     *
     * - `Log.v`, `d`, `i`, `w`, `e`, `wtf` e `println` só devem ser o corpo de
     *   `if (BuildConfig.DEBUG)`, na mesma instrução ou dentro do bloco;
     * - `android.util.Log` não deve ser renomeado por alias nem `typealias`, ter função importada
     *   nem referenciada por `::`;
     * - `printStackTrace`, `println`, `print`, `System.out` e `System.err` não devem ser usados,
     *   nem `println` e `print` por nome qualificado, import ou referência sem receptor.
     *
     * Violações em ordem alfabética, uma mensagem estável por violação; lista vazia = regra
     * respeitada.
     */
    fun violations(scope: KoScope): List<String> = scope.files
        .filter { ProductionSources.isProduction(it) }
        .flatMap { file ->
            val code = ExecutableCode.of(file.text)
            val others = banned.flatMap { regex -> regex.findAll(code).map { it.value }.toList() }

            (unguardedCalls(code) + others)
                .distinct()
                .map { "${file.nameWithExtension}: o log só deve rodar em debug, sem `$it`" }
        }
        .sorted()

    private fun unguardedCalls(code: String): List<String> {
        val blocks = guardedBlock.findAll(code)
            .map { it.range.last..closingBrace(code, open = it.range.last) }
            .toList()

        return call.findAll(code)
            .filterNot { match -> blocks.any { match.range.first in it } }
            .filterNot { guard.containsMatchIn(code.substring(0, it.range.first)) }
            .map { it.value.removePrefix("android.util.").filterNot(Char::isWhitespace) }
            .toList()
    }

    private fun closingBrace(code: String, open: Int): Int {
        var depth = 0

        for (index in open until code.length) {
            if (code[index] == '{') depth++
            if (code[index] == '}' && --depth == 0) return index
        }

        return code.length
    }
}
