package com.fstengineering.leasilycrm.sources

import org.jetbrains.kotlin.psi.KtFile
import org.jetbrains.kotlin.psi.KtNamedDeclaration
import org.jetbrains.kotlin.psi.KtNamedFunction
import org.jetbrains.kotlin.psi.KtTypeParameter
import org.jetbrains.kotlin.psi.psiUtil.collectDescendantsOfType

/** Um nome que o fonte Kotlin do [path] declara; o nome do próprio arquivo não tem [line]. */
class DeclaredName(
    val text: String,
    val path: String,
    val line: Int? = null,
    val isTypeParameter: Boolean = false,
    val isTestDescription: Boolean = false,
) {
    /** Onde o nome está, como `caminho:linha`. */
    val location: String get() = line?.let { "$path:$it" } ?: path

    /** Palavras do nome, em minúsculas: `taxaDeLimpeza` tem `taxa`, `de` e `limpeza`. */
    val words: List<String> get() = word.findAll(text).map { it.value.lowercase() }.toList()

    private companion object {
        // A primeira alternativa mantém inteira a sigla no plural (`KPIs`)
        val word = Regex("""\p{Lu}{2,}s(?!\p{Ll})|\p{Lu}+(?!\p{Ll})|\p{Lu}?\p{Ll}+|\p{N}+""")
    }
}

object DeclaredNames {
    /**
     * Nomes declarados nos `.kt` e `.kts` dos [files], um mapa <caminho → conteúdo>: o do arquivo,
     * os do pacote, o alias de import e o de toda declaração, inclusive variável local e
     * parâmetro de lambda, `catch` e loop. Em ordem de arquivo e posição.
     */
    fun of(files: Map<String, String>): List<DeclaredName> = files.toSortedMap()
        .filterKeys { it.endsWith(suffix = ".kt") || it.endsWith(suffix = ".kts") }
        .flatMap { (path, text) -> namesOf(path, text) }

    private fun namesOf(path: String, text: String): List<DeclaredName> {
        val fileName = path.substringAfterLast('/')
        val file = KotlinParser.parse(text, fileName)
        val stem = DeclaredName(text = fileName.substringBefore('.'), path = path)

        return listOf(stem) + packageNames(file, path) + aliases(file, path) +
            declarations(file, path)
    }

    private fun packageNames(file: KtFile, path: String) =
        file.packageDirective?.packageNames.orEmpty()
            .map { DeclaredName(it.getReferencedName(), path, it.line()) }

    private fun aliases(file: KtFile, path: String) = file.importDirectives
        .mapNotNull { it.alias }
        .map { DeclaredName(it.name.orEmpty(), path, it.line()) }

    private fun declarations(file: KtFile, path: String) = file
        .collectDescendantsOfType<KtNamedDeclaration>()
        .filter { it.nameIdentifier != null }
        .sortedBy { it.textOffset }
        .map {
            DeclaredName(
                text = it.name.orEmpty(),
                path = path,
                line = it.line(),
                isTypeParameter = it is KtTypeParameter,
                isTestDescription = it is KtNamedFunction && isTest(it),
            )
        }

    private fun isTest(function: KtNamedFunction) = function.annotationEntries
        .any { it.shortName?.asString() in TestSources.testAnnotations }
}
