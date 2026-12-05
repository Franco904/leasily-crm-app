package com.fstengineering.leasilycrm.sources

/**
 * Um comentário de um fonte Kotlin e a [declaration] que o código escreve depois dele; [line] conta
 * a partir de 1.
 *
 * [isRightAbove] vale para o comentário que abre a própria linha e não tem linha em branco antes do
 * próximo código.
 */
data class KotlinComment(
    val line: Int,
    val text: String,
    val isRightAbove: Boolean,
    val declaration: Declaration?,
) {
    val isKDoc get() = text.startsWith(prefix = "/**")
}

/**
 * Declaração pelos [modifiers] e pela [keyword], a primeira palavra que não é modificador. O
 * objeto e a função anônimos são expressões e não contam como declaração.
 */
data class Declaration(val modifiers: Set<String>, val keyword: String)

object KotlinComments {
    private val modifierWords = (
        "public private protected internal open final abstract sealed data enum value " +
            "annotation inner companion override suspend inline noinline crossinline operator " +
            "infix tailrec external expect actual const lateinit vararg"
        ).split(' ').toSet()
    private val annotation = Regex(pattern = """@(?:\w+:)?[\w.]*""")
    private val word = Regex(pattern = """\w+""")

    fun of(text: String): List<KotlinComment> {
        val ranges = KotlinScanner(text).comments
        val endByStart = ranges.associate { it.first to it.last + 1 }

        return ranges.map { range ->
            val before = text.substring(startIndex = 0, endIndex = range.first)
            val opensLine = before.substringAfterLast(delimiter = '\n').isBlank()

            KotlinComment(
                line = 1 + before.count { it == '\n' },
                text = text.substring(range),
                isRightAbove = opensLine && isGlued(text, range.last + 1, endByStart),
                declaration = declarationIn(ExecutableCode.of(text.substring(range.last + 1))),
            )
        }
    }

    private tailrec fun isGlued(text: String, from: Int, endByStart: Map<Int, Int>): Boolean {
        val next = (from until text.length).firstOrNull { !text[it].isWhitespace() } ?: return false

        if (text.substring(from, next).count { it == '\n' } > 1) return false

        val commentEnd = endByStart[next] ?: return true

        return isGlued(text, commentEnd, endByStart)
    }

    private fun declarationIn(code: String): Declaration? {
        val modifiers = mutableSetOf<String>()
        var rest = skipAnnotations(code)

        while (true) {
            val next = word.matchAt(rest, index = 0)?.value ?: return null

            val after = skipAnnotations(rest.substring(next.length))

            if (next !in modifierWords) {
                return Declaration(modifiers, next).takeUnless { isAnonymous(it, after) }
            }

            modifiers += next
            rest = after
        }
    }

    private fun isAnonymous(declaration: Declaration, after: String): Boolean {
        val opening = after.firstOrNull()

        return when (declaration.keyword) {
            "object" -> declaration.modifiers.isEmpty() && (opening == ':' || opening == '{')
            "fun" -> opening == '('
            else -> false
        }
    }

    private fun skipAnnotations(code: String): String {
        var rest = code.trimStart()

        while (true) {
            val name = annotation.matchAt(rest, index = 0)?.value ?: return rest

            rest = rest.substring(name.length)

            // Depois do nome vêm, nesta ordem, a lista do alvo, os tipos e os argumentos
            rest = skipGroup(rest, open = '[', close = ']')
            rest = skipGroup(rest, open = '<', close = '>')
            rest = skipGroup(rest, open = '(', close = ')').trimStart()
        }
    }

    private fun skipGroup(code: String, open: Char, close: Char): String {
        if (code.firstOrNull() != open) return code

        var depth = 0

        code.forEachIndexed { index, char ->
            if (char == open) depth++
            if (char == close) depth--

            if (depth == 0) return code.substring(index + 1)
        }

        return ""
    }
}
