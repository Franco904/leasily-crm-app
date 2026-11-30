package com.fstengineering.leasilycrm.architecture.rules.r0007ApplicationGuideline

import com.fstengineering.leasilycrm.architecture.sources.ProductionSources
import com.lemonappdev.konsist.api.container.KoScope
import com.lemonappdev.konsist.api.declaration.KoClassDeclaration
import com.lemonappdev.konsist.api.declaration.KoFileDeclaration
import com.lemonappdev.konsist.api.declaration.KoFunctionDeclaration

object UseCaseRule {
    private val useCaseName = Regex("""\w+UseCase$""")
    private val verb = Regex("""^(?:Read|Write|Watch|Register|Undo|Sign)(?=[A-Z])""")
    private val useCasesPackage = listOf("application", "useCases")
    private val modelType = Regex("""(?:CommandModel|QueryModel)$""")
    private const val MAX_PARAMETERS = 3

    /**
     * Avalia o caso de uso na produção:
     *
     * - o `*UseCase` deve ficar direto em `application/useCases`;
     * - `application/useCases` deve declarar no topo só classes `*UseCase`, e os seus subpacotes,
     *   nada;
     * - o `*UseCase` deve ser classe concreta, sem supertipo, `data` nem `open`;
     * - deve ter como única função pública um `operator fun invoke`;
     * - não deve ter propriedade nem tipo aninhado público;
     * - deve começar por um verbo do conjunto fechado;
     * - o `invoke` deve receber até 3 parâmetros ou um único `CommandModel`/`QueryModel`.
     *
     * Violações em ordem alfabética, uma mensagem estável por violação; lista vazia = regra
     * respeitada.
     */
    fun violations(scope: KoScope): List<String> = scope.files
        .filter { ProductionSources.isProduction(it) }
        .flatMap { file -> packageViolations(file) }
        .sorted()

    private fun packageViolations(file: KoFileDeclaration): List<String> {
        val segments = ProductionSources.segmentsBelowRoot(file)
        val isRoot = segments.takeLast(2) == useCasesPackage
        if (isRoot) {
            return strangers(file, isRoot = true) +
                useCases(file).flatMap { shapeViolations(file, it) }
        }
        val isSubpackage = segments.windowed(2).any { it == useCasesPackage }

        return misplaced(file) + if (isSubpackage) strangers(file, isRoot = false) else emptyList()
    }

    private fun useCases(file: KoFileDeclaration) =
        file.classes(includeNested = false).filter { useCaseName.matches(it.name) }

    private fun misplaced(file: KoFileDeclaration): List<String> {
        val names = file.classes(includeNested = true).map { it.name } +
            file.interfaces(includeNested = true).map { it.name } +
            file.objects(includeNested = true).map { it.name }

        return names.filter { useCaseName.matches(it) }.map {
            "${file.nameWithExtension}: `$it` deve ficar em `application/useCases`"
        }
    }

    /**
     * Declarações de topo que não deveriam estar no pacote. Em subpacote ([isRoot] falso), o
     * `*UseCase` já é reportado por [misplaced].
     */
    private fun strangers(file: KoFileDeclaration, isRoot: Boolean): List<String> {
        val classes = file.classes(includeNested = false).map { it.name }
        val others = file.interfaces(includeNested = false).map { it.name } +
            file.objects(includeNested = false).map { it.name } +
            file.functions(includeNested = false, includeLocal = false).map { it.name } +
            file.properties(includeNested = false).map { it.name } +
            file.typeAliases.map { it.name }
        val names = classes.filterNot { useCaseName.matches(it) } +
            if (isRoot) others else others.filterNot { useCaseName.matches(it) }

        return names.map { stranger(file, it) }
    }

    private fun stranger(file: KoFileDeclaration, name: String) =
        "${file.nameWithExtension}: `application/useCases` deve declarar só classe " +
            "`*UseCase`, não `$name`"

    private fun shapeViolations(
        file: KoFileDeclaration,
        useCase: KoClassDeclaration,
    ): List<String> {
        val prefix = "${file.nameWithExtension}:"
        val name = useCase.name
        val functions = publicFunctions(useCase)
        val isConcrete = useCase.parents().isEmpty() &&
            !useCase.hasAbstractModifier &&
            !useCase.hasSealedModifier &&
            !useCase.hasDataModifier &&
            !useCase.hasOpenModifier
        val hasPublicProperty = (
            useCase.properties(includeNested = false) +
                visibleObjects(useCase).flatMap { it.properties(includeNested = false) }
            ).any { it.hasPublicOrDefaultModifier }

        return listOfNotNull(
            "$prefix `$name` deve ser classe concreta sem supertipo".takeUnless { isConcrete },
            ("$prefix `$name` deve ter como única função pública um `operator fun invoke`, sem " +
                "propriedade pública")
                .takeUnless { isSingleInvoke(functions) && !hasPublicProperty },
            ("$prefix `$name` deve começar por `Read`, `Write`, `Watch`, `Register`, `Undo` " +
                "ou `Sign`").takeUnless { verb.containsMatchIn(name) },
        ) + nestedTypes(useCase).map { stranger(file, it) } +
            functions.flatMap { parameterViolations(prefix, it) }
    }

    private fun isSingleInvoke(functions: List<KoFunctionDeclaration>): Boolean {
        val function = functions.singleOrNull() ?: return false

        return function.name == "invoke" && function.hasOperatorModifier
    }

    private fun parameterViolations(prefix: String, function: KoFunctionDeclaration): List<String> {
        val parameters = function.parameters
        val hasModel = parameters.any { modelType.containsMatchIn(it.type.name) }

        return listOfNotNull(
            ("$prefix `${function.name}` deve receber um único `CommandModel` ou `QueryModel` " +
                "no lugar de 4 ou mais parâmetros").takeIf { parameters.size > MAX_PARAMETERS },
            ("$prefix `${function.name}` deve receber o `CommandModel` ou `QueryModel` como " +
                "único parâmetro")
                .takeIf { hasModel && parameters.size in 2..MAX_PARAMETERS },
        )
    }

    /** Funções da classe e dos seus objetos visíveis: cada uma é um ponto de entrada. */
    private fun publicFunctions(useCase: KoClassDeclaration) =
        (
            useCase.functions(includeNested = false, includeLocal = false) +
                visibleObjects(useCase)
                    .flatMap { it.functions(includeNested = false, includeLocal = false) }
            ).filter { it.hasPublicOrDefaultModifier }

    private fun visibleObjects(useCase: KoClassDeclaration) =
        useCase.objects(includeNested = false).filter { it.hasPublicOrDefaultModifier }

    /** Tipos aninhados visíveis; o `companion object` conta pelos membros que expõe. */
    private fun nestedTypes(useCase: KoClassDeclaration) =
        useCase.classes(includeNested = false)
            .filter { it.hasPublicOrDefaultModifier }
            .map { it.name } +
            useCase.interfaces(includeNested = false)
                .filter { it.hasPublicOrDefaultModifier }
                .map { it.name } +
            visibleObjects(useCase).filterNot { it.hasCompanionModifier }.map { it.name }
}
