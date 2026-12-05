package com.fstengineering.leasilycrm.rules.r0013NamingGuideline

import com.fstengineering.leasilycrm.sources.KotlinParser
import com.fstengineering.leasilycrm.sources.line
import org.jetbrains.kotlin.psi.KtDestructuringDeclarationEntry
import org.jetbrains.kotlin.psi.KtDotQualifiedExpression
import org.jetbrains.kotlin.psi.KtElement
import org.jetbrains.kotlin.psi.KtFile
import org.jetbrains.kotlin.psi.KtImportDirective
import org.jetbrains.kotlin.psi.KtNamedDeclaration
import org.jetbrains.kotlin.psi.KtPackageDirective
import org.jetbrains.kotlin.psi.KtParameter
import org.jetbrains.kotlin.psi.KtProperty
import org.jetbrains.kotlin.psi.KtUserType
import org.jetbrains.kotlin.psi.psiUtil.collectDescendantsOfType
import org.jetbrains.kotlin.psi.psiUtil.getStrictParentOfType

object QualifiedNameRule {
    private val spaces = Regex("""\s+""")

    /**
     * Avalia o corpo dos `.kt` e `.kts` dos [files], um mapa <caminho → conteúdo>:
     *
     * - o tipo não deve ser citado pelo nome totalmente qualificado (`java.util.UUID`): ele entra
     *   por `import`, com alias quando o nome colide. Pacote é o caminho em minúsculas que começa
     *   na raiz de algum `import` dos [files];
     * - a expressão que parte de variável, parâmetro ou propriedade declarada no próprio arquivo
     *   fica fora, mesmo que o nome coincida com uma raiz.
     *
     * Violações em ordem de arquivo e linha, uma mensagem estável por nome e linha; lista vazia =
     * regra respeitada.
     */
    fun violations(files: Map<String, String>): List<String> {
        val parsed = files.toSortedMap()
            .filterKeys { it.endsWith(suffix = ".kt") || it.endsWith(suffix = ".kts") }
            .mapValues { (path, text) -> KotlinParser.parse(text, path.substringAfterLast('/')) }
        val qualified = qualifiedType(roots = parsed.values.flatMap { importRoots(it) }.toSet())

        return parsed.flatMap { (path, file) ->
            val values = valueNames(file)

            dottedBodyChains(file)
                .sortedBy { it.textRange.startOffset }
                .mapNotNull { chain ->
                    qualified.find(chain.text.replace(spaces, ""))
                        ?.takeUnless { startsAtValue(chain, it.value, values) }
                        ?.let { chain.line() to it.value }
                }
                .distinct()
                .map { (line, name) -> "$path:$line: o nome qualificado `$name` deve virar `import`" }
        }
    }

    private fun valueNames(file: KtFile) = file
        .collectDescendantsOfType<KtNamedDeclaration> {
            it is KtProperty || it is KtParameter || it is KtDestructuringDeclarationEntry
        }
        .mapNotNull { it.name }
        .toSet()

    private fun startsAtValue(chain: KtElement, name: String, values: Set<String>): Boolean {
        // Só a expressão parte de um valor: o tipo qualificado sempre parte de um pacote
        if (chain !is KtDotQualifiedExpression) return false

        return name.substringBefore('.') in values
    }

    private fun importRoots(file: KtFile) = file.importDirectives
        .mapNotNull { it.importedFqName?.pathSegments()?.first()?.asString() }

    private fun qualifiedType(roots: Set<String>) =
        Regex("""^(?:${roots.joinToString("|")})(?:\.[a-z_]\w*)*\.[A-Z]\w*""")

    private fun dottedBodyChains(file: KtFile) = file.collectDescendantsOfType<KtElement> {
        (it is KtUserType || it is KtDotQualifiedExpression) &&
            it.getStrictParentOfType<KtImportDirective>() == null &&
            it.getStrictParentOfType<KtPackageDirective>() == null
    }
}
