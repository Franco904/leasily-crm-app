"""
Regras sobre o que descarta trabalho.

Leitura estática contra acidente, não sandbox: alias, função, variável com o nome de um arquivo e o
que um script ou outro interpretador executa (`bash x.sh`, `python3 -c`) ficam fora do alcance.
"""

from typing import Optional

from preToolUse import git_command
from preToolUse.invocations import Invocation
from preToolUse.removal_roots import RemovalRoots


def deny_reason(invocations: list, roots: RemovalRoots) -> Optional[str]:
    """Motivo para negar a primeira execução que descarta trabalho; `None` quando nenhuma o faz."""
    for invocation in invocations:
        reason = _invocation_reason(invocation, roots)

        if reason:
            return reason

    return None


def _invocation_reason(invocation: Invocation, roots: RemovalRoots) -> Optional[str]:
    if invocation.program in ("rm", "find") and invocation.may_expand_into_options():
        return f"`{invocation.program}` com expansão sem aspas, que pode virar opção destrutiva"

    if invocation.program == "rm":
        return _removal_reason(invocation, roots)

    if invocation.program == "find" and any(arg.text == "-delete" for arg in invocation.args):
        return "`find -delete`"

    if invocation.program == "git":
        return git_command.deny_reason(invocation)

    return None


def _removal_reason(removal: Invocation, roots: RemovalRoots) -> Optional[str]:
    if removal.runs_from_find:
        return "`find -exec rm`"

    options = removal.options()

    if any(option.dynamic for option in options):
        return "`rm` com opção que só se conhece na execução"

    is_recursive = (
        removal.has_short("r") or removal.has_short("R") or removal.has_long("--recursive", shortest=3)
    )

    if not is_recursive:
        return None

    if all(roots.contains(target, removal.cwd) for target in removal.operands()):
        return None

    return "`rm` recursivo fora de `build` e do scratchpad"
