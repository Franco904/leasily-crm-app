# Camada `application/` — casos de uso e serviços de aplicação

Convenções para a camada `application/`: orquestração da intenção de negócio.

## Posição da camada

- `application/` **depende de** `domain/` e `infra/`; **nunca é dependida por** `domain/`.
- Traduz uma intenção de negócio (um ator querendo um resultado) em passo-a-passo:
  carrega agregados via `infra/`, aciona o comportamento do agregado, persiste,
  coordena transação.
- Nem toda operação precisa desta camada. Dispensa UseCase a **leitura sem regra de negócio**
  e a **escrita sem leitura prévia, sem coordenação entre agregados e sem transação
  orquestrada** (Unit of Work) — o ViewModel fala direto com `infra/` e, na escrita, chama a
  factory do agregado. O critério é a **forma da operação**, não a classificação do subdomínio
  (`0001-subdomains.md`; ver seções write-side e read-side abaixo).

## UseCase

- **Fatiado por intenção/ator de negócio** — nunca por agregado, nunca por tela.
  "O que o profissional está tentando fazer", não "a entidade X" nem "a tela Y".
- **Um ponto de entrada público**: exatamente um `operator fun invoke`. Módulo profundo:
  superfície mínima, orquestração escondida (ver `0010-interface-design.md`).
- **Sem interface, sem `Impl`.** Single-module sem polimorfismo de runtime ⇒ a
  interface teria profundidade zero (`0010-interface-design.md`, YAGNI).
- **Coroutine-native**: `suspend`, sem `withContext` próprio — main-safety é
  responsabilidade da camada infra/ na ponta (`0009-infra-repositories-data-sources.md`).
- **Nunca valida invariante de negócio.** Quem valida é a factory do agregado
  (`0008-domain-aggregates-services.md`) — a regra que define se um agregado é
  válido não se repete aqui. Pequenos passos de orquestração, não invariante de negócio, podem ficar
  inline no UseCase (e.g. derivação trivial de parâmetro antes de passar adiante — coalescing,
  default, normalização de nulo — `comissao = comissaoEstadia ?: comissaoPadraoImovel`).
  A camada `application/` inteira não valida: não deve citar `DomainError` nem
  `ValidationErrors`. O erro vem da factory ou da `infra/` e é só repassado.
- **Nomenclatura**: `<VerboInglês><TermoDeDomínio>UseCase` — verbo em inglês,
  substantivo palavra por palavra do `GLOSSARY.md`. Ex.: `RegisterCheckInUseCase`,
  `WriteEstadiaUseCase`. Não `RegistrarCheckIn…`, não `…StayUseCase`. O verbo vem do conjunto
  fechado `Read`, `Write`, `Watch`, `Register`, `Undo`, `Sign`.
- **Classe sem supertipo**, em `application/useCases/`. O `invoke` recebe até 3 parâmetros
  diretos; com 4+, recebe um único `CommandModel`/`QueryModel`. A classe não é `data` e não
  expõe propriedade nem tipo aninhado; `useCases/` não guarda outra declaração.
- **`withContext`, `flowOn`, `runBlocking`, `Dispatchers`, `CoroutineDispatcher` e
  `asCoroutineDispatcher` ficam em `infra/` e `di/`**; transação (`DatabaseAdapter`,
  `withTransaction`) só em `application/` e `di/`.

## Application Service

- **Application Service** é a categoria geral: orquestrador em
  `application/` que coordena `domain/` + `infra/` para atender a uma operação da
  aplicação. Mesmas regras do UseCase (classe concreta sem interface,
  coroutine-native, não valida invariante de negócio), exceto que pode ter estado.
- **UseCase é a forma especializada e preferida** — cobre exatamente uma intenção
  de um ator ("o profissional quer X"). Se a operação é uma intenção única, é UseCase.
- Use o sufixo **`Service`** (`<TermoDeDomínio>Service`) quando a orquestração
  **não** mapeia para uma intenção única de ator: coordenação reaproveitada por
  vários UseCases, política de aplicação transversal (e.g. validação de sessão, permissão
  de acesso à rede por dados móveis), fachada de vários passos sem um "o ator quer" claro.
  Também é onde mora a composição de 2+ `ReadDataSource`s de tecnologias distintas
  no read-side quando essa composição tem complexidade real pra esconder (não é
  glue trivial de ViewModel) — ver "Read-side" em `0009-infra-repositories-data-sources.md`.
- Não confundir com **Domain Service** (`0008-domain-aggregates-services.md`), que é puro,
  isolado e mora em `domain/`.

## CQRS: escrita e leitura são assimétricas de propósito

A assimetria existe para **reduzir** o custo do lado de leitura, não para enriquecê-lo.

|                       | Write-side                                                                  | Read-side                             |
|-----------------------|-----------------------------------------------------------------------------|---------------------------------------|
| UseCase               | só com leitura prévia, coordenação entre agregados ou transação orquestrada | só com regra de negócio real          |
| Entrada               | CommandModel ou args diretos                                                | QueryModel, filtro/id ou args diretos |
| Fala com              | `WriteDataSource` (+ `Repository` quando há coordenação a esconder)         | `ReadDataSource`                      |
| Invariante de negócio | factory do agregado valida                                                  | não há — é projeção                   |

(nomes de `infra/` em `0009-infra-repositories-data-sources.md`.)

- **Write-side**: o UseCase é o **dono da transação** quando a operação exige
  atomicidade cross-agregado (ex.: reconciliação de FK) — orquestra
  `WriteDataSource`s (ou Repositories, onde existirem) de agregados distintos
  numa única transação, via o adapter de transação do banco. Nunca um Repository
  "amplo". É o padrão Unit of Work posto em prática.
- **Write-side sem UseCase**: um UseCase que só chama a factory do agregado e repassa ao
  `WriteDataSource` é pass-through e é proibido, como o de leitura (teste da exclusão em
  `0010-interface-design.md`). Nesse caso o ViewModel chama a factory e o `WriteDataSource`
  direto, e **não existe `CommandModel`**: o mapper de `presentation/` converte o `UiState` no
  agregado. Transação **dentro de um único agregado** (`@Transaction` no `WriteDataSource`) não é
  transação orquestrada. O UseCase passa a existir quando surgir leitura prévia (ex.:
  overbooking), coordenação entre agregados ou atomicidade cross-agregado.
- **Read-side**: só crie UseCase se houver **regra de negócio real** sobre o
  ReadModel — autorização, transformação condicional (uma transformação complexa
  que seja lógica de domínio genuína deve ser delegada a um Domain Service,
  `0008-domain-aggregates-services.md`). Teste da exclusão (de `0010-interface-design.md`):
  *existe regra que filtra/autoriza/transforma o ReadModel antes da tela, que não seja
  responsabilidade
  do SQL nem do ViewModel?* Se não: o ViewModel chama o `ReadDataSource` direto
  (`0006-presentation-jetpack-compose-mvvm.md`). UseCase de leitura pass-through é proibido.

## CommandModel

- **Só existe com UseCase** — é a entrada dele; sem UseCase, o mapper de `presentation/` vai
  direto do `UiState` ao agregado. **Criar quando** a operação write-side (com UseCase) tem 4+
  parâmetros. Abaixo disso: argumentos diretos no `invoke()`. Model com menos de 4 propriedades só
  existe como tipo de uma propriedade de outro model.
- **Não eliminar** um CommandModel só porque hoje é idêntico ao `UiState` — a
  pergunta é se há razão de divergência futura (o `UiState` acumula estado de
  apresentação, e.g. `isSubmitting`, erro por campo).
- Imutável. Convertido em agregado por um mapper de
  `application/mappers/`.
- **Nome da classe carrega o sufixo `CommandModel`.**
- **Mora em `application/models/`**, junto com `ReadModel` e `QueryModel` — um
  único pacote de models por módulo, distinguidos pelo sufixo do nome.
- **Também é o DTO de update parcial em `infra/`**. Quando a operação de escrita não precisa
  reconstituir o agregado inteiro (update pontual), o mesmo `CommandModel` é a entrada do mapper
  `infra/mappers/` direto pro `Orm`.

## QueryModel

- **Criar quando** o critério de busca/filtro do read-side tem 4+ parâmetros e atravessa camada
  (`presentation` → `application` → `infra`). Abaixo disso: `filtro`/`id` ou outros argumentos
  diretos no `invoke()` e no método do `ReadDataSource`.
- Imutável — mesmo espírito do `CommandModel`, mas para o
  read-side.
- **Nome da classe carrega o sufixo `QueryModel`**.
- **Mora em `application/models/`**, junto com `ReadModel` e `CommandModel`.

## ReadModel

- Contrato de leitura, modelado pela **necessidade da tela**, não pelo schema.
- Produzido pelo `ReadDataSource` (`0009-infra-repositories-data-sources.md`); consumido
  pelo ViewModel, ou por um UseCase de leitura quando este existir.
- **Nome da classe carrega o sufixo `ReadModel`** (e.g. `ImovelResumoReadModel`, nunca
  `ImovelResumo`).
- **A instanciação do `ReadModel` é do `companion object` dele**: o UseCase não devem ter
  função que só chama o construtor de um model; use `ReadModel.empty()`.
- **Mora sempre em `application/models/`** — sem exceção, **inclusive em
  subdomínio de Suporte sem UseCase**: o módulo tem `application/models/` sem
  `application/useCases/`. Nunca em `infra/` (lá só mora Orm —
  `0009-infra-repositories-data-sources.md`) nem em `presentation/`.

## Sufixo de tipo no nome do model

Todo model **exceto o Agregado de domínio** (`0008-domain-aggregates-services.md`)
carrega no nome da classe o sufixo do seu tipo: `ReadModel`, `CommandModel`,
`QueryModel`, `Orm`
(`0009-infra-repositories-data-sources.md`), `UiState`
(`0006-presentation-jetpack-compose-mvvm.md`). As funções de mapper repetem esse
sufixo (`toImovelResumoReadModel()`, `toPeriodoOcupadoRegistrationUiState()`); só
`toAgregado()` fica sem. O Agregado é a única exceção porque é o modelo do
domínio, não um DTO de fronteira — a ausência de sufixo o marca. Objetivo:
nenhuma ambiguidade sobre qual camada um model pertence ao ler o nome.

O sufixo fixa o pacote: `*ReadModel`, `*CommandModel` e `*QueryModel` só em `application/models/`;
`*Orm` só em `infra/`; `*UiState` só em `presentation/`. Módulo sem subpacotes de camada
(`settings`, `root`) conta como `presentation/`. `application/models/` guarda no topo só classes com
esses sufixos, sem subpacotes. O model é imutável (sem `var`, coleção mutável nem array) e pode ter
comportamento sobre o próprio dado, que não devolve nem guarda lado de erro (`AppResult`,
`BaseError`, `ApplicationError`, `Result`, `runCatching`); toda função do model declara o tipo
de retorno, e toda propriedade, o seu tipo. Model de `application/` e de `presentation/` guarda URI
como `String`, não `android.net.Uri`.

## Mappers de `application/`

- `application/mappers/`: **CommandModel → Agregado**. Só reshape; a validação é
  delegada à factory do agregado.
- Extension function top-level, nome com o sufixo da origem:
  `fun EstadiaCommandModel.toEstadia()`.
- Não faz Agregado → Orm (é `infra/`, ver `0009-infra-repositories-data-sources.md`) nem
  toca `UiState` (é `presentation/`, ver `0006-presentation-jetpack-compose-mvvm.md`).
