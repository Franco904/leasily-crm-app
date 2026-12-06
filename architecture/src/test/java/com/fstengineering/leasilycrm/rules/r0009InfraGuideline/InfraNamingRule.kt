package com.fstengineering.leasilycrm.rules.r0009InfraGuideline

import com.fstengineering.leasilycrm.sources.ProductionSources
import com.lemonappdev.konsist.api.container.KoScope
import com.lemonappdev.konsist.api.declaration.KoFileDeclaration

object InfraNamingRule {
    private val dataSourceName = Regex("""\w+(?:Read|Write)DataSource""")
    private val syncRepositoryName = Regex("""\w+SyncRepository""")

    /**
     * Avalia os nomes dos tipos de infra de todos os source sets:
     *
     * - o `@Dao` deve ser `abstract class` terminada em `ReadDataSource` ou `WriteDataSource`;
     * - a `@Entity` deve terminar em `Orm`;
     * - só o `@Dao` deve terminar em `DataSource`;
     * - nenhum tipo deve terminar em `Store` ou `Gateway`;
     * - o tipo terminado em `Repository` deve ser `<Agregado>SyncRepository`, classe concreta
     *   em `infra/`.
     *
     * Violações em ordem alfabética, uma mensagem estável por violação; lista vazia = regra
     * respeitada.
     */
    fun violations(scope: KoScope): List<String> = scope.files
        .flatMap { file -> classViolations(file) + interfaceViolations(file) + objectViolations(file) }
        .sorted()

    private fun classViolations(file: KoFileDeclaration) = file.classes(includeNested = true)
        .flatMap { declaration ->
            val name = declaration.name
            val isDao = declaration.hasAnnotationWithName("Dao")

            daoViolations(name, isDao, isAbstractClass = declaration.hasAbstractModifier) +
                entityViolations(name, isEntity = declaration.hasAnnotationWithName("Entity")) +
                nameViolations(name, isDao) +
                repositoryViolations(file, name, isConcreteClass = !declaration.hasAbstractModifier)
        }

    private fun interfaceViolations(file: KoFileDeclaration) =
        file.interfaces(includeNested = true).flatMap { declaration ->
            val name = declaration.name
            val isDao = declaration.hasAnnotationWithName("Dao")

            daoViolations(name, isDao, isAbstractClass = false) +
                nameViolations(name, isDao) +
                repositoryViolations(file, name, isConcreteClass = false)
        }

    private fun objectViolations(file: KoFileDeclaration) = file.objects(includeNested = true)
        .flatMap { declaration ->
            nameViolations(declaration.name, isDao = false) +
                repositoryViolations(file, declaration.name, isConcreteClass = false)
        }

    private fun daoViolations(
        name: String,
        isDao: Boolean,
        isAbstractClass: Boolean
    ): List<String> {
        if (!isDao) return emptyList()

        return listOfNotNull(
            "`$name` é `@Dao` e deve ser `abstract class`".takeUnless { isAbstractClass },
            "`$name` é `@Dao` e deve terminar em `ReadDataSource` ou `WriteDataSource`"
                .takeUnless { dataSourceName.matches(name) },
        )
    }

    private fun entityViolations(name: String, isEntity: Boolean): List<String> = listOfNotNull(
        "`$name` é `@Entity` e deve terminar em `Orm`".takeIf { isEntity && !name.endsWith("Orm") },
    )

    private fun nameViolations(name: String, isDao: Boolean): List<String> = listOfNotNull(
        "`$name` termina em `DataSource` e deve ser `@Dao`"
            .takeIf { name.endsWith("DataSource") && !isDao },
        "`$name` não deve terminar em `Store` nem `Gateway`"
            .takeIf { name.endsWith("Store") || name.endsWith("Gateway") },
    )

    private fun repositoryViolations(
        file: KoFileDeclaration,
        name: String,
        isConcreteClass: Boolean,
    ): List<String> {
        if (!name.endsWith("Repository")) return emptyList()

        val isInfra = "infra" in ProductionSources.segmentsBelowRoot(file)

        return listOfNotNull(
            "`$name` termina em `Repository` e deve ser `<Agregado>SyncRepository`"
                .takeUnless { syncRepositoryName.matches(name) },
            "`$name` deve ser classe concreta".takeUnless { isConcreteClass },
            "`$name` deve ficar em `infra/`".takeUnless { isInfra },
        )
    }
}
