package com.fstengineering.leasilycrm.architecture.rules.r0002CommonTestGuideline

import com.fstengineering.leasilycrm.architecture.sources.ProductionSources
import com.fstengineering.leasilycrm.architecture.sources.TestSources
import com.lemonappdev.konsist.api.container.KoScope
import com.lemonappdev.konsist.api.declaration.KoFileDeclaration
import com.lemonappdev.konsist.api.provider.KoNameProvider

object TestMocksRule {
    private const val ROOT = "com.fstengineering.leasilycrm."
    private val mockCall = Regex("""(?<![\w.])mockk(Class)?\s*(?=[<(])""")
    private val genericType = Regex("""^<\s*([\w.]+)""")
    private val declaredType = Regex("""\b(?:val|var)\s+\w+\s*:\s*([\w.]+)[^=\n]*=\s*$""")
    private val annotatedMock = Regex(
        """@(?:\w+:)?(?:Relaxed)?MockK\b(?:\([^)]*\))?[\s\w]*?\b(?:val|var)\s+\w+\s*:\s*([\w.]+)""",
    )
    private val functionType = Regex(
        """\b(?:val|var)\s+\w+\s*:\s*\(*\s*(?:suspend\s+)?(?:[\w.]+\.)?\([^=\n]*->[^=\n]*=\s*$""",
    )
    private val assignment = Regex("""\b(\w+)\s*=\s*$""")

    /**
     * Avalia os mocks de teste, criados por chamada ou anotação (testes em /architecture ficam
     * fora):
     *
     * - todo `mockk` deve declarar o tipo (`mockkClass` não declara o tipo que a regra lê);
     * - o tipo do projeto mockado deve ser parâmetro do construtor primário de uma classe do
     *   arquivo testado (`FooTest` testa `Foo.kt`, no mesmo pacote) ou de uma função de topo dele;
     * - o mock de tipo função fica livre.
     *
     * Violações em ordem alfabética, uma mensagem estável por violação; lista vazia = regra
     * respeitada.
     */
    fun violations(scope: KoScope): List<String> {
        val production = scope.files.filter { ProductionSources.isProduction(it) }
        val projectTypes = production.flatMap { projectTypes(it) }.toSet()
        val boundaries = production.associate { key(it, it.name) to parameterTypes(it) }

        return scope.files
            .filter { TestSources.isTest(it) && !TestSources.isArchitecture(it) }
            .flatMap { file ->
                val allowed = boundaries[key(file, file.name.removeSuffix("Test"))].orEmpty()

                mockedTypes(file).mapNotNull { type ->
                    when {
                        type == null -> "${file.nameWithExtension}: o `mockk` deve declarar o " +
                            "tipo, em `mockk<T>()` ou na propriedade"

                        !isProjectType(file, type, projectTypes) -> null
                        type.substringAfterLast('.') in allowed -> null
                        else -> "${file.nameWithExtension}: `$type` não deve ser mockado: o " +
                            "teste só substitui o que o alvo recebe no construtor"
                    }
                }
            }
            .distinct()
            .sorted()
    }

    private fun key(file: KoFileDeclaration, name: String) = "${file.packagee?.name}.$name"

    private fun projectTypes(file: KoFileDeclaration) = (
        file.classes(includeNested = true) +
            file.interfaces(includeNested = true) +
            file.objects(includeNested = true)
        )
        .map { (it as KoNameProvider).name }
        .map { key(file, it) }

    private fun parameterTypes(file: KoFileDeclaration): Set<String> {
        val constructors = file.classes(includeNested = false)
            .flatMap { it.primaryConstructor?.parameters.orEmpty() }
        val functions = file.functions(includeNested = false, includeLocal = false)
            .flatMap { it.parameters }

        return (constructors + functions)
            .map { it.type.name.substringBefore('<').removeSuffix("?").substringAfterLast('.') }
            .toSet()
    }

    /** Um item por mock; `null` quando o código não escreve o tipo. */
    private fun mockedTypes(file: KoFileDeclaration): List<String?> {
        val code = TestSources.code(file)
        val calls = mockCall.findAll(code).mapNotNull { call ->
            if (call.groupValues[1].isNotEmpty()) return@mapNotNull Found(null)
            val before = code.substring(0, call.range.first)
            val generic = genericType.find(code.substring(call.range.last + 1))
            when {
                generic != null -> Found(generic.groupValues[1])
                functionType.containsMatchIn(before) -> null
                else -> Found(
                    declaredType.find(before)?.groupValues?.get(1) ?: assignedType(code, before)
                )
            }
        }

        return calls.map { it.type }.toList() +
            annotatedMock.findAll(code).map { it.groupValues[1] }
    }

    /** Tipo escrito na propriedade que recebe o mock depois de declarada. */
    private fun assignedType(code: String, before: String): String? {
        val name = assignment.find(before)?.groupValues?.get(1) ?: return null
        val property = Regex("""\b(?:val|var)\s+$name\s*:\s*([\w.]+)""")
        return property.find(code)?.groupValues?.get(1)
    }

    private class Found(val type: String?)

    private fun isProjectType(
        file: KoFileDeclaration,
        type: String,
        projectTypes: Set<String>,
    ): Boolean {
        if (type.startsWith(ROOT)) return true
        val head = type.substringBefore('.')
        val alias = Regex("""(?m)^import\s+([\w.]+)\s+as\s+$head\b""").find(file.text)
        if (alias != null) return alias.groupValues[1].startsWith(ROOT)
        val imported = file.imports.map { it.name }.firstOrNull { it.endsWith(".$head") }
        if (imported != null) return imported.startsWith(ROOT)

        return key(file, type.substringAfterLast('.')) in projectTypes
    }
}
