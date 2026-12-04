"""Onde o `rm` recursivo pode apagar: `build` do projeto e o interior do scratchpad."""

import os
from dataclasses import dataclass
from typing import Optional

from preToolUse.shell_reader import GLOB_CHARS

_GLOB_CHARS = set(GLOB_CHARS)


@dataclass(frozen=True)
class RemovalRoots:
    project_dir: str
    scratchpad_dir: Optional[str]

    def contains(self, target, cwd: Optional[str]) -> bool:
        """
        Se tudo o que [target], resolvido a partir de [cwd], pode apagar está numa raiz.

        O próprio `build` está; o próprio scratchpad, não. Falso também quando não se sabe o que o
        alvo vira: expansão, chave, glob que casa `..` ou caminho relativo com [cwd] desconhecido.
        """
        if target.dynamic or target.braced:
            return False

        prefix, pattern = target.split_at_glob()

        if cwd is None and not os.path.isabs(target.path()):
            return False

        if _may_match_parent(pattern):
            return False

        path = os.path.realpath(os.path.join(cwd or os.sep, prefix or "."))
        # O que o glob casa fica abaixo do prefixo: o próprio scratchpad serve de prefixo.
        is_scratchpad_itself = not pattern and path == _real(self.scratchpad_dir)

        return self._is_in_build(path) or (
            _is_in(path, self.scratchpad_dir) and not is_scratchpad_itself
        )

    def _is_in_build(self, path: str) -> bool:
        project = os.path.realpath(self.project_dir)

        if not _is_in(path, project):
            return False

        return "build" in os.path.relpath(path, project).split(os.sep)


def _real(directory: Optional[str]) -> Optional[str]:
    return os.path.realpath(directory) if directory else None


def _may_match_parent(pattern: str) -> bool:
    if not pattern:
        return False

    # `.?`, `.*` e afins casam `..`.
    return any(
        part == ".." or (part.startswith(".") and _GLOB_CHARS & set(part))
        for part in pattern.split("/")
    )


def _is_in(path: str, directory: Optional[str]) -> bool:
    if not directory:
        return False

    root = os.path.realpath(directory)

    return os.path.commonpath([path, root]) == root
