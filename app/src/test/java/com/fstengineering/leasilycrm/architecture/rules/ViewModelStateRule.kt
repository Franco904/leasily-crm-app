package com.fstengineering.leasilycrm.architecture.rules

import com.lemonappdev.konsist.api.container.KoScope
import com.lemonappdev.konsist.api.declaration.KoFileDeclaration
import com.lemonappdev.konsist.api.provider.KoNameProvider

object ViewModelStateRule {
    private val mutableFlow = Regex("""\bMutable(State|Shared)Flow\b""")
    private val directWrite = Regex("""(\w+)\s*\.\s*value\s*=(?!=)""")
    private val stateFlowType = Regex("""^StateFlow<(\w+)>$""")
    private val requiredStates = listOf("Loading", "Loaded")

    /**
     * A tela deve manter o `MutableStateFlow` e o `MutableSharedFlow` privados, não deve
     * atribuir `.value` e deve declarar `uiState` como `StateFlow<T>`, com `T` `sealed
     * interface` que tem `Loading` e `Loaded`.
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
                exposedViolations(it) + writeViolations(it) + stateViolations(it, stateInterfaces)
            }
            .sorted()
    }

    private fun exposedViolations(file: KoFileDeclaration) = ProductionSources.viewModels(file)
        .flatMap { it.properties(includeNested = false) }
        .filter { !it.hasPrivateModifier && mutableFlow.containsMatchIn(it.text) }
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
