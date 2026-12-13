package com.fstengineering.leasilycrm.rules.naming

import com.fstengineering.leasilycrm.parsers.Glossary
import com.fstengineering.leasilycrm.sources.DeclaredNames
import java.text.Normalizer

object GlossaryVocabularyRule {
    private val marks = Regex("""\p{M}""")
    private val camelBoundary = Regex("""(?<=[a-z0-9])(?=[A-Z])|(?<=[A-Z])(?=[A-Z][a-z])""")
    private val digits = Regex("""\d+""")

    /**
     * Avalia os nomes declarados nos `.kt` e `.kts` dos [files], um mapa <caminho → conteúdo>,
     * contra as entradas `_Evitar_` do [glossary], a única fonte das palavras proibidas:
     *
     * - o nome não deve ter uma entrada `_Evitar_` de uma só palavra, no singular ou no plural,
     *   ignorados caixa, acento e dígito;
     * - a entrada não vale para o nome que também usa o termo canônico a que ela pertence
     *   (`OrigemContato`);
     * - o `_Alias de código_` (legado documentado), a entrada de mais de uma palavra e a descrição
     *   de teste, em português, ficam fora.
     *
     * Violações em ordem de arquivo e linha, uma mensagem estável por violação; lista vazia = regra
     * respeitada.
     */
    fun violations(files: Map<String, String>, glossary: String): List<String> {
        val avoided = Glossary.entries(glossary).flatMap { entry ->
            entry.avoided.filter { ' ' !in it }.map { it to entry.term }
        }

        return DeclaredNames.of(files)
            .filterNot { it.isTestDescription }
            .flatMap { name ->
                val words = plainWords(name.text)

                avoided
                    .filter { (word, term) ->
                        has(words, plainWords(word)) &&
                            !has(words, plainWords(term).filterNot { it in Glossary.prepositions })
                    }
                    .map { (word, term) ->
                        "${name.location}: o nome `${name.text}` não deve ter a palavra " +
                            "`$word`, que o glossário manda evitar; use o termo `$term`"
                    }
            }
    }

    private fun plainWords(text: String): List<String> = plain(text)
        .split(camelBoundary)
        .flatMap { it.split(' ', '-', '_') }
        .flatMap { it.split(digits) }
        .filter { it.isNotEmpty() }
        .map { it.lowercase() }

    private fun plain(text: String) =
        Normalizer.normalize(text, Normalizer.Form.NFD).replace(marks, "")

    private fun has(nameWords: List<String>, target: List<String>) = nameWords
        .windowed(target.size)
        .any { window -> window.zip(target).all { (word, expected) -> word in forms(expected) } }

    private fun forms(word: String) = listOf(
        word,
        "${word}s",
        "${word}es",
        word.replace(Regex("m$"), "ns"),
    )
}
