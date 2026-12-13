#!/usr/bin/env bash
# Roda a skill `review-code` sobre um PR já baixado e imprime o resultado em JSON.
#
# Uso: run-review.sh <pasta do PR> <pasta de contexto> <pasta do plugin fst>
# A pasta de contexto deve ter `diff.patch`, `commits.txt` e `issues.md`.
#
# O código do PR não é confiável: o Claude só lê, confinado às três pastas, e não carrega hook,
# configuração, servidor MCP nem `AGENTS.md` da pasta dele. O `--bare` não serve aqui, porque tira do
# modelo a ferramenta `Skill`.
set -euo pipefail

pr=$1
context=$2
plugin=$3
here=$(cd "$(dirname "$0")" && pwd)

cd "$pr"

{
    cat "$here/prompt.md"
    printf '\nPasta de contexto: %s\nPasta do plugin: %s\n' "$context" "$plugin"
} | CLAUDE_CODE_DISABLE_CLAUDE_MDS=1 claude --print \
    --restricted \
    --setting-sources "" \
    --strict-mcp-config \
    --no-session-persistence \
    --plugin-dir "$plugin" \
    --add-dir "$context" "$plugin" \
    --tools "Read,Grep,Glob,Skill" \
    --allowedTools "Skill(fst:review-code),Skill(fst:standards)" \
    --permission-mode dontAsk \
    --model claude-opus-5-5 \
    --effort medium \
    --max-budget-usd 5 \
    --output-format json \
    --json-schema "$(cat "$here/findings.schema.json")"
