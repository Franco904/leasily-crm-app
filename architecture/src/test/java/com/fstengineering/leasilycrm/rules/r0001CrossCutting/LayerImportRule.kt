package com.fstengineering.leasilycrm.rules.r0001CrossCutting

import com.fstengineering.leasilycrm.sources.ProductionSources
import com.lemonappdev.konsist.api.container.KoScope
import com.lemonappdev.konsist.api.declaration.KoFileDeclaration

object LayerImportRule {
    private const val ROOT = "com.fstengineering.leasilycrm."
    private const val DOMAIN = "domain"
    private const val APPLICATION = "application"
    private const val PRESENTATION = "presentation"
    private const val INFRA = "infra"
    private val domainPackages =
        setOf("entities", "valueObjects", "services", "providers", "utils", "constants")
    private val domainLibraries =
        listOf("kotlin.", "kotlinx.collections.immutable.", "java.time.", "java.math.")
    private val applicationPackages = setOf("models", "useCases", "services", "mappers")
    private val storageType = Regex("""\w(?:Orm|Projection)$""")

    /**
     * Avalia os imports de produção por camada (módulo sem pasta de camada vale como
     * `presentation/`; `di` e a raiz de composição ficam fora):
     *
     * - `domain/` deve importar só o domínio, `kotlin`, coleções imutáveis e APIs de primitivos,
     *   data e hora, matemática e aleatoriedade;
     * - `domain/` só deve ter os subpacotes do conjunto fechado;
     * - `application/` só deve ter os subpacotes `models`, `useCases`, `services` e `mappers`;
     * - `application/` e `infra/` não devem importar `presentation/`;
     * - `infra/` só deve importar de `application/` o pacote `models`;
     * - `presentation/` não deve importar `infra.api`;
     * - `domain/`, `application/` e `presentation/` não devem importar tipo `*Orm` nem
     *   `*Projection`.
     *
     * Violações em ordem alfabética, uma mensagem estável por violação; lista vazia = regra
     * respeitada.
     */
    fun violations(scope: KoScope): List<String> = scope.files
        .filter { ProductionSources.isProduction(it) }
        .flatMap { file ->
            val segments = file.packagee?.name.orEmpty().removePrefix(ROOT).split('.')
            val layer = ProductionSources.layerOf(segments) ?: return@flatMap emptyList()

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
        val target = ProductionSources.layerOf(segments.dropLast(1)).takeIf { isProject }

        if (layer != INFRA && isProject && storageType.containsMatchIn(imported)) return false

        return when (layer) {
            DOMAIN -> target == DOMAIN || domainLibraries.any { imported.startsWith(it) }
            PRESENTATION -> target != INFRA || segments.getOrNull(segments.indexOf(INFRA) + 1) != "api"
            INFRA -> target != PRESENTATION && (target != APPLICATION || isApplicationModels(segments))
            else -> target != PRESENTATION
        }
    }

    private fun isApplicationModels(segments: List<String>) =
        segments.getOrNull(segments.indexOf(APPLICATION) + 1) == "models"

    private fun packageViolation(
        file: KoFileDeclaration,
        segments: List<String>,
        layer: String,
    ): String? {
        val allowed = when (layer) {
            DOMAIN -> domainPackages
            APPLICATION -> applicationPackages
            else -> return null
        }
        val subpackage = segments.getOrNull(segments.indexOf(layer) + 1)

        if (subpackage in allowed) return null

        return "${file.nameWithExtension}: o arquivo de `$layer/` deve ficar em " +
            "${allowed.joinToString { "`$it`" }}"
    }
}
