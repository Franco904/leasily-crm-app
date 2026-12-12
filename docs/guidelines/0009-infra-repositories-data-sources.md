# Camada `infra/` — repositórios e fontes de dados

Convenções para a camada `infra/`: acesso a dados e serviços externos. A regra que o teste de
arquitetura cobra (`rules/r0009InfraGuideline`, `r0001CrossCutting`, `r0011ErrorHandlingGuideline`)
aparece em uma linha, porque a mensagem da falha traz a correção.

## Posição da camada

- `application/` e `presentation/` consomem `infra/`, que geralmente depende dos agregados de
  `domain/` para assegurar a invariante antes de escrever.
- As classes são concretas, sem `Impl`; a interface só entra com polimorfismo real de runtime escolhido
  por DI (estratégia Online/Offline, `0010-interface-design.md`).
- A biblioteca ou toolkit externo (subdomínio Genérico) fica atrás de um Adapter fino
  (`SUBDOMAINS.md`), e só `infra/` e `di/` o importam (`androidx.work` e `org.koin` também na
  raiz; `com.google.firebase` só em `core/infra/adapters`).
- **`DataSource` é só o `@Dao` do Room.** As demais tecnologias têm pacote e sufixo próprios em
  `core/infra/<tecnologia>/`: chave-valor (`localStorage/`, `*LocalStorage`, em
  `plain`/`encrypted`), armazenamento compartilhado (`sharedStorage/SharedStorage`), web API
  (`api/CorretorApi`), memória (`inMemory/InMemoryStorage`), serializers, criptografia e adapters;
  o `LocalStorage` de um módulo mora em `<modulo>/infra/localStorage/`. Cada tecnologia tem schema, modo
  de falha e ciclo de teste próprios, então o dado de 2 tecnologias é composto um nível acima (ver
  "Write-side" e "Read-side").
- `*Repository` só existe como `<Agregado>SyncRepository`, e o colaborador (`UseCase`, `Service`,
  `DataSource`, `Adapter`, `Repository`, `Provider`, `Storage`, `Api`, `Worker`) é instanciado só nos
  pacotes `di` e no composition root.

## DataSource SQL é o próprio `@Dao` do Room

- É uma **`@Dao abstract class`**, sem par `Dao` + `DataSource` + `Impl`; o Room gera o `_Impl`. O
  método **público** devolve `AppResult` ou `Flow<AppResult>`, envolvido em `onDatabase {}` ou
  `asDatabaseFlowResult()`, e não leva anotação Room nem cita `*Orm`/`*Projection` na assinatura.
- A query crua (`@Query`, `@Insert`, `@Update`, `@Upsert`, `@Delete`, `@RawQuery`, `@Transaction`) é
  `protected`, e o `@Transaction` sem `@Query` é `protected open suspend`. O pacote `infra/dataSources`
  não importa outra tecnologia (`datastore`, `ktor`, `java.io`, `android.provider`,
  `android.security`, `javax.crypto`).
- O Koin o obtém do banco: `single { get<AppDatabase>().estadiaReadDataSource() }`.
- O teste é **só de integração** (`0004-integration-tests.md`), com
  `Room.inMemoryDatabaseBuilder(...).build().estadiaReadDataSource()`; não há teste unitário de
  DataSource.

## Injeção de dependência: só o que precisa variar sob controle

- **Construtor** para a dependência que o **teste unitário com mock** substitui: UseCase, Application
  Service, ViewModel e Repository recebem DataSources e Repositories assim.
- **`by inject()` no corpo** (`KoinComponent`, campo `private val`) para a dependência que o **teste de
  integração** precisa variar, como o `AppDateTimeProvider` (o instante de um filtro ou corte de
  query). Ela fica fora da assinatura: a interface do módulo não cresce, e ninguém acima carrega um
  provider só para repassá-lo (**pass-through variable**). No `androidTest`, o `KoinTestRule` liga um
  fake; o preço é o teste de integração acoplado ao Koin. O `AppDateTimeProvider` é um utilitário que
  embrulha API de plataforma, não uma fonte de dados, então injetá-lo não combina duas tecnologias.
- **A dependência de comportamento igual em teste e em produção** (utilitário de fronteira como
  `onDatabase {}`) não é injetada: a injeção sem ganho de testabilidade é complexidade acidental.

## Main-safety, captura e mapeamento de erro de biblioteca externa

- **Main-safety:** esta camada garante que os chamadores não vejam travamento nem ANR por I/O longo.
  O DAO Room com `suspend fun` ou `Flow` já é main-safe, **sem `withContext`** por cima.
  `withContext(Dispatchers.IO)` só entra, encapsulado aqui, em API bloqueante sem suporte a coroutine
  (I/O de arquivo, serialização e criptografia do DataStore).
- **Captura:** todo `try`/`catch`/`runCatching`/`.catch` de exceção de biblioteca externa mora em
  `infra/`, fora do `@Dao`; `presentation/` captura só o subtipo específico. O `catch (e: Exception)`
  genérico existe só em `core/infra/utils/BoundaryUtils.kt`, e só `Exception` é capturada:
  `Error` da plataforma, `CancellationException` e exceção fatal (`SecurityException`,
  `GeneralSecurityException`) continuam se propagando (`0011-error-handling.md`, passos 3–4). No
  `Flow`, use `asDatabaseFlowResult()` ou `catchException {}`, que já garantem isso e registram a
  falha.
- **O DataSource traduz a falha** para o vocabulário da camada de cima: vazio ou `null` quando "não
  encontrado" é caso normal, ou `AppResult.Error` com um erro do módulo da feature. Camada acima que
  captura `SQLiteException` ou `IOException` indica fronteira vazada; a tradução mantém o detalhe da
  biblioteca substituível (Adapter, `SUBDOMAINS.md`) e as camadas de cima testáveis sem simular
  falha de infra.
- **Taxonomia de erro, `ExceptionLogger` e wrappers de `BoundaryUtils.kt`** (`onDatabase {}`,
  `asDatabaseFlowResult()`, …) estão em `0011-error-handling.md`. O DataSource usa o wrapper, e o
  wrapper novo delega ao protocolo da borda em vez de copiá-lo.

## CQRS: dois papéis, nomes que não se misturam

| Papel   | Nome                                                                           | Quantidade          | Entrada                 | Saída      |
|---------|--------------------------------------------------------------------------------|---------------------|-------------------------|------------|
| Escrita | `<Agregado>WriteDataSource` (+ `<Agregado>SyncRepository` no worker de outbox) | 1 por agregado      | Agregado / CommandModel | signal / — |
| Leitura | `<Contexto>ReadDataSource`                                                     | por caso de leitura | QueryModel /filtro / id | ReadModel  |

### Write-side

- **O `<Agregado>WriteDataSource` recebe o Agregado** já validado (`0008-domain-aggregates-services.md`)
  em `save(...)`, mapeia Agregado → Orm (`infra/mappers/`) e persiste.
- **A transação dentro de um agregado** (Imóvel + Preços do Imóvel: excluir o pai, inserir o pai,
  obter o id gerado, inserir os filhos) mora no próprio `WriteDataSource`, num
  `@Transaction protected open suspend fun`: o Room a envolve em transação, e um Repository por cima
  seria repasse puro (módulo raso, `0010-interface-design.md`).
- **A escrita que chega a outra tecnologia** (Firebase Storage, back-end Ktor) usa **outbox**
  ([ADR-0003](../adr/0003-outbox-para-escrita-remota.md)): o `WriteDataSource` grava o agregado e a
  linha de outbox na **mesma** `@Transaction`, e o `<Agregado>SyncRepository`, acionado por um worker
  do WorkManager, envia ao serviço remoto com chave determinística e marca `Consumed`. É o único lugar
  em que um Repository coordena tecnologias distintas e deixa de ser pass-through. Escrever no SQL e no
  serviço remoto em sequência, no fluxo do Corretor, deixa os dois inconsistentes quando a segunda
  falha.
- **A atomicidade cross-agregado** é do **UseCase** (`0007-application-use-cases.md`), que orquestra
  `WriteDataSource`s de agregados distintos numa transação (`DatabaseAdapter.transaction`), e não de um
  DataSource ou Repository amplo.

### Read-side

- O `<Contexto>ReadDataSource` é o nome **reservado a leitura**, sempre `@Dao abstract class`. Ler SQL
  e `DataStore` no mesmo fluxo é papel do ViewModel ou do UseCase, não de uma classe só.
- Ele faz JOIN cross-agregado direto no banco **quando a operação é uma listagem**, para evitar O(n)
  no UseCase com várias queries; fora de leitura, não cruza agregados.
- **Não valida invariante de negócio:** o dado persistido já passou pela factory na escrita, e
  revalidar na leitura cria um modo de falha que não pode ocorrer (defina o erro fora da existência).
- Retorna o `ReadModel` (`0007-application-use-cases.md`) já montado, e a projeção crua do banco não
  escapa do DataSource. Essa leveza é o CQRS a favor da leitura.
- **O SQL correlacionado repetido em 2+ `ReadDataSource`s** vai para `object <Contexto>CommonSqls` em
  `core/infra/utils/sqls/`, um `val` por statement, só com o texto de SQL compartilhado. O KDoc de
  cada `val` documenta o alias que o statement espera de fora (`e` para a tabela de Estadia) e o
  placeholder `?` posicional (`PeriodoOcupadoCommonSqls`).
- **O `ReadModel` com dado de 2+ `ReadDataSource`s de tecnologias distintas:** se é "leia A, use o
  resultado em B" sem ramificação, retry nem fallback, o ViewModel chama as duas e combina
  (`0006-presentation-jetpack-compose-mvvm.md`). Com coordenação e regra de negócio a esconder (mesmo
  teste da exclusão do write-side), um **UseCase** ou **Application Service**
  (`0007-application-use-cases.md`) assume, nunca um "Repository" de leitura.

### Verbos de leitura

O método público e a query protegida têm verbos diferentes de propósito: o chamador lê `get`/`watch`, e
quem lê o DataSource vê `select`/`observe` e sabe que ali mora o SQL.

| Papel                                 | Público (devolve `AppResult`) | `@Query` protegida |
|---------------------------------------|-------------------------------|--------------------|
| Consulta única (`suspend`)            | `get<X>`                      | `select<X>`        |
| Fluxo que re-emite quando o dado muda | `watch<X>`                    | `observe<X>`       |

- O `select<X>` serve para uma linha, uma lista ou um escalar: o verbo não muda com a cardinalidade.
- O método público tem idealmente uma linha. Desembrulhar nulo, descartar excluído e validar
  invariante de execução são do mapper da projeção.

## Mappers de `infra/`

`infra/mappers/` converte em três direções: **Agregado → Orm** (+ metadado técnico: `dirty`,
`serverId`), **CommandModel → Orm** (update parcial, sem reconstituir o agregado; é o mesmo
`CommandModel` de `application/`, e não existe `WriteModel` dedicado) e **Orm → ReadModel** (reshape
de projeção). **CommandModel → Agregado** é de `application/` (`0007-application-use-cases.md`) e o
`UiState` é de `presentation/` (`0006-presentation-jetpack-compose-mvvm.md`).

- O mapper não `private` é extension function top-level, com nome `to<Tipo>`
  (`fun ImovelOrm.toImovelResumoReadModel()`); a regra de sufixo está em
  `0007-application-use-cases.md` ("Sufixo de tipo no nome do model").
- O **Orm** é o `@Entity` que espelha a tabela, o **único** model de dado bruto; `application/` e
  `presentation/` não o importam. Todo `@Entity` termina em `Orm` e vive em
  `core/infra/dataSources/database/entities/`.

## Módulos diferentes sobre o mesmo agregado

Ex.: `imovelOcupacao/` × `periodoOcupadoRegistration/` sobre `PeriodoOcupado`.

- A query ou regra específica de um módulo mora **dentro dele**, inclusive o `ReadDataSource`.
- O **schema** (`@Entity`/Orm) fica em `core/infra/dataSources/database/entities/`, **sem dono**:
  qualquer módulo lê ou escreve a tabela pelo seu `@Dao`, e nenhum redefine o Orm dela.
