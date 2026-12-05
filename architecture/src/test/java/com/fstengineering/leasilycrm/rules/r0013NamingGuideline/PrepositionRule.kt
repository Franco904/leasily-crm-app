package com.fstengineering.leasilycrm.rules.r0013NamingGuideline

import com.fstengineering.leasilycrm.parsers.Glossary
import com.fstengineering.leasilycrm.sources.DeclaredName
import com.fstengineering.leasilycrm.sources.DeclaredNames
import java.text.Normalizer

object PrepositionRule {
    private val separators = Regex("""[ /-]""")
    private val marks = Regex("""\p{M}""")

    // Uma preposição vale pelas suas contrações; `para` e `com` não se trocam
    private val contractions = listOf(
        listOf("de", "da", "do", "das", "dos"),
        listOf("em", "no", "na", "nos", "nas"),
    )

    /**
     * Avalia os nomes declarados nos `.kt` e `.kts` dos [files], um mapa <caminho → conteúdo>,
     * contra os termos do [glossary] que têm preposição:
     *
     * - o nome não deve ter o termo com a preposição (`taxaDeLimpeza` deve ser `taxaLimpeza`), no
     *   singular ou no plural, com outra contração dela (`taxaDaLimpeza`) nem, no termo com
     *   barra, com um só dos lados;
     * - a descrição de teste, em português, fica fora.
     *
     * Violações em ordem de arquivo e linha, uma mensagem estável por violação; lista vazia = regra
     * respeitada.
     */
    fun violations(files: Map<String, String>, glossary: String): List<String> {
        val terms = Glossary.terms(glossary)
            .filter { term -> plain(term).split(separators).any { it in Glossary.prepositions } }
            .associateWith { spellings(plain(it)) }

        return DeclaredNames.of(files)
            .filterNot { it.isTestDescription }
            .flatMap { name ->
                terms.filterValues { has(name, it) }.keys.map {
                    "${name.location}: o nome `${name.text}` deve omitir a preposição de `$it`"
                }
            }
    }

    private fun spellings(term: String) = Regex(
        term.split(' ').joinToString("") { chunk ->
            val sides = chunk.split('/')

            (sides + chunk).distinct().joinToString("|", prefix = "(?:", postfix = ")") { side ->
                side.split(separators).joinToString("") { inflected(it) }
            }
        },
    )

    private fun inflected(word: String): String {
        val contraction = contractions.firstOrNull { word in it }

        if (contraction != null) return contraction.joinToString("|", prefix = "(?:", postfix = ")")

        return when {
            word.endsWith("ao") -> "(?:$word|${word.dropLast(2)}oes)"
            word.endsWith("m") -> "(?:$word|${word.dropLast(1)}ns)"
            word.endsWith("l") -> "(?:$word|${word.dropLast(1)}is)"
            word.endsWith("r") -> "$word(?:es)?"
            // O termo no plural também vale no singular
            word.endsWith("s") -> "$word?"
            else -> "${word}s?"
        }
    }

    private fun has(name: DeclaredName, term: Regex): Boolean {
        // A comparação é pelas palavras coladas: `Checkin` não se divide como no glossário
        val words = name.words.map { plain(it) }

        return words.indices.any { start ->
            words.drop(start).runningReduce { text, word -> text + word }.any { term.matches(it) }
        }
    }

    private fun plain(text: String) =
        Normalizer.normalize(text, Normalizer.Form.NFD).replace(marks, "").lowercase()
}
