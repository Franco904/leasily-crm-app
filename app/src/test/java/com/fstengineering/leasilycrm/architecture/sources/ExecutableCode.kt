package com.fstengineering.leasilycrm.architecture.sources

/**
 * O que um fonte Kotlin executa: comentário, texto, caractere e nome entre crases são desconsiderados;
 * a expressão de cada `${…}` fica, mesmo dentro de um texto que está dentro de outra expressão.
 */
object ExecutableCode {
    private const val RAW_QUOTES = "\"\"\""
    private const val TEMPLATE_START = $$"${"

    fun of(text: String): String = Scanner(text).scan()

    private sealed interface Frame {
        class Code(var openBraces: Int = 0) : Frame

        class Text(val isRaw: Boolean) : Frame
    }

    private class Scanner(private val text: String) {
        private val code = StringBuilder()
        private val frames = ArrayDeque<Frame>(listOf(Frame.Code()))
        private var index = 0

        fun scan(): String {
            while (index < text.length) {
                when (val frame = frames.last()) {
                    is Frame.Code -> readCode(frame)
                    is Frame.Text -> readText(frame)
                }
            }

            return code.toString()
        }

        private fun readCode(frame: Frame.Code) {
            when {
                startsWith("//") -> skipLineComment()
                startsWith("/*") -> skipBlockComment()
                startsWith(RAW_QUOTES) -> open(Frame.Text(isRaw = true), RAW_QUOTES.length)
                startsWith("\"") -> open(Frame.Text(isRaw = false), 1)
                startsWith("'") -> skipCharacter()
                startsWith("`") -> skipPast("`", from = index + 1)
                startsWith("}") && frame.openBraces == 0 && frames.size > 1 -> close(1)
                else -> {
                    if (startsWith("{")) frame.openBraces++
                    if (startsWith("}")) frame.openBraces--
                    code.append(text[index++])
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
            frames.removeLast()
            skip(length)
        }

        /** O trecho descartado vira um espaço: os nomes vizinhos continuam separados. */
        private fun skip(length: Int) {
            code.append(' ')
            index += length
        }

        private fun skipPast(token: String, from: Int) {
            val found = text.indexOf(token, from)
            val end = if (found < 0) text.length else found + token.length

            skip(length = end - index)
        }

        /** A quebra de linha fica: ela separa o comando seguinte. */
        private fun skipLineComment() {
            val newline = text.indexOf('\n', index)
            val end = if (newline < 0) text.length else newline

            skip(length = end - index)
        }

        private fun skipBlockComment() {
            var depth = 0

            do {
                when {
                    startsWith("/*") -> depth++.also { skip(2) }
                    startsWith("*/") -> depth--.also { skip(2) }
                    else -> index++
                }
            } while (depth > 0 && index < text.length)
        }

        private fun skipCharacter() {
            val afterContent = if (startsWith("\\", index + 1)) index + 3 else index + 2

            skipPast(token = "'", from = afterContent)
        }
    }
}
