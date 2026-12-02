package com.fstengineering.leasilycrm.architecture.rules.r0011ErrorHandlingGuideline

import com.fstengineering.leasilycrm.architecture.sources.ExecutableCode
import com.lemonappdev.konsist.api.container.KoScope

object ErrorWhenRule {
    private const val ERROR = "BaseError|ApplicationError|DomainError|ValidationErrors"
    private val keyword = Regex("""\bwhen\b""")
    private val elseBranch = Regex("""(?:^|;)\s*else\s*->""", RegexOption.MULTILINE)
    private val errorBranch = Regex(
        // o tipo ou o caso no começo da condição, ou depois de `is`, `==` ou `!=`
        """(?:(?:^|;|,|==|!=)\s*|\bis\s+)(?:\w+\.)*?(?:$ERROR)\b[\w.]*[^\n;]*?(?:->|,\s*$)""",
        RegexOption.MULTILINE,
    )

    /**
     * Avalia o código de todos os source sets, porque o `else` cala o aviso do compilador quando
     * surge um erro novo:
     *
     * - `when` com condição sobre `BaseError`, `ApplicationError`, `DomainError` ou
     *   `ValidationErrors`, escrita com o nome do tipo e fora de parênteses, não deve ter ramo
     *   `else`.
     *
     * Violações em ordem alfabética, uma mensagem estável por violação; lista vazia = regra
     * respeitada.
     */
    fun violations(scope: KoScope): List<String> = scope.files
        .filter { "/src/" in it.path }
        .filter { file ->
            val code = ExecutableCode.of(file.text)

            keyword.findAll(code).any { hasForbiddenElse(branchesOf(code, it.range.last + 1)) }
        }
        .map { "${it.nameWithExtension}: o `when` sobre o erro deve listar os casos, sem `else`" }
        .sorted()

    private fun hasForbiddenElse(branches: String) =
        elseBranch.containsMatchIn(branches) && errorBranch.containsMatchIn(branches)

    private fun branchesOf(code: String, from: Int): String {
        // devolve os ramos do `when` sem o conteúdo de parênteses, chaves e colchetes: sobram as
        // condições e o corpo que não está entre eles
        var index = from
        var depth = 0
        // pula o sujeito, entre parênteses, até a chave que abre os ramos
        while (index < code.length && (depth > 0 || code[index] != '{')) {
            if (code[index] == '(') depth++
            if (code[index] == ')') depth--
            index++
        }

        val branches = StringBuilder()
        depth = 0
        while (++index < code.length && depth >= 0) {
            val char = code[index]
            if (char in ")}]") depth--
            if (depth == 0) branches.append(char)
            if (char in "({[") depth++
        }

        return branches.toString()
    }
}
