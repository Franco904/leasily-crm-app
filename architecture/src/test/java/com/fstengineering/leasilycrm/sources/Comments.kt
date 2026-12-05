package com.fstengineering.leasilycrm.sources

/** Um comentário e a linha, a partir de 1, em que começa. */
data class Comment(val line: Int, val text: String)

object Comments {
    // Cada padrão consome também os textos da linguagem, onde o marcador não abre comentário.
    private val python = Regex(
        pattern = """(?<comment>#[^\n]*)|""" +
            "(?<triple>\"\"\"[\\s\\S]*?(?<!\\\\)\"\"\"|'''[\\s\\S]*?(?<!\\\\)''')|" +
            """"[^"\\\n]*+(?:\\[\s\S][^"\\\n]*+)*+"|""" +
            """'[^'\\\n]*+(?:\\[\s\S][^'\\\n]*+)*+'|""" +
            """(?<open>[(\[{])|(?<close>[)\]}])""",
    )
    private val shell = Regex(
        // o `#` depois de um caractere escapado é literal
        pattern = """\\[^\n]#*|""" +
            """'[^']*+'|""" +
            """"[^"\\]*+(?:\\[\s\S][^"\\]*+)*+"|""" +
            """(?<comment>(?<![^\s;&|()])#[^\n]*)""",
    )
    private val yaml = Regex(
        // a aspa colada numa palavra é apóstrofo
        pattern = """(?<![^\s\[{,:-])(?:'[^'\n]*+'|"[^"\\\n]*+(?:\\.[^"\\\n]*+)*+")|""" +
            """(?<comment>(?<!\S)#[^\n]*)""",
    )
    private val sql = Regex(
        pattern = """'[^']*+'|"[^"]*+"|`[^`]*+`|(?<comment>--[^\n]*|/\*[\s\S]*?\*/)""",
    )
    private val xml = Regex(pattern = """<!\[CDATA\[[\s\S]*?]]>|(?<comment><!--[\s\S]*?-->)""")
    private val hash = Regex(
        pattern = "\"{3}[\\s\\S]*?\"{3}|'{3}[\\s\\S]*?'{3}|" +
            """"(?:[^"\\\n]|\\.)*+"|'[^'\n]*+'|(?<comment>#[^\n]*)""",
    )
    private val properties = Regex("""(?m)^[ \t]*+(?<comment>[#!][^\n]*)""")
    private val editorConfig = Regex("""(?m)^[ \t]*+(?<comment>[#;][^\n]*)""")

    // No `.gitignore` o `!` nega o padrão e o `#` só comenta no começo da linha
    private val gitList = Regex("""(?m)^(?<comment>#[^\n]*)""")
    private val batch = Regex("""(?im)^[ \t]*+@?(?<comment>(?:rem\b|::)[^\n]*)""")
    private val heredoc = Regex(
        pattern = """(?<!<)<<-?[ \t]*+(['"]?)(\w++)\1[^\n]*+\n(?<body>[\s\S]*?)(?=^\t*+\2$)""",
        option = RegexOption.MULTILINE,
    )
    private val docstringPrefix = Regex(pattern = """\s*[rRuUbB]*""")

    /**
     * Comentários de [text], com a sintaxe escolhida pelo [path]: Kotlin (`.kt`, `.kts`), Python
     * (com a docstring), shell (`.sh`, `gradlew` e os hooks de git), batch, YAML, `Makefile`,
     * SQL, XML, TOML, ProGuard, `.properties`, `.editorconfig`, `.gitignore` e
     * `.git-blame-ignore-revs`. Lista vazia para os demais arquivos, o Markdown entre eles.
     */
    fun of(path: String, text: String): List<Comment> {
        val fileName = path.substringAfterLast(delimiter = '/')
        val extension = fileName.substringAfterLast(delimiter = '.', missingDelimiterValue = "")
        val isShell = path.startsWith(prefix = "scripts/githooks/") ||
            fileName == "Makefile" || fileName == "gradlew"
        val ranges = when {
            isShell -> shellComments(text)
            else -> when (extension) {
                "kt", "kts" -> KotlinScanner(text).comments
                "py" -> pythonComments(text)
                "sh" -> shellComments(text)
                "yml", "yaml" -> commentRanges(syntax = yaml, text = text)
                "sql" -> commentRanges(syntax = sql, text = text)
                "xml" -> commentRanges(syntax = xml, text = text)
                "toml", "pro" -> commentRanges(syntax = hash, text = text)
                "properties" -> commentRanges(syntax = properties, text = text)
                "editorconfig" -> commentRanges(syntax = editorConfig, text = text)
                "gitignore", "git-blame-ignore-revs" -> commentRanges(syntax = gitList, text = text)
                "bat" -> commentRanges(syntax = batch, text = text)
                else -> emptyList()
            }
        }

        return ranges.map { range ->
            val line =
                1 + text.substring(startIndex = 0, endIndex = range.first).count { it == '\n' }

            Comment(line, text = text.substring(range))
        }
    }

    private fun commentRanges(syntax: Regex, text: String) =
        syntax.findAll(input = text).mapNotNull { it.groups["comment"]?.range }.toList()

    private fun shellComments(text: String): List<IntRange> {
        // O corpo do heredoc é texto: em branco, a aspa dele não engole o que vem depois.
        val chars = text.toCharArray()

        heredoc.findAll(input = text)
            .flatMap { it.groups["body"]?.range ?: IntRange.EMPTY }
            .filter { chars[it] != '\n' }
            .forEach { chars[it] = ' ' }

        return commentRanges(syntax = shell, text = chars.concatToString())
    }

    private fun pythonComments(text: String): List<IntRange> {
        var depth = 0

        return python.findAll(input = text)
            .mapNotNull { token ->
                if (token.groups["open"] != null) depth++
                if (token.groups["close"] != null) depth--

                // A docstring é o texto de três aspas que abre uma instrução, fora de parênteses.
                val docstring = token.groups["triple"]?.range
                    ?.takeIf { depth == 0 && opensLine(text, index = it.first) }

                token.groups["comment"]?.range ?: docstring
            }
            .toList()
    }

    private fun opensLine(text: String, index: Int): Boolean {
        val lineStart = text.lastIndexOf(char = '\n', startIndex = index) + 1

        return docstringPrefix.matches(input = text.substring(startIndex = lineStart, endIndex = index))
    }
}
