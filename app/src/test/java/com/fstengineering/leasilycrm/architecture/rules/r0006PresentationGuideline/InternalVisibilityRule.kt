package com.fstengineering.leasilycrm.architecture.rules.r0006PresentationGuideline

import com.fstengineering.leasilycrm.architecture.sources.TestSources
import com.lemonappdev.konsist.api.container.KoScope

object InternalVisibilityRule {
    private val modifier = Regex(
        """(?<![.\w])internal(?=\s+(?:@|(?:fun|val|var|class|object|interface|data|sealed|enum|""" +
            """const|lateinit|override|suspend|inline|operator|infix|annotation|value|abstract|""" +
            """open|final|companion|typealias|constructor|private|protected|tailrec|external|""" +
            """expect|actual|set|get|inner)\b))""",
    )

    /**
     * Avalia produção e teste, porque o app é um módulo Gradle só:
     *
     * - o modificador `internal` não deve ser usado.
     *
     * Violações em ordem alfabética, uma mensagem estável por violação; lista vazia = regra
     * respeitada.
     */
    fun violations(scope: KoScope): List<String> = scope.files
        .filter { modifier.containsMatchIn(TestSources.code(it)) }
        .map {
            "${it.nameWithExtension}: `internal` não deve ser usado; o app é um módulo só: use " +
                "público ou `private`"
        }
        .sorted()
}
