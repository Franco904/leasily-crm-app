package com.fstengineering.leasilycrm.sources

/**
 * Leitura única de um fonte Kotlin que separa o [code] dos [comments] e dos [literals].
 */
class KotlinScanner(private val text: String) {
    private val executed = StringBuilder()
    private val commentRanges = mutableListOf<IntRange>()
    private val literalRanges = mutableListOf<IntRange>()
    private val frames = ArrayDeque<Frame>(listOf(Frame.Code()))
    private var index = 0

    init {
        while (index < text.length) {
            when (val frame = frames.last()) {
                is Frame.Code -> readCode(frame)
                is Frame.Text -> readText(frame)
            }
        }
    }

    /** O fonte sem comentário, texto, caractere e nome entre crases; a expressão de `${…}` fica. */
    val code: String get() = executed.toString()

    /** Posição de cada comentário no fonte, na ordem em que aparece. */
    val comments: List<IntRange> get() = commentRanges

    /** Posição de cada texto fechado, com as aspas. */
    val literals: List<IntRange> get() = literalRanges

    private fun readCode(frame: Frame.Code) {
        when {
            startsWith("//") -> skipLineComment()
            startsWith("/*") -> skipBlockComment()
            startsWith(RAW_QUOTES) ->
                open(frame = Frame.Text(isRaw = true, start = index), length = RAW_QUOTES.length)

            startsWith("\"") -> open(frame = Frame.Text(isRaw = false, start = index), length = 1)
            startsWith("'") -> skipCharacter()
            startsWith("`") -> skipPast("`", from = index + 1)
            startsWith("}") && frame.openBraces == 0 && frames.size > 1 -> close(1)
            else -> {
                if (startsWith("{")) frame.openBraces++
                if (startsWith("}")) frame.openBraces--
                executed.append(text[index++])
            }
        }
    }

    private fun readText(frame: Frame.Text) {
        when {
            startsWith(TEMPLATE_START) -> open(Frame.Code(), TEMPLATE_START.length)
            frame.isRaw && startsWith(RAW_QUOTES) && !startsWith("\"", index + 3) ->
                close(RAW_QUOTES.length)

            !frame.isRaw && startsWith("\"") -> close(1)
            !frame.isRaw && startsWith("\\") -> index += 2
            else -> index++
        }
    }

    private fun startsWith(token: String, at: Int = index) = text.startsWith(token, at)

    private fun open(frame: Frame, length: Int) {
        frames.addLast(frame)
        skip(length)
    }

    private fun close(length: Int) {
        val closed = frames.removeLast()
        skip(length)

        if (closed is Frame.Text) literalRanges += closed.start until index
    }

    private fun skip(length: Int) {
        // O trecho descartado vira um espaço: os nomes vizinhos continuam separados.
        executed.append(' ')
        index += length
    }

    private fun skipPast(token: String, from: Int) {
        val found = text.indexOf(token, from)
        val end = if (found < 0) text.length else found + token.length

        skip(length = end - index)
    }

    private fun skipLineComment() {
        // A quebra de linha fica: ela separa o comando seguinte.
        val newline = text.indexOf('\n', index)
        val end = if (newline < 0) text.length else newline

        commentRanges += index until end
        skip(length = end - index)
    }

    private fun skipBlockComment() {
        val start = index
        var depth = 0

        do {
            when {
                startsWith("/*") -> depth++.also { skip(2) }
                startsWith("*/") -> depth--.also { skip(2) }
                else -> index++
            }
        } while (depth > 0 && index < text.length)

        commentRanges += start until minOf(index, text.length)
    }

    private fun skipCharacter() {
        val afterContent = if (startsWith("\\", index + 1)) index + 3 else index + 2

        skipPast(token = "'", from = afterContent)
    }

    private sealed interface Frame {
        class Code(var openBraces: Int = 0) : Frame

        class Text(val isRaw: Boolean, val start: Int) : Frame
    }

    private companion object {
        const val RAW_QUOTES = "\"\"\""
        const val TEMPLATE_START = $$"${"
    }
}
