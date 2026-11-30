package com.fstengineering.leasilycrm.architecture.rules.r0008DomainGuideline

import com.fstengineering.leasilycrm.architecture.sources.ExecutableCode
import com.fstengineering.leasilycrm.architecture.sources.MutableState
import com.fstengineering.leasilycrm.architecture.sources.ProductionSources
import com.lemonappdev.konsist.api.container.KoScope
import com.lemonappdev.konsist.api.declaration.KoClassDeclaration
import com.lemonappdev.konsist.api.declaration.KoFileDeclaration

object DomainModelRule {
    private const val ROOT = "com.fstengineering.leasilycrm."
    private const val ENTITIES = "entities"
    private const val VALUE_OBJECTS = "valueObjects"
    private val entityReference =
        Regex("""\b${Regex.escape(ROOT)}(\w+)\.domain\.entities\.(\w+|\*)""")

    /**
     * Avalia `domain/entities` e `domain/valueObjects`. A factory vale para toda `class` de
     * `entities` (exceto `enum` e o `sealed` sem `parse`) e, em `valueObjects`, para quem declara
     * `parse` ou devolve `AppResult` de si:
     *
     * - a classe não deve ser `data`;
     * - o construtor primário deve ser privado (o `sealed` já nasce fechado), sem secundário;
     * - o `companion object` deve ter um `parse` que retorna `AppResult` da classe;
     * - o `companion object` não deve ter outra função que devolva a classe, nem função sem tipo de
     *   retorno;
     * - o subtipo de um `sealed` assim segue as regras de classe `data` e de construtores;
     * - os dois pacotes são imutáveis: sem propriedade `var` nem de [MutableState] (locais de
     *   função são permitidas);
     * - entidade de outro módulo deve ser referenciada por identidade.
     *
     * Violações em ordem alfabética, uma mensagem estável por violação; lista vazia = regra
     * respeitada.
     */
    fun violations(scope: KoScope): List<String> = scope.files
        .filter { ProductionSources.isDomainPackage(it, ENTITIES, VALUE_OBJECTS) }
        .flatMap { file ->
            val isEntity = ProductionSources.isDomainPackage(file, ENTITIES)
            val classes = file.classes(includeNested = true)
            val factoryBuilt = classes.filter {
                if (isEntity) !it.hasEnumModifier else hasFactory(it)
            }
            val sealedNames = factoryBuilt.filter { it.hasSealedModifier }.map { it.name }
            val subtypes = classes.filter { declaration ->
                declaration !in factoryBuilt &&
                    declaration.parents().any { it.name in sealedNames }
            }
            val shapes = factoryBuilt.flatMap { shapeViolations(file, it) } +
                subtypes.flatMap { violations(file, it, doorViolations(it)) }
            val imports = if (isEntity) referenceViolations(file) else emptyList()

            shapes + imports + listOfNotNull(mutability(file))
        }
        .sorted()

    private fun companionFunctions(declaration: KoClassDeclaration) = declaration
        .objects(includeNested = false)
        .filter { it.hasCompanionModifier }
        .flatMap { it.functions(includeNested = false, includeLocal = false) }

    private fun parses(declaration: KoClassDeclaration) =
        companionFunctions(declaration).filter { it.name == "parse" }

    private fun hasFactory(declaration: KoClassDeclaration) =
        parses(declaration).isNotEmpty() || companionFunctions(declaration)
            .any { it.returnType?.name == "AppResult<${declaration.name}>" }

    private fun shapeViolations(
        file: KoFileDeclaration,
        declaration: KoClassDeclaration,
    ): List<String> {
        val parses = parses(declaration)
        // o `sealed` sem `parse` só agrupa os subtipos
        if (declaration.hasSealedModifier && parses.isEmpty()) return emptyList()

        val name = declaration.name
        val result = "AppResult<$name>"
        val isValidating = parses.isNotEmpty() && parses.all { it.returnType?.name == result }
        // sem o tipo de retorno escrito, a outra porta escaparia por inferência
        val hasOtherDoor = companionFunctions(declaration)
            .filter { it.name != "parse" }
            .map { it.returnType?.name }
            .any { it == null || it == name || it == result }

        return violations(
            file,
            declaration,
            doorViolations(declaration) + listOfNotNull(
                "deve se construir no `companion object` só pelo `parse`".takeIf { hasOtherDoor },
                "deve ter no `companion object` um `parse` que retorna `AppResult` dele"
                    .takeUnless { isValidating },
            ),
        )
    }

    /** Portas de construção que contornam a factory. `enum` e `sealed` já nascem fechados. */
    private fun doorViolations(declaration: KoClassDeclaration): List<String> {
        val isClosed = declaration.hasEnumModifier || declaration.hasSealedModifier
        val hasPrivateConstructor = declaration.primaryConstructor?.hasPrivateModifier == true

        return listOfNotNull(
            "não deve ser `data class`: o `copy` escapa da factory"
                .takeIf { declaration.hasDataModifier },
            "deve ter construtor primário privado"
                .takeUnless { isClosed || hasPrivateConstructor },
            "não deve ter construtor secundário"
                .takeIf { declaration.secondaryConstructors.isNotEmpty() },
        )
    }

    private fun violations(
        file: KoFileDeclaration,
        declaration: KoClassDeclaration,
        requirements: List<String>,
    ) = requirements.map { "${file.nameWithExtension}: `${declaration.name}` $it" }

    private fun mutability(file: KoFileDeclaration): String? {
        val classes = file.classes(includeNested = true)
        val members = classes.flatMap { it.properties(includeNested = false) } +
            file.objects(includeNested = true).flatMap { it.properties(includeNested = false) } +
            file.interfaces(includeNested = true)
                .flatMap { it.properties(includeNested = false) } +
            file.properties(includeNested = false)
        val parameters = classes.flatMap { it.primaryConstructor?.parameters.orEmpty() }
        val isMutable = members.any { it.isVar } ||
            members.any { MutableState.isHeldBy(it) } ||
            parameters.any { MutableState.holder.containsMatchIn(it.type.name) }

        return ("${file.nameWithExtension}: entidade e Value Object devem ser imutáveis: sem " +
            "propriedade `var` nem de coleção mutável").takeIf { isMutable }
    }

    private fun referenceViolations(file: KoFileDeclaration): List<String> {
        val module = ProductionSources.segmentsBelowRoot(file).firstOrNull()
        val code = ExecutableCode.of(file.text).lineSequence()
            .filterNot { it.startsWith("package ") }
            .joinToString("\n")

        return entityReference.findAll(code)
            .filter { it.groupValues[1] != module }
            .map {
                "${file.nameWithExtension}: a entidade deve referenciar a de outro módulo por " +
                    "identidade, sem importar `${it.groupValues[2]}`"
            }
            .distinct()
            .toList()
    }
}
