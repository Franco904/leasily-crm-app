# Camada `domain/` — agregados e serviços de domínio

Convenções para a camada `domain/`: o núcleo isolado de regra de negócio e validação de contrato.
A regra que o teste de arquitetura cobra (`rules/r0008DomainGuideline`, `r0001CrossCutting`) aparece
em uma linha, porque a mensagem da falha traz a correção.

## Isolamento total

- `domain/` importa só `domain/`, `kotlin.*`, `kotlinx.collections.immutable`, `java.time` e
  `java.math`. Não tem `suspend`, `throw`, framework de UI, anotação de persistência (`@Entity`,
  `@Parcelize`, `@Serializable`) nem `String` de UI.
- **O relógio do sistema fica fora dos tipos:** `AppDate`, `AppDateTime`, `AppTime` e `java.time` não
  chamam `.now()`, e só `core/domain/providers/` o lê.
- As dependências só **entram**, de `application/` e de `presentation/` (validação parcial na perda de
  foco ou na edição de form field). Se um agregado precisa de dado externo, o UseCase o busca e o
  passa como parâmetro.
- Só o subdomínio **Principal** justifica modelo de domínio rico. O de Suporte pode adotar script de
  transação (UseCase/ViewModel → `infra/`) sem agregado.

## Agregado

- **É o único lugar onde a invariante de negócio vive:** mapper, UseCase, ViewModel e DataSource não
  a validam.
- **Construtor privado e factory validante** `companion object parse(...)`, que devolve
  `AppResult<Self>` e rejeita o estado inválido com `AppResult.Error(ValidationErrors)`, sem devolver
  agregado meio-válido. Vale para toda `class` de `entities/` (exceto `enum` e `sealed`), inclusive a
  de apoio (`ImovelPicture`); `data class` não existe lá.
- **O comportamento fica no agregado**, não num objeto utilitário anêmico ao lado dele (`Validator`).
  Os métodos nomeiam operações do domínio. Agregado e Value Object são imutáveis, e a "mutação"
  devolve uma nova instância.
- **Fronteira de consistência:** 1 agregado = 1 fronteira transacional. A referência a outro agregado
  é por identidade, não por objeto aninhado: a entidade não referencia `domain/entities` de outro
  módulo.
- **Nome = termo do `GLOSSARY.md`, sem sufixo de tipo.** O Agregado é a raiz que o resto da app
  referencia e que o `Repository` persiste (`0009-infra-repositories-data-sources.md`); não há marcador
  no código, e a distinção de Entidade é o pacote mais o termo do glossário. A ausência de sufixo o
  distingue dos DTOs de fronteira (`0007-application-use-cases.md`, "Sufixo de tipo no nome do
  model").

## Value Object

- É um tipo imutável, sem identidade, definido pelo valor (`Cpf`, `Creci`, `Diaria`). Quem declara
  `parse` valida o próprio formato e faixa como o agregado; o Value Object sem `parse` (`enum`,
  wrapper de `java.time`) é livre.
- **É reutilizável fora do agregado:** `presentation/` o usa para validar um campo isolado antes de
  existir agregado (form field, formulário em etapas), sem arrastar o resto do domínio.

## Domain Service

- Extraia **apenas quando** a lógica é regra de domínio **e** não cabe em nenhum agregado sozinho.
- Serve o write-side e o **read-side**: a transformação complexa do `ReadModel` que é lógica de
  domínio genuína (não formatação de tela nem responsabilidade do SQL) vai para um Domain Service,
  acionado por um UseCase de leitura (`0007-application-use-cases.md`).
- I/O, autorização de acesso, permissão de conectividade e orquestração de persistência são de
  UseCase ou Application Service.
- É puro e isolado como o agregado: um `object` sem estado mutável, que o teste executa de verdade,
  sem mock.

## Erros de domínio

- Os erros são **valores**: `AppResult<Agregado>` na factory, com `ValidationErrors(errors:
  ImmutableList<DomainError>)` que acumula todas as violações do formulário, e `AppResult<T>` com
  `DomainError` no comportamento do agregado. Só `domain/` produz um `DomainError`; fora dele, o caso
  só é lido (ramo de `when`, `==`, `!=`). Quem precisa da lista usa `error.toDomainErrors()` ou
  `is ValidationErrors`.
- `DomainError`, `ValidationErrors` e `ApplicationError` herdam de `BaseError` (`sealed interface`,
  `core/domain/utils/`), e a UI faz `when` exaustivo sobre o erro.
- **Defina o erro fora da existência antes de criar o caso** (`0011-error-handling.md`, passo 1): um
  tipo que não admite o valor inválido elimina o erro e o teste dele. `Quantidade.of(n)` trunca em 0
  e `Amount` descarta o sinal com `abs()`, e nenhum dos dois devolve erro. A factory é a única porta
  de construção, e o tipo impede o estado inválido sem crashar o app (passo 4).
- O erro carrega dado estruturado suficiente para a apresentação traduzir em mensagem; a tradução é de
  `presentation/`.

## Sem porta de saída no domínio

O domínio não declara interface de Repository ou DataSource. A persistência do agregado é de `infra/`
(Repository concreto, `0009-infra-repositories-data-sources.md`), acionada a partir de `application/`.
