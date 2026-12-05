package com.fstengineering.leasilycrm.rules.r0012CommentsGuideline

import com.fstengineering.leasilycrm.sources.ExecutableCode
import com.fstengineering.leasilycrm.sources.ProductionSources
import com.lemonappdev.konsist.api.container.KoScope

object MaskingKDocRule {
    private val masking = Regex(pattern = """\b(?:logMasked|maskFailure)\s*[({<]""")

    /**
     * Avalia o código de produção:
     *
     * - a função visível (nem `private` nem `protected`) que chama `logMasked` ou `maskFailure` deve
     *   ter KDoc, porque o chamador não vê a falha que ela esconde. A chamada de uma função local
     *   conta para a função que a contém.
     *
     * Violações em ordem alfabética, uma mensagem estável por função; lista vazia = regra
     * respeitada.
     */
    fun violations(scope: KoScope): List<String> = scope.files
        .filter { ProductionSources.isProduction(it) }
        .flatMap { file ->
            file.functions(includeNested = true, includeLocal = false)
                .filterNot { it.hasPrivateModifier || it.hasProtectedModifier }
                .filter { !it.hasKDoc && masking.containsMatchIn(ExecutableCode.of(it.text)) }
                .map {
                    "${file.nameWithExtension}: a função `${it.name}` mascara a falha e deve " +
                        "declarar a degradação no KDoc"
                }
        }
        .sorted()
}
