Leasy CRM
===========

Aplicativo mobile Android para automação de processos de CRM especializado na intermediação de
locações de imóveis residenciais por temporada, no domínio de Administração Imobiliária.
Público-alvo: corretores de imóveis autônomos. Funciona no modelo offline-first, sincronizando
oportunisticamente com o back-end. Ver [`GLOSSARY.md`](GLOSSARY.md) para o glossário da linguagem
ubíqua e o mapa dos contextos delimitados do domínio.

- **Linguagem:** Kotlin
- **UI:** Jetpack Compose + Material Design 3
- **Banco local:** SQLite (Room)
- **Back-end:** Ktor/MySQL (cliente Ktor)
- **Autenticação:** federada via Google (OAuth 2.0)
- **Injeção de dependência:** Koin
- **Build:** Gradle (Android Studio), flavors `dev` e `prod`

</br>

<img width="270" height="600" alt="screenshot-20261101-184826" src="https://github.com/user-attachments/assets/bd707916-dfac-4ef5-a713-b28ca0482f71" />
<img width="270" height="600" alt="screenshot-20261101-114138" src="https://github.com/user-attachments/assets/83d93cb7-e9ff-4a4c-971f-c091e148cb0e" />
<img width="270" height="600" alt="screenshot-20261101-115416" src="https://github.com/user-attachments/assets/313f8063-e368-4605-8c6b-660d67bbeade" />
<img width="270" height="600" alt="screenshot-20261101-190752" src="https://github.com/user-attachments/assets/0cc98b67-b1ca-47a2-b08d-ecd89795eb49" />
<img width="270" height="600" alt="screenshot-20261101-191237" src="https://github.com/user-attachments/assets/b5eb9d3e-5245-466c-810c-4f9dfe594b83" />
<img width="270" height="600" alt="screenshot-20261101-114743" src="https://github.com/user-attachments/assets/b11def02-8e68-45d2-9957-7cf952fadb27" />

</br></br>

---

## Configuração

1. Clone o repositório:
   ```
   git clone https://github.com/Franco904/leasily-crm-app.git
   ```
2. Abra no Android Studio e instancie um emulador de dispositivo Android
3. Rode no terminal, na raiz do repositório: `make run`. O .apk da branch default (`main`) será
   gerado e instalado no dispositivo para uso
4. Para começar a commitar, ative o hook de pre-commit: `make hooks`. Ele formata os `.kt` staged

---

## Estrutura do Projeto

Módulos são packages dentro de `app/src/main/java/com/fstengineering/leasilycrm/`. Os nomes em
inglês são legado: a migração para os termos do [`GLOSSARY.md`](GLOSSARY.md) em português está
planejada (ex.: `occupiedPeriodRegistration` → `periodoOcupadoRegistration`). Os módulos da tabela
são exatamente os pacotes de primeiro nível.

**Fronteira de contexto** (produção, `test/` e `androidTest/` do `:app`): o módulo deve importar só
o próprio módulo, os módulos do mesmo contexto (coluna "Contexto delimitado" da tabela), o `core`
e, do pacote raiz, `Destinations` (e os gerados `R` e `BuildConfig`). Módulo sem contexto próprio
na tabela (`home`, `settings`, `root`) conta como contexto à parte. O pacote `testUtils` é infra de
teste: ele pode importar qualquer módulo, e qualquer teste pode importá-lo.

**Composition root**, por papel, pode importar módulos de qualquer contexto, nestes limites:

- o pacote raiz, que deve ter só `DestinationHandling.kt`, `Destinations.kt`, `MainActivity.kt` e
  `LeasilyCrmApplication.kt`;
- `core/di/**`, que dos módulos deve importar só pacotes `.di`;
- a classe `@Database`, que deve ser única e, dos módulos, importar só classes `@Dao`.

O restante do `core` não deve importar módulo. O teste de um membro do composition root deve seguir
a fronteira de contexto.

| Módulo                       | Contexto delimitado   | Responsabilidade                                                                                                                                        |
|------------------------------|-----------------------|---------------------------------------------------------------------------------------------------------------------------------------------------------|
| `core`                       | Compartilhado         | Shared kernel (ver [ADR-0001](docs/adr/0001-core-shared-kernel.md)): erros, Value Objects, utilitários de fronteira e artefatos usados por 2+ contextos |
| `root`                       | —                     | Inicialização e configuração do app                                                                                                                     |
| `home`                       | — (shell)             | Tela inicial: resumo do perfil, contagem de Leads, check-ins/check-outs do dia e navegação                                                              |
| `settings`                   | —                     | Configurações do app: notificações de check-in/check-out e preferências                                                                                 |
| `signin`                     | Autenticação          | Login via Google e token de sessão                                                                                                                      |
| `profile`                    | Autenticação          | Configuração de perfil pós-login: Creci e dados profissionais                                                                                           |
| `imoveis`                    | Imóveis               | Listagem de Imóveis                                                                                                                                     |
| `imovelRegistration`         | Imóveis               | Cadastro e edição de Imóveis                                                                                                                            |
| `imovelDetails`              | Imóveis               | Detalhes de um Imóvel (abas: identificação, financeiro)                                                                                                 |
| `imovelDashboard`            | Imóveis               | Visão centralizada de um Imóvel                                                                                                                         |
| `imovelOcupacao`             | Imóveis               | Calendário de ocupação do Imóvel                                                                                                                        |
| `proprietarios`              | Proprietários         | Listagem de Proprietários                                                                                                                               |
| `proprietarioRegistration`   | Proprietários         | Cadastro e edição de Proprietários                                                                                                                      |
| `proprietarioDetails`        | Proprietários         | Detalhes de um Proprietário                                                                                                                             |
| `clientes`                   | Clientes              | Listagem de Clientes segmentada por status (Leads e Hóspedes)                                                                                           |
| `clienteRegistration`        | Clientes              | Cadastro e edição de Clientes                                                                                                                           |
| `clienteDetails`             | Clientes              | SCV: visão centralizada do Cliente; exclusão de Atendimento e Cliente                                                                                   |
| `atendimentoRegistration`    | Atendimento           | Cadastro e gestão de Atendimentos                                                                                                                       |
| `occupiedPeriodRegistration` | Períodos Ocupados     | Cadastro de Estadias e Períodos indisponíveis                                                                                                           |
| `occupiedPeriods`            | Períodos Ocupados     | Listagem de Períodos Ocupados com filtros (status e subtipo)                                                                                            |
| `occupiedPeriodDetails`      | Períodos Ocupados     | Detalhes de Período Ocupado; check-in e check-out                                                                                                       |
| `dashboard`                  | Relatórios Analíticos | KPIs e relatórios de desempenho do Usuário                                                                                                              |

**Scripts** (verificado pelos testes de arquitetura): o `.py`, `.sh` ou `.sql` versionado deve ficar
em `scripts/`, na raiz. Os hooks de git ficam em `scripts/githooks/`.

### CI

**Workflow** `.github/workflows/pr.yml`, em todo PR:

1. `make format FORMAT_IDE=off` + `git diff --exit-code`: falha se o formatador altera algo. A
   quebra de linha e o limite de 100 colunas (line-length) só são formatadas localmente (IDE) e não
   são verificadas no CI.
2. `make test-hooks`: testes dos hooks do Claude Code.
3. `testDevDebugUnitTest :architecture:test :codeLayout:test assembleDevDebug`: testes unitários,
   de arquitetura e de layout de código e compilação do APK, sem publicá-lo.

Os passos que usam o Gradle rodam com o `ci/gradle.properties` fictício.

**Workflow** `.github/workflows/guardrails.yml`, job `Guardrails`: reprova o PR que altera um
guardrail da lista do CI (ver [Governança](#hooks-do-claude-code-governança)). Só o dev deve
liberar, aplicando a label `guardrails-ok` no PR. O job só passa na execução disparada pela própria
label: depois de push, reabertura, edição do PR ou outra label, ela deve ser reaplicada. Ele roda a
versão do workflow e do script da branch `main` (a default), sem executar código do PR.

### Testes

Testes automatizados vivem em `app/src/test/` (unitários: JUnit 5 + MockK + kluent) e
`app/src/androidTest/` (instrumentados: JUnit 4 + kluent, requerem device).

Testes de arquitetura (Konsist) ficam no módulo Gradle `:architecture`, só JVM, em
`architecture/src/test/`, e rodam no `make test` (sozinhos: `./gradlew :architecture:test`).
Eles leem a tabela de módulos de "Estrutura do Projeto" deste README (seção e primeira coluna entre
crases são o contrato): ao renomear a seção ou mudar o formato da tabela, ajuste o teste junto.
Eles também validam o formato do [`GLOSSARY.md`](GLOSSARY.md) (`parsers/Glossary.kt`).

O módulo Gradle `:codeLayout`, só JVM, verifica e corrige o layout de código Kotlin
([`0014`](docs/guidelines/0014-code-layout.md)). Os testes dele ficam em `codeLayout/src/test/` e
rodam no `make test` (sozinhos: `./gradlew :codeLayout:test`).

### Hooks do Claude Code (Governança)

Os hooks de `scripts/hooks/` barram comando destrutivo do agente de IA e adulteração dos
guardrails (hook `PreToolUse`), e avisam, sem bloquear, sobre termo que o `GLOSSARY.md` manda evitar
(hook `PostToolUse`). Bloqueios dizem o motivo e como proceder; o detalhe de cada regra, se
interessar, está nos testes em `scripts/hooks/tests/`.

**Guardrails** são os arquivos que sustentam as regras. Há duas listas, ambas em
`scripts/hooks/guardrail_paths.py`:

- **Lista do hook:** os arquivos que, alterados, desligam ou adulteram o próprio controle:
  `.github/workflows/**`, `scripts/githooks/**`, `scripts/hooks/**`, `ci/**` e
  `.claude/settings*.json`. O agente não deve alterá-los, nem pular os hooks do git, sem o
  arquivo interruptor `.claude/guardrails-unlocked` existir.
- **Lista do CI:** a do hook + testes de arquitetura (`architecture/**`), layout de código
  (`codeLayout/**`), diretrizes (`docs/guidelines/**`), formatador (`scripts/format/**`,
  `.editorconfig` em qualquer pasta) e alvos de build (`Makefile`, `build.gradle.kts` da raiz e
  `settings.gradle.kts`). O agente pode alterar o que só esta lista cobre.

**Interruptor:** só o dev deve alterná-lo, com `! make guardrails-toggle` (cria o
`.claude/guardrails-unlocked` se não existe e o apaga se existe), e deve desligá-lo ao terminar. O
interruptor libera só `.github/workflows/**`, `scripts/githooks/**` e `ci/**`: não libera
`scripts/hooks/**`, as configurações do Claude Code, comando destrutivo nem o que passaria por cima
do job `Guardrails`.

Para testar: `make test-hooks` (Python 3, sem venv).

---

## Arquitetura

MVVM + Jetpack Compose na apresentação, com a lógica separada nas camadas `presentation/`,
`application/`, `domain/` e `infra/`. Kotlin Coroutines para concorrência. Classes concretas por
padrão — interface só com polimorfismo de runtime.

As convenções de cada camada — responsabilidades, dependências permitidas, nomenclatura — vivem em
`docs/guidelines/`:

| Camada          | Guideline                                                                                                |
|-----------------|----------------------------------------------------------------------------------------------------------|
| `presentation/` | [`0006-presentation-jetpack-compose-mvvm.md`](docs/guidelines/0006-presentation-jetpack-compose-mvvm.md) |
| `application/`  | [`0007-application-use-cases.md`](docs/guidelines/0007-application-use-cases.md)                         |
| `domain/`       | [`0008-domain-aggregates-services.md`](docs/guidelines/0008-domain-aggregates-services.md)               |
| `infra/`        | [`0009-infra-repositories-data-sources.md`](docs/guidelines/0009-infra-repositories-data-sources.md)     |

**Matriz de camadas** (produção, verificada pelos testes de arquitetura):

| Camada          | Pode importar                                                                       |
|-----------------|-------------------------------------------------------------------------------------|
| `domain/`       | só `domain/`, `kotlin`, `kotlinx.collections.immutable`, `java.time` e `java.math`  |
| `application/`  | tudo, menos `presentation/` e os tipos `*Orm` e `*Projection`                       |
| `infra/`        | tudo, menos `presentation/`                                                         |
| `presentation/` | tudo, menos `infra.api` e os tipos `*Orm` e `*Projection`                           |

Em módulo sem pasta de camada (`settings`, `root`, a raiz de `home`), o que não é `di` vale como
`presentation/`.

Os subpacotes de `domain/` formam um conjunto fechado: `entities`, `valueObjects`, `services`,
`providers`, `utils` e `constants`.

Quais camadas um módulo precisa depende da classificação do seu subdomínio
([`0001-subdomains.md`](docs/guidelines/0001-subdomains.md)).

---

## Documentação do Projeto (`docs/`)

A leitura de [`GLOSSARY.md`](GLOSSARY.md) e de `docs/` é **obrigatória e recorrente** — antes de
implementar uma tarefa e antes de revisar um PR, não apenas no onboarding. Ela evolui; manter-se
atualizado evita desvios durante a codificação.

- **[`GLOSSARY.md`](GLOSSARY.md)**: glossário da linguagem ubíqua e mapa dos contextos delimitados
  (Autenticação, Imóveis, Clientes, Proprietários, Atendimento, Períodos Ocupados, Relatórios
  Analíticos, Sincronização).
- **[`docs/adr/`](docs/adr/)**: decisões arquiteturais já tomadas e o porquê de cada uma — evita
  reabrir discussões já fechadas.
- **[`docs/guidelines/`](docs/guidelines/)**: diretrizes e padrões táticos para guiar implementações
  e code reviews.

---

## Linguagem Ubíqua

**Obrigatório:** use os termos definidos em `GLOSSARY.md` para nomear classes, métodos, variáveis,
módulos e descrições de teste. Nunca invente sinônimos, abreviações não listadas ou termos técnicos
da indústria (ex.: `Manager`, `Helper`, `DataService`).

Exemplos corretos:

- Entidades/estados: `Imovel`, `Proprietario`, `Lead`, `Hospede`, `HospedeAntigo`,
  `Atendimento`, `PeriodoOcupado`, `Estadia`, `PeriodoIndisponivel`
- Eventos: `CheckIn`, `CheckOut`
- Use cases: `RegisterCheckInUseCase`, `RegisterCheckOutUseCase`, `UndoRegisterStayCheckOutUseCase`
- Erros: `AppResult.Error(DomainError.StayPeriod.Overbooking)`, nunca `throw DomainException(...)`

**Inglês por padrão fora do domínio:** nome que não é (nem incorpora) termo do `GLOSSARY.md` é em
inglês; termo do glossário fica em português, palavra por palavra, sem acento e sem preposição
(`EstadiaDao`, `getEstadia`, `OrigemContato`; não `StayDao`/`getStay`). Vale para módulo, classe,
método, função, variável e parâmetro, sem exceção; o código legado com termos traduzidos (`Stay`,
`Property`, `LeadTenant`) migra para o alias do glossário. Regra completa em
[`docs/guidelines/0013-naming.md`](docs/guidelines/0013-naming.md#idioma).

---

## Convenções de Nomenclatura

| Artefato                    | Sufixo / padrão                                                                                                                              |
|-----------------------------|----------------------------------------------------------------------------------------------------------------------------------------------|
| Caso de uso                 | `<VerboInglês><TermoDeDomínio>UseCase` (ex: `RegisterCheckOutUseCase`, `WriteEstadiaUseCase`)                                                |
| Repositório (sincronização) | `<Agregado>SyncRepository` (classe concreta, sem `Impl`)                                                                                     |
| DataSource (só Room)        | `@Dao abstract class <Contexto>WriteDataSource` / `<Contexto>ReadDataSource`                                                                 |
| Erro                        | `AppResult` com `DomainError`/`ValidationErrors` (regra de domínio) ou `ApplicationError` (falha de infra), todos `BaseError`; nunca `throw` |
| ViewModel                   | `<Contexto>ViewModel`                                                                                                                        |
| UiState                     | `<Contexto>UiState`                                                                                                                          |
| Composable (tela)           | `<Contexto>Screen`                                                                                                                           |
| Composable (componente)     | `<Contexto>` ou nome descritivo sem sufixo                                                                                                   |
| Arquivo de teste            | `<ArquivoProducao>Test.kt` (ex: `PeriodoOcupadoRegistrationViewModelTest.kt`)                                                                |

---

## Skills de IA

Fornecidas pelo plugin `fst` (marketplace `skills`,
repo [Franco904/skills](https://github.com/Franco904/skills)).
Comandos com prefixo `/fst:` (ex.: `/fst:grill-me`, `/fst:tdd`, `/fst:pr`). Instalação e contrato com o
projeto: README do repo.

---

## Comandos Essenciais

### Desenvolvimento

```bash
make run                                                  # build + instala o APK debug (flavor dev) e abre o app
make hooks                                                # ativa o hook de pre-commit versionado (scripts/githooks/)
make format                                               # formata o diff da branch: quebra de linha (IDE) + ktlint (higiene, indentação, espaçamento) + saltos
make format FORMAT_IDE=off                                # idem, sem a IDE (é o que o CI roda)
make ci                                                   # make format + spotlessCheck (ktlint) + make test: o que o CI de PR verifica
make test                                                 # testes dos hooks, unitários, de arquitetura e de layout de código (sem device)
make test-hooks                                           # só os testes dos hooks do Claude Code
./gradlew :app:testDevDebugUnitTest --tests "*.NomeTest"  # teste unitário específico
make test-instrumented                                    # testes instrumentados (requer device)
make apk-release                                          # build + bundle release assinados
./gradlew signingReport                                   # verifica a assinatura
```

### QA

Rodam no aparelho conectado via `adb` (com mais de um, escolha pela posição em `adb devices`, ex.:
`make wifi DEVICE=2`). Arquivos gerados vão para a pasta `qa/`. `pull-db`/`push-db` exigem `sqlite3`
no host.

```bash
# Cenário
make pull-db DB=qa/cenario.db   # salva o banco do app para snapshot de cenário [sem param DB = qa/leasily_app_db.db]
make push-db DB=qa/cenario.db   # restaura um banco salvo com pull-db (mesmo schema) [sem param DB = qa/leasily_app_db.db]
make clear-data                 # limpa o storage dos apps dev e prod
make seed                       # gera qa/heavy.db com 20 mil registros por agregado (SEED=, BASE=, PUSH=1); abra no Database Inspector para EXPLAIN QUERY PLAN

# Aparelho
make wifi                       # alterna o Wi-Fi
make mobile-data                # alterna os dados móveis
make dark-mode                  # alterna o tema escuro
make grant-perms                # concede as permissões do app (notificações)
make revoke-perms               # revoga as permissões do app (o Android mata o processo junto)
make dont-keep-activities       # alterna "Não manter atividades" nas Dev Options
make kill                       # mata o app em background (simula morte do processo pelo SO)

# Evidência para issues
make bug-report                 # .zip com logcat, crashes, dumpsys, configuração do aparelho e banco do app
make screenshot                 # captura de tela (.png)
make video                      # grava a tela até Enter (.mp4, máx. 3 min)
```

Nota: `pull-db`, `push-db` e o banco do `bug-report` só funcionam no app dev
(`com.fstengineering.leasilycrm.dev`): o Android não permite ler o banco de um app release.
