package com.fstengineering.leasilycrm.rules.presentation

import com.fstengineering.leasilycrm.sources.ProductionSources
import com.fstengineering.leasilycrm.sources.TestSources
import com.lemonappdev.konsist.api.container.KoScope
import com.lemonappdev.konsist.api.declaration.KoFileDeclaration

object ThemeTokenRule {
    private const val THEME_PATH = "/core/presentation/theme/"
    private val textStyle = Regex("""\bTextStyle\(""")

    /**
     * Avalia a construção de `TextStyle(` na produção, fora de `core/presentation/theme/`.
     *
     * Violações em ordem alfabética, uma mensagem estável por violação; lista vazia = regra
     * respeitada.
     */
    fun violations(scope: KoScope): List<String> = scope.files
        .filter { ProductionSources.isProduction(it) && THEME_PATH !in it.path }
        .flatMap { fileViolations(it) }
        .sorted()

    private fun fileViolations(file: KoFileDeclaration): List<String> {
        val code = TestSources.codeKeepingLines(file.text)

        return textStyle.findAll(code).map {
            "${file.nameWithExtension}:${
                code.take(it.range.first).count { char -> char == '\n' } + 1
            }: " +
                "`TextStyle(` não deve ser criado fora do tema: use " +
                "`MaterialTheme.typography.<token>`, com `.copy(...)` se precisar"
        }.toList()
    }
}
