package com.fstengineering.leasilycrm.architecture.rules.r0011ErrorHandlingGuideline

import com.fstengineering.leasilycrm.architecture.sources.ExecutableCode
import com.lemonappdev.konsist.api.container.KoScope

object UnrecoverableCatchRule {
    private const val TYPES = """Throwable|\w*Error|SecurityException|GeneralSecurityException"""
    private const val PLATFORM = """(?:java\.(?:lang|security)|kotlin)\."""
    private val usages = listOf(
        Regex("""\b(runCatching|mapCatching|recoverCatching)\b""") to null,
        Regex("""\bcatch\s*\([^:)]*:\s*(?:\w+\.)*($TYPES)\b""") to null,
        Regex("""\bimport\s+$PLATFORM(?:$TYPES)\s+as\b""") to "import as",
        // sem pacote, só nomes fechados: o app tem os próprios tipos terminados em `Error`
        Regex(
            """\btypealias\s+\w+\s*=\s*(?:$PLATFORM(?:$TYPES)|""" +
                """Throwable|Error|OutOfMemoryError|StackOverflowError|AssertionError|""" +
                """VirtualMachineError|LinkageError|SecurityException|""" +
                """GeneralSecurityException)\b""",
        ) to "typealias",
    )

    /**
     * Avalia o código de todos os source sets, porque continuar após uma falha irrecuperável
     * propaga estado corrompido:
     *
     * - `runCatching`, `mapCatching` e `recoverCatching` não devem ser usados, porque capturam
     *   `Throwable` e o cancelamento;
     * - `catch` não deve capturar `Throwable`, tipo terminado em `Error`, `SecurityException` nem
     *   `GeneralSecurityException`;
     * - esses tipos não devem ser renomeados por alias de import nem por `typealias`.
     *
     * Violações em ordem alfabética, uma mensagem estável por violação; lista vazia = regra
     * respeitada.
     */
    fun violations(scope: KoScope): List<String> = scope.files
        .filter { "/src/" in it.path }
        .flatMap { file ->
            val code = ExecutableCode.of(file.text)

            usages
                .flatMap { (regex, label) ->
                    regex.findAll(code).map { label ?: it.groupValues[1] }.toList()
                }
                .distinct()
                .map {
                    "${file.nameWithExtension}: o irrecuperável não deve ser capturado, sem `$it`"
                }
        }
        .sorted()
}
