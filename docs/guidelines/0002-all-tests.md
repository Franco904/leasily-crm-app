# Padrões Comuns de Teste — Android/Kotlin/MockK

## Escopo

Aplica-se a todos os níveis de teste neste projeto: unitário (`app/src/test/`,
`architecture/src/test/` e `codeLayout/src/test/`), instrumentado (`app/src/androidTest/`) e
ViewModel.

---

## 1. Nomenclatura e Idioma

- Descrições de teste em **português**, respeitando a linguagem do negócio.
- Demais nomes (helpers, fixtures, variáveis, parâmetros, constantes) seguem o
  [Idioma da 0013](0013-naming.md#idioma).
- `test/` (JUnit 5): backtick string `` `Deve salvar Estadia quando dados são válidos` ``, no
  template `"Deve [resultado] quando [ação], dado que [contexto opcional]"`.
- `androidTest/` (JUnit 4): camelCase `deve<Resultado>Quando<Condição>`, sem backtick
  (`deveSalvarEstadiaQuandoDadosValidos`); `Quando` é obrigatório, como no template de `test/`.
  **Exceção obrigatória**: o formato com espaço em backtick gera nome de método/classe sintética
  com espaço, rejeitado pelo D8 no `minSdk` 29 do projeto (DEX < versão 040). Não usar backtick
  com espaço em `app/src/androidTest/` mesmo que o teste envolva Compose.
- Basear-se em CAs da especificação quando fornecidos.
- **Proibido mencionar nomes de tipos ou valores de implementação nas descrições** — não citar enums
  internos, estados internos ou nomes de classes de implementação. Use o termo de negócio.

| Errado                                           | Correto                                                                      |
|--------------------------------------------------|------------------------------------------------------------------------------|
| `` `Deve retornar status = FINALIZADO` ``        | `` `Deve registrar status como 'Finalizado' quando a Estadia é encerrada` `` |
| `` `Deve emitir Loading state` ``                | `` `Deve exibir carregamento enquanto busca o histórico de Estadias` ``      |
| `` `Deve chamar estadiaDao.upsert` ``            | `` `Deve persistir Estadia quando dados são válidos` ``                      |
| `` `Deve retornar OverbookingDetected` ``        | `` `Deve rejeitar Estadia quando o período conflita com outra ocupação` ``   |

- Mocks terminam em `Mock` (`estadiaRepositoryMock`); builders de fake são `createFake<Termo>()`
  (`createFakeImovel()`). `result` é o nome canônico da saída do SUT.

---

## 2. Organização Interna das Declarações

Seguir esta ordem obrigatória nas declarações:

1. Variáveis de dependências mockadas (sufixo `Mock`, ex: `writeEstadiaUseCaseMock`)
2. Variável do SUT (`sut`, local ou propriedade)
3. Constantes e atributos de configuração
4. `@BeforeEach setUp()` / `@Before setUp()` e equivalente teardown (se necessários)
5. Métodos de teste agrupados por método público testado
6. Métodos auxiliares privados (reuso de lógica de montagem)

O mecanismo de agrupamento varia: `@Nested` (JUnit 5 — unit/ViewModel) ou comentário de bloco
(JUnit 4 — androidTest).
Helpers ficam por último: quem abre o arquivo lê primeiro o contrato testado.

- **Cada teste roda numa instância nova da classe** (JUnit 5 por método, JUnit 4 sempre): mocks e
  SUT nascem novos a cada teste, sem estado compartilhado entre eles. Por isso `@BeforeAll`,
  `@AfterAll`, `@BeforeClass`, `@AfterClass`, `@ClassRule` e `@TestInstance` não existem aqui, e o
  mock é `val` inicializado na declaração (`private val xMock: X = mockk(relaxUnitFun = true)`),
  nunca `lateinit var` ou `var` atribuído no `setUp`.
- **Construção do SUT**: por padrão, o `sut` deve ser declarado já construído
  (`private val sut = …`), sem repetir a montagem em cada teste: cada teste roda numa instância
  nova. Ele só deve ser `private lateinit var` montado no `@BeforeEach` (`@Before` no
  instrumentado) quando a construção depende de algo preparado depois: constante declarada abaixo
  dele, stub que o construtor consome ou contexto criado depois da classe (ex.: o banco do
  `IntegrationTest`). No `setUp` ficam os stubs comuns. Quando a montagem varia entre os testes,
  um `createSut(…)` deve receber o que varia: helper `create…Sut…` sem parâmetro (nome com
  `create` seguido de `Sut`) não existe.
- Uma classe de teste por arquivo, nomeada como o arquivo de produção sufixado com `Test`
  (ex: `PeriodoOcupadoRegistrationViewModelTest.kt`), no **mesmo pacote** dele: o teste de
  `.../presentation/viewModels/FooViewModel.kt` mora em `.../presentation/viewModels/`.
  Os testes de arquitetura (módulo `:architecture`) não têm SUT em `main` e ficam fora desse
  espelhamento.

## 2.1 Valores de entrada

Sempre que possível, use valores aleatórios para evitar acoplamento a valores fixos: instância
global `faker` de `testUtils/Faker.kt` para valores com semântica (nomes, UUIDs, endereços) e
`faker.random.nextInt(bound = 9999)` para IDs numéricos. Consulte `testUtils/fakes/` antes de criar
builders (`createFakeEstadia()`); crie um novo lá quando a montagem for reutilizada em mais de um
teste. A fonte de aleatoriedade (`kotlin.random`, `java.util.Random`, `ThreadLocalRandom`,
`SecureRandom`, `SplittableRandom`, `Math.random`, `Uuid.random`, `randomUUID`) só existe em
`testUtils/`.

## 2.2 Framework

- Cada nível tem um JUnit: `test/` só JUnit 5, `androidTest/` só JUnit 4.
- **Teste ligado:** o fonte de teste não deve suprimir aviso (`@Suppress`, `@SuppressWarnings`,
  `@SuppressLint`) nem desligar ou pular teste (`@Ignore`, `@Disabled*`, `@Enabled*`,
  `@SdkSuppress`, `@RequiresDevice`, `Assume` e `Assumptions`). O teste que falha deve ser
  corrigido ou removido.
- **Asserções:** só `kluent`.
- **Flow:** leitura pontual vale (`.value`, `first()` e demais operadores que o próprio teste
  aguarda); para acompanhar emissões, use Turbine (`test { awaitItem() }`). Coletor lançado
  (`collect`, `launchIn` e afins), `LiveData` e `CompletableFuture` não existem: fogem do controle
  do teste. `uiEvents` só se lê por `uiEvents.test { }`.
- **Dispatcher:** quem troca o dispatcher (`setMain`, `resetMain`, `StandardTestDispatcher`,
  `MainDispatcherExtension`) vive só em `testUtils/`.

---

## 3. Bons e Maus Testes

**Princípio:** testes verificam comportamento através de interfaces públicas, não detalhes de
implementação. O código pode mudar completamente; os testes não deveriam.

### Bons testes

- Testam comportamento que usuários/chamadores se importam
- Usam apenas a API pública do SUT
- Sobrevivem a refatorações internas
- Descrevem *o quê* o sistema faz, não *como* faz

```kotlin
// BOM: Testa comportamento observável
@Test
fun `Deve persistir Estadia quando dados são válidos`() = runTest {
    val estadia = createFakeEstadia()
    coEvery { writeEstadiaUseCaseMock.execute(any()) } returns AppResult.Success(Unit)

    sut.saveEstadia(estadia)

    coVerify { writeEstadiaUseCaseMock.execute(estadia) }
}
```

### Maus testes

Sinais de alerta:
- Mockando colaboradores internos da mesma camada
- Testando métodos privados
- Verificando contagem/ordem de chamadas sem valor de negócio: `atLeast`, `atMost`, `verifyOrder`
  e `verifySequence` (e os `coVerify*`) não existem aqui; use `exactly = N` ou verifique o estado
  observável
- Não use Reflection (`java.lang.reflect`, `kotlin.reflect.full`/`jvm`, `getDeclared*`,
  `setAccessible`):
  teste pela interface pública
- Teste quebra ao refatorar sem o comportamento ter mudado
- Nome do teste descreve *como* em vez de *o quê*

```kotlin
// RUIM: Testa detalhes de implementação
@Test
fun `Deve chamar estadiaDao.upsert quando saveEstadia`() = runTest {
    val mockDao = mockk<EstadiaDao>()
    sut.saveEstadia(estadia)
    coVerify { mockDao.upsert(any()) }  // acoplado à impl interna
}

// RUIM: Contorna a interface para verificar estado
@Test
fun `Deve salvar no banco de dados`() = runTest {
    sut.insert(estadia)
    val cursor = db.query("SELECT * FROM estadia", null)
    cursor.shouldNotBeNull()
}

// BOM: Verifica através da interface do DAO
@Test
fun `Deve tornar Estadia recuperável após inserção`() = runTest {
    sut.insert(estadia)
    val result = sut.findById(estadia.id)
    result?.id shouldBeEqualTo estadia.id
}
```

---

## 4. Quando Usar Mock

Use mock apenas em **fronteiras do sistema**, como:

- Back-end Ktor (sincronização) e Firebase — comunicação com serviços externos
- Banco SQLite (DAOs Room) — quando o comportamento não depende de persistência real (testes
  unitários JVM)
- Android `Context`, DataStore, Keystore, sistema de arquivos

**Fronteiras de camada:** UseCases e Repositories/DataSources são fronteiras do sistema do ponto
de vista de quem os consome — a camada de apresentação não controla a infraestrutura; portanto,
mocke os colaboradores.

**O tipo mockado é parâmetro do construtor do SUT** (ou de função de topo do arquivo testado), e
todo `mockk` escreve o tipo (`mockk<T>()` ou na propriedade). Tipo externo ao projeto e tipo
função ficam livres.

Não use mock em:

- Classes e colaboradores internos da mesma camada
- Qualquer coisa que você controla integralmente dentro do mesmo módulo

**`mockkStatic`, `mockkObject` e `mockkConstructor` não devem ser adotados**: instrumentam o
bytecode da classe e degradam o desempenho da suíte inteira. Se o teste precisa deles, o SUT chama
uma API estática de plataforma fora da fronteira — mova a chamada para a borda (ex.: `Uri` só no
Composable e no DataSource de arquivo, `0006`) ou resolva por uma dependência que a JVM
substitui (ex.: o backend do `ExceptionLogger` cai em no-op quando o Koin não sobe, `0009`).

---

## 5. Projetando para Mockabilidade

Nas fronteiras do sistema, projete interfaces fáceis de mockar:

**Use injeção de dependência** — passe dependências externas em vez de criá-las internamente:

```kotlin
// Testável
class PeriodoOcupadoRegistrationViewModel(
    private val writeEstadiaUseCase: WriteEstadiaUseCase
) : ViewModel()

// Difícil de mockar
class PeriodoOcupadoRegistrationViewModel : ViewModel() {
    private val writeEstadiaUseCase = WriteEstadiaUseCase(/* ... */)
}
```

**Prefira interfaces específicas por operação** em vez de uma interface genérica — cada método é
mockável independentemente:

```kotlin
// BOM: Cada operação é mockável independentemente
interface EstadiaRepository {
    suspend fun findById(id: String): Estadia?
    suspend fun save(estadia: Estadia)
    suspend fun delete(id: String)
}

// RUIM: Mockar requer lógica condicional dentro do mock
interface GenericRepository {
    fun execute(operation: String, params: Map<String, Any>): Any?
}
```
