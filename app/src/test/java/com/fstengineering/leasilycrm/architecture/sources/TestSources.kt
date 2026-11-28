package com.fstengineering.leasilycrm.architecture.sources

import com.lemonappdev.konsist.api.declaration.KoClassDeclaration
import com.lemonappdev.konsist.api.declaration.KoFileDeclaration
import com.lemonappdev.konsist.api.declaration.KoFunctionDeclaration

/** Critérios comuns às regras de teste: onde o arquivo mora, o que é teste e o que é código. */
object TestSources {
    private const val ARCHITECTURE_PACKAGE = "com.fstengineering.leasilycrm.architecture"
    private const val TEST_UTILS_PACKAGE = "com.fstengineering.leasilycrm.testUtils"

    private val commentsAndLiterals = Regex(
        """\"\"\"[\s\S]*?\"\"\"|"(?:\\.|[^"\\\n])*"|'(?:\\.|[^'\\])'|/\*[\s\S]*?\*/|//[^\n]*|`[^`\n]*`""",
    )

    private val testAnnotations =
        listOf("Test", "ParameterizedTest", "RepeatedTest", "TestFactory", "TestTemplate")

    fun isUnit(file: KoFileDeclaration) = "/src/test/" in file.path

    fun isInstrumented(file: KoFileDeclaration) = "/src/androidTest/" in file.path

    fun isTest(file: KoFileDeclaration) = isUnit(file) || isInstrumented(file)

    fun isTestFunction(function: KoFunctionDeclaration) =
        testAnnotations.any { function.hasAnnotationWithName(it) }

    fun hasTests(file: KoFileDeclaration) = file.functions().any { isTestFunction(it) }

    fun hasTests(declaration: KoClassDeclaration) =
        declaration.functions().any { isTestFunction(it) }

    /** Testes de arquitetura não têm SUT em `main`: devem ficar fora só do espelhamento. */
    fun isArchitecture(file: KoFileDeclaration): Boolean {
        val pkg = file.packagee?.name.orEmpty()
        return pkg == ARCHITECTURE_PACKAGE || pkg.startsWith("$ARCHITECTURE_PACKAGE.")
    }

    fun isTestUtils(file: KoFileDeclaration): Boolean {
        val pkg = file.packagee?.name.orEmpty()
        return pkg == TEST_UTILS_PACKAGE || pkg.startsWith("$TEST_UTILS_PACKAGE.")
    }

    /** Literais de texto do arquivo, com as aspas; comentários ficam de fora. */
    fun literals(file: KoFileDeclaration) = commentsAndLiterals.findAll(file.text)
        .map { it.value }
        .filter { it.startsWith("\"") }
        .toList()

    /** Só código: comentário, literal de texto e nome entre crases não usam a API, apenas a citam. */
    fun code(file: KoFileDeclaration) = code(file.text)

    fun code(text: String) = commentsAndLiterals.replace(text, " ")

    /** Como [code], mantendo as quebras de linha: a posição no texto continua dando a linha. */
    fun codeKeepingLines(text: String) = commentsAndLiterals.replace(text) { match ->
        " " + "\n".repeat(match.value.count { it == '\n' })
    }
}
