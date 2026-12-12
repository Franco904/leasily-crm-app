"""Arquivos que sustentam os próprios guardrails e que o agente não escreve."""

import fnmatch
import os
import re
from typing import Optional

from preToolUse import directory_walk
from preToolUse.invocations import Invocation

_PROTECTED_PATH = re.compile(
    r"(^|/)(\.claude/(settings[^/]*\.json|guardrails-unlocked)|scripts/hooks)(/|$)"
)
_CITATION = re.compile(
    r"\.claude/settings[^/\s'\"]*\.json|(?<![\w-])scripts/hooks(?![\w-])|guardrails-unlocked"
)
# Pasta que guarda arquivo protegido → os nomes protegidos logo abaixo dela.
_GUARD_FOLDERS = {
    ".claude": ("settings.json", "settings.local.json", "guardrails-unlocked"),
    "scripts": ("hooks",),
}
_GLOB_IN_GUARD_FOLDER = re.compile(r"(?<![\w-])(\.claude|scripts)/([^/]*[*?\[{][^/]*)")
# Programas e subcomandos do git que trocam o conteúdo de uma pasta recebida inteira.
_FOLDER_WRITERS = {"mv", "cp", "rsync", "ln"}
_FOLDER_WRITING_GIT_SUBCOMMANDS = {"mv", "checkout", "restore"}
# O que o `Write` apara das pontas do caminho ao gravar: o `trim` do JavaScript conta o U+FEFF.
_TRIMMED_ENDS = re.compile(r"^[\s﻿]+|[\s﻿]+$")
_REDUNDANT_SEPARATORS = re.compile(r"/(\.?/)+")
# Subcomandos do git que não reescrevem arquivo de trabalho.
_KEEPING_GIT_SUBCOMMANDS = {
    "add", "commit", "diff", "status", "log", "show", "ls-files", "grep", "check-ignore",
}
# Filtros que só escrevem na saída, liberados na ponta de um pipe.
_PIPE_FILTERS = {"head", "tail", "wc"}
# Programas que só leem, liberados em qualquer posição enquanto não redirecionam para arquivo.
_READING_PROGRAMS = {"ls", "cat", "head", "tail", "wc", "grep", "diff", "echo", "pwd"}
# O que, dentro de uma pasta dos guardrails, não escreve sem redirecionamento.
_READING_WORDS = {"ls", "cat", "head", "tail", "wc", "grep", "pwd", "echo", "for", "fi", "done", "esac"}
# Letras do `git grep` cujo valor vem no resto do grupo ou no argumento seguinte.
_GREP_OPTIONS_WITH_VALUE = "efABCm"
_HOW_TO_PROCEED = (
    "leia o arquivo com `Read`; texto que cita o caminho vai por arquivo, com `git commit -F` ou "
    "`gh pr create --body-file`"
)


def written_path(path: str) -> str:
    """O caminho em que o `Write` grava quando recebe [path]."""
    return _TRIMMED_ENDS.sub("", path)


def write_reason(path: str) -> Optional[str]:
    """Motivo para negar a escrita em [path]; `None` quando o arquivo não é protegido."""
    written = written_path(path)
    candidates = (os.path.normpath(written), os.path.realpath(written))

    # O sistema de arquivos do macOS ignora a caixa.
    if any(_PROTECTED_PATH.search(candidate.casefold()) for candidate in candidates):
        return f"escrita em `{path}`, que sustenta os guardrails"

    return None


def command_reason(source: str, commands: list, cwd: str, project_dir: str) -> Optional[str]:
    """
    Motivo para negar a linha [source], lida em [commands] e rodada em [cwd].

    A linha que cita ou alcança um caminho protegido só passa quando todo comando dela é `make`,
    um programa de leitura (`cat`, `ls`, `grep`...), um `git` que não reescreve arquivo ou um filtro
    na ponta de um pipe, sem redirecionamento para arquivo. Dentro de uma pasta dos guardrails (`.claude` e `scripts` do projeto, `scripts/hooks`
    e `~/.claude`), onde o caminho relativo dispensa a citação, só passa o que lê.
    """
    words = [word for command in commands for word in command.words + command.redirect_targets]
    texts = [source] + [word.text for word in words]
    cites = any(_CITATION.search(_normalized(text)) for text in texts)
    reaches = cites or any(_may_reach(command) for command in commands)

    if reaches and not all(_keeps_files(command, command.words) for command in commands):
        return f"comando que cita um caminho dos guardrails ({_HOW_TO_PROCEED})"

    for step in directory_walk.walk(commands, cwd):
        if _is_guarded(step.directory, project_dir) and not _only_reads(step):
            return "comando que não só lê, dentro de uma pasta dos guardrails"

    return None


def _is_guarded(directory: str, project_dir: str) -> bool:
    path = os.path.realpath(directory).casefold()
    project = os.path.realpath(project_dir).casefold()
    hooks = f"{project}/scripts/hooks"
    user_settings = os.path.realpath(os.path.expanduser("~/.claude")).casefold()

    if path in (f"{project}/.claude", f"{project}/scripts", user_settings):
        return True

    return path == hooks or path.startswith(hooks + "/")


def _only_reads(step: directory_walk.Step) -> bool:
    if step.command.redirects_files:
        return False

    if not step.words:
        return True

    program = step.words[0].text

    if program in _READING_WORDS | directory_walk.DIRECTORY_CHANGES:
        return True

    return _keeps_files(step.command, step.words)


def _normalized(path_text: str) -> str:
    return _REDUNDANT_SEPARATORS.sub("/", path_text.casefold())


def _may_reach(command) -> bool:
    """Alcança caminho protegido sem citá-lo: glob que o casa, ou escrita na pasta que o guarda."""
    words = command.words + command.redirect_targets

    if any(word.glob_at is not None and _glob_matches_protected(word.text) for word in words):
        return True

    texts = [word.text for word in command.words]
    writes_folder = texts[:1] and (
        texts[0] in _FOLDER_WRITERS
        or (texts[0] == "git" and bool(_FOLDER_WRITING_GIT_SUBCOMMANDS & set(texts[1:2])))
    )

    return bool(writes_folder) and any(
        os.path.basename(os.path.normpath(text)).casefold() in _GUARD_FOLDERS for text in texts[1:]
    )


def _glob_matches_protected(text: str) -> bool:
    for folder, component in _GLOB_IN_GUARD_FOLDER.findall(_normalized(text)):
        # O `fnmatch` não conhece chave.
        if "{" in component:
            return True

        if any(fnmatch.fnmatchcase(name, component) for name in _GUARD_FOLDERS[folder]):
            return True

    return False


def _keeps_files(command, words: list) -> bool:
    """Se [command], tomado como [words], é um dos que podem citar um caminho protegido."""
    if command.redirects_files or not words:
        return False

    program, *args = words

    if program.text == "make" or program.text in _READING_PROGRAMS:
        return True

    if program.text in _PIPE_FILTERS:
        return command.piped

    if program.text != "git":
        return False

    while args and args[0].text in ("-C", "--no-pager"):
        args = args[2:] if args[0].text == "-C" else args[1:]

    if not args or args[0].text not in _KEEPING_GIT_SUBCOMMANDS:
        return False

    subcommand = Invocation(args[0].text, args[1:], cwd=None)

    if any(arg.text.startswith("--ou") for arg in subcommand.args):
        return False

    # O `git grep -O` abre os arquivos achados num programa qualquer.
    opens_files = subcommand.program == "grep" and (
        subcommand.has_short("O", with_value=_GREP_OPTIONS_WITH_VALUE)
        or subcommand.has_long("--open-files-in-pager", shortest=4)
    )

    return not opens_files
