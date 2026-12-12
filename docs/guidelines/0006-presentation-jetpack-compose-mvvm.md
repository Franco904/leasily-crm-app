# Camada `presentation/` — Jetpack Compose + MVVM

Convenções para a camada `presentation/`: telas novas em Compose seguindo MVVM. A regra que o teste de
arquitetura cobra (`architecture/…/r0006PresentationGuideline`) aparece em uma linha, porque a
mensagem da falha traz a correção. Do restante, o texto dá o porquê.

## Posição da camada

- `presentation/` **depende de** `application/` e, quando a operação dispensa UseCase, de
  `infra/dataSources` direto (ver `0007-application-use-cases.md`): `ReadDataSource` no read-side sem
  regra de negócio; `WriteDataSource` no write-side sem leitura prévia, sem coordenação entre
  agregados e sem transação orquestrada.
- Toca em `domain/` para validação parcial de campo (perda de foco, edição de form field, formulário
  em etapas) e, no write-side sem UseCase, para construir o agregado pela factory
  (`Agregado.parse`) a partir do `UiState`.
- Usa `infra/` direto, inclusive `infra.adapters`: UseCase, Application Service ou Repository só
  entram quando reduzem complexidade, nunca como proxy fixo. `infra.api` (a tela lê e grava no
  aparelho) e os tipos `*Orm` e `*Projection` ficam em `infra/`.
- O ViewModel expõe estado por `StateFlow` e o Composable o observa; o código novo segue MVVM.
- Os componentes vêm de `androidx.compose.material3` ou de componentes compartilhados do app
  construídos sobre ele.
- O model de apresentação que vai ao `SavedStateHandle` é `Parcelable` via `@Parcelize` (ADR-0002).

## ViewModel

- **Base e contrato:** toda tela estende `ViewModel` direto (nunca `AndroidViewModel`) e não é
  `abstract`, `open` nem `sealed`: o que 2+ telas compartilham vai para uma classe própria.
- **Pacotes:** `presentation/models` só declara `UiState` e `enum class`. A estratégia de apresentação
  (`*DataPropertiesStrategy`) vive em `presentation/utils`; o `UiEvent` fica aninhado no ViewModel. No
  módulo sem camadas (`settings`), os pacotes `models` e `mappers` do módulo valem como os de
  `presentation/`. `internal` não existe: o app é um módulo Gradle só.
- **Estado:** `MutableStateFlow` privado + `StateFlow` público (`.asStateFlow()`), com o tipo
  `StateFlow<T>` declarado. O `UiState` é uma `sealed interface` com `Loading` como estado inicial e
  `Loaded` como final, e a atualização é por `.update { }`. Quando o `uiState` é o
  `savedStateHandle.getStateFlow(...)`, a escrita é `savedStateHandle[KEY] =`, só pelo próprio
  ViewModel.
- **Model de apresentação:** o nome termina em `UiState` (o container e cada sub-model, como
  `EstadiaCardUiState`), é `data class` ou `data object` com todo campo `val`, e usa coleção de
  `kotlinx.collections.immutable`. O Compose trata `List`, `Set`, `Map` e todo tipo com `var` como
  instáveis, e isso tira o `@Composable` do *skip*. O `UiState` transforma cada atributo do
  `ReadModel` na forma que a tela renderiza e não o expõe. URI de arquivo é `String` em todo model;
  a conversão para `android.net.Uri` fica no Composable e no DataSource de arquivo.
- **Coleta de `Flow`:** `collectLatest` para estado e busca; o ViewModel não usa `launchIn`.
- **Corrotinas:** persistência e serviço externo demorado rodam em `viewModelScope`. O
  `rememberCoroutineScope` só move estado de UI (`snackbarHostState`, `sheetState`, rolagem), sem citar
  `ViewModel` nem colaborador (`*DataSource`, `*Adapter`, `*UseCase`, `*Storage`).
- **Método público do ViewModel:** retorna `Unit`, tem corpo em bloco e não é `suspend`. O que volta
  para a UI chega por `StateFlow` (estado) ou `Channel` (evento one-shot), inclusive o resultado de
  validação parcial de campo. Valor derivado de função pura e síncrona é propriedade
  (`val x get() = …`); função `get*` não existe, e a leitura de camada inferior é `load…` ou `watch…`
  (privadas). `load<X>` lê uma vez e escreve no `UiState`; `watch<X>` coleta um `Flow` e escreve no
  `UiState`; `get<X>` fica para quem devolve o valor lido (`0009-infra-repositories-data-sources.md`).
- **Navegação:** o argumento da rota entra pelo construtor, como `route: Destinations.X`. O módulo de
  DI o converte com `get<SavedStateHandle>().toRoute()`, e o teste só instancia
  `Destinations.X(...)`, porque `toRoute()` depende de `Bundle`. A `Screen` não repassa argumento da
  rota a método do ViewModel, e o app não declara `ViewModelProvider.Factory`. `toRoute()` aparece só
  nos pacotes `di` e no composition root.
- **Carga assíncrona inicial:** fica num `fun init()` público, não no bloco `init {}`, para o teste
  controlar quando ela começa. A `Screen` o chama num `LaunchedEffect(Unit)`, que reexecuta na
  rotação e no retorno da tela; o ViewModel sobrevive e deve ignorar a reentrada.
    - `init()` que só atualiza o `uiState` de forma síncrona retorna cedo quando o estado já saiu de
      `Loading`.
    - `init()` que dispara carga assíncrona guarda por uma flag `isLoaded` de instância, marcada
      **antes** de lançar a corrotina: na janela entre a chamada e a saída de `Loading`, a guarda por
      estado deixaria passar a reentrada e duplicaria a carga. A flag não precisa sobreviver a *process
      death*, porque o ViewModel é recriado junto.
- **Recriação da Activity:** o manifesto não declara `android:configChanges`. O estado lógico (o
  formulário de Estadia preenchido) sobrevive no `ViewModel`; o estado só de apresentação, sem valor
  de negócio (scroll, accordion aberto, mês visível no calendário de ocupação), cabe em
  `rememberSaveable` no Composable.
- **`SavedStateHandle`:** guarda todo dado do `UiState` que o *process death* impede de recomputar do
  zero (o `ViewModelStore` não sobrevive a ele). Quando o `UiState` inteiro é pequeno e `Parcelable`,
  `savedStateHandle.getStateFlow(KEY, valorInicial)` é o próprio `uiState` público. Quando ele não
  é trivial de serializar ou é grande demais para o Bundle, o par `MutableStateFlow`/`.update { }`
  privado persiste só os campos primitivos relevantes em chaves separadas e os restaura no valor
  inicial. Só entra o que a interação do Corretor alterou e que não tem outra fonte de verdade; os
  argumentos da rota já vivem lá.
- **Eventos one-shot** (snackbar, navegação, qualquer efeito que não é estado) saem do ViewModel por
  `Channel(Channel.BUFFERED)`, publicado como `uiEvents`, e são emitidos com `trySend`. O Composable
  os coleta com `collectWithLifecycle` (`core/presentation/utils/FlowExtensions.kt`), que recebe só o
  ciclo de vida, num `LaunchedEffect(viewModel, lifecycle)` próprio, separado do `init()`. A ação
  puramente de UI, sem decisão de negócio (o botão de voltar da toolbar), fica como callback direto.
- **`UiEvent`:** é uma `sealed interface` (singular) no fim do ViewModel, antes do `companion object`,
  com um `data class` ou `data object` por evento declarado no corpo. O único `UiEvent` top-level é o
  do kernel, em `core/presentation/models/` (ADR-0001), para os eventos que 2+ telas emitem. O nome
  de cada membro começa com um verbo imperativo do conjunto `Show`, `Close`, `Finish`, `Navigate`,
  `Request`, `Scroll`, `Register`, `Validate`, `Exit`, `Edit`: `ShowSnackbar`, não `Snackbar`.
- **`companion object`:** é o último componente da classe. A instanciação do `UiState` é do
  `companion object` dele (`UiState.empty()`).

## Mappers de `presentation/`

- `presentation/mappers/` converte **ReadModel → UiState** (container e sub-models) em extension
  function top-level, pública, com o tipo de retorno declarado, o sufixo do destino no nome e
  coleção imutável: `fun EstadiaReadModel.toEstadiaCardUiState(): EstadiaCardUiState`. É aqui que o
  dado ganha forma de tela: com transformação, o ViewModel chama o mapper e não monta o `UiState`
  campo a campo.
- No write-side sem UseCase, o mapper converte **UiState → Agregado**: chama a factory e devolve
  `AppResult<Agregado>` com `ValidationErrors`
  (`fun ProprietarioDraftFormUiState.Loaded.toProprietario(): AppResult<Proprietario>`). Ele só
  reformata; a validação é da factory, e não há `CommandModel` nesse caso.
- **Orm → ReadModel** é de `infra/` (`0009-infra-repositories-data-sources.md`) e
  **CommandModel → Agregado** é de `application/` (`0007-application-use-cases.md`).

## Composable

- A escuta de estado é `collectAsStateWithLifecycle()`, e o filho recebe o valor já lido, nunca o
  `State<T>`: ele permanece *stateless*.
- O `when` sobre o `UiState` é exaustivo, sem bypass por early return.
- **State hoisting mínimo:** o filho recebe só as propriedades que usa, nunca o `UiState` inteiro, para
  continuar reutilizável e testável sem depender do shape do estado da tela pai.
- **Declaração no arquivo:** as funções `@Composable` vêm primeiro (a pública, depois as privadas na
  ordem em que aparecem na árvore) e as privadas não-`@Composable` depois.
- **Parâmetros:** estado primeiro, callbacks depois e `modifier: Modifier = Modifier` como primeiro
  parâmetro com valor padrão. Todo `@Composable` não-`private` que emite UI o declara, exceto
  `*Screen` e `*Theme`. No `@Composable` privado ele é opcional: entra quando surgir reuso em 2+
  lugares ou um posicionamento que o único chamador não resolve.
- **`Modifier` no call site:** é o último argumento. O encadeamento de mais de uma chamada quebra a
  linha por chamada e a última não termina com vírgula (a vírgula só entra no encadeamento inline):
  acrescentar um `Modifier` não altera a linha anterior no git.
