package com.fstengineering.leasilycrm.architecture.rules.r0001CrossCutting

import com.fstengineering.leasilycrm.architecture.sources.ExecutableCode
import com.fstengineering.leasilycrm.architecture.sources.ProductionSources
import com.lemonappdev.konsist.api.container.KoScope

object ExceptionLoggerRule {
    private val logger = Regex("""\bExceptionLogger\b""")

    /**
     * Avalia o código de produção, porque a falha é registrada onde é capturada:
     *
     * - só `infra/` deve usar o `ExceptionLogger`.
     *
     * Violações em ordem alfabética, uma mensagem estável por violação; lista vazia = regra
     * respeitada.
     */
    fun violations(scope: KoScope): List<String> = scope.files
        .filter { ProductionSources.isProduction(it) }
        .filterNot { "infra" in ProductionSources.segmentsBelowRoot(it) }
        .filter { logger.containsMatchIn(ExecutableCode.of(it.text)) }
        .map { "${it.nameWithExtension}: só `infra/` deve usar o `ExceptionLogger`" }
        .sorted()
}
