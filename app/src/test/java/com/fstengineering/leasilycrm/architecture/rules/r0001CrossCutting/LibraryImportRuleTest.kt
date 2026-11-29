package com.fstengineering.leasilycrm.architecture.rules.r0001CrossCutting

import com.lemonappdev.konsist.api.Konsist
import org.amshove.kluent.shouldBeEmpty
import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class LibraryImportRuleTest {
    @Nested
    @DisplayName("violations")
    inner class ViolationsTests {
        @Test
        fun `Deve reportar a biblioteca quando está fora da sua fronteira`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "main",
                "foo/presentation/Foo",
                """
                |import androidx.credentials.CredentialManager
                |import androidx.work.WorkManager
                """.trimMargin(),
            )
            plant(dir, "main", "foo/application/Bar", "val a = java.security.SecureRandom()")
            plant(dir, "main", "foo/infra/Baz", "import com.google.firebase.Firebase")

            plant(
                dir,
                "main",
                "foo/domain/Qux",
                """
                |import androidx.room.*
                |import android.security.KeyChain
                |import javax.crypto.Cipher
                |import com.google.android.libraries.identity.googleid.Id
                |import io.ktor.http.Url
                |import org.koin.core.component.inject
                |import androidx.datastore.core.DataStore
                """.trimMargin(),
            )

            val result = LibraryImportRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(
                violation("Bar", "java.security.SecureRandom"),
                violation("Baz", "com.google.firebase.Firebase"),
                violation("Foo", "androidx.credentials.CredentialManager"),
                violation("Foo", "androidx.work.WorkManager"),
                violation("Qux", "android.security.KeyChain"),
                violation("Qux", "androidx.datastore.core.DataStore"),
                violation("Qux", "androidx.room.*"),
                violation("Qux", "com.google.android.libraries.identity.googleid.Id"),
                violation("Qux", "io.ktor.http.Url"),
                violation("Qux", "javax.crypto.Cipher"),
                violation("Qux", "org.koin.core.component.inject"),
            )
        }

        @Test
        fun `Deve aceitar a biblioteca quando está na sua fronteira`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "main",
                "foo/infra/Foo",
                """
                |import androidx.room.Dao
                |import io.ktor.http.Url
                """.trimMargin(),
            )
            plant(dir, "main", "core/di/modules/Bar", "import androidx.datastore.core.DataStore")
            plant(
                dir,
                "main",
                "MainActivity",
                """
                |import androidx.work.WorkManager
                |import org.koin.android.ext.android.inject
                """.trimMargin(),
            )
            plant(dir, "main", "core/infra/adapters/Baz", "import com.google.firebase.Firebase")
            plant(dir, "main", "foo/presentation/Qux", "import androidx.compose.runtime.Composable")
            plant(dir, "test", "foo/presentation/Quux", "import androidx.room.Room")
            plant(dir, "main", "foo/infra/Corge", "import org.koin.core.component.inject")

            val result = LibraryImportRule.violations(scopeOf(dir))

            result.shouldBeEmpty()
        }
    }

    private fun scopeOf(dir: File) = Konsist.scopeFromExternalDirectory(dir.absolutePath)

    private fun plant(dir: File, sourceSet: String, path: String, content: String) {
        val folder = path.substringBeforeLast('/', missingDelimiterValue = "")
        val pkg = listOf("com.fstengineering.leasilycrm", folder.replace('/', '.'))
            .filter { it.isNotEmpty() }
            .joinToString(".")
        File(dir, "src/$sourceSet/$path.kt")
            .also { it.parentFile.mkdirs() }
            .writeText("package $pkg\n\n$content\n")
    }

    private fun violation(file: String, library: String) =
        "$file.kt: a biblioteca externa fica atrás da infra, sem `$library`"
}
