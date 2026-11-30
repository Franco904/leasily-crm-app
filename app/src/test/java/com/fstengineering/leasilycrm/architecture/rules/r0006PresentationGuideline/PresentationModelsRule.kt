package com.fstengineering.leasilycrm.architecture.rules.r0006PresentationGuideline

import com.fstengineering.leasilycrm.architecture.sources.ProductionSources
import com.fstengineering.leasilycrm.architecture.sources.TestSources
import com.lemonappdev.konsist.api.container.KoScope
import com.lemonappdev.konsist.api.declaration.KoFileDeclaration

object PresentationModelsRule {
    private const val UI_EVENT_PACKAGE = "com.fstengineering.leasilycrm.core.presentation.models"

    private val unstableCollection =
        """(?:(?<![\w.])|(?<=kotlin\.collections\.))""" +
            """(?:List|Set|Map|Collection|Iterable)(?=\s*<)"""
    private val mutableApis = Regex(
        """\bvar\b|\bMutable\w+|\bmutable\w*Of\b|\b(?:ArrayList|HashMap|HashSet|LinkedHash\w+)\b|""" +
            """\b(?:listOf|setOf|mapOf|emptyList|emptySet|emptyMap|toList|toSet|toMap)\b|""" +
            """\b(?:\w*Array|arrayOf|\w+ArrayOf|arrayListOf|hashMapOf|hashSetOf|linkedMapOf|""" +
            """linkedSetOf|buildList|buildMap|buildSet|Sequence)\b|""" +
            unstableCollection,
    )
    private val unstableReturn = Regex(
        """$unstableCollection|\bMutable(?:List|Set|Map|Collection|Iterable)\b|""" +
            """\b(?:\w*Array|\w*Array[Ll]ist|Sequence)\b""",
    )
    private val androidUri = Regex("""\bandroid\.net\.""")
    private val outerLayer = Regex(
        """\bcom\.fstengineering\.leasilycrm(?:\.\w+)*?\.(?:application\.models|infra)(?:\.(?:\w+|\*))+|""" +
            """\b\w*ReadModel\b""",
    )

    /**
     * Avalia o pacote `presentation/models` (no módulo sem camadas, o seu `models`), os mappers de
     * tela e o model de aplicação:
     *
     * - o `models` de tela deve declarar no topo só estado de tela (`data class`,
     *   `sealed interface` ou `data object` terminados em `UiState`) e `enum class`;
     * - o `UiEvent` de topo deve existir só no `core`;
     * - o model de tela deve ser imutável: sem `var`, coleção mutável ou não imutável, array nem
     *   `Sequence`;
     * - o model de tela não deve conhecer modelo de leitura, `application/models` nem infra;
     * - o mapper de tela público deve ser função, não propriedade;
     * - a função pública do mapper deve declarar o tipo de retorno;
     * - a função pública do mapper deve devolver coleção imutável;
     * - model de tela e de aplicação não devem usar `android.net`.
     *
     * Violações em ordem alfabética, uma mensagem estável por violação; lista vazia = regra
     * respeitada.
     */
    fun violations(scope: KoScope): List<String> = scope.files
        .filter { ProductionSources.isProduction(it) }
        .flatMap { file ->
            val models = if (ProductionSources.isPresentationModels(file)) {
                declarationViolations(file) + mutabilityViolations(file) + layerViolations(file)
            } else {
                emptyList()
            }
            models + mapperViolations(file) + uriViolations(file)
        }
        .sorted()

    private fun declarationViolations(file: KoFileDeclaration): List<String> {
        val classes = file.classes(includeNested = false)
            .filterNot { it.hasEnumModifier || (it.hasDataModifier && isUiState(it.name)) }
            .map { it.name }
        val interfaces = file.interfaces(includeNested = false)
            .filterNot { it.hasSealedModifier && (isUiState(it.name) || isKernelEvent(file, it.name)) }
            .map { it.name }
        val objects = file.objects(includeNested = false)
            .filterNot { it.hasDataModifier && isUiState(it.name) }
            .map { it.name }
        val functions = file.functions(includeNested = false, includeLocal = false).map { it.name }
        val properties = file.properties(includeNested = false).map { it.name }
        val aliases = file.typeAliases.map { it.name }

        return (classes + interfaces + objects + functions + properties + aliases).map {
            "${file.nameWithExtension}: `presentation/models` não deve declarar `$it`; só " +
                "`data class`, `sealed interface` ou `data object` terminados em `UiState`, e " +
                "`enum class`"
        }
    }

    private fun isUiState(name: String) = name.endsWith("UiState")

    private fun isKernelEvent(file: KoFileDeclaration, name: String) =
        name == "UiEvent" && file.packagee?.name == UI_EVENT_PACKAGE

    private fun mutabilityViolations(file: KoFileDeclaration) =
        matches(mutableApis, TestSources.code(file)).map {
            "${file.nameWithExtension}: o model de tela não deve usar `$it`; use `val` e coleção " +
                "de `kotlinx.collections.immutable`"
        }

    private fun layerViolations(file: KoFileDeclaration) =
        matches(outerLayer, TestSources.code(file)).map {
            "${file.nameWithExtension}: o model de tela não deve conhecer `$it`; transforme em " +
                "`presentation/mappers`"
        }

    private fun mapperViolations(file: KoFileDeclaration): List<String> {
        if (!ProductionSources.isPresentationMappers(file)) return emptyList()

        val properties = file.properties(includeNested = false)
            .filter { it.hasPublicOrDefaultModifier }
            .map {
                "${file.nameWithExtension}: o mapper `${it.name}` deve ser função, não " +
                    "propriedade"
            }

        return properties + file.functions(includeNested = true, includeLocal = false)
            .filter { it.hasPublicOrDefaultModifier }
            .mapNotNull { function ->
                val type = function.returnType?.name
                    ?: return@mapNotNull "${file.nameWithExtension}: o mapper " +
                        "`${function.name}` deve declarar o tipo de retorno"
                if (!unstableReturn.containsMatchIn(type)) return@mapNotNull null
                "${file.nameWithExtension}: o mapper `${function.name}` deve devolver coleção de " +
                    "`kotlinx.collections.immutable`, não `$type`"
            }
    }

    private fun uriViolations(file: KoFileDeclaration): List<String> {
        val isModel = ProductionSources.isPresentationModels(file) ||
            ProductionSources.isApplicationModels(file)
        if (!isModel || !androidUri.containsMatchIn(TestSources.code(file))) return emptyList()

        return listOf(
            "${file.nameWithExtension}: o model não deve usar `android.net`; guarde o endereço " +
                "como `String`",
        )
    }

    private fun matches(regex: Regex, code: String) =
        regex.findAll(code).map { it.value }.distinct().toList()
}
