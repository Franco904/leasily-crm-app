package com.fstengineering.leasilycrm.rules.r0001CrossCutting

import com.fstengineering.leasilycrm.sources.ProductionSources
import com.lemonappdev.konsist.api.container.KoScope
import com.lemonappdev.konsist.api.declaration.KoBaseDeclaration
import com.lemonappdev.konsist.api.declaration.KoFileDeclaration
import com.lemonappdev.konsist.api.declaration.KoFunctionDeclaration
import com.lemonappdev.konsist.api.provider.KoNameProvider
import com.lemonappdev.konsist.api.provider.modifier.KoVisibilityModifierProvider

object MapperRule {
    private val collections = setOf(
        "List", "ImmutableList", "PersistentList", "Set", "ImmutableSet", "PersistentSet", "Map",
        "ImmutableMap", "PersistentMap", "Flow", "AppResult",
    )
    private val modelMapperName =
        Regex("""to\w*(?:ReadModel|CommandModel|QueryModel|Orm|UiState)s?(?:List|Set|Map)?""")

    /**
     * Avalia as declarações de topo da produção:
     *
     * - em `mappers/`, a declaração não privada deve ser extension function;
     * - em `mappers/`, a extension function não privada deve se chamar `to<TipoDoRetorno>`, com o
     *   tipo do elemento quando o retorno é coleção, `Flow` ou `AppResult`, e `s`, `List`, `Set`
     *   ou `Map` no plural; o nome de model (`to*ReadModel`, `to*CommandModel`, `to*QueryModel`,
     *   `to*Orm` e `to*UiState`) também vale;
     * - a extension function `to*ReadModel`, `to*CommandModel`, `to*QueryModel`, `to*Orm` ou
     *   `to*UiState`, também no plural ou seguida de `List`, `Set` ou `Map`, deve ficar em
     *   `mappers/`.
     *
     * Violações em ordem alfabética, uma mensagem estável por violação; lista vazia = regra
     * respeitada.
     */
    fun violations(scope: KoScope): List<String> = scope.files
        .filter { ProductionSources.isProduction(it) }
        .flatMap { file ->
            if ("mappers" in ProductionSources.segmentsBelowRoot(file)) {
                shapeViolations(file)
            } else {
                locationViolations(file)
            }
        }
        .sorted()

    private fun shapeViolations(file: KoFileDeclaration): List<String> {
        val declarations: List<KoBaseDeclaration> = file.classes(includeNested = false) +
            file.interfaces(includeNested = false) +
            file.objects(includeNested = false) +
            topLevelFunctions(file).filterNot { isExtension(it) } +
            file.properties(includeNested = false) +
            file.typeAliases

        val shape = declarations
            .filterNot { (it as KoVisibilityModifierProvider).hasPrivateModifier }
            .map {
                "${file.nameWithExtension}: `${(it as KoNameProvider).name}` não cabe em " +
                    "`mappers/`: o que não é `private` deve ser extension function"
            }
        val names = topLevelFunctions(file)
            .filter { isExtension(it) && !it.hasPrivateModifier }
            .mapNotNull { nameViolation(file, it) }

        return shape + names
    }

    private fun nameViolation(file: KoFileDeclaration, function: KoFunctionDeclaration): String? {
        val returned = function.returnType?.text?.trim()?.removeSuffix("?") ?: return null
        val outer = returned.substringBefore('<').substringAfterLast('.')
        val inner = returned.substringAfter('<', "").substringBeforeLast('>')
            .substringBefore(',').trim().removeSuffix("?").substringBefore('<')
            .substringAfterLast('.')
        val type = if (outer in collections && inner.isNotEmpty()) inner else outer
        val allowed = listOf("", "s", "List", "Set", "Map").map { "to$type$it" }

        if (function.name in allowed || modelMapperName.matches(function.name)) return null

        return "${file.nameWithExtension}: `${function.name}` deve se chamar `to$type`"
    }

    private fun locationViolations(file: KoFileDeclaration) = topLevelFunctions(file)
        .filter { isExtension(it) && modelMapperName.matches(it.name) }
        .map {
            "${file.nameWithExtension}: `${it.name}` converte model e deve ficar em `mappers/`"
        }

    private fun topLevelFunctions(file: KoFileDeclaration) =
        file.functions(includeNested = false, includeLocal = false)

    private fun isExtension(function: KoFunctionDeclaration) = function.receiverType != null
}
