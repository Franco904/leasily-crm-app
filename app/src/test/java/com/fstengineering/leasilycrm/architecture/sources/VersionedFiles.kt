package com.fstengineering.leasilycrm.architecture.sources

import org.amshove.kluent.shouldBeEqualTo
import java.io.File

object VersionedFiles {
    /**
     * Caminhos, relativos a [root], dos arquivos versionados ou novos não ignorados que existem no
     * disco. Exige o `git` no ambiente e [root] num repositório.
     */
    fun paths(root: File): List<String> {
        // Com `-z` o git não escapa o caminho com acento.
        val command = listOf("git", "ls-files", "-z", "--cached", "--others", "--exclude-standard")
        val process = ProcessBuilder(command)
            .directory(root)
            .apply { environment().keys.removeIf { it.startsWith(prefix = "GIT_") } }
            .redirectError(ProcessBuilder.Redirect.INHERIT)
            .start()
        val output = process.inputStream.bufferedReader().readText()

        process.waitFor() shouldBeEqualTo 0

        // O apagado sem stage segue no índice.
        return output.split('\u0000')
            .filter { it.isNotEmpty() && File(root, it).isFile }
            .distinct()
    }
}
