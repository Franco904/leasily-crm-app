package com.fstengineering.leasilycrm.architecture.rules

import com.fstengineering.leasilycrm.architecture.sources.ExecutableCode
import com.fstengineering.leasilycrm.architecture.sources.MutableState
import com.fstengineering.leasilycrm.architecture.sources.ProductionSources
import com.fstengineering.leasilycrm.architecture.sources.TestSources
import com.lemonappdev.konsist.api.container.KoScope
import com.lemonappdev.konsist.api.declaration.KoFileDeclaration

object DomainServiceRule {
    private val variable = Regex("""\bvar\b""")

    /**
     * `domain/services` deve declarar no topo só `object`, sem propriedade `var` nem de
     * [MutableState] (estado compartilhado entre chamadas; locais de função são livres). O teste
     * deve executar o serviço de verdade, sem `mockk`, `mockkObject` ou `spyk` dele.
     *
     * Violações em ordem alfabética, uma mensagem estável por violação; lista vazia = regra
     * respeitada.
     */
    fun violations(scope: KoScope): List<String> {
        val services = scope.files.filter { ProductionSources.isDomainPackage(it, "services") }
        val names = services
            .flatMap { it.objects(includeNested = false) }
            .map { it.name }
            .toSet()
        val tests = scope.files
            .filter { TestSources.isTest(it) && !TestSources.isArchitecture(it) }

        return (
            services.flatMap { declarationViolations(it) + listOfNotNull(stateViolation(it)) } +
                tests.flatMap { mockViolations(it, names) }
            )
            .sorted()
    }

    private fun declarationViolations(file: KoFileDeclaration): List<String> {
        val names = file.classes(includeNested = false).map { it.name } +
            file.interfaces(includeNested = false).map { it.name } +
            file.functions(includeNested = false, includeLocal = false).map { it.name } +
            file.properties(includeNested = false).map { it.name } +
            file.typeAliases.map { it.name }

        return names.map {
            "${file.nameWithExtension}: `domain/services` deve declarar no topo só `object`, " +
                "não `$it`"
        }
    }

    private fun stateViolation(file: KoFileDeclaration) =
        "${file.nameWithExtension}: o serviço de domínio não deve guardar estado mutável"
            .takeIf {
                file.objects(includeNested = true)
                    .flatMap { it.properties(includeNested = false) }
                    .map { ExecutableCode.of(it.text) }
                    .any { variable.containsMatchIn(it) || MutableState.holder.containsMatchIn(it) }
            }

    private fun mockViolations(file: KoFileDeclaration, services: Set<String>): List<String> {
        val code = ExecutableCode.of(file.text)

        return services.filter { isMocked(code, it) }.map {
            "${file.nameWithExtension}: `$it` é serviço de domínio e deve ser executado, não " +
                "mockado"
        }
    }

    private fun isMocked(code: String, service: String): Boolean {
        val type = """(?:\w+\.)*$service\b"""
        val calls = """\b(?:mockk\w*|spyk)\s*(?:<\s*$type|\([^()]*\b$service\b)"""
        val declared = """\b$service\s*=\s*(?:mockk|spyk)\b"""
        val annotated = """@(?:\w+:)?(?:RelaxedMockK|MockK|SpyK)\b(?:\([^)]*\))?""" +
            """[\s\w]*?\b(?:val|var)\s+\w+\s*:\s*$type"""

        return Regex("$calls|$declared|$annotated").containsMatchIn(code)
    }
}
