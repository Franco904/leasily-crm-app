package com.fstengineering.leasilycrm.rules.r0012CommentsGuideline

import com.fstengineering.leasilycrm.sources.Comments
import com.fstengineering.leasilycrm.sources.ExecutableCode

object TodoRule {
    // Limite de palavra escrito à mão: o `\b` não trata letra acentuada igual em todo JDK
    private val marker = Regex(pattern = """(?<![\p{L}\d_])(?:TODO|FIXME|HACK|XXX)(?![\p{L}\d_])""")
    private val api = Regex(pattern = """(?<![\p{L}\d_])TODO(?![\p{L}\d_])""")
    private val backticked = Regex(pattern = """`[^`\n]*`""")

    /**
     * Avalia os [files], um mapa <caminho → conteúdo>:
     *
     * - o comentário, nos tipos que o `Comments` cobre, não deve ter `TODO`, `FIXME`, `HACK` ou
     *   `XXX` fora de crases (entre crases o marcador é o nome de uma API);
     * - o código Kotlin não deve usar `TODO`, em camada nenhuma.
     *
     * Violações em ordem de arquivo e linha, uma mensagem estável por violação; lista vazia = regra
     * respeitada.
     */
    fun violations(files: Map<String, String>): List<String> = files.toSortedMap()
        .flatMap { (path, text) -> commentViolations(path, text) + codeViolations(path, text) }

    private fun commentViolations(path: String, text: String) = Comments.of(path, text)
        .flatMap { comment ->
            comment.text.lines().withIndex()
                .filter { marker.containsMatchIn(input = it.value.replace(backticked, "")) }
                .map { comment.line + it.index }
        }
        .distinct()
        .map { "$path:$it: o comentário não deve registrar TODO" }

    private fun codeViolations(path: String, text: String): List<String> {
        val isKotlin = path.endsWith(".kt") || path.endsWith(".kts")

        // Entre crases o nome é o mesmo identificador, e o `ExecutableCode` o descartaria
        val code = ExecutableCode.of(text.replace(oldValue = "`TODO`", newValue = "TODO"))

        if (!isKotlin || !api.containsMatchIn(input = code)) return emptyList()

        return listOf("$path: o código não deve usar `TODO`")
    }
}
