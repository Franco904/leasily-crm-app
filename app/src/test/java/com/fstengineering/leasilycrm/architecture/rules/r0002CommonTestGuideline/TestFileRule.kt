package com.fstengineering.leasilycrm.architecture.rules.r0002CommonTestGuideline

import com.fstengineering.leasilycrm.architecture.sources.TestSources
import com.lemonappdev.konsist.api.container.KoScope
import com.lemonappdev.konsist.api.declaration.KoFileDeclaration

object TestFileRule {
    /**
     * Avalia o arquivo com testes:
     *
     * - o nome deve terminar em `Test`;
     * - deve declarar a classe de mesmo nome;
     * - essa deve ser a única classe de teste;
     * - deve espelhar, no mesmo pacote, um arquivo de `main` (testes em /architecture não precisam
     *   espelhar).
     *
     * Violações em ordem alfabética, uma mensagem estável por violação; lista vazia = regra
     * respeitada.
     */
    fun violations(scope: KoScope): List<String> {
        val productionFiles = scope.files
            .filter { "/src/main/" in it.path }
            .map { it.packagee?.name.orEmpty() to it.name }
            .toSet()

        return scope.files
            .filter { TestSources.isTest(it) && TestSources.hasTests(it) }
            .flatMap { violationsOf(it, productionFiles) }
            .sorted()
    }

    private fun violationsOf(
        file: KoFileDeclaration,
        productionFiles: Set<Pair<String, String>>,
    ): List<String> {
        val name = file.nameWithExtension
        val pkg = file.packagee?.name.orEmpty()
        val subject = file.name.removeSuffix("Test")
        return when {
            !file.name.endsWith("Test") ->
                listOf("$name: o nome do arquivo de teste deve terminar em `Test`")

            file.classes(includeNested = false).none { it.name == file.name } ->
                listOf("$name: o arquivo deve declarar a classe `${file.name}`")

            file.classes(includeNested = false).count { TestSources.hasTests(it) } > 1 ->
                listOf("$name: o arquivo deve declarar uma única classe de teste")

            pkg to subject !in productionFiles && !TestSources.isArchitecture(file) ->
                listOf("$name: `$subject.kt` deve existir em main no pacote `$pkg`")

            else -> emptyList()
        }
    }
}
