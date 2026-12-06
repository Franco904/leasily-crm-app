"""O que uma linha de comando de fato executa, e o que se pode perguntar sobre cada execução."""

import os
import re
from dataclasses import dataclass
from typing import Optional

from preToolUse import shell_reader
from preToolUse.shell_reader import UnreadableCommand, Word

_SHELLS = {"bash", "sh", "zsh", "dash", "ksh"}
_SHELL_LONG_OPTIONS_WITH_VALUE = {"--rcfile", "--init-file"}
_FIND_ACTIONS = {"-exec", "-execdir", "-ok", "-okdir"}
_DIRECTORY_CHANGES = {"cd", "chdir", "pushd", "popd"}
# O que se ignora antes do programa: palavras do shell e prefixos do zsh.
_IGNORED_PREFIXES = shell_reader.KEYWORDS | {"}", "coproc", "-", "noglob", "nocorrect"}
_ASSIGNMENT = re.compile(r"[A-Za-z_]\w*(\[[^]]*\])?\+?=")
# Wrapper → opções que consomem o argumento seguinte.
_WRAPPERS = {
    "sudo": {"-u", "-g", "-C", "-h", "-p", "-r", "-t", "-U", "-D", "-R", "-T", "--user", "--group", "--chdir"},
    "env": {"-u", "-C", "--unset", "--chdir"},
    "command": set(),
    "builtin": set(),
    "exec": {"-a"},
    "nohup": set(),
    "time": {"-o", "-f", "--output", "--format"},
    "nice": {"-n", "--adjustment"},
    "timeout": {"-s", "-k", "--signal", "--kill-after"},
    "caffeinate": {"-t", "-w"},
    "repeat": set(),
    "stdbuf": {"-i", "-o", "-e"},
    "xargs": {
        "-I", "-J", "-n", "-P", "-L", "-s", "-E", "-R", "-S", "-a", "-d",
        "--max-args", "--max-procs", "--max-lines", "--max-chars", "--arg-file", "--delimiter",
    },
}
# Opções longas sem valor. Qualquer outra, sem `=`, não diz se consome o argumento seguinte.
_FLAG_LONG_OPTIONS = {
    "--", "--ignore-environment", "--null", "--no-run-if-empty", "--verbose", "--preserve-env",
    "--preserve-status", "--foreground",
}
# Wrappers com um argumento posicional antes do programa: a duração e o número de repetições.
_WRAPPERS_WITH_ARGUMENT = {"timeout", "repeat"}
_CHDIR_OPTIONS = {"env": {"-C", "--chdir"}, "sudo": {"-D", "--chdir"}}


@dataclass
class Invocation:
    """Um programa que a linha roda. "Opção" é argumento iniciado por `-` antes de `--`."""

    program: str
    args: list
    # `None` quando um comando anterior ou um wrapper mudou o diretório e não se sabe para onde.
    cwd: Optional[str]
    runs_from_find: bool = False

    def options(self) -> list:
        return [arg for arg in self._before_end() if arg.text.startswith("-")]

    def operands(self) -> list:
        before = self._before_end()
        after = self.args[len(before) + 1:]

        return [arg for arg in before if not arg.text.startswith("-")] + after

    def has_short(self, letter: str, with_value: str = "") -> bool:
        """A opção curta [letter], agrupada ou não; o que segue uma de [with_value] é valor dela."""
        skips = False

        for option in (arg.text for arg in self._before_end()):
            if skips:
                skips = False
                continue

            if not option.startswith("-") or option.startswith("--"):
                continue

            for index, current in enumerate(option[1:], start=1):
                if current == letter:
                    return True

                if current in with_value:
                    skips = index == len(option) - 1
                    break

        return False

    def has_long(self, name: str, shortest: int) -> bool:
        """A opção longa [name], inclusive abreviada até [shortest] caracteres."""
        written = (option.text.split("=")[0] for option in self.options())

        return any(len(option) >= shortest and name.startswith(option) for option in written)

    def may_expand_into_options(self) -> bool:
        """Algum argumento tem expansão sem aspas ou chave, que o shell pode transformar em opção."""
        return any(
            arg.splits or (arg.braced and ("," in arg.text or ".." in arg.text))
            for arg in self._before_end()
        )

    def _before_end(self) -> list:
        texts = [arg.text for arg in self.args]

        if "--" in texts:
            return self.args[:texts.index("--")]

        return self.args


def resolve(commands: list, cwd: Optional[str]) -> list:
    """
    Os programas que [commands], rodados em [cwd], executam: sem palavra-chave, atribuição e
    wrapper, e com o que vem dentro de `bash -c`, heredoc de shell e `find -exec`.

    Levanta [UnreadableCommand], com o motivo, quando algo só se conhece na execução: `eval`, nome
    de programa dinâmico ou shell que lê um script de fora.
    """
    found = []

    for command in commands:
        resolved = _resolve_command(command, command.words, cwd)
        found += resolved

        if resolved and resolved[0].program in _DIRECTORY_CHANGES:
            cwd = None

    return found


def _resolve_command(command, words: list, cwd: Optional[str]) -> list:
    words, changes_directory = strip_prefixes(words)

    if not words:
        return []

    cwd = None if changes_directory else cwd
    program, *args = words
    name = os.path.basename(program.text)

    if program.dynamic or (program.glob_at is not None and name not in ("[", "[[")):
        raise UnreadableCommand("nome de comando que só se conhece na execução")

    if name == "eval" or (name in ("source", ".") and any(arg.dynamic for arg in args[:1])):
        raise UnreadableCommand(f"`{name}` de conteúdo que o hook não lê")

    invocation = Invocation(name, args, cwd)

    if name in _SHELLS:
        return [invocation, *_resolve_shell(command, invocation)]

    if name == "find":
        return [invocation, *_resolve_find(command, invocation)]

    return [invocation]


def strip_prefixes(words: list) -> tuple:
    """
    O programa e os argumentos em [words], sem palavra-chave, atribuição e wrapper, e se algum
    wrapper muda o diretório dele. Levanta [UnreadableCommand] em wrapper que não se consegue ler.
    """
    changes_directory = False

    while words:
        text = words[0].text
        name = os.path.basename(text)

        if text in _IGNORED_PREFIXES or _ASSIGNMENT.match(text):
            words = words[1:]
        elif text == "function":
            words = words[2:]
        elif name in _WRAPPERS:
            words, wrapper_changes_directory = _strip_wrapper(name, words[1:])
            changes_directory = changes_directory or wrapper_changes_directory
        else:
            break

    return words, changes_directory


def _strip_wrapper(name: str, args: list) -> tuple:
    changes_directory = False

    while args and args[0].text.startswith("-"):
        option = args[0].text
        enabled, takes_next = _read_option(option, with_value=_WRAPPERS[name])
        is_unknown = option.startswith("--") and "=" not in option and not takes_next

        if is_unknown and option not in _FLAG_LONG_OPTIONS:
            raise UnreadableCommand(f"opção `{option}` do `{name}`, que o hook não conhece")

        if name == "env" and enabled & {"-S", "--split-string"}:
            raise UnreadableCommand("`env -S`, que o hook não lê")

        # `command -v` só consulta: nada roda.
        if name == "command" and enabled & {"-v", "-V"}:
            return [], changes_directory

        changes_directory = changes_directory or bool(enabled & _CHDIR_OPTIONS.get(name, set()))
        args = args[2:] if takes_next else args[1:]

    if name in _WRAPPERS_WITH_ARGUMENT:
        args = args[1:]

    if name == "xargs" and args:
        # O que chega pelo stdin vira argumento que ninguém conhece antes da execução.
        args = args + [Word("<stdin>", dynamic=True)]

    return args, changes_directory


def _read_option(argument: str, with_value: set) -> tuple:
    """Opções que [argument] liga, agrupadas ou não, e se o argumento seguinte é o valor de uma."""
    if argument.startswith("--"):
        return {argument.split("=")[0]}, argument in with_value

    enabled = set()

    for index, letter in enumerate(argument[1:], start=1):
        enabled.add("-" + letter)

        if "-" + letter in with_value:
            is_last = index == len(argument) - 1

            return enabled, is_last

    return enabled, False


def _resolve_shell(command, shell: Invocation) -> list:
    scripts = _shell_scripts(command, shell.args)

    if scripts is None:
        raise UnreadableCommand(f"`{shell.program}` que lê de um script que o hook não resolve")

    return [found for script in scripts for found in resolve(shell_reader.parse(script), shell.cwd)]


def nested_scripts(command, words: list) -> list:
    """
    Os textos que [command], tomado como [words], entrega a um shell e o hook consegue ler; vazio
    quando ele não é um shell ou lê o script de fora.
    """
    if not words or os.path.basename(words[0].text) not in _SHELLS:
        return []

    return _shell_scripts(command, words[1:]) or []


def _shell_scripts(command, args: list) -> Optional[list]:
    """Textos que o shell executa e o hook consegue ler; `None` quando há um que ele não lê."""
    runs_string = False
    reads_stdin = False
    remaining = iter(args)

    for arg in remaining:
        if arg.text in ("--version", "--help"):
            return []

        if arg.text.startswith("--"):
            if arg.text in _SHELL_LONG_OPTIONS_WITH_VALUE:
                next(remaining, None)
        elif arg.text.startswith(("-", "+")):
            runs_string = runs_string or (arg.text.startswith("-") and "c" in arg.text)
            reads_stdin = reads_stdin or (arg.text.startswith("-") and "s" in arg.text)

            if arg.text.endswith(("o", "O")):
                next(remaining, None)
        elif reads_stdin and not runs_string:
            # Com `-s`, os posicionais são argumentos: o script vem do stdin.
            break
        else:
            # O primeiro posicional é a string do `-c` ou o arquivo de script, que não é lido.
            if arg.dynamic:
                return None

            return [arg.text] if runs_string else []

    if command.inputs:
        return command.inputs

    if command.piped or command.reads_file:
        return None

    return []


def _resolve_find(command, find: Invocation) -> list:
    found = []
    remaining = iter(find.args)

    for arg in remaining:
        if arg.text not in _FIND_ACTIONS:
            continue

        words = []

        for word in remaining:
            if word.text in (";", "+"):
                break

            words.append(word)

        for invocation in _resolve_command(command, words, find.cwd):
            invocation.runs_from_find = True
            found.append(invocation)

    return found
