package com.fstengineering.leasilycrm.rules.r0013NamingGuideline

import com.fstengineering.leasilycrm.sources.DeclaredNames

object SingleLetterNameRule {
    private val allowed = setOf("i", "j", "k", "e", "v", "_")

    /**
     * Avalia os nomes declarados nos `.kt` e `.kts` dos [files], um mapa <caminho → conteúdo>:
     *
     * - o nome de uma letra deve ser `i`, `j`, `k` (índice de loop), `e` (exceção ou erro) ou `v`
     *   (valor); só o conjunto é verificado, e o papel de cada letra fica com o revisor;
     * - o parâmetro de tipo (`T`, `K`) fica fora.
     *
     * Violações em ordem de arquivo e linha, uma mensagem estável por violação; lista vazia = regra
     * respeitada.
     */
    fun violations(files: Map<String, String>): List<String> = DeclaredNames.of(files)
        .filter { !it.isTypeParameter && it.text.length == 1 && it.text !in allowed }
        .map { "${it.location}: o nome de uma letra `${it.text}` deve ser `i`, `j`, `k`, `e` ou `v`" }
}
