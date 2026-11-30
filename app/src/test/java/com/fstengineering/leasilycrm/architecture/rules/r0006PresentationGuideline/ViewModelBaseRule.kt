package com.fstengineering.leasilycrm.architecture.rules.r0006PresentationGuideline

import com.fstengineering.leasilycrm.architecture.sources.TestSources
import com.lemonappdev.konsist.api.container.KoScope

object ViewModelBaseRule {
    private val applicationViewModel = Regex("""\bAndroidViewModel\b""")

    /**
     * Avalia produção e teste, porque a base é `ViewModel`:
     *
     * - `AndroidViewModel` não deve ser usado.
     *
     * Violações em ordem alfabética, uma mensagem estável por violação; lista vazia = regra
     * respeitada.
     */
    fun violations(scope: KoScope): List<String> = scope.files
        .filter { applicationViewModel.containsMatchIn(TestSources.code(it)) }
        .map {
            "${it.nameWithExtension}: `AndroidViewModel` não deve ser usado; estenda `ViewModel`"
        }
        .sorted()
}
