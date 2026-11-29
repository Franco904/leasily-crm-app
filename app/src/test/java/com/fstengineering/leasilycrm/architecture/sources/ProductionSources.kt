package com.fstengineering.leasilycrm.architecture.sources

import com.lemonappdev.konsist.api.declaration.KoClassDeclaration
import com.lemonappdev.konsist.api.declaration.KoFileDeclaration

/** Critérios comuns às regras de produção: onde o arquivo mora e em que pacote está. */
object ProductionSources {
    private const val ROOT = "com.fstengineering.leasilycrm"
    private const val CORE = "core"
    private const val DI = "di"
    private val layers = setOf("domain", "application", "presentation", "infra")

    fun isProduction(file: KoFileDeclaration) = "/src/main/" in file.path

    /** `presentation/models` do módulo; no módulo sem camadas, o seu pacote `models`. */
    fun isPresentationModels(file: KoFileDeclaration): Boolean {
        val segments = segmentsBelowRoot(file)
        return segments.windowed(2).any { it == listOf("presentation", "models") } ||
            segments.getOrNull(1) == "models"
    }

    /** `application/models` do módulo ou do `core`. */
    fun isApplicationModels(file: KoFileDeclaration) =
        segmentsBelowRoot(file).windowed(2).any { it == listOf("application", "models") }

    /** `presentation/mappers` do módulo; no módulo sem camadas, o seu pacote `mappers`. */
    fun isPresentationMappers(file: KoFileDeclaration): Boolean {
        val segments = segmentsBelowRoot(file)
        return segments.windowed(2).any { it == listOf("presentation", "mappers") } ||
            segments.getOrNull(1) == "mappers"
    }

    /** Arquivo de produção que declara ao menos uma classe que estende `ViewModel`. */
    fun isViewModel(file: KoFileDeclaration) = isProduction(file) && viewModels(file).isNotEmpty()

    /**
     * Classes do arquivo que estendem `ViewModel`. Só a herança direta existe: a
     * `ViewModelContractRule` proíbe tela que possa ser estendida.
     */
    fun viewModels(file: KoFileDeclaration) =
        file.classes(includeNested = true).filter { isViewModelClass(it) }

    fun isViewModelClass(declaration: KoClassDeclaration) =
        declaration.hasParentWithName("ViewModel", "androidx.lifecycle.ViewModel")

    /** Arquivo de produção em um dos [subpackages] de `domain/`, do módulo ou do `core`. */
    fun isDomainPackage(file: KoFileDeclaration, vararg subpackages: String) = isProduction(file) &&
        segmentsBelowRoot(file).windowed(2).any { (layer, name) ->
            layer == "domain" && name in subpackages
        }

    /**
     * Camada do pacote abaixo da raiz. No módulo sem pasta de camada (`settings`, `root`, a raiz
     * de `home`), o que não é `di` vale como `presentation`.
     */
    fun layerOf(segments: List<String>): String? {
        segments.firstOrNull { it in layers }?.let { return it }
        val module = segments.firstOrNull().orEmpty()
        val isModule = module.firstOrNull()?.isLowerCase() == true && module != CORE

        return "presentation".takeIf { isModule && DI !in segments }
    }

    fun segmentsBelowRoot(file: KoFileDeclaration): List<String> {
        val pkg = file.packagee?.name.orEmpty()
        if (!pkg.startsWith("$ROOT.")) return emptyList()
        return pkg.removePrefix("$ROOT.").split('.')
    }
}
