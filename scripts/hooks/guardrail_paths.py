"""Caminhos que sustentam as regras do projeto: a lista que o hook e o CI compartilham."""

import posixpath

_FOLDERS = (
    "architecture",
    "codeLayout",
    "docs/guidelines",
    ".github/workflows",
    "scripts/format",
    "scripts/githooks",
    "scripts/hooks",
    "ci",
)
_FILES = ("Makefile", "build.gradle.kts", "settings.gradle.kts", ".claude/settings.json")
# Saída de build, que o git ignora, dentro de pasta guardada.
_BUILD_OUTPUTS = ("architecture/build", "codeLayout/build")
# Um destes em qualquer pasta altera as regras do formatador abaixo dela.
_FILES_AT_ANY_DEPTH = (".editorconfig",)


def is_guardrail(path: str) -> bool:
    """
    Se [path], relativo à raiz do repositório e separado por `/`, é um guardrail ou está dentro de
    um. A caixa é ignorada, porque o sistema de arquivos do macOS a ignora.
    """
    path = path.casefold()

    if _is_within(path, _BUILD_OUTPUTS):
        return False

    if posixpath.basename(path) in _folded(_FILES_AT_ANY_DEPTH) or path in _folded(_FILES):
        return True

    return _is_within(path, _FOLDERS)


def holds_guardrail(path: str) -> bool:
    """
    Se há guardrail de lugar fixo dentro de [path], relativo à raiz do repositório; vazio é a
    própria raiz.
    """
    prefix = path.casefold() + "/" if path else ""

    return any(entry.startswith(prefix) for entry in _folded(_FOLDERS + _FILES))


def _is_within(path: str, folders: tuple) -> bool:
    return any(path == folder or path.startswith(folder + "/") for folder in _folded(folders))


def _folded(paths: tuple) -> tuple:
    return tuple(path.casefold() for path in paths)
