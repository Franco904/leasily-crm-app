package com.fstengineering.leasilycrm.architecture.rules.r0011ErrorHandlingGuideline

import com.fstengineering.leasilycrm.architecture.sources.ExecutableCode
import com.fstengineering.leasilycrm.architecture.sources.ProductionSources
import com.lemonappdev.konsist.api.container.KoScope
import com.lemonappdev.konsist.api.declaration.KoFileDeclaration

object GenericCatchRule {
    private const val GENERIC = "Exception|RuntimeException"
    private const val PACKAGE = """(?:(?:java\.lang|kotlin)\.)?"""
    private val boundaryPackage = listOf("core", "infra", "utils")
    private val usages = listOf(
        Regex("""\bcatch\s*\([^:)]*:\s*$PACKAGE($GENERIC)\b""") to null,
        // operador de Flow: com receptor, por import, ou sem o tipo que o `catch` do `try` exige
        Regex("""(?:\.|::)\s*catch\b""") to ".catch",
        Regex("""(?<![.\w])catch(?=\s*\{|\s*\([^:)]*\))""") to "catch",
        Regex("""\bimport\s+$PACKAGE(?:$GENERIC)\s+as\b""") to "import as",
        Regex("""\btypealias\s+\w+\s*=\s*$PACKAGE(?:$GENERIC)\b""") to "typealias",
    )

    /**
     * Avalia o código de todos os source sets, porque a borda relança o cancelamento e a exceção
     * fatal e registra a falha:
     *
     * - só `core/infra/utils/BoundaryUtils.kt` deve capturar `Exception` ou `RuntimeException` e
     *   usar o operador `catch` de `Flow`;
     * - as duas não devem ser renomeadas por alias de import nem por `typealias`.
     *
     * Violações em ordem alfabética, uma mensagem estável por violação; lista vazia = regra
     * respeitada.
     */
    fun violations(scope: KoScope): List<String> = scope.files
        .filter { "/src/" in it.path && !isBoundary(it) }
        .flatMap { file ->
            val code = ExecutableCode.of(file.text)

            usages
                .flatMap { (regex, label) ->
                    regex.findAll(code).map { label ?: it.groupValues[1] }.toList()
                }
                .distinct()
                .map {
                    "${file.nameWithExtension}: só `BoundaryUtils.kt` deve capturar a exceção " +
                        "genérica, sem `$it`"
                }
        }
        .sorted()

    private fun isBoundary(file: KoFileDeclaration) =
        file.nameWithExtension == "BoundaryUtils.kt" &&
            ProductionSources.isProduction(file) &&
            ProductionSources.segmentsBelowRoot(file) == boundaryPackage
}
