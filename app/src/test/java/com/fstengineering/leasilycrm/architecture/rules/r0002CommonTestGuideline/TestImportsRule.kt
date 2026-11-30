package com.fstengineering.leasilycrm.architecture.rules.r0002CommonTestGuideline

import com.fstengineering.leasilycrm.architecture.sources.TestSources
import com.lemonappdev.konsist.api.container.KoScope
import com.lemonappdev.konsist.api.declaration.KoFileDeclaration

object TestImportsRule {
    private val otherAssertions = listOf(
        "org.junit.Assert",
        "org.junit.Assume",
        "org.junit.jupiter.api.Assertions",
        "org.junit.jupiter.api.assert",
        "org.junit.jupiter.api.Assum",
        "junit.",
        "kotlin.test.",
        "org.hamcrest.",
        "org.assertj.",
        "com.google.common.truth.",
        "androidx.test.ext.truth.",
    )
    private val wildcardsWithAssertions = listOf("org.junit.*", "org.junit.jupiter.api.*")
    private const val JUNIT = "org.junit."
    private const val JUNIT_5 = "org.junit.jupiter."

    /**
     * Avalia os imports de teste:
     *
     * - a asserção deve ser só com o kluent;
     * - `test/` deve usar só JUnit 5;
     * - `androidTest/` deve usar só JUnit 4.
     *
     * Violações em ordem alfabética, uma mensagem estável por violação; lista vazia = regra
     * respeitada.
     */
    fun violations(scope: KoScope): List<String> = scope.files
        .filter { TestSources.isTest(it) }
        .flatMap { file ->
            file.imports
                .map { if (it.isWildcard && !it.name.endsWith("*")) "${it.name}.*" else it.name }
                .mapNotNull { reasonOf(file, it) }
        }
        .sorted()

    private fun reasonOf(file: KoFileDeclaration, import: String): String? {
        val name = file.nameWithExtension
        return when {
            import in wildcardsWithAssertions ||
                otherAssertions.any { import.startsWith(it) } ->
                "$name: teste não deve importar `$import` (asserções só kluent)"

            TestSources.isUnit(file) && import.startsWith(JUNIT) && !import.startsWith(JUNIT_5) ->
                "$name: teste de unidade não deve importar `$import` (só JUnit 5)"

            TestSources.isInstrumented(file) && import.startsWith(JUNIT_5) ->
                "$name: teste instrumentado não deve importar `$import` (só JUnit 4)"

            else -> null
        }
    }
}
