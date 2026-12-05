package com.fstengineering.leasilycrm.rules.r0012CommentsGuideline

import com.fstengineering.leasilycrm.sources.KotlinComments

object CommentedCodeRule {
    private const val MODIFIERS =
        "(?:(?:private|internal|public|protected|override|suspend|lateinit|const|open|final|" +
            """abstract|inline|operator|infix|tailrec|external|actual|expect)\s+)*"""

    // Nome declarado, com o receptor e os genéricos que o antecedem
    private const val NAME = """(?:<.*>\s*)?(?:[\w.]+(?:<.*>)?\??\.)?\w+"""

    // Cada forma cobre a linha inteira ou exige a pontuação que a prosa não usa
    private val shapes = listOf(
        """$MODIFIERS(?:val|var)\s+(?:\([\w\s,]+\)|$NAME\??)\s*(?:[:=]|by\b).*""",
        """${MODIFIERS}fun\s+$NAME\s*\(.*""",
        """(?:\}\s*else\s+)?(?:(?:if|for|while)\s*\(|when\s*[({]).*""",
        """return(?:@\w+)?(?:\s+(?:[!"].*|\w+(?:\?\.|<|\.|\().*|\w+))?""",
        """import\s+\w+(?:\.\w+)+(?:\.\*)?(?:\s+as\s+\w+)?""",
        """@(?:\w+:)?(?:\w+\.)*[A-Z]\w*(?:\(.*|\s+$MODIFIERS(?:fun|val|var|class|object)\b.*)?""",
        """[})\]]+[,;]?""",
    ).map { Regex(pattern = it) }

    /**
     * Avalia os `.kt` e `.kts` dos [files], um mapa <caminho → conteúdo>:
     *
     * - a linha de `//` ou `/* … */` não deve ter forma de código: `val x =`, `fun f(`, `if (`,
     *   `for (`, `while (`, `when {`, `return x`, `import a.b`, `@Anotacao` ou só fechamentos
     *   como `}` e `)`. A palavra do Kotlin no meio da prosa fica livre, e o KDoc também.
     *
     * Violações em ordem de arquivo e linha, uma mensagem estável por linha; lista vazia = regra
     * respeitada.
     */
    fun violations(files: Map<String, String>): List<String> = files.toSortedMap()
        .filterKeys { it.endsWith(suffix = ".kt") || it.endsWith(suffix = ".kts") }
        .flatMap { (path, text) ->
            codeLines(text).map { "$path:$it: o código comentado deve ser removido" }
        }

    private fun codeLines(text: String) = KotlinComments.of(text)
        .filterNot { it.isKDoc }
        .flatMap { comment ->
            comment.text.lines().withIndex()
                .filter { isCode(content(it.value)) }
                .map { comment.line + it.index }
        }

    private fun content(line: String) = line.trim()
        .removePrefix("/*")
        .removeSuffix("*/")
        .trimStart('/', '*', ' ')
        .trimEnd()

    private fun isCode(content: String) = shapes.any { it.matches(input = content) }
}
