package com.fstengineering.leasilycrm.architecture.rules.r0006PresentationGuideline

import com.fstengineering.leasilycrm.architecture.sources.ProductionSources
import com.fstengineering.leasilycrm.architecture.sources.TestSources
import com.lemonappdev.konsist.api.container.KoScope
import com.lemonappdev.konsist.api.declaration.KoFileDeclaration
import com.lemonappdev.konsist.api.provider.KoNameProvider

object ViewModelStateRule {
    private val mutableFlow = Regex("""\bMutable(State|Shared)Flow\b""")
    private val directWrite = Regex("""(\w+)\s*\.\s*value\s*(?:[-+*/%]?=(?!=)|\+\+|--)""")
    private val emission = Regex("""\.\s*((?:try)?[eE]mit)\s*\(""")
    private val stateFlowType = Regex("""^StateFlow<(\w+)>$""")
    private val requiredStates = listOf("Loading", "Loaded")

    /**
     * Avalia o estado da tela:
     *
     * - o `MutableStateFlow` e o `MutableSharedFlow` devem ser privados, inclusive sob outro nome;
     * - `.value` não deve ser atribuído;
     * - `emit` e `tryEmit` não devem ser usados;
     * - `uiState` deve declarar o tipo `StateFlow<T>`, com `T` `sealed interface` que tem `Loading`
     *   e `Loaded`.
     *
     * Violações em ordem alfabética, uma mensagem estável por violação; lista vazia = regra
     * respeitada.
     */
    fun violations(scope: KoScope): List<String> {
        val stateInterfaces = scope.interfaces(includeNested = true)
            .filter { it.hasSealedModifier }
            .filter { sealed ->
                val names = sealed.declarations(includeNested = false, includeLocal = false)
                    .mapNotNull { (it as? KoNameProvider)?.name }
                requiredStates.all { it in names }
            }
            .mapNotNull { it.fullyQualifiedName }
            .toSet()

        return scope.files
            .filter { ProductionSources.isViewModel(it) }
            .flatMap {
                exposedViolations(it) + writeViolations(it) + emissionViolations(it) +
                    stateViolations(it, stateInterfaces)
            }
            .sorted()
    }

    private fun exposedViolations(file: KoFileDeclaration) = ProductionSources.viewModels(file)
        .flatMap { screen ->
            val properties = screen.properties(includeNested = false)
            val mutable = properties.filter { mutableFlow.containsMatchIn(it.text) }
            val aliases = mutable.map { it.name }
                .map { Regex("""(?:=|\breturn)\s*(?:this\.)?$it\b(?!\s*\.)""") }

            properties.filter { property ->
                !property.hasPrivateModifier &&
                    (property in mutable || aliases.any { it.containsMatchIn(property.text) })
            }
        }
        .map {
            "${file.nameWithExtension}: o fluxo mutável `${it.name}` deve ser privado; exponha " +
                "`asStateFlow()`"
        }

    private fun writeViolations(file: KoFileDeclaration) =
        directWrite.findAll(TestSources.code(file))
            .map { it.groupValues[1] }
            .distinct()
            .map {
                "${file.nameWithExtension}: a tela não deve atribuir `$it.value`; use " +
                    "`$it.update { }`"
            }
            .toList()

    private fun emissionViolations(file: KoFileDeclaration) =
        emission.findAll(TestSources.code(file))
            .map { it.groupValues[1] }
            .distinct()
            .map {
                "${file.nameWithExtension}: a tela não deve usar `$it`; use `update { }` no " +
                    "estado e `trySend` no evento"
            }
            .toList()

    private fun stateViolations(file: KoFileDeclaration, stateInterfaces: Set<String>) =
        ProductionSources.viewModels(file)
            .flatMap { it.properties(includeNested = false) }
            .filter { it.name == "uiState" }
            .filterNot { property ->
                val type = property.type?.name
                    ?.let { stateFlowType.find(it) }
                    ?.groupValues?.get(1)
                    ?: return@filterNot false
                qualifiedName(file, type) in stateInterfaces
            }
            .map {
                "${file.nameWithExtension}: `uiState` deve declarar o tipo `StateFlow<T>`, com " +
                    "`T` `sealed interface` que tem `Loading` e `Loaded`"
            }

    private fun qualifiedName(file: KoFileDeclaration, type: String) =
        file.imports.map { it.name }.firstOrNull { it.endsWith(".$type") }
            ?: "${file.packagee?.name}.$type"
}
