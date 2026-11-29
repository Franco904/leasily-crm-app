package com.fstengineering.leasilycrm.architecture.rules

import com.fstengineering.leasilycrm.architecture.sources.ProductionSources
import com.lemonappdev.konsist.api.container.KoScope
import com.lemonappdev.konsist.api.declaration.KoFileDeclaration

object LayerImportRule {
    private const val ROOT = "com.fstengineering.leasilycrm."
    private const val CORE = "core"
    private const val DI = "di"
    private const val DOMAIN = "domain"
    private const val APPLICATION = "application"
    private const val PRESENTATION = "presentation"
    private const val INFRA = "infra"
    private val layers = setOf(DOMAIN, APPLICATION, PRESENTATION, INFRA)
    private val domainPackages =
        setOf("entities", "valueObjects", "services", "providers", "utils", "constants")
    private val domainLibraries =
        listOf("kotlin.", "kotlinx.collections.immutable.", "java.time.", "java.math.")
    private val storageType = Regex("""\w(?:Orm|Projection)$""")

    /**
     * O `domain/` deve importar só o domínio, `kotlin`, coleções imutáveis e APIs de primitivos,
     * data e hora, matemática e aleatoriedade, e só ter os subpacotes do conjunto fechado.
     * `application/` e `infra/` não devem importar `presentation/`. `presentation/` não deve
     * importar `infra.api`. Tipo `*Orm` ou `*Projection` não deve ser importado por `domain/`,
     * `application/` nem `presentation/`.
     * Módulo sem pasta de camada vale como `presentation/`; `di` e a raiz de composição ficam
     * fora.
     *
     * Violações em ordem alfabética, uma mensagem estável por violação; lista vazia = regra
     * respeitada.
     */
    fun violations(scope: KoScope): List<String> = scope.files
        .filter { ProductionSources.isProduction(it) }
        .flatMap { file ->
            val segments = file.packagee?.name.orEmpty().removePrefix(ROOT).split('.')
            val layer = layerOf(segments) ?: return@flatMap emptyList()

            importViolations(file, layer) + listOfNotNull(packageViolation(file, segments, layer))
        }
        .sorted()

    private fun importViolations(file: KoFileDeclaration, layer: String) = file.imports
        .map { it.name }
        .filterNot { isAllowed(layer, it) }
        .map { "${file.nameWithExtension}: `$layer/` não deve importar `$it`" }

    private fun isAllowed(layer: String, imported: String): Boolean {
        val isProject = imported.startsWith(ROOT)
        val segments = imported.removePrefix(ROOT).split('.')
        val target = layerOf(segments.dropLast(1)).takeIf { isProject }
        if (layer != INFRA && isProject && storageType.containsMatchIn(imported)) return false

        return when (layer) {
            DOMAIN -> target == DOMAIN || domainLibraries.any { imported.startsWith(it) }
            PRESENTATION -> target != INFRA || segments.getOrNull(segments.indexOf(INFRA) + 1) != "api"
            else -> target != PRESENTATION
        }
    }

    /**
     * Camada do pacote abaixo da raiz. No módulo sem pasta de camada (`settings`, `root`, a raiz
     * de `home`), o que não é `di` vale como `presentation`.
     */
    private fun layerOf(segments: List<String>): String? {
        segments.firstOrNull { it in layers }?.let { return it }
        val module = segments.firstOrNull().orEmpty()
        val isModule = module.firstOrNull()?.isLowerCase() == true && module != CORE

        return PRESENTATION.takeIf { isModule && DI !in segments }
    }

    private fun packageViolation(
        file: KoFileDeclaration,
        segments: List<String>,
        layer: String,
    ): String? {
        if (layer != DOMAIN) return null
        val subpackage = segments.getOrNull(segments.indexOf(DOMAIN) + 1)
        if (subpackage in domainPackages) return null

        return "${file.nameWithExtension}: o arquivo de `domain/` deve ficar em " +
            "${domainPackages.joinToString { "`$it`" }}"
    }
}
