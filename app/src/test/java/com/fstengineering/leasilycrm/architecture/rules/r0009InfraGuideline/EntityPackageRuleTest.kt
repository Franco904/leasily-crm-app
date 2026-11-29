package com.fstengineering.leasilycrm.architecture.rules.r0009InfraGuideline

import com.lemonappdev.konsist.api.Konsist
import org.amshove.kluent.shouldBeEmpty
import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class EntityPackageRuleTest {
    @Nested
    @DisplayName("violations")
    inner class ViolationsTests {
        @Test
        fun `Deve reportar a entidade quando está fora do pacote do schema`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "main",
                "foo/infra/dataSources/FooOrm",
                """
                |@Entity(tableName = "foo")
                |data class FooOrm(val id: Long)
                """.trimMargin(),
            )
            plant(
                dir,
                "main",
                "core/infra/dataSources/database/BarOrm",
                """
                |@Entity
                |data class BarOrm(val id: Long)
                """.trimMargin(),
            )

            val result = EntityPackageRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(
                violation("BarOrm"),
                violation("FooOrm"),
            )
        }

        @Test
        fun `Deve aceitar a entidade quando está no pacote do schema`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "main",
                "core/infra/dataSources/database/entities/FooOrm",
                """
                |@Entity
                |data class FooOrm(val id: Long)
                """.trimMargin(),
            )
            plant(
                dir,
                "main",
                "foo/infra/projections/BarProjection",
                "data class BarProjection(val id: Long)",
            )

            val result = EntityPackageRule.violations(scopeOf(dir))

            result.shouldBeEmpty()
        }
    }

    private fun scopeOf(dir: File) = Konsist.scopeFromExternalDirectory(dir.absolutePath)

    private fun plant(dir: File, sourceSet: String, path: String, content: String) {
        val pkg = "com.fstengineering.leasilycrm." + path.substringBeforeLast('/').replace('/', '.')
        File(dir, "src/$sourceSet/$path.kt")
            .also { it.parentFile.mkdirs() }
            .writeText("package $pkg\n\n$content\n")
    }

    private fun violation(file: String) =
        "$file.kt: `@Entity` deve ficar em `core/infra/dataSources/database/entities`"
}
