package com.fstengineering.leasilycrm.architecture.rules.r0009InfraGuideline

import com.lemonappdev.konsist.api.Konsist
import org.amshove.kluent.shouldBeEmpty
import org.amshove.kluent.shouldBeEqualTo
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class DataSourceRuleTest {
    @Nested
    @DisplayName("violations")
    inner class ViolationsTests {
        @Test
        fun `Deve reportar o método quando o acesso ao banco foge do formato`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "main",
                "foo/infra/dataSources/FooReadDataSource",
                """
                |@Dao
                |abstract class FooReadDataSource {
                |    fun findFoo(): Flow<Foo> = observeFoo()
                |
                |    suspend fun getBar(orm: BarOrm) = Unit
                |
                |    fun getBaz(): List<Baz> = emptyList()
                |
                |    suspend fun getQux(): List<QuxProjection> = emptyList()
                |
                |    @Query("SELECT * FROM foo")
                |    abstract fun observeFoo(): Flow<Foo>
                |
                |    @Query("SELECT * FROM foo")
                |    protected abstract suspend fun findAll(): List<Foo>
                |
                |    @Query(${RAW}SELECT * FROM foo$RAW)
                |    protected abstract fun selectLive(): Flow<Foo>
                |
                |    @Transaction
                |    protected suspend fun save() = withContext(Dispatchers.IO) { }
                |
                |    fun watchBar() = observeFoo().asDatabaseFlowResult()
                |}
                """.trimMargin(),
            )
            plant(
                dir,
                "main",
                "foo/infra/dataSources/Bar",
                """
                |import java.io.File
                |import io.ktor.http.Url
                """.trimMargin(),
            )

            plant(
                dir,
                "main",
                "foo/infra/dataSources/QuxWriteDataSource",
                """
                |@Dao
                |abstract class QuxWriteDataSource {
                |    val foos: Flow<List<Foo>> = emptyFlow()
                |
                |    internal fun findQux(): Qux = qux
                |
                |    suspend fun getQux() = onDatabase { loadQux() }
                |
                |    suspend fun QuxOrm.save() = Unit
                |
                |    @Insert
                |    abstract suspend fun insert(qux: Qux)
                |
                |    @Update
                |    abstract suspend fun update(qux: Qux)
                |
                |    @Delete
                |    abstract suspend fun delete(qux: Qux)
                |
                |    @RawQuery
                |    abstract suspend fun raw(query: Query): Int
                |
                |    @Query(QuxSqls.SELECT_ALL)
                |    protected abstract suspend fun loadQux(): Qux
                |
                |    fun move() = flow.flowOn(pool)
                |
                |    companion object {
                |        fun create(): Qux = Qux()
                |    }
                |}
                """.trimMargin(),
            )
            plant(
                dir,
                "main",
                "foo/infra/dataSources/Quux",
                """
                |import androidx.datastore.core.DataStore
                |import android.provider.Settings
                |import android.security.KeyChain
                |import javax.crypto.Cipher
                """.trimMargin(),
            )

            val result = DataSourceRule.violations(scopeOf(dir))

            result shouldBeEqualTo listOf(
                violation("Bar", "`infra/dataSources` é só Room, sem importar `io.ktor.http.Url`"),
                violation("Bar", "`infra/dataSources` é só Room, sem importar `java.io.File`"),
                violation("FooReadDataSource", "`findAll` é consulta e deve começar por `select`"),
                violation(
                    "FooReadDataSource",
                    "`findFoo` é leitura pública e deve começar por `get` ou `watch`",
                ),
                violation("FooReadDataSource", "`getBar` deve declarar o tipo de retorno"),
                violation(
                    "FooReadDataSource",
                    "`getBar` não deve citar `*Orm` nem `*Projection` na assinatura",
                ),
                violation(
                    "FooReadDataSource",
                    "`getBaz` é público e deve ser `suspend` ou devolver `Flow`",
                ),
                violation(
                    "FooReadDataSource",
                    "`getQux` não deve citar `*Orm` nem `*Projection` na assinatura",
                ),
                violation(
                    "FooReadDataSource",
                    "`observeFoo` tem anotação Room e deve ser `protected`",
                ),
                violation(
                    "FooReadDataSource",
                    "`save` é `@Transaction` e deve ser `protected open suspend`",
                ),
                violation(
                    "FooReadDataSource",
                    "`selectLive` é consulta e deve começar por `observe`",
                ),
                violation("FooReadDataSource", "`watchBar` deve declarar o tipo de retorno"),
                violation("FooReadDataSource", "o Room já é main-safe, sem `Dispatchers`"),
                violation("FooReadDataSource", "o Room já é main-safe, sem `withContext`"),
                violation(
                    "Quux",
                    "`infra/dataSources` é só Room, sem importar `android.provider.Settings`",
                ),
                violation(
                    "Quux",
                    "`infra/dataSources` é só Room, sem importar `android.security.KeyChain`",
                ),
                violation(
                    "Quux",
                    "`infra/dataSources` é só Room, sem importar `androidx.datastore.core.DataStore`",
                ),
                violation(
                    "Quux",
                    "`infra/dataSources` é só Room, sem importar `javax.crypto.Cipher`",
                ),
                violation(
                    "QuxWriteDataSource",
                    "`create` é público e deve ser `suspend` ou devolver `Flow`",
                ),
                violation(
                    "QuxWriteDataSource",
                    "`delete` tem anotação Room e deve ser `protected`",
                ),
                violation(
                    "QuxWriteDataSource",
                    "`findQux` é público e deve ser `suspend` ou devolver `Flow`",
                ),
                violation("QuxWriteDataSource", "`foos` é propriedade e deve ser `private`"),
                violation("QuxWriteDataSource", "`getQux` deve declarar o tipo de retorno"),
                violation(
                    "QuxWriteDataSource",
                    "`insert` tem anotação Room e deve ser `protected`",
                ),
                violation("QuxWriteDataSource", "`loadQux` é consulta e deve começar por `select`"),
                violation("QuxWriteDataSource", "`move` deve declarar o tipo de retorno"),
                violation("QuxWriteDataSource", "`raw` tem anotação Room e deve ser `protected`"),
                violation("QuxWriteDataSource", "`save` deve declarar o tipo de retorno"),
                violation(
                    "QuxWriteDataSource",
                    "`save` não deve citar `*Orm` nem `*Projection` na assinatura",
                ),
                violation(
                    "QuxWriteDataSource",
                    "`update` tem anotação Room e deve ser `protected`",
                ),
                violation("QuxWriteDataSource", "o Room já é main-safe, sem `flowOn`"),
            )
        }

        @Test
        fun `Deve aceitar o acesso ao banco quando segue o formato`(
            @TempDir dir: File,
        ) {
            plant(
                dir,
                "main",
                "foo/infra/dataSources/FooReadDataSource",
                """
                |@Dao
                |abstract class FooReadDataSource {
                |    fun watchFoo(): Flow<AppResult<Foo>> = observeFoo()
                |
                |    suspend fun getFoo(): AppResult<Foo> = onDatabase { selectFoo() }
                |
                |    private fun helper(orm: FooOrm) = orm
                |
                |    @Transaction
                |    @Query("SELECT * FROM foo")
                |    protected abstract fun observeFoo(): Flow<Foo>
                |
                |    @Query(
                |        value = $RAW
                |            WITH a AS (SELECT 1) SELECT * FROM a
                |        $RAW,
                |    )
                |    protected abstract suspend fun selectFoo(): Foo
                |
                |    @Query("UPDATE foo SET a = 1")
                |    protected abstract suspend fun markFoo()
                |
                |    @Upsert
                |    protected abstract suspend fun upsert(foo: FooOrm): Long
                |
                |    @Transaction
                |    protected open suspend fun save() = Unit
                |
                |    suspend fun getBar() { }
                |
                |    fun watchQux(): kotlinx.coroutines.flow.Flow<Foo> = observeFoo()
                |
                |    @Query("DELETE FROM foo")
                |    protected abstract suspend fun removeAll()
                |
                |    @Query("insert INTO foo VALUES (1)")
                |    protected abstract suspend fun add()
                |
                |    @Query("REPLACE INTO foo VALUES (1)")
                |    protected abstract suspend fun put()
                |
                |    @Query("WITH a AS (SELECT 1) DELETE FROM foo")
                |    protected abstract suspend fun prune()
                |
                |    @Query(
                |        $RAW
                |            -- limpa
                |            UPDATE foo SET a = replace(a, 1, 2)
                |        $RAW,
                |    )
                |    protected abstract suspend fun reset()
                |}
                """.trimMargin(),
            )
            plant(
                dir,
                "main",
                "foo/infra/dataSources/FooWriteDataSource",
                """
                |@Dao
                |abstract class FooWriteDataSource {
                |    suspend fun delete(id: Long) { }
                |}
                """.trimMargin(),
            )
            plant(
                dir,
                "main",
                "core/infra/dataSources/database/daos/LegacyDao",
                """
                |@Dao
                |interface LegacyDao {
                |    @Query("SELECT 1")
                |    fun getAll(): List<LegacyOrm>
                |}
                """.trimMargin(),
            )
            plant(dir, "main", "foo/infra/api/Baz", "import io.ktor.http.Url")

            val result = DataSourceRule.violations(scopeOf(dir))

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

    private companion object {
        const val RAW = "\"\"\""
    }

    private fun violation(file: String, reason: String) =
        "$file.kt: $reason"
}
