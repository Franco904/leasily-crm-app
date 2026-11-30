package com.fstengineering.leasilycrm.architecture.rules.r0001CrossCutting

import com.fstengineering.leasilycrm.architecture.sources.ExecutableCode
import com.fstengineering.leasilycrm.architecture.sources.ProductionSources
import com.lemonappdev.konsist.api.container.KoScope
import com.lemonappdev.konsist.api.declaration.KoFileDeclaration

object ExceptionCatchRule {
    private val capture = Regex("""\btry(?=\s*\{)|\brunCatching\b|\.\s*catch\b|\bcatch(?=\s*\{)""")
    private val guarded = setOf("domain", "application")

    /**
     * Avalia `domain/`, `application/` e o arquivo que declara `@Dao`, porque a exceção de
     * biblioteca é capturada na infra:
     *
     * - não devem usar `try`, `runCatching` nem `.catch`.
     *
     * Violações em ordem alfabética, uma mensagem estável por violação; lista vazia = regra
     * respeitada.
     */
    fun violations(scope: KoScope): List<String> = scope.files
        .filter { ProductionSources.isProduction(it) && isGuarded(it) }
        .flatMap { file ->
            capture.findAll(ExecutableCode.of(file.text))
                .map { it.value.filterNot(Char::isWhitespace) }
                .distinct()
                .map {
                    "${file.nameWithExtension}: a exceção de biblioteca é capturada na infra, " +
                        "sem `$it`"
                }
                .toList()
        }
        .sorted()

    private fun isGuarded(file: KoFileDeclaration) =
        ProductionSources.segmentsBelowRoot(file).any { it in guarded } ||
            file.classes(includeNested = true).any { it.hasAnnotationWithName("Dao") } ||
            file.interfaces(includeNested = true).any { it.hasAnnotationWithName("Dao") }
}
