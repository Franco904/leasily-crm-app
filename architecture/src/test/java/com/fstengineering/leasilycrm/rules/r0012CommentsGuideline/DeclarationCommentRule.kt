package com.fstengineering.leasilycrm.rules.r0012CommentsGuideline

import com.fstengineering.leasilycrm.sources.KotlinComments

object DeclarationCommentRule {
    private val keywords = setOf("class", "interface", "object", "fun", "package", "import")

    /**
     * Avalia os `.kt` e `.kts` dos [files], um mapa <caminho → conteúdo>:
     *
     * - `//` ou `/* … */` não deve vir logo acima de classe, interface, objeto, função, `package`
     *   ou `import`: ali o comentário é KDoc ou vira nome. A linha em branco os separa.
     *
     * Violações em ordem de arquivo e linha, uma mensagem estável por comentário; lista vazia =
     * regra respeitada.
     */
    fun violations(files: Map<String, String>): List<String> = files.toSortedMap()
        .filterKeys { it.endsWith(suffix = ".kt") || it.endsWith(suffix = ".kts") }
        .flatMap { (path, text) ->
            KotlinComments.of(text)
                .filter { !it.isKDoc && it.isRightAbove && it.declaration?.keyword in keywords }
                .map { "$path:${it.line}: o comentário acima da declaração deve ser KDoc ou virar nome" }
        }
}
