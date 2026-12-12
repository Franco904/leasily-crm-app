# Testes, todos os níveis — complemento do projeto

Complementa a diretriz base `tests` (seção "Todos os níveis") com o que é de Android/Kotlin/MockK e
deste projeto.

## Escopo

Aplica-se a todos os níveis de teste neste projeto: unitário (`app/src/test/`,
`architecture/src/test/` e `codeLayout/src/test/`), instrumentado (`app/src/androidTest/`) e
ViewModel.

---

## 1. Nomenclatura e Idioma

- Descrições de teste em **português**. Demais nomes (helpers, fixtures, variáveis, parâmetros,
  constantes) seguem o [Idioma da 0013](0013-naming.md#idioma).
- `test/` (JUnit 5): backtick string `` `Deve salvar Estadia quando dados são válidos` ``.
- `androidTest/` (JUnit 4): camelCase `deve<Resultado>Quando<Condição>`, sem backtick
  (`deveSalvarEstadiaQuandoDadosValidos`); `Quando` é obrigatório, como no template de `test/`.
  **Exceção obrigatória**: o formato com espaço em backtick gera nome de método/classe sintética
  com espaço, rejeitado pelo D8 no `minSdk` 29 do projeto (DEX < versão 040). Não usar backtick
  com espaço em `app/src/androidTest/` mesmo que o teste envolva Compose.

| Errado                                    | Correto                                                                      |
|-------------------------------------------|------------------------------------------------------------------------------|
| `` `Deve retornar status = FINALIZADO` `` | `` `Deve registrar status como 'Finalizado' quando a Estadia é encerrada` `` |
| `` `Deve emitir Loading state` ``         | `` `Deve exibir carregamento enquanto busca o histórico de Estadias` ``      |
| `` `Deve chamar estadiaDao.upsert` ``     | `` `Deve persistir Estadia quando dados são válidos` ``                      |
| `` `Deve retornar OverbookingDetected` `` | `` `Deve rejeitar Estadia quando o período conflita com outra ocupação` ``   |

- Mocks terminam em `Mock` (`estadiaRepositoryMock`); builders de fake são `createFake<Termo>()`
  (`createFakeImovel()`). `result` é o nome canônico da saída do SUT.

---

## 2. Organização Interna das Declarações

- O agrupamento por método público usa `@Nested` (JUnit 5 — unit/ViewModel) ou comentário de bloco
  (JUnit 4 — androidTest).
- `@BeforeAll`, `@AfterAll`, `@BeforeClass`, `@AfterClass`, `@ClassRule` e `@TestInstance` não
  existem aqui (cada teste roda numa instância nova: JUnit 5 por método, JUnit 4 sempre). O mock é
  `val` inicializado na declaração (`private val xMock: X = mockk(relaxUnitFun = true)`), nunca
  `lateinit var` ou `var` atribuído no `setUp`.
- **Construção do SUT**: por padrão, o `sut` deve ser declarado já construído
  (`private val sut = …`), sem repetir a montagem em cada teste. Ele só deve ser
  `private lateinit var` montado no `@BeforeEach` (`@Before` no instrumentado) quando a construção
  depende de algo preparado depois: constante declarada abaixo dele, stub que o construtor consome ou
  contexto criado depois da classe (ex.: o banco do `IntegrationTest`). No `setUp` ficam os stubs
  comuns. Helper `create…Sut…` sem parâmetro (nome com `create` seguido de `Sut`) não existe: o
  `createSut(…)` recebe o que varia.
- O teste de `.../presentation/viewModels/FooViewModel.kt` é `FooViewModelTest.kt` no mesmo pacote.
  Os testes de arquitetura (módulo `:architecture`) não têm SUT em `main` e ficam fora desse
  espelhamento.

## 2.1 Valores de entrada

Use a instância global `faker` de `testUtils/Faker.kt` para valores com semântica (nomes, UUIDs,
endereços) e `faker.random.nextInt(bound = 9999)` para IDs numéricos. Os builders ficam em
`testUtils/fakes/` (`createFakeEstadia()`). A fonte de aleatoriedade (`kotlin.random`,
`java.util.Random`, `ThreadLocalRandom`, `SecureRandom`, `SplittableRandom`, `Math.random`,
`Uuid.random`, `randomUUID`) só existe em `testUtils/`.

## 2.2 Framework

- Cada nível tem um JUnit: `test/` só JUnit 5, `androidTest/` só JUnit 4.
- **Teste ligado:** o fonte de teste não deve suprimir aviso (`@Suppress`, `@SuppressWarnings`,
  `@SuppressLint`) nem desligar ou pular teste (`@Ignore`, `@Disabled*`, `@Enabled*`,
  `@SdkSuppress`, `@RequiresDevice`, `Assume` e `Assumptions`).
- **Asserções:** só `kluent`.
- **Flow:** leitura pontual vale (`.value`, `first()` e demais operadores que o próprio teste
  aguarda); para acompanhar emissões, use Turbine (`test { awaitItem() }`). Coletor lançado
  (`collect`, `launchIn` e afins), `LiveData` e `CompletableFuture` não existem: fogem do controle
  do teste. `uiEvents` só se lê por `uiEvents.test { }`.
- **Dispatcher:** quem troca o dispatcher (`setMain`, `resetMain`, `StandardTestDispatcher`,
  `MainDispatcherExtension`) vive só em `testUtils/`.

---

## 3. Bons e Maus Testes

- `atLeast`, `atMost`, `verifyOrder` e `verifySequence` (e os `coVerify*`) não existem aqui; use
  `exactly = N` ou verifique o estado observável.
- Reflection não existe (`java.lang.reflect`, `kotlin.reflect.full`/`jvm`, `getDeclared*`,
  `setAccessible`).
- Contornar a interface: o teste de `insert` verifica por `findById`, não por
  `db.query("SELECT * FROM estadia", null)`.

---

## 4. Quando Usar Mock

Fronteiras do sistema neste projeto:

- Back-end Ktor (sincronização) e Firebase.
- Banco SQLite (DAOs Room), quando o comportamento não depende de persistência real (testes
  unitários JVM).
- Android `Context`, DataStore, Keystore, sistema de arquivos.

**Fronteiras de camada:** UseCases e Repositories/DataSources são fronteiras do ponto de vista de
quem os consome: a camada de apresentação mocka os colaboradores.

**Todo `mockk` escreve o tipo** (`mockk<T>()` ou na propriedade). Tipo externo ao projeto e tipo
função ficam livres.

**`mockkStatic`, `mockkObject` e `mockkConstructor` não devem ser adotados**: instrumentam o
bytecode da classe e degradam o desempenho da suíte inteira. Quando o SUT chama uma API estática de
plataforma fora da fronteira, mova a chamada para a borda (ex.: `Uri` só no Composable e no
DataSource de arquivo, `0006`) ou resolva por uma dependência que a JVM substitui (ex.: o backend
do `ExceptionLogger` cai em no-op quando o Koin não sobe, `0009`).
