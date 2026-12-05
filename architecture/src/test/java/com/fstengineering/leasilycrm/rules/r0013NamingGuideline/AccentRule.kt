package com.fstengineering.leasilycrm.rules.r0013NamingGuideline

import com.fstengineering.leasilycrm.sources.DeclaredNames

object AccentRule {
    private const val VIOLATION = "deve usar só ASCII, sem acento nem cedilha"

    /**
     * Avalia os caminhos dos [files], um mapa <caminho → conteúdo>, e os nomes declarados nos
     * seus `.kt` e `.kts`:
     *
     * - o caminho deve usar só caracteres ASCII, sem acento nem cedilha;
     * - o nome declarado também; a descrição de teste, em português, fica fora.
     *
     * Violações em ordem de arquivo e linha, uma mensagem estável por violação; lista vazia = regra
     * respeitada.
     */
    fun violations(files: Map<String, String>): List<String> {
        val paths = files.keys.filterNot { isAscii(it) }
            .map { it to "$it: o caminho $VIOLATION" }
        // O nome do arquivo já está no caminho
        val names = DeclaredNames.of(files)
            .filter { it.line != null && !it.isTestDescription && !isAscii(it.text) }
            .map { it.path to "${it.location}: o nome `${it.text}` $VIOLATION" }

        return (paths + names).sortedBy { (path) -> path }.map { (_, violation) -> violation }
    }

    private fun isAscii(text: String) = text.all { it.code < 128 }
}
