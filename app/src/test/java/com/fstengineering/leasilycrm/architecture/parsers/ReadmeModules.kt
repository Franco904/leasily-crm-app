package com.fstengineering.leasilycrm.architecture.parsers

import org.amshove.kluent.shouldContain
import org.amshove.kluent.shouldNotContain

object ReadmeModules {
    private const val SECTION_HEADING = "## Estrutura do Projeto"
    private const val NO_CONTEXT = "—"
    private val moduleRow = Regex("""^\|\s*`([A-Za-z][A-Za-z0-9]*)`\s*\|""")

    /**
     * Módulo → contexto delimitado; `null` quando o módulo não tem contexto (`—`). O README deve
     * ter a seção de estrutura e a coluna de contexto em cada linha de módulo.
     */
    fun parse(readme: String): Map<String, String?> {
        val lines = readme.lines().map { it.trim() }
        lines shouldContain SECTION_HEADING

        val rows = lines
            .drop(lines.indexOf(SECTION_HEADING) + 1)
            .takeWhile { !it.startsWith("## ") }
            .filter { moduleRow.containsMatchIn(it) }
        rows.map { contextCell(it) } shouldNotContain ""

        return rows.associate { row -> moduleOf(row) to contextOf(row) }
    }

    private fun moduleOf(row: String) = moduleRow.find(row)?.groupValues?.get(1).orEmpty()

    private fun contextCell(row: String) = row.split('|').getOrNull(2)?.trim().orEmpty()

    private fun contextOf(row: String) = contextCell(row).takeUnless { it.startsWith(NO_CONTEXT) }
}
