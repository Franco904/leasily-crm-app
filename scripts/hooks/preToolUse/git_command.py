"""O que um `git` descarta."""

import os
import subprocess
from dataclasses import replace
from typing import Optional

from preToolUse.invocations import Invocation

_GLOBAL_OPTIONS_WITH_VALUE = {"-c", "--git-dir", "--work-tree", "--namespace", "--config-env"}
_OTHER_REPOSITORY_OPTIONS = {"--git-dir", "--work-tree"}
_HOOKS_PATH_KEY = "core.hookspath"
_CONFIG_WRITING_ACTIONS = {"set", "unset", "--unset", "--unset-all", "--add", "--replace-all"}
# No `commit`, o valor de `-u` e de `-S` só vem grudado na letra.
_ATTACHED_VALUE_OPTIONS = ("-u", "-S")


def deny_reason(git: Invocation) -> Optional[str]:
    """Motivo para negar um `git` que descarta trabalho; `None` quando ele o preserva."""
    run = subcommand(git)

    if run is None:
        return None

    if run.program is None:
        return "subcomando do `git` que só se conhece na execução"

    # A mensagem pode vir de `$(...)`: o argumento dinâmico não impede a conferência dos caminhos.
    if run.program == "commit":
        return _commit_reason(run)

    check = _CHECKS.get(run.program)

    if check is None:
        return None

    if any(arg.dynamic for arg in run.args) or run.may_expand_into_options():
        return f"`git {run.program}` com argumento que só se conhece na execução"

    return check(run)


def hook_bypass_reason(git: Invocation) -> Optional[str]:
    """Motivo para negar um `git` que pula ou troca os hooks do repositório; `None` sem nenhum."""
    run = subcommand(git)
    global_options = git.args[:len(git.args) - len(run.args) - 1] if run else git.args

    if any(_HOOKS_PATH_KEY in arg.text.casefold() for arg in global_options):
        return "`git` com outro `core.hooksPath`"

    if run is None:
        return None

    if run.has_long("--no-verify", shortest=len("--no-veri")):
        return "`git --no-verify`, que pula os hooks"

    if run.program == "commit" and _commit_skips_hooks(run):
        return "`git commit -n`, que pula os hooks"

    if run.program == "config" and _writes_hooks_path(run):
        return "`git config` que troca o `core.hooksPath`"

    return None


def _commit_skips_hooks(commit: Invocation) -> bool:
    args = [arg for arg in commit.args if not arg.text.startswith(_ATTACHED_VALUE_OPTIONS)]

    return replace(commit, args=args).has_short("n", with_value="mFCct")


def _writes_hooks_path(config: Invocation) -> bool:
    texts = [arg.text.casefold() for arg in config.args]

    if _HOOKS_PATH_KEY not in texts:
        return False

    # Sem ação de escrita, o `git config` só grava quando há um valor depois da chave.
    return bool(_CONFIG_WRITING_ACTIONS & set(texts)) or texts[-1] != _HOOKS_PATH_KEY


def subcommand(git: Invocation) -> Optional[Invocation]:
    """
    O subcomando como execução própria, no diretório que as opções globais definem. `program` é
    `None` quando o nome dele é dinâmico.
    """
    args, cwd = git.args, git.cwd

    while args and args[0].text.startswith("-"):
        option = args[0].text

        if option == "-C" and len(args) > 1:
            path = args[1].path()
            cwd = path if os.path.isabs(path) else cwd and os.path.join(cwd, path)
            args = args[2:]
            continue

        # Outro repositório ou outra árvore: a branch deixa de ser conferível.
        if option.split("=")[0] in _OTHER_REPOSITORY_OPTIONS:
            cwd = None

        args = args[2:] if option in _GLOBAL_OPTIONS_WITH_VALUE else args[1:]

    if not args:
        return None

    name = None if args[0].dynamic else args[0].text

    return replace(git, program=name, args=args[1:], cwd=cwd)


def _push_reason(push: Invocation) -> Optional[str]:
    texts = [arg.text for arg in push.args]
    has_forced_refspec = any(
        text.startswith("+") and texts[index - 1:index] != ["-o"] for index, text in enumerate(texts)
    )
    forces = push.has_short("f", with_value="o") or push.has_long("--force", shortest=4)

    if forces or has_forced_refspec:
        return "`git push` forçado (use `--force-with-lease`)"

    if push.has_long("--mirror", shortest=3):
        return "`git push --mirror`, que força e apaga refs do remoto"

    return None


def _reset_reason(reset: Invocation) -> Optional[str]:
    if reset.has_long("--hard", shortest=4):
        return "`git reset --hard`"

    return None


def _clean_reason(clean: Invocation) -> Optional[str]:
    if clean.has_short("f", with_value="e") or clean.has_long("--force", shortest=3):
        return "`git clean -f`"

    return None


def _commit_reason(commit: Invocation) -> Optional[str]:
    """O `git commit` sem caminhos leva tudo o que está no stage, inclusive o que não é da tarefa."""
    texts = [arg.text for arg in commit.args]
    # `-u<modo>` e `-S<chave>` levam o valor grudado: as letras dele não são opções.
    options = replace(
        commit, args=[arg for arg in commit.args if not arg.text.startswith(_ATTACHED_VALUE_OPTIONS)]
    )

    if options.has_short("i", with_value="mFCct") or options.has_long("--include", shortest=4):
        return (
            "`git commit -i`, que leva o stage inteiro além dos `-- <caminhos>`; "
            "tire o `-i` e passe só `-- <caminhos>` (sem `-i`, o commit leva só eles)"
        )

    if "--" in texts and texts.index("--") < len(texts) - 1:
        return None

    only = options.has_short("o", with_value="mFCct") or options.has_long("--only", shortest=4)

    if only and commit.has_long("--amend", shortest=4):
        return None

    if _is_merging(commit.cwd):
        return None

    return "`git commit` sem `-- <caminhos>`, que leva tudo o que está no stage"


def _is_merging(directory: Optional[str]) -> bool:
    """Se há um merge em andamento em [directory], que só aceita o commit sem caminhos."""
    if directory is None:
        return False

    result = subprocess.run(
        ["git", "-C", directory, "rev-parse", "--git-path", "MERGE_HEAD"],
        capture_output=True,
        text=True,
        check=False,
    )

    return result.returncode == 0 and os.path.exists(os.path.join(directory, result.stdout.strip()))


def _branch_reason(branch: Invocation) -> Optional[str]:
    def has(letter: str) -> bool:
        return branch.has_short(letter, with_value="u")

    forces = has("f") or branch.has_long("--force", shortest=4)
    deletes = has("d") or branch.has_long("--delete", shortest=3)

    if not (has("D") or (deletes and forces)):
        return None

    is_remote = has("r") or branch.has_long("--remotes", shortest=9)
    prefix = "refs/remotes/" if is_remote else "refs/heads/"

    for name in (arg.text for arg in branch.args if not arg.text.startswith("-")):
        if _may_lose_commits(prefix + name, branch.cwd):
            return f"exclusão forçada de `{name}`, com commit ausente de todo remoto ou não conferível"

    return None


def _may_lose_commits(ref: str, directory: Optional[str]) -> bool:
    if directory is None:
        return True

    result = subprocess.run(
        ["git", "-C", directory, "rev-list", "--max-count=1", ref, "--not", "--remotes", "--"],
        capture_output=True,
        text=True,
        check=False,
    )

    return result.returncode != 0 or bool(result.stdout.strip())


_CHECKS = {
    "push": _push_reason,
    "reset": _reset_reason,
    "clean": _clean_reason,
    "branch": _branch_reason,
}
