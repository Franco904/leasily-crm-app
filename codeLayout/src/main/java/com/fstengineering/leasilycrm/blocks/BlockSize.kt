package com.fstengineering.leasilycrm.blocks

import com.fstengineering.leasilycrm.sources.KotlinParser
import org.jetbrains.kotlin.com.intellij.psi.PsiComment
import org.jetbrains.kotlin.com.intellij.psi.PsiElement
import org.jetbrains.kotlin.com.intellij.psi.PsiWhiteSpace
import org.jetbrains.kotlin.psi.KtBlockExpression
import org.jetbrains.kotlin.psi.KtCallExpression
import org.jetbrains.kotlin.psi.KtExpression
import org.jetbrains.kotlin.psi.KtLambdaArgument
import org.jetbrains.kotlin.psi.psiUtil.collectDescendantsOfType
import org.jetbrains.kotlin.psi.psiUtil.endOffset
import org.jetbrains.kotlin.psi.psiUtil.startOffset

/**
 * Limita a 3 as instruções irmãs de uma linha seguidas, sem linha em branco entre elas, em todo
 * bloco de código (função, lambda, `if`, laço, `init` etc.). O corpo direto de uma chamada de nome
 * `apply` fica fora. Não há correção automática: onde quebrar é escolha de quem escreve.
 *
 * A instrução de várias linhas interrompe a contagem; o comentário não conta nem interrompe.
 */
object BlockSize {
    private const val MAX_STATEMENTS = 3

    /** Número, como o editor mostra, da linha da quarta instrução de cada sequência acima de 3. */
    fun violations(source: String): List<Int> = KotlinParser.parse(source)
        .collectDescendantsOfType<KtBlockExpression>()
        .filterNot { isApplyBody(it) }
        .flatMap { excessStatements(it) }
        .map { source.take(code(it).first().startOffset).count { char -> char == '\n' } + 1 }
        .sorted()

    private fun isApplyBody(block: KtBlockExpression): Boolean {
        val lambdaArgument = block.parent.parent.parent as? KtLambdaArgument ?: return false
        val call = lambdaArgument.parent as KtCallExpression

        // Sem resolver tipos, só o nome identifica o `apply`
        return call.calleeExpression?.text == "apply"
    }

    private fun excessStatements(block: KtBlockExpression): List<KtExpression> = buildList {
        var length = 0
        for (statement in block.statements) {
            length = when {
                isMultiline(statement) -> 0
                hasBlankLineAbove(statement) -> 1
                else -> length + 1
            }

            if (length == MAX_STATEMENTS + 1) add(statement)
        }
    }

    private fun code(statement: KtExpression): Sequence<PsiElement> {
        // O parser põe dentro da declaração local o KDoc e os comentários colados a ela
        return children(statement).filterNot { isTrivia(it) }
    }

    private fun isMultiline(statement: KtExpression): Boolean {
        val start = code(statement).first().startOffset
        val end = code(statement).last().endOffset

        return '\n' in statement.containingFile.text.substring(start, end)
    }

    private fun hasBlankLineAbove(statement: KtExpression): Boolean {
        val outside = generateSequence(statement.prevSibling) { it.prevSibling }
            .takeWhile { it !is KtExpression }
        val inside = children(statement).takeWhile { isTrivia(it) }

        return (outside + inside)
            .any { it is PsiWhiteSpace && it.text.count { char -> char == '\n' } > 1 }
    }

    private fun children(element: PsiElement) =
        generateSequence(element.firstChild) { it.nextSibling }

    private fun isTrivia(element: PsiElement) = element is PsiComment || element is PsiWhiteSpace
}
