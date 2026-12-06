package com.fstengineering.leasilycrm.sources

import com.lemonappdev.konsist.api.declaration.KoFileDeclaration
import com.lemonappdev.konsist.api.declaration.KoFunctionDeclaration

/**
 * As classes e objetos de produção que orquestram ou isolam trabalho: o `ViewModel` e o que termina
 * em `UseCase`, `Service`, `Repository`, `DataSource` ou `Adapter`.
 */
object Collaborators {
    private val suffix = Regex("""\w+(?:UseCase|Service|Repository|DataSource|Adapter)""")

    class Collaborator(val name: String, val functions: List<KoFunctionDeclaration>)

    /** Os colaboradores do [file], com as funções membro de cada um (sem as de classe aninhada). */
    fun of(file: KoFileDeclaration): List<Collaborator> {
        val classes = file.classes(includeNested = true)
            .filter { suffix.matches(it.name) || ProductionSources.isViewModelClass(it) }
            .map { Collaborator(it.name, it.functions(includeNested = false, includeLocal = false)) }
        val objects = file.objects(includeNested = true)
            .filter { suffix.matches(it.name) }
            .map { Collaborator(it.name, it.functions(includeNested = false, includeLocal = false)) }

        return classes + objects
    }
}
