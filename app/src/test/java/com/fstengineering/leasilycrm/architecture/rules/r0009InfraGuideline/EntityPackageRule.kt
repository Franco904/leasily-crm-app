package com.fstengineering.leasilycrm.architecture.rules.r0009InfraGuideline

import com.fstengineering.leasilycrm.architecture.sources.ProductionSources
import com.lemonappdev.konsist.api.container.KoScope

object EntityPackageRule {
    private val schema = listOf("core", "infra", "dataSources", "database", "entities")

    /**
     * Avalia a produção, porque o schema não tem módulo dono:
     *
     * - a `@Entity` do Room deve ficar em `core/infra/dataSources/database/entities`.
     *
     * Violações em ordem alfabética, uma mensagem estável por violação; lista vazia = regra
     * respeitada.
     */
    fun violations(scope: KoScope): List<String> = scope.files
        .filter { ProductionSources.isProduction(it) }
        .filterNot { ProductionSources.segmentsBelowRoot(it).take(schema.size) == schema }
        .filter { file ->
            file.classes(includeNested = true).any { it.hasAnnotationWithName("Entity") }
        }
        .map {
            "${it.nameWithExtension}: `@Entity` deve ficar em " +
                "`core/infra/dataSources/database/entities`"
        }
        .sorted()
}
