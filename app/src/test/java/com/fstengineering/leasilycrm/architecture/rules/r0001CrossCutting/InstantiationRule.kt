package com.fstengineering.leasilycrm.architecture.rules.r0001CrossCutting

import com.fstengineering.leasilycrm.architecture.rules.r0000ProjectStructure.CompositionRootRule
import com.fstengineering.leasilycrm.architecture.sources.ExecutableCode
import com.fstengineering.leasilycrm.architecture.sources.ProductionSources
import com.lemonappdev.konsist.api.container.KoScope
import com.lemonappdev.konsist.api.declaration.KoFileDeclaration

object InstantiationRule {
    private val collaborator = Regex(
        """\w+(?:UseCase|Service|DataSource|Adapter|Repository|Store|Gateway|Provider|""" +
            """Storage|Api|Worker)""",
    )
    private val supertypeColon = Regex("""(?<![?:])(?<!\bobject\s{0,9}):\s*$""")
    private const val CONTEXT = 200

    /**
     * Avalia o código de produção fora dos pacotes `di` e do composition root, porque a classe
     * recebe o colaborador em vez de criá-lo:
     *
     * - a classe concreta do projeto terminada em `UseCase`, `Service`, `DataSource`, `Adapter`,
     *   `Repository`, `Store`, `Gateway`, `Provider`, `Storage`, `Api` ou `Worker` não deve ser
     *   instanciada, referenciada por `::` nem renomeada por alias de import ou `typealias`; a
     *   chamada da superclasse fica livre.
     *
     * Violações em ordem alfabética, uma mensagem estável por violação; lista vazia = regra
     * respeitada.
     */
    fun violations(scope: KoScope): List<String> {
        val production = scope.files.filter { ProductionSources.isProduction(it) }
        val types = production
            .flatMap { it.classes(includeNested = true) }
            .filterNot { it.hasAbstractModifier || it.hasSealedModifier }
            .map { it.name }
            .filter { collaborator.matches(it) }
            .toSet()
        if (types.isEmpty()) return emptyList()

        val names = types.joinToString("|")
        val creation = Regex(
            // chamada do construtor; a declaração da classe não cria a instância
            """(?<!\w)(?<!\bclass )($names)\s*(?:<[^\n]*?>)?\s*\(|""" +
                // construção só com a lambda final
                """(?:[=(]|\breturn\b)\s*(?:\w+\.)*($names)\s*\{|""" +
                """::\s*($names)\b|""" +
                """\bimport\s+[\w.]*\.($names)\s+as\b|""" +
                """\btypealias\s+\w+[^=\n]*=\s*(?:\w+\.)*($names)\b""",
        )

        return production
            .filterNot { isInjection(it) }
            .flatMap { file ->
                val code = ExecutableCode.of(file.text)

                creation.findAll(code)
                    .filterNot { isSupertype(code.substring(0, it.range.first)) }
                    .map { match -> match.groupValues.drop(1).first { it.isNotEmpty() } }
                    .distinct()
                    .map {
                        "${file.nameWithExtension}: `$it` deve ser criado só na injeção; " +
                            "receba-o pelo construtor"
                    }
                    .toList()
            }
            .sorted()
    }

    /** A chamada depois de `:` é a da superclasse, salvo no `object :`, que cria a instância. */
    private fun isSupertype(before: String) =
        supertypeColon.containsMatchIn(before.takeLast(CONTEXT))

    private fun isInjection(file: KoFileDeclaration) =
        "di" in ProductionSources.segmentsBelowRoot(file) || CompositionRootRule.isMember(file)
}
