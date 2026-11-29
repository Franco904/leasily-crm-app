package com.fstengineering.leasilycrm.architecture.rules.r0004InstrumentedTestGuideline

import com.lemonappdev.konsist.api.Konsist
import org.amshove.kluent.shouldBeEmpty
import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class InstrumentedTestApisRuleTest {
    @Nested
    @DisplayName("violations")
    inner class ViolationsTests {
        @Test
        fun `Deve aceitar o teste quando segue a base instrumentada`(@TempDir dir: File) {
            plantCode(
                dir,
                """
                import kotlinx.coroutines.runBlocking
                import kotlinx.coroutines.flow.first

                class FooTest : IntegrationTest() {
                    @Test
                    fun deveFazerQuandoPedido(): Unit = runBlocking(Dispatchers.Default) {
                        db.openHelper.writableDatabase.execSQL("CREATE TRIGGER t BEGIN SELECT 1; END")
                        val context = ApplicationProvider.getApplicationContext<Context>()
                        val result = sut.watchImovel(imovelId = idOf(1)).first()
                        val other = sut
                            .watchImoveis()
                            .first()
                        val found = result.imoveis.first { it.id == 1L }
                        val only = result.imoveis.single()
                        val value = map[key]
                        val safe = sut.watchImoveis()?.first()
                        val bare = watch().first()
                        val typed = runBlocking<Unit>(Dispatchers.Default) { }
                    }
                }
                """,
            )

            val result = InstrumentedTestApisRule.violations(scopeOf(dir))

            result.shouldBeEmpty()
        }

        @Test
        fun `Deve reportar a classe de teste quando não estende a base instrumentada`(@TempDir dir: File) {
            plantCode(dir, "class FooTest { @Test fun deveFazerQuandoPedido() {} }")
            plantCode(dir, "class BarTest : Other() { @Test fun deveFazerQuandoPedido() {} }", "BarTest")

            val result = InstrumentedTestApisRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(
                "BarTest.kt: `BarTest` deve estender `IntegrationTest`",
                "FooTest.kt: `FooTest` deve estender `IntegrationTest`",
            )
        }

        @Test
        fun `Deve aceitar a classe quando herda a base por outra classe`(@TempDir dir: File) {
            plantCode(
                dir,
                """
                abstract class DaoTest : IntegrationTest()

                class FooTest : DaoTest() { @Test fun deveFazerQuandoPedido() {} }
                """,
            )

            val result = InstrumentedTestApisRule.violations(scopeOf(dir))

            result.shouldBeEmpty()
        }

        @Test
        fun `Deve cobrar a base só da classe que declara o teste quando há classe interna`(
            @TempDir dir: File,
        ) {
            plantCode(dir, "class Outer { class FooTest { @Test fun deveFazerQuandoPedido() {} } }")

            val result = InstrumentedTestApisRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf("FooTest.kt: `FooTest` deve estender `IntegrationTest`")
        }

        @Test
        fun `Deve reportar o arquivo quando imita o caminho da base em outro módulo`(@TempDir dir: File) {
            plantCode(dir, "fun f() { db.close() }", "$ROOT/clientes/testUtils/IntegrationTest")

            val result = InstrumentedTestApisRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf("IntegrationTest.kt: `close` só deve existir em `IntegrationTest.kt`")
        }

        @Test
        fun `Deve aceitar a classe quando ela não tem testes`(@TempDir dir: File) {
            plantCode(dir, "class FakeProvider { fun now() = 1 }")

            val result = InstrumentedTestApisRule.violations(scopeOf(dir))

            result.shouldBeEmpty()
        }

        @Test
        fun `Deve reportar o teste quando monta ou fecha o banco fora da base`(@TempDir dir: File) {
            plantCode(
                dir,
                """
                fun f() {
                    Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
                    Room.databaseBuilder(context, AppDatabase::class.java, "x")
                    database.close()
                    db!!.close()
                }
                """,
            )

            val result = InstrumentedTestApisRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf("close", "databaseBuilder", "inMemoryDatabaseBuilder")
                .map { "FooTest.kt: `$it` só deve existir em `IntegrationTest.kt`" }
        }

        @Test
        fun `Deve aceitar o banco quando o arquivo é a base instrumentada`(@TempDir dir: File) {
            plantCode(
                dir,
                "fun f() { Room.inMemoryDatabaseBuilder(c, AppDatabase::class.java); db.close() }",
                "$ROOT/testUtils/IntegrationTest",
            )

            val result = InstrumentedTestApisRule.violations(scopeOf(dir))

            result.shouldBeEmpty()
        }

        @Test
        fun `Deve reportar o teste quando obtém o contexto pela instrumentação`(@TempDir dir: File) {
            val apis = listOf("InstrumentationRegistry", "getInstrumentation", "targetContext")
            apis.forEach { plantCode(dir, "fun f() = $it", it) }

            val result = InstrumentedTestApisRule.violations(scopeOf(dir))

            result shouldBeEqualTo apis.map {
                "$it.kt: teste instrumentado não deve usar `$it`; use `ApplicationProvider.getApplicationContext`"
            }
        }

        @Test
        fun `Deve reportar o teste quando bloqueia a coroutine fora do dispatcher padrão`(@TempDir dir: File) {
            val calls = mapOf(
                "Bare" to "runBlocking { }",
                "Main" to "runBlocking(Dispatchers.Main) { }",
                "Virtual" to "runTest { }",
            )
            calls.forEach { (name, call) -> plantCode(dir, "fun f() = $call", name) }

            val result = InstrumentedTestApisRule.violations(scopeOf(dir))

            result shouldBeEqualTo calls.keys.map {
                "$it.kt: coroutine de teste instrumentado só deve rodar em `runBlocking(Dispatchers.Default)`"
            }
        }

        @Test
        fun `Deve reportar o teste quando lê o banco com consulta crua`(@TempDir dir: File) {
            val reads = mapOf(
                "Raw" to "fun f() = db.rawQuery(sql, null)",
                "Query" to "fun f() = db.openHelper.readableDatabase.query(sql)",
                "Scoped" to "fun f() = with(database) { query(sql) }",
                "Select" to "val sql = \"SELECT * FROM imovel\"",
                "Statement" to "fun f() = statement.simpleQueryForLong()",
                "Pragma" to "val sql = \"\"\"\n    pragma table_info(imovel)\n\"\"\"",
            )
            reads.forEach { (name, code) -> plantCode(dir, code, name) }

            val result = InstrumentedTestApisRule.violations(scopeOf(dir))

            result shouldBeEqualTo reads.keys.sorted().map {
                "$it.kt: teste instrumentado não deve ler o banco com SQL cru; valide por um DataSource de leitura"
            }
        }

        @Test
        fun `Deve aceitar o texto quando a consulta crua aparece só em comentário`(@TempDir dir: File) {
            plantCode(dir, "// val sql = \"SELECT 1\" e rawQuery(sql)\nval text = \"Selecione um item\"")

            val result = InstrumentedTestApisRule.violations(scopeOf(dir))

            result.shouldBeEmpty()
        }

        @Test
        fun `Deve reportar o teste quando acessa item pela posição`(@TempDir dir: File) {
            val accesses = listOf(
                "items[0]", "items.get(1)", "items.getOrNull(0)", "items.elementAt(i)",
                "items.elementAtOrNull(i)", "items.first()", "items.firstOrNull()", "items.last()",
                "items.lastOrNull()", "with(items) { first() }", "sut.watchImoveis().last()",
                "sut.watchImoveis().map { it }.first()", "watched.first()",
                "sut.getImoveis().first()", "watchlist().first()", "watchedItems().first()",
                "run { sut.watchImoveis(); first() }",
            )
            accesses.forEachIndexed { index, access -> plantCode(dir, "fun f() = $access", "Case$index") }

            val result = InstrumentedTestApisRule.violations(scopeOf(dir))

            result shouldBeEqualTo accesses.indices.map {
                "Case$it.kt: teste instrumentado não deve acessar item pela posição; compare sem ordem"
            }.sorted()
        }

        @Test
        fun `Deve ignorar o teste de unidade quando ele usa as APIs proibidas no instrumentado`(
            @TempDir dir: File,
        ) {
            File(dir, "src/test/FooTest.kt")
                .also { it.parentFile.mkdirs() }
                .writeText("class FooTest { @Test fun f() = runTest { items.first() } }\n")

            val result = InstrumentedTestApisRule.violations(scopeOf(dir))

            result.shouldBeEmpty()
        }
    }

    private fun scopeOf(dir: File) = Konsist.scopeFromExternalDirectory(dir.absolutePath)

    private fun plantCode(dir: File, code: String, path: String = "FooTest") {
        File(dir, "src/androidTest/$path.kt")
            .also { it.parentFile.mkdirs() }
            .writeText(code.trimIndent() + "\n")
    }

    private companion object {
        const val ROOT = "com/fstengineering/leasilycrm"
    }
}
