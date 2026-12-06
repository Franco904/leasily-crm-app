---
name: retro
description: "Conduz uma retrospective de uma coding session."
disable-model-invocation: true
---

O usuário pediu uma **retrospective**. Você vai sugerir melhorias no **environment** do coding agent para melhorar execuções futuras.

## Passos

1. Chame a Skill tool com `writing-for-agents` para obter o style guide de steering files.

2. Leia as fontes primárias da session que o usuário especificar. Isso pode exigir buscar nos session logs desta máquina. Se o usuário não especificar uma session, use a atual por padrão.

3. Procure candidatos a melhoria nestas categorias.

- **Navigation**: quão fácil foi para o agent encontrar os arquivos certos? Há dependências ocultas entre arquivos? Um **navigation pointer** facilitaria? _Use quando_ a session demorou muito para encontrar alguma informação.
- **Automated checks**: existem automated checks que poderiam capturar os erros cometidos pelo agent? Linting, typing, tests, filesystem linters? Leia primeiro o check command do próprio repo (os scripts `lint`/`check` do `package.json`/build tool, o CI workflow), para que um check que já existe, mas está desconectado ou quebrado silenciosamente, seja o achado, e não uma reinvenção. Um repo sem **guardrail** (sem pre-commit hook e sem CI job rodando o comando de lint/typecheck/test) é um achado por si só: um repo sem lint é uma oportunidade perdida permanente, não um padrão neutro. _Use quando_ o agent cometeu um erro que um automated check poderia ter capturado, ou o repo não tem nenhum guardrail.
- **Coding standards**: o **reviewer agent** deveria receber uma nova regra para aplicar? Alguma regra existente deveria ser removida ou esclarecida? Classifique a violação primeiro: uma violação **mecânica** (um padrão sintático fixo, uma banned API, um import shape, uma regra de file location) ganha um check determinístico, sem exceção: uma custom rule no linter do próprio repo, um novo pre-commit hook ou um novo CI job, o que for mais barato dada a linguagem e o guardrail existente do repo. Por padrão, construa o check em vez de escrever a regra. Reserve o `CODING_STANDARDS.md` para **judgement calls** genuínas (consistência entre arquivos, "segue o estilo do código ao redor", qualquer coisa que nenhum guardrail jamais substituiria). _Use quando_ o reviewer agent deixou passar um erro.
- **Global AGENTS.md**: há steering instructions que deveriam ser movidas para os coding standards (ou automated checks)? _Use quando_ o arquivo AGENTS.md estiver particularmente grande, no repo OU no global scope do usuário.
- **Tool economy**: o agent fez tool calls caras que poderiam ser otimizadas? Há algum custom tooling (CLIs, MCPs) particularmente ineficiente em tokens? _Use quando_ o agent fez uma tool call cara.
- **No-ops**: procure instruções nos steering files que não modificam o comportamento do agent. _Use quando_ os steering files estiverem grandes e difíceis de manejar.
- **Information access**: procure oportunidades de ampliar o acesso do agent à informação. Fazer tee dos logs do dev server, acesso readonly a serviços de terceiros. _Use quando_ uma informação crucial não estava disponível para o agent.

4. Apresente esses candidatos ao usuário, em ordem de severidade.

## Referência

### Implementation vs Review

Lembre-se de que todo trabalho passa por duas etapas: implementation e review. O implementation agent sofre a maior **context pressure**. Ele é responsável por explorar, escrever código e depurar falhas.

O review agent sofre a menor context pressure: ele recebe um diff, então não precisa explorar. Muitas vezes não precisa escrever código nem depurar.

Isso significa que o review agent deve ser o responsável por impor os coding standards, não o implementation agent.

### Arquivos

Você tem acesso a vários arquivos no repo:

- `CLAUDE.md`/`AGENTS.md`: esses arquivos são enviados para a context window de qualquer agent trabalhando neste repo. Devem ser usados com extrema parcimônia, geralmente apenas para **navigation pointers** para outros arquivos.
- `CODING_STANDARDS.md`: este arquivo é lido durante o review, não durante a implementation. Adicione **navigation pointers** para pastas de docs se o arquivo de standards passar de 1.000 linhas.
- Docs: use docs como arquivos de referência, apontados por outros arquivos. Procure docs existentes antes de escrever novos.
- Skills: use skills para docs (já que a description delas entra na context window do agent) ou para user-invoked commands. Siga as orientações da skill `writing-for-agents`.
