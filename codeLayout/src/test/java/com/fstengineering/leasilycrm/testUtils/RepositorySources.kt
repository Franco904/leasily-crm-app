package com.fstengineering.leasilycrm.testUtils

import org.amshove.kluent.shouldBeEqualTo
import org.amshove.kluent.shouldNotBeEmpty
import java.io.File

/**
 * Aplica [violationsOf] a cada `.kt` do repositório, versionado ou novo, e retorna cada linha
 * apontada como `caminho:linha`. Falha quando não encontra arquivo algum. O retorno deve ser
 * comparado com a lista vazia, para a falha listar cada linha.
 */
fun repositoryViolations(violationsOf: (source: String) -> List<Int>): List<String> {
    // O Gradle roda o teste na pasta do módulo
    val root = File("").absoluteFile.parentFile
    val files = kotlinFiles(root)

    files.shouldNotBeEmpty()

    return files.flatMap { file ->
        violationsOf(file.readText()).map { "${file.toRelativeString(root)}:$it" }
    }
}

private fun kotlinFiles(root: File): List<File> {
    // Com `-z` o git não escapa o caminho com acento
    val command = listOf(
        "git", "ls-files", "-z", "--cached", "--others", "--exclude-standard", "--", "*.kt",
    )
    val process = ProcessBuilder(command)
        .directory(root)
        .apply { environment().keys.removeIf { it.startsWith(prefix = "GIT_") } }
        .redirectError(ProcessBuilder.Redirect.INHERIT)
        .start()
    val output = process.inputStream.bufferedReader().readText()

    process.waitFor() shouldBeEqualTo 0

    // O apagado sem stage segue no índice
    return output.split('\u0000')
        .filter { it.isNotEmpty() }
        .map { File(root, it) }
        .filter { it.isFile }
}
