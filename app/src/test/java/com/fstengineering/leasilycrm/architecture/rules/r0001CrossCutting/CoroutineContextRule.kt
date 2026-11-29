package com.fstengineering.leasilycrm.architecture.rules.r0001CrossCutting

import com.fstengineering.leasilycrm.architecture.sources.ProductionSources
import com.fstengineering.leasilycrm.architecture.sources.TestSources
import com.lemonappdev.konsist.api.container.KoScope

object CoroutineContextRule {
    private val contextSwitch = Regex(
        """\b(?:withContext|flowOn|runBlocking|Dispatchers|CoroutineDispatcher|""" +
            """asCoroutineDispatcher)\b""",
    )
    private val allowed = setOf("infra", "di")

    /**
     * `withContext`, `flowOn`, `runBlocking`, `Dispatchers`, `CoroutineDispatcher` e
     * `asCoroutineDispatcher` devem ficar em `infra/` e `di/`: a main-safety é da ponta de
     * infra.
     *
     * Violações em ordem alfabética, uma mensagem estável por violação; lista vazia = regra
     * respeitada.
     */
    fun violations(scope: KoScope): List<String> = scope.files
        .filter { ProductionSources.isProduction(it) }
        .filterNot { file -> ProductionSources.segmentsBelowRoot(file).any { it in allowed } }
        .flatMap { file ->
            contextSwitch.findAll(TestSources.code(file))
                .map { it.value }
                .distinct()
                .map { "${file.nameWithExtension}: `$it` deve ficar em `infra/` ou `di/`" }
                .toList()
        }
        .sorted()
}
