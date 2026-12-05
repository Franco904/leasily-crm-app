package com.fstengineering.leasilycrm.architecture.sources

import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class VersionedFilesTest {
    @Nested
    @DisplayName("paths")
    inner class PathsTests {
        @Test
        fun `Deve listar o arquivo novo e omitir o ignorado e o apagado quando lê o repositório`(
            @TempDir dir: File,
        ) {
            git(dir, "init", "--quiet")
            plant(dir, path = ".gitignore", content = "ignorado.sql\n")
            plant(dir, path = "pasta/versionado.sh")
            plant(dir, path = "apagado.py")
            git(dir, "add", ".")
            plant(dir, path = "novo com espaço é.sql")
            plant(dir, path = "ignorado.sql")
            File(dir, "apagado.py").delete()

            val result = VersionedFiles.paths(root = dir)

            result.sorted() shouldBeEqualTo
                listOf(".gitignore", "novo com espaço é.sql", "pasta/versionado.sh")
        }
    }

    private fun plant(dir: File, path: String, content: String = "") {
        File(dir, path).apply { parentFile.mkdirs() }.writeText(text = content)
    }

    private fun git(dir: File, vararg args: String) {
        val builder = ProcessBuilder("git", *args).directory(dir).inheritIO()

        // Herdado de um hook, o `GIT_DIR` levaria o `add` ao repositório real.
        builder.environment().keys.removeIf { it.startsWith(prefix = "GIT_") }

        val process = builder.start()

        process.waitFor() shouldBeEqualTo 0
    }
}
