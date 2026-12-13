# Testes unitários — complemento do projeto

Complementa a diretriz base `tests` (seção "Unitário") com o que é de Android/Kotlin e deste
projeto.

## Escopo

Testes em `app/src/test/`, `architecture/src/test/` e `codeLayout/src/test/` — executam na JVM, sem
device. Cobrem a lógica de negócio das menores unidades: UseCases, ViewModels, utilitários,
agregados e Value Objects.

Padrões comuns a todos os níveis: ver [0002-all-tests.md](0002-all-tests.md).

---

## 1. Estrutura de Groups e Casos de Teste

- O grupo deve ser uma classe `@Nested` `<NomeDoMetodo>Tests` com `@DisplayName("nomeDoMetodo")`. O
  nome deve ser só o da função, sem receptor nem texto extra (`toBottomSheetData`, não
  `BaseError.toBottomSheetData`). Ele deve nomear uma função pública de qualquer ponto do arquivo do
  SUT (top-level, classe, `companion`, classe aninhada) ou, se o SUT só expõe propriedades, uma
  propriedade pública.
- Cada nome deve ter um único grupo: sobrecargas e mesmo nome em classes distintas do arquivo devem
  compartilhá-lo.
- Override também conta, inclusive o de método `protected`. Propriedade não exige grupo.
- Todo `@Test` deve ficar num desses grupos, e um grupo não deve aninhar outro grupo de teste. Os
  testes de arquitetura (`:architecture`) não têm SUT em `main` e ficam fora desta seção.

---

## 2. Fronteiras lógicas

- O teste de **domínio** não deve importar `android`, `androidx`, `mockk`, `infra`, `application`
  nem `presentation`.
- O teste de **infraestrutura** (Repository, DataSource) não deve importar `androidx.room` nem
  `AppDatabase`, nem ter uma classe `@Dao` como SUT. O DAO que toca SQLite e o código abrangido por
  transação são cobertos pelo teste instrumentado ([0004-integration-tests.md](0004-integration-tests.md)).

---

## 3. Erros como contrato

Erro não é exceção: ele volta como `AppResult.Error` com `ApplicationError`, `DomainError` ou
`ValidationErrors` (lista de `DomainError` da factory do agregado). O teste do caminho de falha deve
comparar o `AppResult.Error` inteiro.

---

## 4. Framework e Mocks

- **JUnit 5** + **MockK**; asserções: ver [0002](0002-all-tests.md) §2.2.
- O mock deve ser criado com `mockk(relaxUnitFun = true)`, que dispensa o stub de função que devolve
  `Unit`. `relaxed = true` não deve ser usado: devolve valores padrão e enfraquece o teste. A lambda
  `suspend () -> Unit` devolve `Any?`, então leva `coEvery { … } just runs`.
- O teste deve mockar a classe concreta, sem criar interface só para testar.
- Suspending function deve rodar em `runTest { }`, e `runBlocking` não deve existir em `test/`.
- Interface Android (`androidx.activity`, `compose`, `fragment`, `navigation`) não deve ser importada
  em `test/`: pertence ao `androidTest/`.
- ViewModel: ver [0005-presentation-tests.md](0005-presentation-tests.md).
