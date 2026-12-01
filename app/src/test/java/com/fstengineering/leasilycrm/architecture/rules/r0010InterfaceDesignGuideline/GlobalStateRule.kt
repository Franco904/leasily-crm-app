package com.fstengineering.leasilycrm.architecture.rules.r0010InterfaceDesignGuideline

import com.fstengineering.leasilycrm.architecture.sources.ExecutableCode
import com.fstengineering.leasilycrm.architecture.sources.MutableState
import com.lemonappdev.konsist.api.container.KoScope
import com.lemonappdev.konsist.api.declaration.KoFileDeclaration
import com.lemonappdev.konsist.api.declaration.KoPropertyDeclaration

object GlobalStateRule {
    private val anonymousObject = Regex("""=\s*object\b[^{]*\{""")
    private val variable = Regex("""\bvar\b""")

    /**
     * Avalia o topo do arquivo, o corpo de `object` e `companion object` e a `enum class`, em
     * produção e em teste, porque estado compartilhado mora numa instância criada no ponto de
     * composição. A propriedade de extensão fica fora: ela não guarda valor.
     *
     * - a propriedade não deve ser `var`;
     * - a propriedade não deve guardar nem expor [MutableState];
     * - a propriedade não deve guardar objeto anônimo que declara `var`.
     *
     * Violações em ordem alfabética, uma mensagem estável por violação; lista vazia = regra
     * respeitada.
     */
    fun violations(scope: KoScope): List<String> = scope.files
        .filter { "/src/" in it.path }
        .flatMap { file ->
            globalProperties(file)
                .filter { it.receiverType == null }
                .filter { it.isVar || MutableState.isHeldBy(it) || holdsVariable(it) }
                .map {
                    "${file.nameWithExtension}: `${it.name}` é estado mutável global; " +
                        "guarde-o numa instância criada no ponto de composição"
                }
        }
        .sorted()

    private fun globalProperties(file: KoFileDeclaration) =
        file.properties(includeNested = false) +
            file.objects(includeNested = true)
                .flatMap { it.properties(includeNested = false) } +
            // cada entrada de `enum` é um singleton
            file.classes(includeNested = true)
                .filter { it.hasEnumModifier }
                .flatMap { it.properties(includeNested = false) }

    /** `var` no corpo do objeto anônimo; o das funções dele é local. */
    private fun holdsVariable(property: KoPropertyDeclaration): Boolean {
        val code = ExecutableCode.of(property.text)
        val start = anonymousObject.find(code) ?: return false
        val body = StringBuilder()
        var depth = 1
        var index = start.range.last + 1
        while (index < code.length && depth > 0) {
            val char = code[index++]
            if (char == '{') depth++
            if (char == '}') depth--
            if (depth == 1) body.append(char)
        }

        return variable.containsMatchIn(body)
    }
}
