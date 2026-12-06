"""Mudança nos guardrails da lista do hook, que só passa com o interruptor que o dev alterna."""

import os
import re
from typing import Optional

import guardrail_paths
from preToolUse import git_command, invocations, protected_paths, shell_writes

_SWITCH = ".claude/guardrails-unlocked"
_WORKTREES = ".claude/worktrees/"
# Variável de ambiente que passa configuração ao `git`.
_HOOKS_PATH_VARIABLE = re.compile(r"GIT_CONFIG_\w*=.*core\.hookspath", re.IGNORECASE | re.DOTALL)


def how_to_release(project_dir: str) -> str:
    return (
        "Só o dev deve liberar, rodando `! make guardrails-toggle` na raiz do projeto "
        f"(`{project_dir}`), e rodando-o de novo ao terminar"
    )


def write_reason(path: str, project_dir: str) -> Optional[str]:
    """Motivo para negar a escrita em [path]; `None` quando ela passa."""
    written = protected_paths.written_path(path)

    if _is_unlocked(project_dir) or not _is_guarded(written, project_dir):
        return None

    return f"escrita em `{written}`, que é um guardrail"


def command_reason(commands: list, cwd: str, project_dir: str) -> Optional[str]:
    """Motivo para negar a linha lida em [commands] e rodada em [cwd]; `None` quando ela passa."""
    if _is_unlocked(project_dir):
        return None

    return _bypass_reason(commands, cwd) or _writing_reason(commands, cwd, project_dir)


def _bypass_reason(commands: list, cwd: str) -> Optional[str]:
    words = [word for command in commands for word in command.words]

    if any(_HOOKS_PATH_VARIABLE.match(word.text) for word in words):
        return "variável de ambiente que troca o `core.hooksPath`"

    for invocation in invocations.resolve(commands, cwd):
        reason = invocation.program == "git" and git_command.hook_bypass_reason(invocation)

        if reason:
            return reason

    return None


def _writing_reason(commands: list, cwd: str, project_dir: str) -> Optional[str]:
    for target in shell_writes.targets(commands, cwd, project_dir):
        if _is_guarded(target.path, project_dir):
            return f"comando que escreve em `{target.path}`, que é um guardrail"

        if target.takes_contents and _holds_guardrail(target.path, project_dir):
            return f"comando que altera `{target.path}`, que contém guardrails"

    return None


def _is_unlocked(project_dir: str) -> bool:
    return os.path.exists(os.path.join(project_dir, _SWITCH))


def _is_guarded(path: str, project_dir: str) -> bool:
    """Se [path], absoluto ou relativo ao projeto, é guardrail do projeto ou de uma worktree dele."""
    return any(
        guardrail_paths.is_hook_guardrail(inside) for inside in _inside_project(path, project_dir)
    )


def _holds_guardrail(path: str, project_dir: str) -> bool:
    return any(
        guardrail_paths.holds_hook_guardrail(inside)
        for inside in _inside_project(path, project_dir)
    )


def _inside_project(path: str, project_dir: str) -> list:
    """
    As formas de [path] relativas ao projeto, ou à worktree dele em que está, como escrito e com
    os links resolvidos; a raiz é vazia. Lista vazia quando fora do projeto.
    """
    absolute = os.path.join(project_dir, path)
    candidates = (os.path.normpath(absolute), os.path.realpath(absolute))
    roots = (os.path.normpath(project_dir), os.path.realpath(project_dir))

    return [
        _below_worktree(candidate[len(root) + 1:])
        for candidate in candidates
        for root in roots
        # O sistema de arquivos do macOS ignora a caixa.
        if (candidate + os.sep).casefold().startswith(root.casefold() + os.sep)
    ]


def _below_worktree(relative: str) -> str:
    if not relative.casefold().startswith(_WORKTREES):
        return relative

    _, _, below = relative[len(_WORKTREES):].partition(os.sep)

    return below
