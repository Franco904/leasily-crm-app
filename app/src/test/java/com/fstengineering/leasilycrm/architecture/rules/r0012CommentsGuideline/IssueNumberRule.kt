package com.fstengineering.leasilycrm.architecture.rules.r0012CommentsGuideline

import com.fstengineering.leasilycrm.architecture.sources.Comments

object IssueNumberRule {
    // Cor não é número: a de seis dígitos (`#000000`) passa do limite e a com letra (`#00696B`) cai
    // pela letra emendada.
    private val issueNumber = Regex(pattern = """#\d{1,5}(?![\p{L}\d_])|\bissues/\d+""")

    /**
     * Avalia os comentários dos [files], um mapa <caminho → conteúdo>, nos tipos que o `Comments`
     * cobre:
     *
     * - o comentário não deve citar número de issue, como `#<número>` (até cinco dígitos) ou
     *   `issues/<número>`.
     *
     * Violações em ordem de arquivo e linha, uma mensagem estável por linha; lista vazia = regra
     * respeitada.
     */
    fun violations(files: Map<String, String>): List<String> = files.toSortedMap()
        .flatMap { (path, text) ->
            citingLines(path, text).map { "$path:$it: o comentário não deve citar número de issue" }
        }

    private fun citingLines(path: String, text: String) = Comments.of(path, text)
        .flatMap { comment ->
            comment.text.lines().withIndex()
                .filter { issueNumber.containsMatchIn(input = it.value) }
                .map { comment.line + it.index }
        }
        .distinct()
}
