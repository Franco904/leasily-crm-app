package com.fstengineering.leasilycrm.rules.r0001CrossCutting

import com.fstengineering.leasilycrm.sources.Collaborators
import com.fstengineering.leasilycrm.sources.ExecutableCode
import com.fstengineering.leasilycrm.sources.ProductionSources
import com.lemonappdev.konsist.api.container.KoScope
import com.lemonappdev.konsist.api.declaration.KoFunctionDeclaration

object ModelInstantiationRule {
    private val modelName = Regex("""\w+(?:UiState|ReadModel|CommandModel|QueryModel)""")
    private val constructorCall = Regex("""^((?:\w+\s*\.\s*)*\w+)\s*(?:<[^>]*>)?\s*\(""")

    /**
     * Avalia o código de produção:
     *
     * - a função sem receptor do `ViewModel` e da classe ou objeto terminado em `UseCase`,
     *   `Service`, `Repository`, `DataSource` ou `Adapter`, cujo corpo é só a chamada do construtor
     *   de um `*UiState`, `*ReadModel`, `*CommandModel` ou `*QueryModel`, não deve existir: a
     *   instanciação é do `companion object` do próprio model.
     *
     * Violações em ordem alfabética, uma mensagem estável por violação; lista vazia = regra
     * respeitada.
     */
    fun violations(scope: KoScope): List<String> = scope.files
        .filter { ProductionSources.isProduction(it) }
        .flatMap { file ->
            Collaborators.of(file).flatMap { collaborator ->
                collaborator.functions.mapNotNull { function ->
                    instantiatedModel(function)?.let {
                        "${file.nameWithExtension}: a função `${function.name}` de " +
                            "`${collaborator.name}` só instancia `$it`; declare-a no " +
                            "`companion object` do model"
                    }
                }
            }
        }
        .sorted()

    private fun instantiatedModel(function: KoFunctionDeclaration): String? {
        if (function.receiverType != null) return null

        val signature =
            ExecutableCode.of(function.text).substringAfter("fun ", missingDelimiterValue = "")
        val parametersEnd = closing(signature, signature.indexOf('(')) ?: return null
        val afterParameters = signature.substring(parametersEnd + 1)
        val bodyStart = afterParameters.indexOfFirst { it == '=' || it == '{' }

        if (bodyStart < 0) return null

        val body = if (afterParameters[bodyStart] == '=') {
            afterParameters.substring(bodyStart + 1).trim()
        } else {
            afterParameters.substring(bodyStart + 1).trim().removeSuffix("}").trim()
                .removePrefix("return").trim()
        }
        val call = constructorCall.find(body) ?: return null
        val callEnd = closing(body, call.range.last) ?: return null

        if (body.substring(callEnd + 1).isNotBlank()) return null

        return call.groupValues[1].replace(Regex("""\s"""), "")
            .takeIf { type -> type.split('.').any { modelName.matches(it) } }
    }

    private fun closing(text: String, open: Int): Int? {
        if (open < 0) return null

        var depth = 0

        for (index in open until text.length) {
            when (text[index]) {
                '(' -> depth++
                ')' -> if (--depth == 0) return index
            }
        }

        return null
    }
}
