package com.fstengineering.leasilycrm.rules.r0010InterfaceDesignGuideline

import com.lemonappdev.konsist.api.container.KoScope
import com.lemonappdev.konsist.api.declaration.KoInterfaceDeclaration
import com.lemonappdev.konsist.api.provider.KoParentProvider

object InterfaceRule {
    private const val MIN_IMPLEMENTATIONS = 2
    private val implementationSuffix = Regex("""\w+Impl""")

    /**
     * Avalia as interfaces de todos os source sets (um fake de teste conta como implementação):
     *
     * - a `interface` que não é `sealed` nem `@Dao` deve ter 2 ou mais implementações, entre
     *   classes, objetos e `object :` anônimos; senão, deve virar classe concreta;
     * - nenhuma classe, objeto ou interface deve ter nome terminado em `Impl`.
     *
     * Violações em ordem alfabética, uma mensagem estável por violação; lista vazia = regra
     * respeitada.
     */
    fun violations(scope: KoScope): List<String> {
        val interfaces = scope.interfaces(includeNested = true)
            .filterNot { it.hasSealedModifier || it.hasAnnotationWithName("Dao") }
        val texts = scope.files.map { it.text }
        val declared = scope.classes(includeNested = true).map { it.name } +
            scope.objects(includeNested = true).map { it.name } +
            scope.interfaces(includeNested = true).map { it.name }

        return (interfaces.mapNotNull { interfaceViolation(scope, texts, it) } +
            declared.filter { implementationSuffix.matches(it) }.map(::implViolation))
            .distinct()
            .sorted()
    }

    private fun interfaceViolation(
        scope: KoScope,
        texts: List<String>,
        declaration: KoInterfaceDeclaration,
    ): String? {
        val name = declaration.name
        val named = scope.classes(includeNested = true).count { it.extends(name) } +
            scope.objects(includeNested = true).count { it.extends(name) }
        val anonymous = Regex("""\bobject\s*:\s*$name\b""")
            .let { regex -> texts.sumOf { regex.findAll(it).count() } }
        val count = named + anonymous

        if (count >= MIN_IMPLEMENTATIONS) return null

        return "`$name` é interface com $count implementação(ões) e deve ter 2 ou mais; " +
            "senão, deve ser classe concreta"
    }

    private fun KoParentProvider.extends(name: String) =
        parents().any { it.name.substringBefore('<') == name }

    private fun implViolation(name: String) = "`$name` não deve terminar em `Impl`"
}
