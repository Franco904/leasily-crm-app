package com.fstengineering.leasilycrm.architecture.rules.r0010InterfaceDesignGuideline

import com.fstengineering.leasilycrm.architecture.sources.ExecutableCode
import com.fstengineering.leasilycrm.architecture.sources.TestSources
import com.lemonappdev.konsist.api.container.KoScope

object PartialMockRule {
    private val partialMock = Regex("""\b(?:spyk|SpyK|callOriginal|originalCall)\b""")

    /**
     * Avalia o código de teste, porque o teste usa a interface do módulo:
     *
     * - o teste não deve usar mock parcial: `spyk`, `@SpyK`, `callOriginal` nem `originalCall`.
     *
     * Violações em ordem alfabética, uma mensagem estável por violação; lista vazia = regra
     * respeitada.
     */
    fun violations(scope: KoScope): List<String> = scope.files
        .filter { TestSources.isTest(it) }
        .flatMap { file ->
            partialMock.findAll(ExecutableCode.of(file.text))
                .map { it.value }
                .distinct()
                .map {
                    "${file.nameWithExtension}: teste não deve usar `$it`; use o objeto de " +
                        "verdade ou um `mockk` da fronteira"
                }
                .toList()
        }
        .sorted()
}
