package com.fstengineering.leasilycrm.architecture.rules.r0007ApplicationGuideline

import com.fstengineering.leasilycrm.architecture.sources.ProductionSources
import com.fstengineering.leasilycrm.architecture.sources.TestSources
import com.lemonappdev.konsist.api.container.KoScope
import com.lemonappdev.konsist.api.declaration.KoClassDeclaration
import com.lemonappdev.konsist.api.declaration.KoFileDeclaration

object ApplicationModelsRule {
    private val modelName = Regex("""\w+(?:ReadModel|CommandModel|QueryModel)$""")
    private val inputName = Regex("""\w+(?:CommandModel|QueryModel)$""")
    private val mutable =
        Regex("""\bvar\b|\bMutable\w+|\bmutable\w*Of\b|\bArrayList\b|\b\w*Array\b""")
    private val errorSide =
        Regex("""\b(?:AppResult|BaseError|ApplicationError|Result|runCatching)\b""")
    private const val MIN_INPUT_PROPERTIES = 4

    /**
     * Avalia `application/models`:
     *
     * - não deve ter subpacotes;
     * - deve declarar no topo só classes `*ReadModel`, `*CommandModel` e `*QueryModel`;
     * - o model deve ser imutável: sem `var`, coleção mutável nem array;
     * - o comportamento do model é livre, desde que não devolva nem guarde lado de erro
     *   (`AppResult`, `BaseError`, `ApplicationError`, `Result`, `runCatching`);
     * - toda função deve declarar o tipo de retorno;
     * - toda propriedade do corpo deve declarar o tipo;
     * - o `*CommandModel` e o `*QueryModel` devem ter 4 ou mais propriedades no construtor, salvo
     *   quando são o tipo de uma propriedade de outro model.
     *
     * Violações em ordem alfabética, uma mensagem estável por violação; lista vazia = regra
     * respeitada.
     */
    fun violations(scope: KoScope): List<String> {
        val files = scope.files.filter {
            ProductionSources.isProduction(it) && ProductionSources.isApplicationModels(it)
        }
        val propertyTypes = files.flatMap { file ->
            file.classes(includeNested = true).flatMap { owner ->
                parameters(owner).map { owner.name to it.type.name }
            }
        }

        return files
            .flatMap {
                declarationViolations(it) + sizeViolations(it, propertyTypes) +
                    errorViolations(it) + returnTypeViolations(it) + propertyTypeViolations(it) +
                    listOfNotNull(mutability(it), subpackage(it))
            }
            .sorted()
    }

    private fun parameters(declaration: KoClassDeclaration) =
        declaration.primaryConstructor?.parameters.orEmpty()

    private fun declarationViolations(file: KoFileDeclaration): List<String> {
        val names = file.classes(includeNested = false)
            .map { it.name }
            .filterNot { modelName.matches(it) } +
            file.interfaces(includeNested = false).map { it.name } +
            file.objects(includeNested = false).map { it.name } +
            file.functions(includeNested = false, includeLocal = false).map { it.name } +
            file.properties(includeNested = false).map { it.name } +
            file.typeAliases.map { it.name }

        return names.map {
            "${file.nameWithExtension}: `application/models` deve declarar no topo só classe " +
                "`*ReadModel`, `*CommandModel` ou `*QueryModel`, não `$it`"
        }
    }

    /** [propertyTypes]: pares de model dono e tipo de propriedade, de todos os models. */
    private fun sizeViolations(
        file: KoFileDeclaration,
        propertyTypes: List<Pair<String, String>>,
    ) = file.classes(includeNested = false)
        .filter { inputName.matches(it.name) && parameters(it).size < MIN_INPUT_PROPERTIES }
        .filterNot { model ->
            val reference = Regex("""\b${model.name}\b""")
            propertyTypes.any { (owner, type) ->
                owner != model.name && reference.containsMatchIn(type)
            }
        }
        .map {
            "${file.nameWithExtension}: `${it.name}` tem menos de 4 propriedades; passe-as como " +
                "parâmetros do `invoke`"
        }

    private fun errorViolations(file: KoFileDeclaration) =
        errorSide.findAll(TestSources.code(file))
            .map { it.value }
            .distinct()
            .map {
                "${file.nameWithExtension}: o model de aplicação não deve devolver lado de " +
                    "erro, sem `$it`"
            }
            .toList()

    /** Sem o tipo declarado, o lado de erro devolvido por inferência escaparia da regra. */
    private fun returnTypeViolations(file: KoFileDeclaration) =
        file.functions(includeNested = true, includeLocal = false)
            .filter { it.returnType == null }
            .map {
                "${file.nameWithExtension}: a função `${it.name}` do model deve declarar o tipo " +
                    "de retorno"
            }

    private fun propertyTypeViolations(file: KoFileDeclaration) = (
        file.classes(includeNested = true)
            .flatMap { it.properties(includeNested = false) } +
            file.objects(includeNested = true).flatMap { it.properties(includeNested = false) }
        )
        .filter { it.type == null }
        .map {
            "${file.nameWithExtension}: a propriedade `${it.name}` do model deve declarar o tipo"
        }

    private fun mutability(file: KoFileDeclaration) =
        ("${file.nameWithExtension}: o model de aplicação deve ser imutável: sem `var`, " +
            "coleção mutável nem array")
            .takeIf { mutable.containsMatchIn(TestSources.code(file)) }

    private fun subpackage(file: KoFileDeclaration) =
        ("${file.nameWithExtension}: o arquivo deve ficar direto em `application/models`, sem " +
            "subpacote")
            .takeUnless { ProductionSources.segmentsBelowRoot(file).lastOrNull() == "models" }
}
