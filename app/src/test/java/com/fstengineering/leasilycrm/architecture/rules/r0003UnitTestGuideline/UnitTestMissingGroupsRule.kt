package com.fstengineering.leasilycrm.architecture.rules.r0003UnitTestGuideline

import com.fstengineering.leasilycrm.architecture.sources.TestSources
import com.fstengineering.leasilycrm.architecture.sources.TestSubjects
import com.lemonappdev.konsist.api.container.KoScope
import com.lemonappdev.konsist.api.declaration.KoFileDeclaration

object UnitTestMissingGroupsRule {
    /**
     * Avalia a cobertura do SUT que tem arquivo de teste de unidade com ao menos um `@Test` (testes
     * em /architecture ficam fora):
     *
     * - todo método de [TestSubjects.publicMethods] deve ter um grupo `@Nested` com teste;
     * - propriedade não é exigida.
     *
     * Violações em ordem alfabética, uma mensagem estável por violação; lista vazia = regra
     * respeitada.
     */
    fun violations(scope: KoScope): List<String> {
        val productionFiles = TestSubjects.productionFiles(scope)

        return scope.files
            .filter { TestSources.isUnit(it) && TestSources.hasTests(it) }
            .filterNot { TestSources.isArchitecture(it) }
            .flatMap { violationsOf(it, productionFiles) }
            .sorted()
    }

    private fun violationsOf(
        file: KoFileDeclaration,
        productionFiles: Map<Pair<String, String>, KoFileDeclaration>,
    ): List<String> {
        val testClass = file.classes(includeNested = false).firstOrNull { it.name == file.name }
        val subject = TestSubjects.subjectOf(file, productionFiles)
        if (testClass == null || subject == null) return emptyList()

        val grouped = testClass.classes(includeNested = false)
            .filter { it.hasAnnotationWithName("Nested") && TestSources.hasTests(it) }
            .mapNotNull { UnitTestGroupsRule.displayName(it) }
            .toSet()

        return (TestSubjects.publicMethods(subject) - grouped).map {
            "${file.nameWithExtension}: o método público `$it` do SUT deve ter um grupo " +
                "`@Nested` `${UnitTestGroupsRule.groupName(it)}` com teste"
        }
    }
}
