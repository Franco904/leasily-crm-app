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

- O grupo é uma classe `@Nested` `<NomeDoMetodo>Tests` com `@DisplayName("nomeDoMetodo")`. O nome
  deve ser só o da função, sem receptor nem texto extra (`toBottomSheetData`, não
  `BaseError.toBottomSheetData`). Ele deve nomear uma função pública de qualquer ponto do arquivo do
  SUT (top-level, classe, `companion`, classe aninhada) ou, se o SUT só expõe propriedades, uma
  propriedade pública.
- Cada nome deve ter um único grupo: sobrecargas e mesmo nome em classes distintas do arquivo devem
  compartilhá-lo.
- Override também conta, inclusive o de método `protected`. Propriedade não exige grupo.
- Todo `@Test` deve ficar num desses grupos, e um grupo não deve aninhar outro grupo de teste. Os
  testes de arquitetura (módulo `:architecture`) não têm SUT em `main` e ficam fora desta seção.

```kotlin
@Nested
@DisplayName("invoke")
inner class InvokeTests {
    @Test
    fun `Deve registrar check-in quando Estadia está aguardando check-in`() = runTest { ... }
}
```

---

## 2. Fronteiras lógicas

- O teste de **domínio** não deve importar `android`, `androidx`, `mockk`, `infra`, `application`
  nem `presentation`.
- O teste de **infraestrutura** (Repository, DataSource) não deve importar `androidx.room` nem
  `AppDatabase`, nem ter uma classe `@Dao` como SUT: DAO que toca SQLite e código abrangido por
  transação são cobertos por testes instrumentados ([0004-integration-tests.md](0004-integration-tests.md)).

---

## 3. Erros como contrato

Erros **não são exceções**: voltam como `AppResult.Error` com um `ApplicationError`, um
`DomainError` ou `ValidationErrors` (lista de `DomainError` da factory do agregado).

```kotlin
val result = sut(command)
result shouldBeEqualTo AppResult.Error(DomainError.StayPeriod.Overbooking)
```

---

## 4. CQRS — leitura × escrita

- **Leitura:** o `ReadDataSource` recebe os parâmetros; a projeção é mapeada.
- **Escrita:** `coVerify { estadiaRepositoryMock.save(...) }`.

---

## 5. Framework e Mocks

- **JUnit 5** + **MockK**; asserções: ver [0002](0002-all-tests.md) §2.2.
- Criar mocks: `mockk(relaxUnitFun = true)`. Ele dispensa o stub de função que devolve `Unit`; o
  resto o teste declara. `relaxed = true` não existe aqui: devolve valores padrão e enfraquece o
  teste. Lambda `suspend () -> Unit` não devolve `Unit` (é `Any?`), então leva
  `coEvery { … } just runs`. MockK mocka classe concreta — não crie interface só para testar.
- Coroutines: `runTest { }` para suspending functions (`runBlocking` não existe em `test/`).
- Interface Android (`androidx.activity`, `compose`, `fragment`, `navigation`) não se importa em
  `test/`: pertence ao `androidTest/`.
- ViewModel: ver [0005-presentation-tests.md](0005-presentation-tests.md).
