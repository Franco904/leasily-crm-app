# Leasily CRM — Guia do Agente de IA

Ver @README.md para visão geral do app, pré-requisitos, stack, estrutura do projeto, linguagem
ubíqua, convenções de nomenclatura, arquitetura, e comandos essenciais.
Este arquivo cobre apenas o que é específico de como um agente de IA deve trabalhar neste
repositório.

Repositório do backend: `leasily-crm-server/`

---

## Janela de Contexto

Ao chegar a ~40% da janela de contexto (margem de ±10%, ou seja, de 30% a 50%), conclua a demanda em
andamento se ela couber na margem e sugira `/fst:handoff` numa linha. O handoff substitui a
compactação: a conversa continua em outra sessão, a partir do documento gerado.

---

## Mensagem final

A mensagem final ao dev deve ser um resumo curto: o que foi entregue, o que ficou sem conferir, as
decisões que dependem do dev e o que falta. O detalhe (arquivos, diffs, relatórios de subagente)
fica no commit, no PR ou no handoff.

O agente deve executar o que pode fazer, inclusive editar issue e marcar checkbox. Só a decisão do
dev e a ação que só o dev executa viram pendência, e o pedido deve vir completo, com o passo a
passo da ação manual.

---

## Escrita de documentos

Em prosa `.md`, regra ou requisito deve ser escrito como **"sujeito deve [ação]"** ou "sujeito não
deve [ação]": "o teste de domínio não deve importar o MockK", em vez de "não importa" ou "é proibido
importar". A descrição de fato continua no presente.

---

## Regras determinísticas

Regra determinística (Konsist, formatador, CI) vale para o projeto todo e é verificável por um
agente de IA sozinho: regra que ele não consegue verificar é regra que ele pode pular. Ao propor,
escrever ou revisar uma regra, decida o que ela proíbe pelo **critério mecânico**.

- **Critério mecânico:** o que separa o uso bom do ruim sem julgamento — nome, localização, tipo de
  declaração, produtor × consumidor, arrange × assert, leitura pontual × coletor lançado. Quando
  existe, codifique o critério e mantenha a API.
- **Banimento:** quando a fronteira entre o uso bom e o ruim exige julgamento, bana a API e proponha
  a alternativa objetiva.
- **Sem exceção:** a regra vale para o projeto todo, sem allowlist, `@Suppress` nem `@Disabled`. A
  regra que precisar de exceção deve ser redesenhada.
- **Legado primeiro:** o código que viola deve ser migrado antes da regra ligar; portanto, toda
  regra entra com 0 violações.

Ao desenhar uma regra, pergunte:

- Existe um critério mecânico que um teste automatizado consegue verificar?
- Se não, qual API banir, e qual é a alternativa que o agente usa no lugar?

---

## Guardrails

Os hooks de `scripts/hooks/` bloqueiam comandos destrutivos e a alteração dos arquivos guardrails.

- **Comando bloqueado:** o agente deve parar nele e sugerir ao dev que o execute no próprio chat da
  sessão, com o prefixo `!` (ex.: `! rmdir pasta/vazia`), em vez de contorná-lo por outro comando,
  ferramenta ou caminho.
- **Cada comando:** a sugestão deve trazer o comando completo, pronto para colar, e dizer em uma
  linha o motivo do bloqueio e o que o comando faz.
- **Várias sugestões:** o agente deve reuni-las na mensagem final, uma por bloqueio, e seguir com o
  que não depende delas.
- **Guardrail a editar:** o agente deve pedir ao dev que crie o interruptor e o apague ao terminar,
  e deve listar os arquivos que pretende alterar.

---

## Diretrizes e verificação

- **Antes de alterar código:** o agente deve invocar `/fst:standards` com `naming` e os slugs que a
  tarefa toca: a camada, `tests` (um só slug para todos os níveis de teste) e, quando couber,
  `interface-design` e `error-handling`. O slug é o nome do arquivo de `docs/standards/`
  (`presentation-layer`, `application-layer`), e o agente deve ler a base
  e o complemento de todos os slugs antes da primeira edição.
- **Ao concluir alteração em código de produção fora da `/fst:tdd`:** o agente deve invocar
  `/fst:verify`.

---

## Paralelismo

O dev autoriza, de forma durável, o uso de subagentes: o agente deve dividir o trabalho em frentes
independentes e rodá-las em paralelo, sem esperar pedido.

- **Quando:** a tarefa tem 2 ou mais frentes que não dependem uma da outra (arquivos ou
  repositórios distintos, pesquisa e implementação separadas). O agente deve disparar todas na
  mesma mensagem, em segundo plano, e usar o tempo de espera no que é só dele.
- **Quando não:** a frente depende do resultado da outra, ou as duas editam o mesmo arquivo. O
  agente não deve paralelizar o que se sobrepõe.
- **Prompt do subagente:** deve trazer o contexto completo, os arquivos que ele pode e não pode
  tocar, e o formato curto da resposta. O subagente não deve commitar nem fazer push; o agente
  principal revisa o resultado e commita com caminhos.
- **Worktree:** o subagente em worktree não commita (pois o Spotless falha). Quando houver worktree,
  o agente deve pedir patches e aplicá-los no repositório principal.

---

## Commits e PRs

- **Idioma:** sempre em português.
- **Só o commit é automático:** o agente deve commitar sem perguntar, na branch da tarefa (a da
  issue, quando houver). O agente não deve fazer push nem abrir PR sem o dev pedir; o merge é do dev.
  O agente deve sugerir o push e o PR na mensagem final.
- **Coautoria proibida:** nunca incluir `Co-Authored-By` (nem qualquer atribuição de autoria a IA)
  nas mensagens de commit ou marca d'água na descrição de PR.
- **Tipos de commit:** prefixe a mensagem com o tipo, ex: `fix: sobreposição de períodos na
  validação de overbooking`.
    - `feat`: nova funcionalidade ou melhoria em existente
    - `fix`: correção de bug
    - `refactor`: mesma funcionalidade, apenas melhoria de código/manutenção
    - `build`: afeta arquivos de build
    - `chore`: afeta arquivos auxiliares secundários (ex: lint, scripts)
    - `test`: testes automatizados de qualquer tipo/nível
    - `doc`: documentação markdown/html
- **Descrição:** extremamente concisa. Priorize concisão em detrimento de gramática.
- **Atomicidade:** cada commit deve conter uma única mudança logicamente coesa.
- **Formatador, linter e testes automatizados:** rode `make ci` antes de cada commit.
