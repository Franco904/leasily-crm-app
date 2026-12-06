"""
Caminhos que sustentam as regras do projeto, em duas listas:

- a do hook, os que o agente não deve escrever sem o interruptor: os que, alterados, desligam ou
  adulteram o próprio controle (workflows, hooks, `ci` e configurações do Claude Code);
- a do CI, a do hook mais os que o dev revisa no fim, pela label de liberação do job `Guardrails`.
"""

import fnmatch
import posixpath

_HOOK_FOLDERS = (".github/workflows", "scripts/githooks", "scripts/hooks", "ci")
_SETTINGS_FOLDER = ".claude"
_SETTINGS_NAME = "settings*.json"

_REVIEWED_FOLDERS = ("architecture", "codeLayout", "docs/guidelines", "scripts/format")
_REVIEWED_FILES = ("Makefile", "build.gradle.kts", "settings.gradle.kts")
# Saída de build, que o git ignora, dentro de pasta revisada.
_BUILD_OUTPUTS = ("architecture/build", "codeLayout/build")
# Um destes em qualquer pasta altera as regras do formatador abaixo dela.
_REVIEWED_FILES_AT_ANY_DEPTH = (".editorconfig",)


def is_hook_guardrail(path: str) -> bool:
    """
    Se [path], relativo à raiz do repositório e separado por `/`, está na lista do hook ou dentro
    de um item dela. A caixa é ignorada, porque o sistema de arquivos do macOS a ignora.
    """
    return _is_hook_guardrail(path.casefold())


def holds_hook_guardrail(path: str) -> bool:
    """
    Se há item da lista do hook, de lugar fixo, dentro de [path], relativo à raiz do repositório;
    vazio é a própria raiz.
    """
    path = path.casefold()
    prefix = path + "/" if path else ""

    return path in ("", _SETTINGS_FOLDER) or any(
        folder.startswith(prefix) for folder in _folded(_HOOK_FOLDERS)
    )


def is_ci_guardrail(path: str) -> bool:
    """
    Se [path], relativo à raiz do repositório e separado por `/`, está na lista do CI ou dentro de
    um item dela. A caixa é ignorada.
    """
    path = path.casefold()

    if _is_within(path, _BUILD_OUTPUTS):
        return False

    if posixpath.basename(path) in _folded(_REVIEWED_FILES_AT_ANY_DEPTH):
        return True

    return (
        path in _folded(_REVIEWED_FILES)
        or _is_within(path, _REVIEWED_FOLDERS)
        or _is_hook_guardrail(path)
    )


def _is_hook_guardrail(path: str) -> bool:
    is_settings = posixpath.dirname(path) == _SETTINGS_FOLDER and fnmatch.fnmatchcase(
        posixpath.basename(path), _SETTINGS_NAME
    )

    return is_settings or _is_within(path, _HOOK_FOLDERS)


def _is_within(path: str, folders: tuple) -> bool:
    return any(path == folder or path.startswith(folder + "/") for folder in _folded(folders))


def _folded(paths: tuple) -> tuple:
    return tuple(path.casefold() for path in paths)
