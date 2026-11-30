package com.fstengineering.leasilycrm.architecture.rules.r0001CrossCutting

import com.fstengineering.leasilycrm.architecture.sources.ProductionSources
import com.lemonappdev.konsist.api.container.KoScope
import com.lemonappdev.konsist.api.declaration.KoFileDeclaration

object ModelPackageRule {
    private val suffix = Regex("""(?:ReadModel|CommandModel|QueryModel|Orm|UiState)$""")

    /**
     * Avalia o tipo de produção (inclusive `typealias`), cujo sufixo fixa o pacote:
     *
     * - `*ReadModel`, `*CommandModel` e `*QueryModel` devem ficar em `application/models`;
     * - `*Orm` deve ficar em `infra/`;
     * - `*UiState` deve ficar em `presentation/` (no módulo sem camadas, em qualquer pacote que não
     *   seja `di`).
     *
     * Violações em ordem alfabética, uma mensagem estável por violação; lista vazia = regra
     * respeitada.
     */
    fun violations(scope: KoScope): List<String> = scope.files
        .filter { ProductionSources.isProduction(it) }
        .flatMap { file ->
            declaredTypes(file).mapNotNull { name ->
                val kind = suffix.find(name)?.value ?: return@mapNotNull null
                val home = misplacedFrom(file, kind) ?: return@mapNotNull null
                "${file.nameWithExtension}: `$name` deve ficar em `$home`"
            }
        }
        .sorted()

    private fun declaredTypes(file: KoFileDeclaration) =
        file.classes(includeNested = true).map { it.name } +
            file.interfaces(includeNested = true).map { it.name } +
            file.objects(includeNested = true).map { it.name } +
            file.typeAliases.map { it.name }

    /** O pacote em que o sufixo [kind] deveria estar, ou `null` quando o arquivo já está nele. */
    private fun misplacedFrom(file: KoFileDeclaration, kind: String): String? {
        val layer = ProductionSources.layerOf(ProductionSources.segmentsBelowRoot(file))

        return when (kind) {
            "Orm" -> "infra/".takeUnless { layer == "infra" }
            "UiState" -> "presentation/".takeUnless { layer == "presentation" }
            else -> "application/models".takeUnless { ProductionSources.isApplicationModels(file) }
        }
    }
}
