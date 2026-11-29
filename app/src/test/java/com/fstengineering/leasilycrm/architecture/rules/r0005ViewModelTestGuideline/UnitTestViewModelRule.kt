package com.fstengineering.leasilycrm.architecture.rules.r0005ViewModelTestGuideline

import com.fstengineering.leasilycrm.architecture.sources.TestSources
import com.fstengineering.leasilycrm.architecture.sources.TestSubjects
import com.lemonappdev.konsist.api.container.KoScope
import com.lemonappdev.konsist.api.declaration.KoFileDeclaration

object UnitTestViewModelRule {
    private const val ANNOTATION = "ViewModelTest"

    /**
     * A classe de teste de unidade cujo SUT estende `ViewModel` deve ter a anotação
     * `@ViewModelTest`. A herança indireta, por uma base do projeto, escapa.
     *
     * Violações em ordem alfabética, uma mensagem estável por violação; lista vazia = regra
     * respeitada.
     */
    fun violations(scope: KoScope): List<String> {
        val productionFiles = TestSubjects.productionFiles(scope)

        return scope.files
            .filter { TestSources.isUnit(it) }
            .filter { testsViewModel(it, productionFiles) }
            .flatMap { violationsOf(it) }
            .sorted()
    }

    private fun testsViewModel(
        test: KoFileDeclaration,
        productionFiles: Map<Pair<String, String>, KoFileDeclaration>,
    ): Boolean = TestSubjects.subjectOf(test, productionFiles)
        ?.classes()
        ?.any { it.hasParentWithName("ViewModel") } == true

    private fun violationsOf(file: KoFileDeclaration): List<String> = file
        .classes(includeNested = false)
        .filter { it.name == file.name && !it.hasAnnotationWithName(ANNOTATION) }
        .map {
            "${file.nameWithExtension}: `${it.name}` testa um ViewModel e deve ter a anotação " +
                "`@$ANNOTATION`"
        }
}
