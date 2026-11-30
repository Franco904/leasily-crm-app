package com.fstengineering.leasilycrm.architecture.rules.r0008DomainGuideline

import com.fstengineering.leasilycrm.architecture.rules.r0001CrossCutting.CrashRule
import com.fstengineering.leasilycrm.architecture.rules.r0001CrossCutting.LayerImportRule
import com.fstengineering.leasilycrm.architecture.sources.ExecutableCode
import com.fstengineering.leasilycrm.architecture.sources.ProductionSources
import com.lemonappdev.konsist.api.container.KoScope
import com.lemonappdev.konsist.api.declaration.KoFileDeclaration
import com.lemonappdev.konsist.api.provider.KoNameProvider

object DomainIsolationRule {
    private val marker = Regex(
        """\bsuspend\b|""" +
            """@(?:\w+:)?(?:\w+\.)*(?:Entity|PrimaryKey|ColumnInfo|Parcelize|Serializable|""" +
            """Composable)\b""",
    )
    private val annotationPrefix = Regex("""^@(?:\w+:)?(?:\w+\.)*""")
    private val qualifiedName = Regex(
        """(?<![\w.@])(?:android|androidx|javax|java(?!\.(?:time|math)\b)|""" +
            """kotlinx(?!\.collections\.immutable\b))(?:\.\w+)+""",
    )
    private val port = Regex("""\w*(?:Repository|DataSource)$""")

    /**
     * Avalia o `domain/` (os imports ficam com a [LayerImportRule], e o `throw`, com a
     * [CrashRule]):
     *
     * - não deve ter `suspend`;
     * - não deve ter anotação de persistência, serialização ou tela;
     * - não deve ter nome qualificado de biblioteca de fora;
     * - não deve declarar `*Repository` nem `*DataSource`.
     *
     * Violações em ordem alfabética, uma mensagem estável por violação; lista vazia = regra
     * respeitada.
     */
    fun violations(scope: KoScope): List<String> = scope.files
        .filter { ProductionSources.isProduction(it) }
        .filter { "domain" in ProductionSources.segmentsBelowRoot(it) }
        .flatMap { markerViolations(it) + portViolations(it) }
        .sorted()

    private fun markerViolations(file: KoFileDeclaration) =
        ExecutableCode.of(file.text).let { code ->
            val body = code.lineSequence()
                .filterNot { it.startsWith("import ") || it.startsWith("package ") }
                .joinToString("\n")
            marker.findAll(code).map { it.value.replace(annotationPrefix, "@") } +
                qualifiedName.findAll(body).map { it.value }
        }
            .distinct()
            .map { "${file.nameWithExtension}: o `domain/` deve ser puro, sem `$it`" }
            .toList()

    private fun portViolations(file: KoFileDeclaration) = (
        file.classes(includeNested = true) +
            file.interfaces(includeNested = true) +
            file.objects(includeNested = true)
        )
        .map { (it as KoNameProvider).name }
        .filter { port.matches(it) }
        .map {
            "${file.nameWithExtension}: `domain/` não deve declarar `$it`; a persistência é " +
                "de `infra/`"
        }
}
