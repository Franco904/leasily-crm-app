# Camada `application/` — casos de uso e serviços de aplicação

Convenções para a camada `application/`: orquestração da intenção de negócio. A regra que o teste de
arquitetura cobra (`rules/r0007ApplicationGuideline`, `r0001CrossCutting`) aparece em uma linha,
porque a mensagem da falha traz a correção.

## Posição da camada

- `application/` **depende de** `domain/` e `infra/`; `domain/` não depende dela. Ela traduz uma
  intenção de negócio (um ator querendo um resultado) em passo-a-passo: carrega agregados via
  `infra/`, aciona o comportamento do agregado, persiste e coordena a transação.
- Nem toda operação precisa desta camada. Dispensa UseCase a **leitura sem regra de negócio** e a
  **escrita sem leitura prévia, sem coordenação entre agregados e sem transação orquestrada** (Unit
  of Work): o ViewModel fala direto com `infra/` e, na escrita, chama a factory do agregado. O
  critério é a **forma da operação**, não a classificação do subdomínio (`SUBDOMAINS.md`).
- Os subpacotes são `models`, `useCases`, `services` e `mappers`.

## UseCase

- **Fatiado por intenção do ator** ("o que o profissional está tentando fazer"), nunca por agregado
  nem por tela.
- **Módulo profundo** (`0010-interface-design.md`): classe concreta sem supertipo, `Impl` nem `data`,
  em `application/useCases/`, com `operator fun invoke` como única função pública, sem propriedade
  nem tipo aninhado público. O `invoke` recebe até 3 parâmetros diretos; com 4+, um único
  `CommandModel` ou `QueryModel`.
- **Coroutine-native:** `suspend`, sem `withContext` próprio (a main-safety é da ponta de `infra/`,
  `0009-infra-repositories-data-sources.md`). `withContext`, `flowOn`, `runBlocking` e `Dispatchers`
  ficam em `infra/` e `di/`; a transação (`DatabaseAdapter`, `withTransaction`) fica em
  `application/` e `di/`.
- **A invariante de negócio é da factory do agregado** (`0008-domain-aggregates-services.md`), e a
  camada inteira não cita `DomainError` nem `ValidationErrors`: o erro vem da factory ou de `infra/`
  e é repassado. Orquestração trivial fica inline no UseCase, como a derivação de parâmetro
  (`comissao = comissaoEstadia ?: comissaoPadraoImovel`).
- **Nome:** `<VerboInglês><TermoDeDomínio>UseCase`, com o verbo do conjunto `Read`, `Write`,
  `Watch`, `Register`, `Undo`, `Sign` e o termo do `GLOSSARY.md` palavra por palavra:
  `RegisterCheckInUseCase`, `WriteEstadiaUseCase`.

## Application Service

- É a categoria geral: orquestrador de `application/` que coordena `domain/` + `infra/` para atender
  a uma operação. Segue as regras do UseCase, e pode ter estado.
- **O UseCase é a forma preferida**: cobre uma intenção única de um ator. O sufixo **`Service`**
  (`<TermoDeDomínio>Service`) é para a orquestração sem essa intenção única: coordenação reaproveitada
  por vários UseCases, política transversal (validação de sessão, permissão de rede por dados móveis)
  ou fachada de vários passos. Também mora nele a composição de 2+ `ReadDataSource`s de tecnologias
  distintas quando ela tem complexidade real a esconder (ver "Read-side" em
  `0009-infra-repositories-data-sources.md`).
- O **Domain Service** (`0008-domain-aggregates-services.md`) é puro e isolado, e mora em `domain/`.

## CQRS: escrita e leitura são assimétricas de propósito

A assimetria **reduz** o custo da leitura, não o enriquece.

|                       | Write-side                                                                  | Read-side                             |
|-----------------------|-----------------------------------------------------------------------------|---------------------------------------|
| UseCase               | só com leitura prévia, coordenação entre agregados ou transação orquestrada | só com regra de negócio real          |
| Entrada               | CommandModel ou args diretos                                                | QueryModel, filtro/id ou args diretos |
| Fala com              | `WriteDataSource` (+ `Repository` quando há coordenação a esconder)         | `ReadDataSource`                      |
| Invariante de negócio | a factory do agregado valida                                                | não há: é projeção                    |

- **Write-side com UseCase:** ele é o **dono da transação** quando a operação exige atomicidade
  cross-agregado (ex.: reconciliação de FK): orquestra os `WriteDataSource`s (ou Repositories) de
  agregados distintos numa única transação, via o adapter de transação do banco. Um Repository
  "amplo" não faz esse papel.
- **Write-side sem UseCase:** o UseCase que só chama a factory e repassa ao `WriteDataSource` é
  pass-through (teste da exclusão, `0010-interface-design.md`). O ViewModel chama a factory e o
  `WriteDataSource` direto, e **não existe `CommandModel`**: o mapper de `presentation/` converte o
  `UiState` no agregado. A transação **dentro de um único agregado** (`@Transaction` no
  `WriteDataSource`) não é transação orquestrada. O UseCase passa a existir com leitura prévia (ex.:
  overbooking), coordenação entre agregados ou atomicidade cross-agregado.
- **Read-side:** o UseCase existe só com **regra de negócio real** sobre o ReadModel (autorização,
  transformação condicional; a transformação complexa que é lógica de domínio genuína vai para um
  Domain Service). O teste da exclusão pergunta: *existe regra que filtra, autoriza ou transforma o
  ReadModel antes da tela, que não seja do SQL nem do ViewModel?* Sem ela, o ViewModel chama o
  `ReadDataSource` direto (`0006-presentation-jetpack-compose-mvvm.md`).

## CommandModel

- **Existe só com UseCase**, como a entrada dele, quando a operação write-side tem 4+ parâmetros;
  abaixo disso, o `invoke()` recebe argumentos diretos.
- **Não elimine** o CommandModel só porque hoje ele é idêntico ao `UiState`: pergunte se há razão de
  divergência futura (o `UiState` acumula estado de apresentação, como `isSubmitting` e erro por
  campo).
- Um mapper de `application/mappers/` o converte em agregado. Ele também é o DTO de update parcial em
  `infra/`: quando a escrita não precisa reconstituir o agregado, o mesmo `CommandModel` é a entrada
  do mapper `infra/mappers/` direto para o `Orm`.

## QueryModel

- Existe quando o critério de busca ou filtro do read-side tem 4+ parâmetros e atravessa camada
  (`presentation` → `application` → `infra`); abaixo disso, `filtro`/`id` ou argumentos diretos no
  `invoke()` e no método do `ReadDataSource`.

## ReadModel

- É o contrato de leitura, modelado pela **necessidade da tela**, não pelo schema. O `ReadDataSource`
  (`0009-infra-repositories-data-sources.md`) o produz; o ViewModel, ou o UseCase de leitura quando
  existir, o consome.
- Mora sempre em `application/models/`, inclusive no subdomínio de Suporte sem UseCase: o módulo tem
  `application/models/` sem `application/useCases/`.
- A instanciação é do `companion object` dele (`ReadModel.empty()`).

## Sufixo de tipo no nome do model

Todo model, exceto o Agregado de domínio (`0008-domain-aggregates-services.md`), carrega no nome o
sufixo do seu tipo: `ReadModel`, `CommandModel`, `QueryModel`, `Orm`
(`0009-infra-repositories-data-sources.md`) ou `UiState`
(`0006-presentation-jetpack-compose-mvvm.md`). O Agregado é o modelo do domínio, não um DTO de
fronteira, e a ausência de sufixo o marca; o nome diz a que camada o model pertence.

- O sufixo fixa o pacote: `*ReadModel`, `*CommandModel` e `*QueryModel` em `application/models/`
  (sem subpacotes), `*Orm` em `infra/` e `*UiState` em `presentation/`. O módulo sem subpacotes de
  camada (`settings`, `root`) conta como `presentation/`.
- O model é imutável e declara o tipo de toda função e propriedade. O comportamento sobre o próprio
  dado é livre, e não devolve nem guarda erro (`AppResult`, `BaseError`, `Result`). A URI de arquivo
  é `String`, não `android.net.Uri`.
- A função de mapper repete o sufixo (`toImovelResumoReadModel()`); só `toAgregado()` fica sem.

## Mappers de `application/`

- `application/mappers/` converte **CommandModel → Agregado**, em extension function top-level sobre o
  `CommandModel` (`fun EstadiaCommandModel.toEstadia()`). Só reformata; a validação é da factory do
  agregado.
- **Agregado → Orm** é de `infra/` (`0009-infra-repositories-data-sources.md`) e o **`UiState`** é de
  `presentation/` (`0006-presentation-jetpack-compose-mvvm.md`).
