# Testes de integração — complemento do projeto

Complementa a diretriz base `tests` (seção "Integração") com o que é de Android instrumentado e
deste projeto.

## Escopo

Testes em `app/src/androidTest/` — executam em device físico ou emulador com contexto Android real.
Cobrem componentes que dependem do sistema operacional: DAOs Room, transações, DataStore, Keystore.

Padrões comuns a todos os níveis: ver [0002-all-tests.md](0002-all-tests.md).

---

## 1. Quando usar teste instrumentado

O `androidTest/` só deve ser usado quando o SUT usa `Context`, `ApplicationProvider` ou recurso
Android nativo, ou acessa SQLite real (DAO) e o comportamento depende da persistência efetiva.

---

## 2. Framework

- **JUnit 4** (`org.junit.Before`, `org.junit.Test`) e `kluent`: ver [0002](0002-all-tests.md) §2.2.
- **Context:** só `ApplicationProvider.getApplicationContext<Context>()`. `InstrumentationRegistry`,
  `getInstrumentation` e `targetContext` não devem existir.
- **Coroutines:** só `runBlocking(Dispatchers.Default)` para suspending call, sem `runTest`.
- **Faker e builders:** `testUtils/` de `app/src/androidTest/java/com/fstengineering/leasilycrm/`.
- **Base:** todo teste deve estender `IntegrationTest`, que sobe o Koin com um banco Room in-memory
  novo e um `AppDateTimeProvider` fake a cada caso e fecha o banco no `@After`.
  `inMemoryDatabaseBuilder`, `databaseBuilder` e `.close()` (de qualquer objeto) só devem existir em
  `IntegrationTest.kt`.

---

## 3. Setup e validação (caixa cinza)

O cenário (arrange) deve ser montado pelo DAO do Room, e o efeito (assert) lido pelo método de
consulta do próprio SUT.

- **SQL cru é só para o arrange.** `execSQL` (DDL e DML, como `CREATE TRIGGER` para forçar uma
  falha) devolve `Unit` e não observa nada. A leitura crua não deve existir: `rawQuery`, `query(`
  (nome vetado para qualquer função chamada aqui), `simpleQueryFor*` e literal que começa com
  `SELECT`/`PRAGMA`. O efeito de uma escrita se observa pela consulta de um DataSource de leitura.
- O acesso posicional (`[0]`, `.get(0)`, `.elementAt`, `first()`, `last()` e seus `OrNull`) não deve
  existir. `.first()` só vale direto em `watch*(...)`, onde lê o primeiro valor do Flow: o helper
  recebe o valor já lido. Sem `ORDER BY`, a comparação deve ser por `Set` ou matcher sem ordem.

---

## 4. Execução

`./gradlew :app:connectedDevDebugAndroidTest` requer device ou emulador conectado. O teste
instrumentado é lento e o CI não o executa.
