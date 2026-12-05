#!/usr/bin/env bash
# Lista os .kt do diff da branch (scripts/format/ratchet-base.sh), um por linha, incluindo
# alterações não commitadas e arquivos novos.
set -euo pipefail

root="$(git rev-parse --show-toplevel)"
cd "$root"

base="$("$root/scripts/format/ratchet-base.sh")"
{
    git diff --name-only --diff-filter=d "$base" -- '*.kt'
    git ls-files --others --exclude-standard -- '*.kt'
} | sort -u
