#!/bin/sh
# Status line do Claude Code: barra de contexto (amarela a partir de 40%), modelo, nome do
# projeto e, fora da worktree principal, o slug da worktree.
# Requer jq.

input=$(cat)

model=$(echo "$input" | jq -r '.model.display_name // "Claude"')

cwd=$(echo "$input" | jq -r '.workspace.current_dir // .cwd // ""')

# Na worktree vinculada, o git-dir difere do git-common-dir
worktree=""
git_dirs=$(git -C "${cwd:-.}" rev-parse --path-format=absolute \
  --git-dir --git-common-dir --show-toplevel 2>/dev/null)
if [ -n "$git_dirs" ]; then
  { read -r git_dir; read -r common_dir; read -r toplevel; } <<EOT
$git_dirs
EOT
  if [ "$git_dir" != "$common_dir" ]; then
    worktree=" | ${toplevel##*/}"
  fi
fi

# Arredonda no `jq`: o `printf` rejeita o ponto decimal em locale de vírgula
used_int=$(echo "$input" | jq -r '.context_window.used_percentage // empty | round')

if [ -z "$used_int" ]; then
  printf "%s • Leasily CRM%s" "$model" "$worktree"
  exit 0
fi

bar_total=20
filled=$(( used_int * bar_total / 100 ))
empty=$(( bar_total - filled ))

bar=""
i=0
while [ $i -lt $filled ]; do
  bar="${bar}█"
  i=$(( i + 1 ))
done
i=0
while [ $i -lt $empty ]; do
  bar="${bar}░"
  i=$(( i + 1 ))
done

# Limiar do handoff (AGENTS.md, "Janela de Contexto")
if [ "$used_int" -ge 40 ]; then
  ctx=$(printf "\033[1;33m[%s] %d%%\033[0m" "$bar" "$used_int")
else
  ctx=$(printf "[%s] %d%%" "$bar" "$used_int")
fi

printf "%s • %s • Leasily CRM%s" "$ctx" "$model" "$worktree"
