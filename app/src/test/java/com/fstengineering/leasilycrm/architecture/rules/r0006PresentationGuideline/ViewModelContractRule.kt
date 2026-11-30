package com.fstengineering.leasilycrm.architecture.rules.r0006PresentationGuideline

import com.fstengineering.leasilycrm.architecture.rules.r0000ProjectStructure.CompositionRootRule
import com.fstengineering.leasilycrm.architecture.sources.ExpressionBody
import com.fstengineering.leasilycrm.architecture.sources.ProductionSources
import com.fstengineering.leasilycrm.architecture.sources.TestSources
import com.lemonappdev.konsist.api.container.KoScope
import com.lemonappdev.konsist.api.declaration.KoFileDeclaration
import com.lemonappdev.konsist.api.declaration.KoFunctionDeclaration

object ViewModelContractRule {
    private val initBlock = Regex("""\binit\s*\{""")
    private val getterName = Regex("""get[A-Z]\w*""")
    private val factory = Regex(
        """\bViewModelProvider\s*\.\s*(?:NewInstance)?Factory\b|\bviewModelFactory\b""",
    )
    private val routeConversion = Regex("""\btoRoute\b""")

    /**
     * Avalia o contrato da tela na produção:
     *
     * - a tela não deve ser `abstract`, `open` nem `sealed`;
     * - a tela não deve ter bloco `init`;
     * - a tela não deve declarar função `get…`;
     * - o método público da tela deve ter corpo em bloco, retornar `Unit` e não ser `suspend`;
     * - o app não deve declarar `ViewModelProvider.Factory`;
     * - `toRoute` deve ficar nos pacotes `di` e no composition root.
     *
     * Violações em ordem alfabética, uma mensagem estável por violação; lista vazia = regra
     * respeitada.
     */
    fun violations(scope: KoScope): List<String> = scope.files
        .filter { ProductionSources.isProduction(it) }
        .flatMap { file ->
            val screen = if (ProductionSources.isViewModel(file)) {
                baseViolations(file) + initViolations(file) + methodViolations(file) +
                    getterViolations(file)
            } else {
                emptyList()
            }
            screen + factoryViolations(file) + routeViolations(file)
        }
        .sorted()

    private fun baseViolations(file: KoFileDeclaration) = ProductionSources.viewModels(file)
        .filter { it.hasAbstractModifier || it.hasOpenModifier || it.hasSealedModifier }
        .map {
            "${file.nameWithExtension}: a tela `${it.name}` não deve ser base de outra; " +
                "estenda `ViewModel` direto e extraia o que é comum para uma classe própria"
        }

    private fun initViolations(file: KoFileDeclaration) =
        if (initBlock.containsMatchIn(TestSources.code(file))) {
            listOf(
                "${file.nameWithExtension}: a tela não deve ter bloco `init`; carregue em " +
                    "`fun init()` público",
            )
        } else {
            emptyList()
        }

    private fun methodViolations(file: KoFileDeclaration) = ProductionSources.viewModels(file)
        .flatMap { it.functions(includeNested = false, includeLocal = false) }
        .filter { it.hasPublicOrDefaultModifier }
        .filter { it.hasSuspendModifier || returnsValue(it) || ExpressionBody.isIn(it) }
        .map {
            "${file.nameWithExtension}: o método público `${it.name}` deve ter corpo em bloco, " +
                "retornar `Unit` e não ser `suspend`"
        }

    private fun returnsValue(function: KoFunctionDeclaration) =
        function.returnType?.name.let { it != null && it != "Unit" }

    private fun getterViolations(file: KoFileDeclaration) = ProductionSources.viewModels(file)
        .flatMap { it.functions(includeNested = false, includeLocal = false) }
        .filter { getterName.matches(it.name) }
        .map {
            "${file.nameWithExtension}: a tela não deve declarar `${it.name}`; use `load…` para " +
                "ler ou uma propriedade para derivar"
        }

    private fun factoryViolations(file: KoFileDeclaration) =
        if (factory.containsMatchIn(TestSources.code(file))) {
            listOf(
                "${file.nameWithExtension}: o app não deve declarar `ViewModelProvider.Factory`; " +
                    "registre a tela no módulo de injeção",
            )
        } else {
            emptyList()
        }

    private fun routeViolations(file: KoFileDeclaration): List<String> {
        val isInjection = "di" in file.packagee?.name.orEmpty().split('.')
        if (isInjection || CompositionRootRule.isMember(file)) return emptyList()
        if (!routeConversion.containsMatchIn(TestSources.code(file))) return emptyList()

        return listOf(
            "${file.nameWithExtension}: `toRoute` deve ficar nos pacotes `di` e no composition " +
                "root",
        )
    }
}
