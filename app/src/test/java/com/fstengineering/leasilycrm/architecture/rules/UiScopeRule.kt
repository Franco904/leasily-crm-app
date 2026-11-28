package com.fstengineering.leasilycrm.architecture.rules

import com.fstengineering.leasilycrm.architecture.sources.ProductionSources
import com.fstengineering.leasilycrm.architecture.sources.TestSources
import com.lemonappdev.konsist.api.container.KoScope
import com.lemonappdev.konsist.api.declaration.KoFileDeclaration

object UiScopeRule {
    private const val COLLABORATOR = "(?:DataSource|Adapter|UseCase|Storage)"
    private val lifecycleScope = Regex("""\blifecycleScope\b""")
    private val scopeName = Regex(
        """\b(\w+)\s*(?:=\s*rememberCoroutineScope\s*\(|:\s*CoroutineScope\b)""",
    )
    private val typedCollaborator = Regex("""\b(\w+)\s*:\s*\w*$COLLABORATOR\b""")
    private val namedCollaborator =
        Regex("""\b(?:\w*[vV]iewModel|\w*$COLLABORATOR|[dD]ataSource|[aA]dapter|[uU]seCase)\b""")

    /**
     * A produção não deve usar `lifecycleScope`, e o `launch` de um escopo de composição
     * (`rememberCoroutineScope` ou `CoroutineScope` recebido) não deve citar `ViewModel` nem
     * colaborador (`*DataSource`, `*Adapter`, `*UseCase`, `*Storage`): o escopo é cancelado na
     * recriação da tela.
     *
     * Violações em ordem alfabética, uma mensagem estável por violação; lista vazia = regra
     * respeitada.
     */
    fun violations(scope: KoScope): List<String> = scope.files
        .filter { ProductionSources.isProduction(it) }
        .flatMap { lifecycleViolations(it) + launchViolations(it) }
        .sorted()

    private fun lifecycleViolations(file: KoFileDeclaration) = listOfNotNull(
        ("${file.nameWithExtension}: `lifecycleScope` não deve ser usado; lance no " +
            "`viewModelScope`")
            .takeIf { lifecycleScope.containsMatchIn(TestSources.code(file)) },
    )

    private fun launchViolations(file: KoFileDeclaration): List<String> {
        val code = TestSources.code(file)
        val scopes = scopeName.findAll(code).map { it.groupValues[1] }.toSet() +
            "rememberCoroutineScope\\s*\\(\\s*\\)"
        val collaborators = typedCollaborator.findAll(code).map { it.groupValues[1] }.toSet()
        val launch =
            Regex("""(?<![.\w])(?:${scopes.joinToString("|")})\s*\.\s*(?:launch|async)\b""")

        return launch.findAll(code)
            .flatMap { match ->
                val call = callText(code, match.range.last + 1)
                namedCollaborator.findAll(call).map { it.value } +
                    collaborators.filter { Regex("""\b$it\b""").containsMatchIn(call) }
            }
            .distinct()
            .map {
                "${file.nameWithExtension}: o `launch` de escopo de composição não deve usar " +
                    "`$it`; a tela lança no `viewModelScope`"
            }
            .toList()
    }

    /** Argumentos e lambda da chamada que começa em [from]. */
    private fun callText(code: String, from: Int): String {
        var end = from
        while (true) {
            var open = end
            while (open < code.length && code[open].isWhitespace()) open++
            if (code.getOrNull(open) != '(' && code.getOrNull(open) != '{') break
            end = closing(code, open) + 1
        }
        return code.substring(from, end)
    }

    private fun closing(code: String, open: Int): Int {
        var depth = 0
        for (index in open..code.lastIndex) {
            if (code[index] in "([{") depth++
            if (code[index] in ")]}" && --depth == 0) return index
        }
        return code.lastIndex
    }
}
