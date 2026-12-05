package com.fstengineering.leasilycrm.rules.r0012CommentsGuideline

import com.fstengineering.leasilycrm.sources.ExecutableCode
import com.fstengineering.leasilycrm.sources.ProductionSources
import com.lemonappdev.konsist.api.container.KoScope
import com.lemonappdev.konsist.api.declaration.KoFileDeclaration

object MaskingKDocRule {
    // O nome depois de `fun` é a declaração, não a chamada
    private val masking = Regex(pattern = """(?<!fun )\b(?:logMasked|maskFailure)\s*[({<]""")
    private val anonymousObject = Regex(pattern = """\bobject\s*[:{]""")

    /**
     * Avalia o código de produção:
     *
     * - a função visível (nem `private` nem `protected`) que chama `logMasked` ou `maskFailure` deve
     *   ter KDoc, porque o chamador não vê a falha que ela esconde. A chamada de uma função local
     *   conta para a função que a contém;
     * - a propriedade não deve mascarar a falha dentro de um objeto anônimo: ali a degradação não
     *   tem uma função nomeada onde ser declarada.
     *
     * Violações em ordem alfabética, uma mensagem estável por violação; lista vazia = regra
     * respeitada.
     */
    fun violations(scope: KoScope): List<String> = scope.files
        .filter { ProductionSources.isProduction(it) }
        .flatMap { functionViolations(it) + propertyViolations(it) }
        .sorted()

    private fun functionViolations(file: KoFileDeclaration) =
        file.functions(includeNested = true, includeLocal = false)
            .filterNot { it.hasPrivateModifier || it.hasProtectedModifier }
            .filter { !it.hasKDoc && masks(it.text) }
            .map {
                "${file.nameWithExtension}: a função `${it.name}` mascara a falha e deve " +
                    "declarar a degradação no KDoc"
            }

    private fun propertyViolations(file: KoFileDeclaration) =
        file.properties(includeNested = true)
            .filter { masks(it.text) && anonymousObject.containsMatchIn(ExecutableCode.of(it.text)) }
            .map {
                "${file.nameWithExtension}: a propriedade `${it.name}` não deve mascarar a falha " +
                    "em objeto anônimo"
            }

    private fun masks(text: String) = masking.containsMatchIn(ExecutableCode.of(text))
}
