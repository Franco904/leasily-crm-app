package com.fstengineering.leasilycrm.architecture.sources

/**
 * O que um fonte Kotlin executa: comentário, texto, caractere e nome entre crases são desconsiderados;
 * a expressão de cada `${…}` fica, mesmo dentro de um texto que está dentro de outra expressão.
 */
object ExecutableCode {
    fun of(text: String): String = KotlinScanner(text).code
}
