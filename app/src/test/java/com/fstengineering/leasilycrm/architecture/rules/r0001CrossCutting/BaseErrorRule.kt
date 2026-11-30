package com.fstengineering.leasilycrm.architecture.rules.r0001CrossCutting

import com.fstengineering.leasilycrm.architecture.sources.ExecutableCode
import com.fstengineering.leasilycrm.architecture.sources.ProductionSources
import com.lemonappdev.konsist.api.container.KoScope
import com.lemonappdev.konsist.api.declaration.KoFileDeclaration
import com.lemonappdev.konsist.api.provider.KoNameProvider
import com.lemonappdev.konsist.api.provider.KoParentProvider

object BaseErrorRule {
    private const val BASE = "BaseError"
    private val catalogPackage = listOf("core", "domain", "utils")
    private val catalog = setOf("ApplicationError", "DomainError", "ValidationErrors")
    private val anonymous = Regex("""\bobject\s*:[^{}=]*\bBaseError\b""")
    private val alias = Regex("""\bimport\s+[\w.]*\bBaseError\s+as\b""")
    private val property = Regex("""\bva[lr]\s+(\w+)\s*(?::\s*([^=,)\n{}]+))?""")
    private val exception = Regex("""\b(?:Throwable|\w*Exception)\b""")

    /**
     * Avalia o código de produção:
     *
     * - `BaseError` só deve ter os subtipos diretos `ApplicationError`, `DomainError` e
     *   `ValidationErrors`;
     * - os três devem ser declarados no topo de arquivo em `core/domain/utils`;
     * - `BaseError` não deve ser implementado por `object` anônimo nem renomeado por alias de
     *   import;
     * - `BaseError` e os três não carregam mensagem, causa nem exceção: toda propriedade deles é de
     *   tipo `DomainError`.
     *
     * Violações em ordem alfabética, uma mensagem estável por violação; lista vazia = regra
     * respeitada.
     */
    fun violations(scope: KoScope): List<String> = scope.files
        .filter { ProductionSources.isProduction(it) }
        .flatMap { subtypeViolations(it) + causeViolations(it) }
        .sorted()

    private fun subtypeViolations(file: KoFileDeclaration): List<String> {
        val declarations = file.classes(includeNested = true) +
            file.interfaces(includeNested = true) +
            file.objects(includeNested = true)
        val subtypes = declarations
            .filterIsInstance<KoParentProvider>()
            .filter { declaration ->
                declaration.parents().any { it.name.substringAfterLast('.') == BASE }
            }
            .map { it as KoNameProvider }
            .filterNot { it.name in catalog && isTopLevelCatalog(file, it.name) }
            .map { it.name }
        val code = ExecutableCode.of(file.text)
        val others = listOfNotNull(
            "object".takeIf { anonymous.containsMatchIn(code) },
            "import as".takeIf { alias.containsMatchIn(code) },
        )

        return (subtypes + others).map {
            "${file.nameWithExtension}: `$BASE` só tem os subtipos do catálogo, sem `$it`"
        }
    }

    private fun isTopLevelCatalog(file: KoFileDeclaration, name: String): Boolean {
        val topLevel = file.classes(includeNested = false).map { it.name } +
            file.interfaces(includeNested = false).map { it.name }

        return ProductionSources.segmentsBelowRoot(file) == catalogPackage && name in topLevel
    }

    private fun causeViolations(file: KoFileDeclaration): List<String> {
        val declarations = file.classes(includeNested = false).map { it.name to it.text } +
            file.interfaces(includeNested = false).map { it.name to it.text }

        return declarations
            .filter { (name) -> name in catalog + BASE && isTopLevelCatalog(file, name) }
            .flatMap { (_, text) ->
                val code = ExecutableCode.of(text)
                val properties = property.findAll(code)
                    .filterNot { "DomainError" in it.groupValues[2] }
                    .map { it.groupValues[1] }

                (properties + exception.findAll(code).map { it.value }).distinct().toList()
            }
            .map {
                "${file.nameWithExtension}: o erro não carrega mensagem nem causa, sem `$it`"
            }
    }
}
