package com.fstengineering.leasilycrm.rules.r0013NamingGuideline

import org.amshove.kluent.shouldBeEmpty
import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

class ExtraWordRuleTest {
    @Nested
    @DisplayName("violations")
    inner class ViolationsTests {
        @Test
        fun `Deve reportar a palavra quando o nome em domínio ou aplicação a leva`() {
            val source = """
                class EstadiaManager
                class HelperOfDateHelpers
                class CreciValidator
                class JSONParser
                class ImovelDataService(val maxJsonSize: Int)
                val SHARED_HELPER = 1
                val data_services = 2
            """.trimIndent()

            val result = ExtraWordRule.violations(files = mapOf("a/domain/Foo.kt" to source))

            val expected = listOf(
                Triple("EstadiaManager", "Manager", 1),
                Triple("HelperOfDateHelpers", "Helper", 2),
                Triple("CreciValidator", "Validator", 3),
                Triple("JSONParser", "Json", 4),
                Triple("ImovelDataService", "DataService", 5),
                Triple("maxJsonSize", "Json", 5),
                Triple("SHARED_HELPER", "Helper", 6),
                Triple("data_services", "DataService", 7),
            )
            result shouldBeEqualTo expected.map { (name, word, line) ->
                banned(name, word, location = "a/domain/Foo.kt:$line")
            }
        }

        @Test
        fun `Deve reportar o sufixo quando o nome composto termina em Data ou Info`() {
            val source = """
                class UserData
                val retryInfo = 1
            """.trimIndent()

            val result = ExtraWordRule.violations(files = mapOf("a/application/Foo.kt" to source))

            result shouldBeEqualTo listOf(
                suffix("UserData", "Data", location = "a/application/Foo.kt:1"),
                suffix("retryInfo", "Info", location = "a/application/Foo.kt:2"),
            )
        }

        @Test
        fun `Deve reportar a palavra quando a sigla vai ao plural ou um número fecha o nome`() {
            val source = """
                val imovelJsons = 1
                fun parseJSONs() = Unit
                val userData2 = 3
            """.trimIndent()

            val result = ExtraWordRule.violations(files = mapOf("a/domain/Foo.kt" to source))

            result shouldBeEqualTo listOf(
                banned("imovelJsons", "Json", location = "a/domain/Foo.kt:1"),
                banned("parseJSONs", "Json", location = "a/domain/Foo.kt:2"),
                suffix("userData2", "Data", location = "a/domain/Foo.kt:3"),
            )
        }

        @Test
        fun `Deve aceitar a palavra quando ela está na descrição do teste`() {
            val source = """
                class FooTest {
                    @Test
                    fun `Deve rejeitar a Estadia quando falta a data`() = Unit

                    @Test
                    fun deveLerOJson() = Unit
                }
            """.trimIndent()

            val result = ExtraWordRule.violations(files = mapOf("a/domain/FooTest.kt" to source))

            result.shouldBeEmpty()
        }

        @Test
        fun `Deve reportar o arquivo e o pacote quando o nome deles leva a palavra`() {
            val path = "a/domain/helpers/ImovelInfo.kt"

            val result = ExtraWordRule.violations(files = mapOf(path to "package a.helpers"))

            result shouldBeEqualTo listOf(
                suffix("ImovelInfo", "Info", location = path),
                banned("helpers", "Helper", location = "$path:1"),
            )
        }

        @Test
        fun `Deve aceitar o nome quando a palavra é só parte de outra ou não está no fim`() {
            val source = """
                class Success(val data: Int, val info: Int)
                class DataSource(val dataSource: Int, val imovelReadDataSource: Int)
                val infoCount = 1
                val information = 2
                val metadata = 3
                val jsonable = 4
                val datas = 5
            """.trimIndent()

            val result = ExtraWordRule.violations(files = mapOf("a/domain/Foo.kt" to source))

            result.shouldBeEmpty()
        }

        @Test
        fun `Deve aceitar a palavra quando o arquivo está fora de domínio e aplicação`() {
            val source = "class CredentialManager(val userData: Int)"

            val result = ExtraWordRule.violations(
                files = mapOf(
                    "a/presentation/Foo.kt" to source,
                    "a/infra/Foo.kt" to source,
                    "a/rules/r0008DomainGuideline/Foo.kt" to source,
                    "domainHelpers/Foo.kt" to source,
                ),
            )

            result.shouldBeEmpty()
        }
    }

    private fun banned(name: String, word: String, location: String) =
        "$location: o nome `$name` não deve ter a palavra `$word`"

    private fun suffix(name: String, word: String, location: String) =
        "$location: o nome `$name` não deve terminar em `$word`"
}
