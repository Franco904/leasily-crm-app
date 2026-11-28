package com.fstengineering.leasilycrm.architecture.rules

import com.lemonappdev.konsist.api.container.KoScope
import com.lemonappdev.konsist.api.declaration.KoFileDeclaration

object UnitTestImportsRule {
    private const val ROOT = "com.fstengineering.leasilycrm"

    private val domainBannedPrefixes = listOf("android.", "androidx.", "io.mockk.")
    private val domainBannedLayers = setOf("infra", "application", "presentation")

    /**
     * O teste de domínio não deve importar android, androidx, mockk, infra, application nem
     * presentation, e nenhum teste de unidade deve importar Room ou `AppDatabase`.
     *
     * Violações em ordem alfabética, uma mensagem estável por violação; lista vazia = regra
     * respeitada.
     */
    fun violations(scope: KoScope): List<String> = scope.files
        .filter { TestSources.isUnit(it) }
        .flatMap { file -> file.imports.map { it.name }.mapNotNull { reasonOf(file, it) } }
        .sorted()

    private fun reasonOf(file: KoFileDeclaration, import: String): String? {
        val name = file.nameWithExtension
        return when {
            isDomainTest(file) && isDomainBanned(import) ->
                "$name: teste de domínio não deve importar `$import` " +
                    "(android, androidx, mockk, infra, application, presentation)"

            import.startsWith("androidx.room") || import.substringAfterLast('.') == "AppDatabase" ->
                "$name: teste de unidade não deve importar `$import` " +
                    "(banco só em androidTest)"

            else -> null
        }
    }

    private fun isDomainTest(file: KoFileDeclaration) =
        "domain" in file.packagee?.name.orEmpty().split('.')

    private fun isDomainBanned(import: String): Boolean {
        if (domainBannedPrefixes.any { import.startsWith(it) }) return true
        if (!import.startsWith("$ROOT.")) return false
        return import.removePrefix("$ROOT.").split('.').any { it in domainBannedLayers }
    }
}
