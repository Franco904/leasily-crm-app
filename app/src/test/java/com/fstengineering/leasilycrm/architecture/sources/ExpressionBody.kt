package com.fstengineering.leasilycrm.architecture.sources

import com.lemonappdev.konsist.api.declaration.KoFunctionDeclaration

object ExpressionBody {
    /** A função tem corpo de expressão (`= …`); o `=` de valor padrão de parâmetro não conta. */
    fun isIn(function: KoFunctionDeclaration): Boolean {
        val signature = TestSources.code(function.text).substringAfter("fun ")
        var depth = 0
        var closed = false
        for (char in signature) {
            when {
                char == '(' && !closed -> depth++
                char == ')' && !closed -> closed = --depth == 0
                closed && char == '{' -> return false
                closed && char == '=' -> return true
            }
        }
        return false
    }
}
