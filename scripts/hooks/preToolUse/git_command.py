"""O que um `git` descarta."""

import os
import subprocess
from dataclasses import replace
from typing import Optional

from preToolUse.invocations import Invocation

_GLOBAL_OPTIONS_WITH_VALUE = {"-c", "--git-dir", "--work-tree", "--namespace", "--config-env"}
_OTHER_REPOSITORY_OPTIONS = {"--git-dir", "--work-tree"}


def deny_reason(git: Invocation) -> Optional[str]:
    """Motivo para negar um `git` que descarta trabalho; `None` quando ele o preserva."""
    subcommand = _subcommand(git)

    if subcommand is None:
        return None

    if subcommand.program is None:
        return "subcomando do `git` que só se conhece na execução"

    check = _CHECKS.get(subcommand.program)

    if check is None:
        return None

    if any(arg.dynamic for arg in subcommand.args) or subcommand.may_expand_into_options():
        return f"`git {subcommand.program}` com argumento que só se conhece na execução"

    return check(subcommand)


def _subcommand(git: Invocation) -> Optional[Invocation]:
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
