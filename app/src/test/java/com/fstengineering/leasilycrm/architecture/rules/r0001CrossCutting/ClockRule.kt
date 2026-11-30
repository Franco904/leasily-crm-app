package com.fstengineering.leasilycrm.architecture.rules.r0001CrossCutting

import com.fstengineering.leasilycrm.architecture.sources.ExecutableCode
import com.fstengineering.leasilycrm.architecture.sources.ProductionSources
import com.lemonappdev.konsist.api.container.KoScope

object ClockRule {
    private val providers = listOf("core", "domain", "providers")
    private const val TIME_TYPES = "Instant|LocalDate|LocalDateTime|LocalTime|ZonedDateTime|" +
        "OffsetDateTime|OffsetTime|Year|YearMonth|MonthDay|HijrahDate|JapaneseDate|" +
        "MinguoDate|ThaiBuddhistDate"
    private const val RENAMABLE = "java\\.time\\.(?:$TIME_TYPES|Clock)|" +
        "java\\.util\\.(?:Calendar|Date|GregorianCalendar)"

    /** Tipos de `java.util` que nascem com a data atual; o nome solto exige o import. */
    private const val CURRENT_TYPES = "Date|GregorianCalendar"
    private val currentTypeImport = Regex("""\bimport\s+java\.util\.($CURRENT_TYPES|\*)(?![\w.])""")

    /** O provedor criado fora da injeção, onde o teste não o substitui. */
    private val compositionDefault =
        Regex("""staticCompositionLocalOf\s*<[^<>]*>\s*\{\s*\w+ProviderImpl\(\)\s*\}""")
    private val clockRead = Regex(
        // `now` dos tipos de `java.time`, chamado ou referenciado
        """(?<![\w.])(?:java\.time\.)?(?:$TIME_TYPES)\s*(?:\.|::)\s*now\b|""" +
            """\bCalendar\s*(?:\.|::)\s*getInstance\b|""" +
            """\bjava\.util\.(?:$CURRENT_TYPES)\s*\(\s*\)|""" +
            """\bSystem\s*(?:\.|::)\s*currentTimeMillis\b|""" +
            """\bClock\s*(?:\.|::)\s*(?:system\w*|System\b)|""" +
            // import que permitiria ler o relógio por outro nome
            """\bimport\s+(?:$RENAMABLE)(?:\.(?:now\b|getInstance\b|\*)|\s+as\b)""",
    )
    private val providerCreation = Regex("""\bApp(?:Date|DateTime|Time)ProviderImpl\s*\(\s*\)""")
    private val spaces = Regex("""\s*(\.|::|\()\s*""")

    /**
     * Avalia o código de produção fora de `core/domain/providers/`, que o teste substitui:
     *
     * - o relógio não deve ser lido: `now` de `java.time` e de `Clock`, `Calendar.getInstance`,
     *   `GregorianCalendar()`, `Date()` e `System.currentTimeMillis` (relógios monotônicos, como
     *   `nanoTime` e `SystemClock`, não dizem a hora e ficam livres);
     * - os tipos de data e relógio não devem ser importados com alias nem `*`, e `now` e
     *   `getInstance` não devem ser importados;
     * - `App(Date|DateTime|Time)ProviderImpl` só deve ser criado em `di` ou como padrão de um
     *   `staticCompositionLocalOf`.
     *
     * Violações em ordem alfabética, uma mensagem estável por violação; lista vazia = regra
     * respeitada.
     */
    fun violations(scope: KoScope): List<String> = scope.files
        .filter { ProductionSources.isProduction(it) }
        .filterNot { ProductionSources.segmentsBelowRoot(it).take(providers.size) == providers }
        .flatMap { file ->
            val code = ExecutableCode.of(file.text)
            val isInjection = "di" in ProductionSources.segmentsBelowRoot(file)
            val creations = if (isInjection) emptySequence() else providerCreation
                .findAll(code.replace(compositionDefault, " "))
                .filterNot { code.substring(0, it.range.first).endsWith("class ") }

            (clockRead.findAll(code) + currentTypeCreations(code) + creations)
                .map { it.value.replace(spaces, "$1") }
                .distinct()
                .map {
                    "${file.nameWithExtension}: só `core/domain/providers/` deve ler o " +
                        "relógio, sem `$it`"
                }
                .toList()
        }
        .sorted()

    private fun currentTypeCreations(code: String): Sequence<MatchResult> {
        val imported = currentTypeImport.findAll(code)
            .map { it.groupValues[1] }
            .flatMap { if (it == "*") CURRENT_TYPES.split('|') else listOf(it) }
            .toSet()

        return imported.asSequence()
            .flatMap { Regex("""(?<![\w.])$it\s*\(\s*\)""").findAll(code) }
    }
}
