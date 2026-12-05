package com.fstengineering.leasilycrm.rules.r0012CommentsGuideline

import com.fstengineering.leasilycrm.sources.Declaration
import com.fstengineering.leasilycrm.sources.KotlinComments

object HiddenKDocRule {
    /**
     * Avalia os `.kt` dos [files], um mapa <caminho → conteúdo>:
     *
     * - a declaração `private` ou `protected` não deve ter KDoc: o contrato é de quem é visível, e
     *   a escondida se explica pelo nome ou por `//` no corpo.
     *
     * Violações em ordem de arquivo e linha, uma mensagem estável por KDoc; lista vazia = regra
     * respeitada.
     */
    fun violations(files: Map<String, String>): List<String> = files.toSortedMap()
        .filterKeys { it.endsWith(suffix = ".kt") }
        .flatMap { (path, text) ->
            KotlinComments.of(text)
                .filter { it.isKDoc && isHidden(it.declaration) }
                .map { "$path:${it.line}: declaração `private` ou `protected` não deve ter KDoc" }
        }

    private fun isHidden(declaration: Declaration?) =
        declaration?.modifiers.orEmpty().any { it == "private" || it == "protected" }
}
