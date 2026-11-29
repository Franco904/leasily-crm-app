package com.fstengineering.leasilycrm.architecture.rules.r0006PresentationGuideline

import com.lemonappdev.konsist.api.Konsist
import org.amshove.kluent.shouldBeEmpty
import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class ParcelableRuleTest {
    @Nested
    @DisplayName("violations")
    inner class ViolationsTests {
        @Test
        fun `Deve reportar a serialização quando ela é manual ou do Java`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "foo.presentation",
                "A",
                "import java.io.Serializable\n" +
                    "class A : Parcelable {\n" +
                    "    override fun writeToParcel(dest: Parcel, flags: Int) { }\n" +
                    "    override fun describeContents() = 0\n" +
                    "}\n",
            )
            plant(
                dir,
                "foo.presentation",
                "B",
                "import java.io.*\n" +
                    "class B : java.io.Serializable\n",
            )

            val result = ParcelableRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(
                forbidden("A.kt", "describeContents"),
                forbidden("A.kt", "java.io.Serializable"),
                forbidden("A.kt", "writeToParcel"),
                forbidden("B.kt", "java.io.*"),
                forbidden("B.kt", "java.io.Serializable"),
            )
        }

        @Test
        fun `Deve aceitar a serialização quando ela é gerada`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "foo.presentation",
                "A",
                "import kotlinx.serialization.Serializable\n" +
                    "@Serializable\n" +
                    "class A\n" +
                    "@Parcelize\n" +
                    "data object B : Parcelable\n",
            )

            val result = ParcelableRule.violations(scopeOf(dir))

            result.shouldBeEmpty()
        }
    }

    private fun scopeOf(dir: File) = Konsist.scopeFromExternalDirectory(dir.absolutePath)

    private fun plant(dir: File, pkg: String, name: String, content: String) {
        val full = "com.fstengineering.leasilycrm.$pkg"
        File(dir, "src/main/java/${full.replace('.', '/')}/$name.kt")
            .also { it.parentFile.mkdirs() }
            .writeText("package $full\n\n$content\n")
    }

    private fun forbidden(file: String, api: String) =
        "$file: o app não deve usar `$api`; anote o tipo com `@Parcelize`"
}
