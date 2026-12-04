"""Em que diretório cada comando de uma linha roda."""

import fnmatch
import os
from dataclasses import dataclass, replace

from preToolUse import invocations
from preToolUse.shell_reader import GLOB_CHARS

DIRECTORY_CHANGES = {"cd", "chdir", "pushd", "popd"}
# Nomes que um glob de `cd` é presumido casar quando pode casá-los.
_PRESUMED_NAMES = (".claude", "scripts", "hooks")


@dataclass
class Step:
    command: object
    # O programa e os argumentos, sem palavra-chave, atribuição e wrapper; vazio quando nada roda.
    words: list
    # O diretório em que o comando roda; no próprio `cd`, o diretório em que ele deixa a linha.
    directory: str


@dataclass(frozen=True)
class _Location:
    directory: str
    previous: str = None
    stack: tuple = ()


def walk(commands: list, cwd: str) -> list:
    """
    Um [Step] por comando, na ordem em que foram lidos.

    O `cd` dentro de subshell, substituição ou pipe não persiste fora dele. Alvo que só se conhece
    na execução mantém o diretório atual, e glob que pode casar uma pasta dos guardrails é
    presumido casar. O que `bash -c`, heredoc de shell e `env -C` fazem fica fora.
    """
    locations = {(): _Location(cwd)}
    steps = []

    for command in commands:
        words, _ = invocations.strip_prefixes(command.words)
        location = _location(locations, command.scope)
        changes = bool(words) and words[0].text in DIRECTORY_CHANGES

        if changes:
            moved = _move(location, words[0].text, words[1:])

            if not (command.piped or command.feeds_pipe):
                locations[command.scope] = moved

            location = moved

        steps.append(Step(command, words, location.directory))

    return steps


def _location(locations: dict, scope: tuple) -> _Location:
    if scope not in locations:
        locations[scope] = _location(locations, scope[:-1])

    return locations[scope]


def _move(location: _Location, program: str, args: list) -> _Location:
    if program == "popd":
        if not location.stack:
            return location

        *stack, directory = location.stack

        return _Location(directory, location.directory, tuple(stack))

    targets = [arg for arg in args if arg.text == "-" or not arg.text.startswith("-")]

    if targets and targets[-1].dynamic:
        return location

    if not targets:
        directory = os.path.expanduser("~")
    elif targets[-1].text == "-":
        directory = location.previous or location.directory
    else:
        directory = os.path.normpath(os.path.join(location.directory, _path(targets[-1])))

    moved = replace(location, directory=directory, previous=location.directory)

    if program == "pushd":
        return replace(moved, stack=location.stack + (location.directory,))

    return moved


def _path(target) -> str:
    if target.glob_at is None:
        return target.path()

    return "/".join(_presume(part) for part in target.path().split("/"))


def _presume(part: str) -> str:
    if not set(GLOB_CHARS) & set(part):
        return part

    for name in _PRESUMED_NAMES:
        # O `fnmatch` não conhece chave.
        if ("{" in part and name in part) or fnmatch.fnmatchcase(name, part):
            return name

    return part
