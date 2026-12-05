package com.fstengineering.leasilycrm.rules.r0000ProjectStructure

import com.fstengineering.leasilycrm.sources.TestSources
import com.lemonappdev.konsist.api.container.KoScope
import com.lemonappdev.konsist.api.declaration.KoFileDeclaration

/**
 * README, fronteira de contexto: o módulo deve importar só o próprio contexto, o `core` e, do pacote
 * raiz, `Destinations` (`R` e `BuildConfig` são gerados). O composition root fica de fora: o que
 * ele pode importar é da [CompositionRootRule]. O módulo `:architecture` também: os pacotes dele
 * não são módulos do app.
 */
object ContextBoundaryRule {
    private const val ROOT = "com.fstengineering.leasilycrm"
    private const val CORE = "core"
    private const val TEST_INFRA = "testUtils"
    private val rootPackageImports = setOf("Destinations", "R", "BuildConfig")

    /**
     * Avalia os imports dos módulos, em produção e em teste (o composition root, o `testUtils` e o
     * módulo `:architecture` ficam fora):
     *
     * - o módulo não deve importar módulo de outro contexto;
     * - do pacote raiz, o módulo deve importar só `Destinations`, `R` e `BuildConfig`;
     * - só o teste também pode importar `testUtils`.
     *
     * Violações em ordem alfabética, uma mensagem estável por violação; lista vazia = regra
     * respeitada. [contexts] é <módulo → contexto da tabela do README>; módulo ausente ou sem
     * contexto (`null`) é contexto próprio.
     */
    fun violations(scope: KoScope, contexts: Map<String, String?>): List<String> = scope.files
        .filterNot {
            CompositionRootRule.isMember(it) || isTestInfra(it) || TestSources.isArchitecture(it)
        }
        .flatMap { file ->
            val module = moduleOf(file) ?: return@flatMap emptyList()
            file.imports.map { it.name }
                .filter { !isAllowed(file, module, it, contexts) }
                .map {
                    "${file.nameWithExtension}: `$module` não deve importar `$it` " +
                        "(só o próprio contexto, o `core` e, do pacote raiz, `Destinations`)"
                }
        }
        .sorted()

    private fun isAllowed(
        file: KoFileDeclaration,
        module: String,
        import: String,
        contexts: Map<String, String?>,
    ): Boolean {
        if (!import.startsWith("$ROOT.")) return true

        return when (val target = import.removePrefix("$ROOT.").substringBefore('.')) {
            in rootPackageImports -> true
            TEST_INFRA if TestSources.isTest(file) -> true
            module, CORE -> true
            else -> contextOf(target, contexts) == contextOf(module, contexts)
        }
    }

    private fun contextOf(module: String, contexts: Map<String, String?>) =
        contexts[module]?.let { "contexto $it" } ?: "módulo $module"

    private fun isTestInfra(file: KoFileDeclaration) =
        TestSources.isTest(file) && moduleOf(file) == TEST_INFRA

    /** Primeiro pacote abaixo da raiz; `null` fora dela ou no próprio pacote raiz. */
    private fun moduleOf(file: KoFileDeclaration): String? {
        val pkg = file.packagee?.name ?: return null
        if (!pkg.startsWith("$ROOT.")) return null
        return pkg.removePrefix("$ROOT.").substringBefore('.')
    }
}
