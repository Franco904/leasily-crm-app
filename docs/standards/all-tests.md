# Testes, todos os níveis — complemento do projeto

Complementa a diretriz base `tests` (seção "Todos os níveis") com o que é de Android/Kotlin/MockK e
deste projeto.

## Escopo

Aplica-se a todos os níveis de teste neste projeto: unitário (`app/src/test/`,
`architecture/src/test/` e `codeLayout/src/test/`), instrumentado (`app/src/androidTest/`) e
ViewModel.

---

## 1. Nomenclatura e Idioma

- A descrição deve ser em **português**. Os demais nomes (helpers, fixtures, variáveis, parâmetros,
  constantes) seguem o [Idioma do `naming`](naming.md#idioma).
- `test/` (JUnit 5): a descrição vai em backtick string.
- `androidTest/` (JUnit 4): a descrição deve ser camelCase `deve<Resultado>Quando<Condição>`, sem
  backtick, e o `Quando` é obrigatório. O backtick com espaço gera nome sintético com espaço, que o D8
  rejeita no `minSdk` 29 (DEX < versão 040), mesmo no teste de Compose.
- Mock deve terminar em `Mock` (`estadiaRepositoryMock`), builder de fake deve ser
  `createFake<Termo>()` e `result` é o nome da saída do SUT.

---

## 2. Organização Interna das Declarações

- O arquivo de teste deve declarar uma só classe de teste, com o nome dele (`<Produção>Test`), no
  mesmo pacote do arquivo de produção que ele testa.
- O agrupamento por método público deve usar `@Nested` (JUnit 5) ou comentário de bloco (JUnit 4).
- `@BeforeAll`, `@AfterAll`, `@BeforeClass`, `@AfterClass`, `@ClassRule` e `@TestInstance` não devem
  existir. O mock deve ser `val` inicializado na declaração (`mockk(relaxUnitFun = true)`), nunca
  `lateinit var` nem `var` atribuído no `setUp`.
- O `sut` deve ser declarado já construído (`private val sut = …`). Ele só deve ser
  `private lateinit var` montado no `@BeforeEach` (`@Before` no instrumentado) quando a construção
  depende de algo preparado depois: constante declarada abaixo, stub que o construtor consome ou
  contexto criado depois da classe (o banco do `IntegrationTest`). O `setUp` guarda os stubs comuns.
- O helper `create…Sut…` sem parâmetro não deve existir: o `createSut(…)` recebe o que varia.
- O teste de `…/presentation/viewModels/FooViewModel.kt` deve ser `FooViewModelTest.kt` no mesmo
  pacote. Os testes de arquitetura (`:architecture`) não têm SUT em `main` e ficam fora disso.

## 2.1 Valores de entrada

O valor com semântica deve vir da instância global `faker` de `testUtils/Faker.kt`, e o ID numérico
de `faker.random.nextInt(bound = 9999)`. Os builders ficam em `testUtils/fakes/`. A fonte de
aleatoriedade (`kotlin.random`, `java.util.Random`, `ThreadLocalRandom`, `SecureRandom`,
`SplittableRandom`, `Math.random`, `Uuid.random`, `randomUUID`) só deve existir em `testUtils/`.

## 2.2 Framework

- `test/` deve usar só JUnit 5, e `androidTest/` só JUnit 4.
- **Teste ligado:** o fonte de teste não deve suprimir aviso (`@Suppress`, `@SuppressWarnings`,
  `@SuppressLint`) nem desligar ou pular teste (`@Ignore`, `@Disabled*`, `@Enabled*`, `@SdkSuppress`,
  `@RequiresDevice`, `Assume`, `Assumptions`).
- **Asserções:** só `kluent`.
- **Flow:** a leitura pontual (`.value`, `first()` e operadores que o próprio teste aguarda) vale, e a
  sequência de emissões deve usar Turbine (`test { awaitItem() }`). Coletor lançado (`collect`,
  `launchIn` e afins), `LiveData` e `CompletableFuture` não devem existir. `uiEvents` só se lê por
  `uiEvents.test { }`.
- **Dispatcher:** quem troca o dispatcher (`setMain`, `resetMain`, `StandardTestDispatcher`,
  `MainDispatcherExtension`) deve viver só em `testUtils/`.

---

## 3. Bons e Maus Testes

- `atLeast`, `atMost`, `verifyOrder`, `verifySequence` e os `coVerify*` equivalentes não devem
  existir: o teste deve usar `exactly = N` ou verificar o estado observável.
- Reflection não deve existir (`java.lang.reflect`, `kotlin.reflect.full`/`jvm`, `getDeclared*`,
  `setAccessible`).

---

## 4. Quando Usar Mock

Fronteiras do sistema neste projeto:

- Back-end Ktor (sincronização) e Firebase.
- Banco SQLite (DAOs Room), quando o comportamento não depende de persistência real (teste unitário
  JVM).
- Android `Context`, DataStore, Keystore e sistema de arquivos.

A apresentação mocka UseCases e Repositories/DataSources, que são fronteira para quem os consome.

- Todo `mockk` deve escrever o tipo (`mockk<T>()` ou na propriedade). Tipo externo ao projeto e tipo
  função ficam livres.
- `mockkStatic`, `mockkObject` e `mockkConstructor` não devem ser usados: instrumentam o bytecode e
  degradam a suíte inteira. A chamada estática de plataforma deve ir para a borda (`Uri` só no
  Composable e no DataSource de arquivo, `presentation-layer`) ou ser substituída por injeção (o backend do
  `ExceptionLogger` cai em no-op quando o Koin não sobe, `infra-layer`).
