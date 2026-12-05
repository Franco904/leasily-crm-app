package com.fstengineering.leasilycrm.architecture.rules.r0000ProjectStructure

object ScriptLocationRule {
    private val scriptExtensions = setOf("py", "sh", "sql")

    /**
     * Avalia os [paths], relativos à raiz do repositório:
     *
     * - o `.py`, `.sh` ou `.sql` deve ficar em `scripts/`, na raiz.
     *
     * Violações em ordem alfabética, uma mensagem estável por violação; lista vazia = regra
     * respeitada.
     */
    fun violations(paths: List<String>): List<String> = paths
        .filter { isScript(it) && !it.startsWith(prefix = "scripts/") }
        .sorted()
        .map { "$it: o script (`.py`, `.sh`, `.sql`) deve ficar em `scripts/`" }

    private fun isScript(path: String) =
        path.substringAfterLast(delimiter = '.', missingDelimiterValue = "") in scriptExtensions
}
