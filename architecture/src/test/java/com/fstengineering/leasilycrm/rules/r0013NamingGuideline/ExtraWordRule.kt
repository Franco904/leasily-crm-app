package com.fstengineering.leasilycrm.rules.r0013NamingGuideline

import com.fstengineering.leasilycrm.sources.DeclaredName
import com.fstengineering.leasilycrm.sources.DeclaredNames

object ExtraWordRule {
    private val scope = Regex("""(?:^|/)(?:application|domain)/""")
    private val suffixes = listOf("Data", "Info")

    // Cada palavra banida, pelas palavras do nome que a denunciam
    private val banned = listOf("Manager", "Helper", "Validator")
        .flatMap { listOf(listOf(it.lowercase()) to it, listOf("${it.lowercase()}s") to it) } +
        listOf(
            listOf("json") to "Json",
            listOf("jsons") to "Json",
            listOf("data", "service") to "DataService",
            listOf("data", "services") to "DataService",
        )

    /**
     * Avalia os nomes declarados nos `.kt` e `.kts` de `application/` e `domain/` dos [files], um
     * mapa <caminho → conteúdo>:
     *
     * - o nome não deve ter a palavra `Manager`, `Helper`, `Validator`, `Json` nem `DataService`,
     *   no singular ou no plural;
     * - o nome composto não deve terminar em `Data` nem em `Info`, mesmo antes de um número:
     *   sozinha, a palavra é nome vago;
     * - a descrição de teste, em português, fica fora.
     *
     * Violações em ordem de arquivo e linha, uma mensagem estável por violação; lista vazia = regra
     * respeitada.
     */
    fun violations(files: Map<String, String>): List<String> = DeclaredNames
        .of(files.filterKeys { scope.containsMatchIn(it) })
        .filterNot { it.isTestDescription }
        .flatMap { name ->
            (bannedWords(name) + listOfNotNull(bannedSuffix(name)))
                .map { "${name.location}: o nome `${name.text}` não deve $it" }
        }

    private fun bannedWords(name: DeclaredName) = banned
        .filter { (words, _) -> words in name.words.windowed(words.size) }
        .map { (_, word) -> "ter a palavra `$word`" }
        .distinct()

    private fun bannedSuffix(name: DeclaredName): String? {
        val words = name.words.dropLastWhile { word -> word.all { it.isDigit() } }

        if (words.size < 2) return null

        return suffixes.firstOrNull { it.lowercase() == words.last() }
            ?.let { "terminar em `$it`" }
    }
}
