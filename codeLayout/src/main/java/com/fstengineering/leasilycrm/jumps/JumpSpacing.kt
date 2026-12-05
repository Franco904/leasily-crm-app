package com.fstengineering.leasilycrm.jumps

import com.fstengineering.leasilycrm.sources.KotlinParser
import org.jetbrains.kotlin.com.intellij.psi.PsiComment
import org.jetbrains.kotlin.com.intellij.psi.PsiElement
import org.jetbrains.kotlin.com.intellij.psi.PsiWhiteSpace
import org.jetbrains.kotlin.com.intellij.psi.util.PsiTreeUtil
import org.jetbrains.kotlin.lexer.KtTokens
import org.jetbrains.kotlin.psi.KtAnnotatedExpression
import org.jetbrains.kotlin.psi.KtBlockExpression
import org.jetbrains.kotlin.psi.KtBreakExpression
import org.jetbrains.kotlin.psi.KtContinueExpression
import org.jetbrains.kotlin.psi.KtExpression
import org.jetbrains.kotlin.psi.KtIfExpression
import org.jetbrains.kotlin.psi.KtLabeledExpression
import org.jetbrains.kotlin.psi.KtReturnExpression
import org.jetbrains.kotlin.psi.KtThrowExpression
import org.jetbrains.kotlin.psi.psiUtil.collectDescendantsOfType
import org.jetbrains.kotlin.psi.psiUtil.startOffset

/**
 * Impõe linha em branco em volta de salto (`return`, `throw`, `continue`, `break`) que começa a
 * linha, sozinho ou em `if (…) salto` sem chaves.
 *
 * Cada lado vale sozinho: acima dispensa após `{` ou `->`; abaixo, antes de `}`. Comentário colado
 * acima pertence ao salto. Entre o salto e o `}` não deve haver comentário em linha própria.
 */
object JumpSpacing {
    private val openings = setOf(KtTokens.LBRACE, KtTokens.ARROW)

    /** Número, como o editor mostra, da linha de cada salto que descumpre a regra. */
    fun violations(source: String): List<Int> = jumpsStartingLine(source)
        .filter { it.breaksMissingBlankLine.isNotEmpty() || it.hasCommentBeforeClosing }
        .map { source.take(it.statement.startOffset).count { char -> char == '\n' } + 1 }

    /**
     * Retorna [source], com quebras de linha `\n`, mais as linhas em branco exigidas; idempotente.
     * O comentário entre o salto e o `}` fica como está: onde pô-lo é escolha de quem escreve.
     */
    fun fix(source: String): String {
        // Dois saltos seguidos pedem a mesma linha em branco: o `Set` a insere uma vez só
        val offsets = jumpsStartingLine(source)
            .flatMap { it.breaksMissingBlankLine }
            .map { it.startOffset }
            .toSortedSet()
        val fixed = StringBuilder(source)
        offsets.reversed().forEach { fixed.insert(it, '\n') }

        return fixed.toString()
    }

    private fun jumpsStartingLine(source: String) = KotlinParser.parse(source)
        .collectDescendantsOfType<KtBlockExpression>()
        .flatMap { it.statements }
        .filter { isJump(it) }
        .sortedBy { it.startOffset }
        .mapNotNull { jumpStartingLine(it) }

    private fun isJump(statement: KtExpression?): Boolean = when (statement) {
        is KtReturnExpression, is KtThrowExpression -> true
        is KtContinueExpression, is KtBreakExpression -> true
        is KtIfExpression -> isJump(statement.then)
        is KtAnnotatedExpression -> isJump(statement.baseExpression)
        is KtLabeledExpression -> isJump(statement.baseExpression)
        else -> false
    }

    private fun jumpStartingLine(statement: KtExpression): Jump? {
        val above = gap(statement) { PsiTreeUtil.prevLeaf(it) }

        if (above.lineBreaksNearestFirst.isEmpty()) return null

        val below = gap(statement) { PsiTreeUtil.nextLeaf(it) }

        val missingAbove = above.lineBreaksNearestFirst.last()
            .takeIf { above.neighborCode?.node?.elementType !in openings }
            ?.takeIf { above.lineBreaksNearestFirst.none { isBlankLine(it) } }
        val isLastInBlock = below.neighborCode?.node?.elementType == KtTokens.RBRACE
        val missingBelow = below.lineBreaksNearestFirst.firstOrNull()
            ?.takeUnless { isLastInBlock || isBlankLine(it) }

        return Jump(
            statement,
            breaksMissingBlankLine = listOfNotNull(missingAbove, missingBelow),
            hasCommentBeforeClosing = isLastInBlock && below.hasCommentPastLineBreak,
        )
    }

    private fun gap(statement: PsiElement, step: (PsiElement) -> PsiElement?): Gap {
        val lineBreaks = mutableListOf<PsiElement>()
        var hasCommentPastLineBreak = false
        var leaf = step(statement)
        while (leaf != null && (leaf is PsiWhiteSpace || isComment(leaf))) {
            if (isComment(leaf)) {
                hasCommentPastLineBreak = hasCommentPastLineBreak || lineBreaks.isNotEmpty()
            } else if ('\n' in leaf.text) {
                lineBreaks += leaf
            }

            leaf = step(leaf)
        }

        return Gap(
            lineBreaksNearestFirst = lineBreaks,
            hasCommentPastLineBreak,
            neighborCode = leaf,
        )
    }

    private fun isComment(leaf: PsiElement) =
        PsiTreeUtil.getParentOfType(leaf, PsiComment::class.java, false) != null

    private fun isBlankLine(whitespace: PsiElement) = whitespace.text.count { it == '\n' } > 1

    private class Jump(
        val statement: KtExpression,
        val breaksMissingBlankLine: List<PsiElement>,
        val hasCommentBeforeClosing: Boolean,
    )

    private class Gap(
        val lineBreaksNearestFirst: List<PsiElement>,
        val hasCommentPastLineBreak: Boolean,
        val neighborCode: PsiElement?,
    )
}
