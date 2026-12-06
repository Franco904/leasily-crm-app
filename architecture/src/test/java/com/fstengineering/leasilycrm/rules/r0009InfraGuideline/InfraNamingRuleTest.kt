package com.fstengineering.leasilycrm.rules.r0009InfraGuideline

import com.lemonappdev.konsist.api.Konsist
import org.amshove.kluent.shouldBeEmpty
import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class InfraNamingRuleTest {
    @Nested
    @DisplayName("violations")
    inner class ViolationsTests {
        @Test
        fun `Deve reportar o Dao quando ele não é abstract class de leitura ou escrita`(
            @TempDir dir: File,
        ) {
            plant(dir, "main", "foo/infra/FooDao", "@Dao\ninterface FooDao")
            plant(dir, "main", "foo/infra/BarDataSource", "@Dao\nabstract class BarDataSource")
            plant(dir, "main", "foo/infra/QuxReadDataSource", "@Dao\nclass QuxReadDataSource")

            val result = InfraNamingRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(
                "`BarDataSource` é `@Dao` e deve terminar em `ReadDataSource` ou `WriteDataSource`",
                "`FooDao` é `@Dao` e deve ser `abstract class`",
                "`FooDao` é `@Dao` e deve terminar em `ReadDataSource` ou `WriteDataSource`",
                "`QuxReadDataSource` é `@Dao` e deve ser `abstract class`",
            )
        }

        @Test
        fun `Deve reportar a entidade quando o nome não termina em Orm`(
            @TempDir dir: File,
        ) {
            plant(dir, "main", "foo/infra/FooEntity", "@Entity\ndata class FooEntity(val id: Long)")
            plant(dir, "main", "foo/infra/BarOrm", "@Entity\ndata class BarOrm(val id: Long)")

            val result = InfraNamingRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf("`FooEntity` é `@Entity` e deve terminar em `Orm`")
        }

        @Test
        fun `Deve reportar o nome quando o tipo de fonte de dados não é do banco`(
            @TempDir dir: File,
        ) {
            plant(dir, "main", "foo/infra/FooDataSource", "class FooDataSource")

            val result = InfraNamingRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf("`FooDataSource` termina em `DataSource` e deve ser `@Dao`")
        }

        @Test
        fun `Deve reportar o nome quando o tipo termina em Store ou Gateway`(
            @TempDir dir: File,
        ) {
            plant(dir, "main", "foo/infra/FooStore", "class FooStore")
            plant(dir, "main", "foo/infra/BarGateway", "interface BarGateway")

            val result = InfraNamingRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(
                "`BarGateway` não deve terminar em `Store` nem `Gateway`",
                "`FooStore` não deve terminar em `Store` nem `Gateway`",
            )
        }

        @Test
        fun `Deve reportar o repositório quando ele não é de sincronização concreto da infra`(
            @TempDir dir: File,
        ) {
            plant(dir, "main", "foo/infra/FooRepository", "class FooRepository")
            plant(dir, "main", "foo/application/useCases/BarSyncRepository", "class BarSyncRepository")
            plant(dir, "main", "foo/infra/QuxSyncRepository", "abstract class QuxSyncRepository")

            val result = InfraNamingRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(
                "`BarSyncRepository` deve ficar em `infra/`",
                "`FooRepository` termina em `Repository` e deve ser `<Agregado>SyncRepository`",
                "`QuxSyncRepository` deve ser classe concreta",
            )
        }

        @Test
        fun `Deve aceitar os nomes quando eles seguem a diretriz`(
            @TempDir dir: File,
        ) {
            plant(dir, "main", "foo/infra/FooReadDataSource", "@Dao\nabstract class FooReadDataSource")
            plant(dir, "main", "foo/infra/FooWriteDataSource", "@Dao\nabstract class FooWriteDataSource")

            plant(dir, "main", "foo/infra/CorretorSyncRepository", "class CorretorSyncRepository")
            plant(dir, "main", "foo/infra/FooLocalStorage", "class FooLocalStorage")

            val result = InfraNamingRule.violations(scopeOf(dir))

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
}
