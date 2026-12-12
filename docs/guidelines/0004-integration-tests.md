# Testes de integração — complemento do projeto

Complementa a diretriz base `tests` (seção "Integração") com o que é de Android instrumentado e
deste projeto.

## Escopo

Testes em `app/src/androidTest/` — executam em device físico ou emulador com contexto Android real.
Cobrem componentes que dependem do sistema operacional: DAOs Room, transações, DataStore, Keystore.

Padrões comuns a todos os níveis: ver [0002-all-tests.md](0002-all-tests.md).

---

## 1. Quando usar testes instrumentados

Use `androidTest/` somente quando o SUT usa `Context`, `ApplicationProvider` ou recursos Android
nativos, ou acessa banco SQLite real (DAO) e o comportamento depende da persistência efetiva.

---

## 2. Framework

- **JUnit 4** (`org.junit.Before`, `org.junit.Test`) e `kluent`: ver
  [0002](0002-all-tests.md) §2.2.
- **Context:** só `ApplicationProvider.getApplicationContext<Context>()`
  (`InstrumentationRegistry`, `getInstrumentation` e `targetContext` não existem aqui).
- **Coroutines:** só `runBlocking(Dispatchers.Default)` para suspending calls (sem `runTest`).
- **Faker e builders:** `testUtils/` de `app/src/androidTest/java/com/fstengineering/leasilycrm/`.

**Todo teste estende `IntegrationTest`**, que sobe o Koin com um banco Room in-memory novo e um
`AppDateTimeProvider` fake a cada caso e fecha o banco no `@After`. `inMemoryDatabaseBuilder`,
`databaseBuilder` e `.close()` (de qualquer objeto) só existem em `IntegrationTest.kt`.

```kotlin
class EstadiaReadDataSourceTest : IntegrationTest() {
    private lateinit var sut: EstadiaReadDataSource

    @Before
    fun setUp() {
        sut = db.estadiaReadDataSource()
    }

    @Test
    fun deveListarEstadiasDoImovelQuandoHaEstadiasDeOutroImovel(): Unit =
        runBlocking(Dispatchers.Default) { ... }
}
```

---

## 3. Setup e validação (caixa cinza)

Use a API do próprio Room (DAO) para configurar o cenário (arrange). Para validar o efeito, use o
método de consulta do próprio SUT (ver [0002-all-tests.md](0002-all-tests.md) §3).

**SQL cru é só para o arrange.** `execSQL` (DDL e DML, como `CREATE TRIGGER` para forçar uma falha)
devolve `Unit` e não observa nada. Leitura crua não existe: `rawQuery`, `query(` (nome vetado para
qualquer função chamada aqui), `simpleQueryFor*` e literal que começa com `SELECT`/`PRAGMA`. O efeito
de uma escrita se observa pelo método de consulta de um DataSource de leitura.

```kotlin
@Test
fun deveTornarEstadiaRecuperavelAposInsercao(): Unit = runBlocking(Dispatchers.Default) {
    // Arrange
    db.imovelDao().insertOrUpdate(imovel)

    // Act
    val id = sut.insertOrUpdate(estadia)

    // Assert: validar estado resultante através do próprio SUT
    sut.getById(id).shouldNotBeNull()
}
```

### 3.1 Ordem de resultados

Acesso posicional (`[0]`, `.get(0)`, `.elementAt`, `first()`, `last()` e seus `OrNull`) não existe.
`.first()` só deve ser aplicado direto a `watch*(...)`, onde lê o primeiro valor do Flow: um helper
recebe o valor já lido. Sem `ORDER BY`, compare via `Set` ou matcher sem ordem:

```kotlin
result.map { it.imovelId to it.checkIn }.toSet() shouldBeEqualTo setOf(expected1, expected2)
```

---

## 4. Execução

```bash
./gradlew :app:connectedDevDebugAndroidTest   # requer device ou emulador conectado
```

Testes instrumentados são lentos: o CI os executa na pipeline de integração.
