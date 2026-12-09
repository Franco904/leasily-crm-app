package com.fstengineering.leasilycrm.parsers

import java.text.Normalizer

object Glossary {
    private const val SECTION_HEADING = "## Linguagem"
    private const val CONTEXT_PREFIX = "### "
    private const val AVOID_LABEL = "_Evitar_:"
    private const val ALIAS_LABEL = "_Alias de código_:"

    private val termLine = Regex("""^\*\*(.+?)\*\*(.*)$""")
    private val definitionStart = Regex("""^(?:\s*\([^)]*\))?:(.*)$""")
    private val qualifier = Regex("""\s*\([^)]*\)""")
    private val avoidEntry = Regex("""[\p{L}\p{N}-]+(?: [\p{L}\p{N}-]+)*""")
    private val conjunction = Regex("""(?:^| )(?:e|ou)(?: |$)""")
    private val aliasEntry = Regex("""`[A-Za-z][A-Za-z0-9]*`""")
    val prepositions =
        setOf("de", "da", "do", "das", "dos", "em", "no", "na", "nos", "nas", "para", "com")

    private class Term(val name: String, val context: String, val isDefined: Boolean) {
        val avoided = mutableListOf<String>()
        val aliases = mutableListOf<String>()
    }

    /**
     * Valida o formato da seção de linguagem do glossário, de que o hook de vocabulário e as
     * regras de nomes dependem:
     *
     * - todo termo deve ter definição, na própria linha ou na lista que a segue;
     * - as entradas de `_Evitar_` devem ser separadas por vírgula;
     * - cada alias deve ser um identificador entre crases;
     * - o termo não deve se repetir no mesmo contexto;
     * - entrada a evitar e alias não devem ser um termo canônico, ignorados caixa, acento,
     *   espaço, hífen e preposição.
     *
     * Qualificador entre parênteses não faz parte do termo nem da entrada. Lista vazia = formato
     * respeitado.
     */
    fun violations(markdown: String): List<String> {
        val violations = mutableListOf<String>()
        val terms = parse(markdown, violations)

        if (terms.isEmpty()) return listOf("Glossário deve ter a seção `$SECTION_HEADING` com termos")

        violations += terms.filterNot { it.isDefined }
            .map { "Termo `${it.name}` deve ter definição" }
        violations += terms.groupBy { it.context to it.name }
            .filterValues { it.size > 1 }
            .keys
            .map { (context, name) -> "Termo `$name` não deve se repetir em `$context`" }

        val canonical = terms.map { comparable(it.name) }.toSet()
        violations += terms.flatMap { term ->
            (term.avoided + term.aliases)
                .filter { comparable(it) in canonical }
                .map { "`$it`, de `${term.name}`, não deve ser um termo canônico" }
        }

        return violations
    }

    /** Termos canônicos da seção de linguagem, na ordem do [markdown] e sem o qualificador. */
    fun terms(markdown: String): List<String> = parse(markdown, mutableListOf()).map { it.name }

    /** O termo [term] com as entradas `_Evitar_` que o glossário lhe dá. */
    class Entry(val term: String, val avoided: List<String>)

    /** Termos da seção de linguagem que têm `_Evitar_`, na ordem do [markdown]. */
    fun entries(markdown: String): List<Entry> = parse(markdown, mutableListOf())
        .filter { it.avoided.isNotEmpty() }
        .map { Entry(it.name, it.avoided) }

    private fun parse(markdown: String, violations: MutableList<String>): List<Term> {
        val lines = markdown.lines().map { it.trim() }
        val section = lines
            .dropWhile { it != SECTION_HEADING }
            .drop(1)
            .takeWhile { !it.startsWith("## ") }

        val terms = mutableListOf<Term>()
        var context = ""
        section.forEachIndexed { index, line ->
            val match = termLine.find(line)
            val term = terms.lastOrNull()?.takeIf { it.context == context }
            when {
                line.startsWith(CONTEXT_PREFIX) -> context = line.removePrefix(CONTEXT_PREFIX)
                match != null -> {
                    val (bold, rest) = match.destructured
                    val isDefined = isDefined(rest, following = section.drop(index + 1))
                    terms += Term(bold.replace(qualifier, ""), context, isDefined)
                }

                term != null && line.startsWith(AVOID_LABEL) ->
                    term.avoided += avoided(line.removePrefix(AVOID_LABEL), term, violations)

                term != null && line.startsWith(ALIAS_LABEL) ->
                    term.aliases += aliases(line.removePrefix(ALIAS_LABEL), term, violations)

                startsWithEmphasis(line) -> violations +=
                    "Linha deve usar `$AVOID_LABEL` ou `$ALIAS_LABEL` abaixo de um termo: `$line`"
            }
        }

        return terms
    }

    private fun isDefined(rest: String, following: List<String>): Boolean {
        val definition = definitionStart.find(rest)?.groupValues?.get(1) ?: return false
        val next = following.firstOrNull { it.isNotEmpty() }.orEmpty()

        return definition.isNotBlank() || next.startsWith("- ")
    }

    private fun startsWithEmphasis(line: String) =
        line.startsWith("_") || (line.startsWith("*") && !line.startsWith("* "))

    private fun avoided(value: String, term: Term, violations: MutableList<String>): List<String> {
        val entries = value.replace(qualifier, "").split(',').map { it.trim() }
        val (valid, invalid) = entries.partition {
            avoidEntry.matches(it) && !conjunction.containsMatchIn(it)
        }
        violations += invalid.map {
            "`_Evitar_` de `${term.name}` deve separar as entradas por vírgula: `$it`"
        }

        return valid
    }

    private fun aliases(value: String, term: Term, violations: MutableList<String>): List<String> {
        val (valid, invalid) = value.split(',').map { it.trim() }
            .partition { aliasEntry.matches(it) }
        violations += invalid.map {
            "Alias de `${term.name}` deve ser um identificador entre crases: `$it`"
        }

        return valid.map { it.trim('`') }
    }

    private fun comparable(name: String) = Normalizer.normalize(name, Normalizer.Form.NFD)
        .replace(Regex("""\p{M}"""), "")
        .replace(Regex("""([a-z])([A-Z])"""), "$1 $2")
        .lowercase()
        .split(' ', '-')
        .filterNot { it in prepositions }
        .joinToString("")
}
