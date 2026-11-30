package com.fstengineering.leasilycrm.architecture.rules.r0002CommonTestGuideline

import com.fstengineering.leasilycrm.architecture.sources.TestSources
import com.lemonappdev.konsist.api.container.KoScope
import com.lemonappdev.konsist.api.declaration.KoFunctionDeclaration

object TestNamesRule {
    private val unitTemplate = Regex("""Deve \S.* quando \S.*""")
    private val instrumentedTemplate = Regex("deve[A-Z]\\w*Quando[A-Z]\\w*")
    private val codeInDescription = Regex("[._=()]|[a-zà-ú][A-Z]")

    /**
     * Avalia o nome de cada teste:
     *
     * - em `test/`, deve seguir o template `Deve … quando …`;
     * - em `test/`, não deve ter código na descrição;
     * - em `androidTest/`, deve seguir o template `deve…Quando…`.
     *
     * Violações em ordem alfabética, uma mensagem estável por violação; lista vazia = regra
     * respeitada.
     */
    fun violations(scope: KoScope): List<String> = scope.functions()
        .filter { TestSources.isTestFunction(it) }
        .flatMap { violationsOf(it) }
        .sorted()

    private fun violationsOf(function: KoFunctionDeclaration): List<String> {
        val source = function.containingFile
        val file = source.nameWithExtension
        val name = function.name
        return when {
            TestSources.isUnit(source) -> unitViolations(file, name)
            TestSources.isInstrumented(source) -> instrumentedViolations(file, name)
            else -> emptyList()
        }
    }

    private fun unitViolations(file: String, name: String): List<String> = when {
        !unitTemplate.matches(name) -> listOf(
            "$file: `$name` deve seguir o template `Deve [resultado] quando [ação]` de test/",
        )

        codeInDescription.containsMatchIn(name) -> listOf(
            "$file: `$name` não deve ter código na descrição",
        )

        else -> emptyList()
    }

    private fun instrumentedViolations(file: String, name: String): List<String> =
        if (instrumentedTemplate.matches(name)) {
            emptyList()
        } else {
            listOf("$file: `$name` deve seguir o template `deve<Resultado>Quando<Condição>` de androidTest/")
        }
}
