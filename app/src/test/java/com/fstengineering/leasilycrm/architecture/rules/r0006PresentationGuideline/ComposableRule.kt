package com.fstengineering.leasilycrm.architecture.rules.r0006PresentationGuideline

import com.fstengineering.leasilycrm.architecture.sources.ProductionSources
import com.fstengineering.leasilycrm.architecture.sources.TestSources
import com.lemonappdev.konsist.api.container.KoScope
import com.lemonappdev.konsist.api.declaration.KoFileDeclaration
import com.lemonappdev.konsist.api.declaration.KoFunctionDeclaration

object ComposableRule {
    private val material2 = Regex("""^androidx\.compose\.material\.(?!icons\b)""")
    private val unawareCollect = Regex("""\bcollectAsState\b""")
    private val stateType =
        Regex(
            """^(?:androidx\.compose\.runtime\.)?""" +
                """(?:(?:Mutable)?State<.*>|(?:Mutable)?(?:Int|Long|Float|Double)State)\??$""",
        )

    /** Nome que dispensa `modifier`: a tela ocupa a janela e o tema não desenha. */
    private val unplaceable = Regex(""".*(?:Screen|Theme)$""")

    /**
     * Avalia o código de produção:
     *
     * - `androidx.compose.material` não deve ser importado, salvo `icons`;
     * - `collectAsState` não deve ser usado;
     * - `@Composable` não deve receber `State` como parâmetro;
     * - o `@Composable` não privado que não declara retorno diferente de `Unit`, salvo `*Screen` e
     *   `*Theme`, deve declarar `modifier: Modifier = Modifier` como primeiro parâmetro com valor
     *   padrão;
     * - a função de topo que não é `@Composable` deve vir depois das que são.
     *
     * Violações em ordem alfabética, uma mensagem estável por violação; lista vazia = regra
     * respeitada.
     */
    fun violations(scope: KoScope): List<String> = scope.files
        .filter { ProductionSources.isProduction(it) }
        .flatMap { file ->
            val composables = file.functions(includeNested = true, includeLocal = true)
                .filter { isComposable(it) }

            apiViolations(file) + composables.flatMap { stateViolations(file, it) } +
                composables.mapNotNull { modifierViolation(file, it) } + orderViolations(file)
        }
        .sorted()

    private fun isComposable(function: KoFunctionDeclaration) =
        function.hasAnnotationWithName("Composable", "androidx.compose.runtime.Composable")

    private fun apiViolations(file: KoFileDeclaration) = listOfNotNull(
        ("${file.nameWithExtension}: `androidx.compose.material` não deve ser importado, salvo " +
            "`icons`; use `material3`")
            .takeIf { file.imports.any { material2.containsMatchIn(it.name) } },
        ("${file.nameWithExtension}: o estado deve ser lido com `collectAsStateWithLifecycle`, " +
            "não `collectAsState`")
            .takeIf { unawareCollect.containsMatchIn(TestSources.code(file)) },
    )

    private fun stateViolations(file: KoFileDeclaration, function: KoFunctionDeclaration) =
        function.parameters
            .filter { stateType.matches(it.type.name) }
            .map {
                "${file.nameWithExtension}: `${function.name}` deve receber o valor de " +
                    "`${it.name}`, não o `State`"
            }

    private fun modifierViolation(
        file: KoFileDeclaration,
        function: KoFunctionDeclaration,
    ): String? {
        val returnsValue = function.returnType?.name?.let { it != "Unit" } == true
        if (function.hasPrivateModifier || returnsValue) return null
        if (unplaceable.matches(function.name)) return null

        val firstDefault = function.parameters.firstOrNull { it.defaultValue != null }
        val isDeclared = firstDefault?.name == "modifier" &&
            firstDefault.type.name == "Modifier" && firstDefault.defaultValue == "Modifier"
        if (isDeclared) return null

        return "${file.nameWithExtension}: `${function.name}` deve declarar " +
            "`modifier: Modifier = Modifier` como primeiro parâmetro com valor padrão"
    }

    private fun orderViolations(file: KoFileDeclaration): List<String> {
        val functions = file.functions(includeNested = false, includeLocal = false)
        val lastComposable = functions.indexOfLast { isComposable(it) }

        return functions.take(lastComposable + 1)
            .filterNot { isComposable(it) }
            .map {
                "${file.nameWithExtension}: `${it.name}` deve vir depois dos `@Composable` do " +
                    "arquivo"
            }
    }
}
