"""Leitura estática de uma linha de comando do shell, sem executar nem expandir nada."""

import os
import re
from dataclasses import dataclass, field
from typing import Optional

GLOB_CHARS = "*?[{"
_UNCLOSED = "comando com aspas, substituição ou heredoc sem fechamento"
_BLANKS = " \t"
_WORD_ENDS = " \t\n;&|()<>"
_VARIABLE = re.compile(r"\$([A-Za-z_]\w*|[0-9@*#?$!-])")
_ANSI_C_STRING = re.compile(r"\$'(\\.|[^'\\])*'", re.DOTALL)
_HOME_PREFIX = re.compile(r"~(?=[/ \t\n;&|()<>]|$)")
_ARRAY_ASSIGNMENT = re.compile(r"[A-Za-z_]\w*(\[[^]]*\])?\+?=")
# Palavras do shell depois das quais ainda vem um comando.
KEYWORDS = {"if", "then", "else", "elif", "do", "while", "until", "!", "{"}
_BEFORE_COMMAND = KEYWORDS | {"time"}


class UnreadableCommand(Exception):
    """Linha, ou parte dela, cujo efeito não se conhece sem executar. A mensagem é o motivo."""


@dataclass
class Word:
    text: str = ""
    # Tem expansão: o valor só existe na execução.
    dynamic: bool = False
    # Posição em `text` do primeiro caractere de glob fora de aspas.
    glob_at: Optional[int] = None
    quoted: bool = False
    # Expansão fora de aspas: o valor pode virar várias palavras, inclusive opções.
    splits: bool = False
    # Tem `{` fora de aspas, que o shell pode expandir em várias palavras.
    braced: bool = False
    expands_home: bool = False

    def path(self) -> str:
        """O texto como caminho, com o `~` expandido quando o shell o expande."""
        return os.path.expanduser(self.text) if self.expands_home else self.text

    def split_at_glob(self) -> tuple:
        """
        [path] dividido no componente do primeiro glob: o diretório literal antes dele e o padrão
        a partir dele. O padrão é vazio quando não há glob.
        """
        path = self.path()

        if self.glob_at is None:
            return path, ""

        glob_at = self.glob_at + len(path) - len(self.text)
        start = path.rfind("/", 0, glob_at) + 1

        return path[:start], path[start:]


@dataclass
class Command:
    words: list = field(default_factory=list)
    # Tem redirecionamento que não seja para `/dev/null` nem entre descritores; heredoc conta.
    redirects_files: bool = False
    redirect_targets: list = field(default_factory=list)
    # Destinos de redirecionamento que escrevem em arquivo.
    write_targets: list = field(default_factory=list)
    # O stdin vem de um arquivo (`<`).
    reads_file: bool = False
    # O stdin vem do comando anterior (`|`).
    piped: bool = False
    # O stdout vai para o comando seguinte.
    feeds_pipe: bool = False
    # Subshells e substituições que envolvem o comando, de fora para dentro.
    scope: tuple = ()
    # Corpos de heredoc e here-string, que um shell sem script executaria.
    inputs: list = field(default_factory=list)


def parse(source):
    """
    Todos os comandos simples de [source], inclusive os de subshell e de substituição.

    Texto entre aspas e corpo de heredoc são dado: só as substituições que o shell executaria
    dentro deles viram comando. Levanta [UnreadableCommand] quando algo fica sem fechamento.
    """
    commands = []
    _Reader(source, commands).read_list(closing=None)
    return commands


def _discards(operator, target):
    """O redirecionamento que não toca arquivo: duplica um descritor ou descarta em `/dev/null`."""
    is_descriptor = operator in (">&", "<&") and (target.text.isdigit() or target.text == "-")

    return is_descriptor or target.text == "/dev/null"


@dataclass
class _Heredoc:
    delimiter: str
    strips_tabs: bool
    expands: bool
    command: Command


class _Reader:
    def __init__(self, source, commands, scope=()):
        self.source = source
        self.commands = commands
        self.scope = scope
        self.position = 0

    def read_list(self, closing):
        """Lê comandos até o fim ou até [closing] (`)`) que não tenha par aberto nesta lista."""
        command = Command()
        heredocs = []
        depth = 0
        open_cases = 0
        while self.position < len(self.source):
            char = self.source[self.position]
            in_test = self._is_in_test(command)
            if char in _BLANKS:
                self.position += 1
            elif self._skip("\\\n"):
                pass
            elif char == "#":
                self._skip_comment()
            elif char == "\n":
                self.position += 1
                self._read_heredoc_bodies(heredocs)

                # Depois de um `|`, a quebra de linha não encerra o comando que ainda vem.
                if command.words or command.redirects_files or command.inputs:
                    command = self._finish(command)
            elif in_test and char in "&|()<>":
                command.words.append(Word(self._read_operator_run()))
            elif self.source.startswith(("<(", ">("), self.position):
                command.words.append(self._read_word())
            elif char in "<>" or self.source.startswith("&>", self.position):
                self._read_redirection(command, heredocs)
            elif char in ";&|":
                is_pipe = char == "|" and not self.source.startswith("||", self.position)
                self._read_operator_run(";&|")
                command.feeds_pipe = is_pipe
                command = self._finish(command)
                command.piped = is_pipe
            elif self._is_arithmetic(command):
                self._read_data_list()
            elif char == "(":
                self.position += 1
                depth += 1
                command = self._finish(command)
                self.scope += (object(),)
            elif char == ")":
                self.position += 1
                if depth == 0 and closing == ")" and not open_cases:
                    self._finish(command)
                    return
                # Sem par, o `)` fecha um padrão de `case`, que não é comando.
                command = self._finish(command) if depth else Command()
                self.scope = self.scope[:-1] if depth else self.scope
                depth = max(depth - 1, 0)
            else:
                at_command = self._is_at_command_position(command)
                word = self._read_word()
                command.words.append(word)
                if at_command and not word.quoted:
                    open_cases += {"case": 1, "esac": -1}.get(word.text, 0)
        if closing or heredocs:
            raise UnreadableCommand(_UNCLOSED)
        self._finish(command)

    def _finish(self, command):
        if command.words or command.redirects_files or command.inputs:
            command.scope = self.scope
            self.commands.append(command)
        return Command()

    def _is_arithmetic(self, command):
        """`((` em posição de comando, ou depois de `for`, fechado por `))`."""
        after_for = [word.text for word in command.words] == ["for"]

        if not self.source.startswith("((", self.position):
            return False

        if not (after_for or self._is_at_command_position(command)):
            return False

        start = self.position
        body = _Reader(self.source, [])
        body.position = start

        try:
            inner = body._read_balanced("(", ")")
        except UnreadableCommand:
            return False

        return inner.startswith("(") and inner.endswith(")")

    def _read_data_list(self):
        """Consome um `(...)` que é dado: dele, só as substituições viram comando."""
        self._nested(self._read_balanced("(", ")")).read_expansions()

    def _nested(self, source):
        """Leitor de um texto de dentro deste, num escopo próprio."""
        return _Reader(source, self.commands, self.scope + (object(),))

    def _read_substitution(self):
        """Lê, num escopo próprio, a lista de comandos até o `)` que a fecha."""
        outer = self.scope
        self.scope += (object(),)
        self.read_list(closing=")")
        self.scope = outer

    @staticmethod
    def _is_at_command_position(command):
        return all(word.text in _BEFORE_COMMAND for word in command.words)

    @classmethod
    def _is_in_test(cls, command):
        texts = [word.text for word in command.words]
        if "[[" not in texts or "]]" in texts:
            return False
        return cls._is_at_command_position(Command(words=command.words[:texts.index("[[")]))

    def _skip(self, text):
        if not self.source.startswith(text, self.position):
            return False
        self.position += len(text)
        return True

    def _skip_comment(self):
        end = self.source.find("\n", self.position)
        self.position = len(self.source) if end < 0 else end

    def _read_operator_run(self, chars="&|()<>"):
        start = self.position
        while self.position < len(self.source) and self.source[self.position] in chars:
            self.position += 1
        return self.source[start:self.position]

    def _read_redirection(self, command, heredocs):
        previous = command.words[-1] if command.words else None
        if previous and previous.text.isdigit() and self.source[self.position - 1] == previous.text[-1]:
            command.words.pop()
        if self._skip("<<<"):
            command.redirects_files = True
            command.inputs.append(self._read_target().text)
        elif self._skip("<<"):
            command.redirects_files = True
            strips_tabs = self._skip("-")
            delimiter = self._read_target()
            heredocs.append(_Heredoc(delimiter.text, strips_tabs, not delimiter.quoted, command))
        else:
            operator = self._read_operator_run("<>&|")
            command.reads_file = command.reads_file or operator == "<"
            target = self._read_target()
            command.redirect_targets.append(target)
            command.redirects_files = command.redirects_files or not _discards(operator, target)

            if ">" in operator and not _discards(operator, target):
                command.write_targets.append(target)

    def _read_target(self):
        while self.position < len(self.source) and self.source[self.position] in _BLANKS:
            self.position += 1
        word = self._read_word()
        if not word.text and not word.quoted:
            raise UnreadableCommand(_UNCLOSED)
        return word

    def _read_heredoc_bodies(self, heredocs):
        for heredoc in heredocs:
            lines = []
            while True:
                if self.position >= len(self.source):
                    raise UnreadableCommand(_UNCLOSED)
                end = self.source.find("\n", self.position)
                end = len(self.source) if end < 0 else end
                line = self.source[self.position:end]
                self.position = end + 1
                if heredoc.strips_tabs:
                    line = line.lstrip("\t")
                if line == heredoc.delimiter:
                    break
                lines.append(line)
            body = "\n".join(lines)
            heredoc.command.inputs.append(body)
            if heredoc.expands:
                self._nested(body).read_expansions()
        heredocs.clear()

    def read_expansions(self):
        """Lê só as substituições de um texto em que aspas não protegem nada."""
        while self.position < len(self.source):
            char = self.source[self.position]
            if char == "\\":
                self.position += 2
            elif char == "$":
                self._read_dollar(Word())
            elif char == "`":
                self._read_backticks(Word())
            else:
                self.position += 1

    def _read_word(self):
        word = Word(expands_home=_HOME_PREFIX.match(self.source, self.position) is not None)
        if self.source.startswith("~", self.position) and not word.expands_home:
            # `~usuário`, `~+` e `~"x"`: o que o shell põe no lugar o hook não sabe.
            word.dynamic = True
        while self.position < len(self.source):
            char = self.source[self.position]
            if not word.text and self.source.startswith(("<(", ">("), self.position):
                self.position += 2
                self._read_substitution()
                word.dynamic = True
                word.text = "<()"
            elif char == "(" and not word.quoted and _ARRAY_ASSIGNMENT.fullmatch(word.text):
                self._read_data_list()
            elif char in _WORD_ENDS:
                break
            elif self._skip("\\\n"):
                pass
            elif char == "\\":
                word.text += self.source[self.position + 1:self.position + 2]
                word.quoted = True
                self.position += 2
            elif char == "'":
                word.text += self._read_until("'")
                word.quoted = True
            elif char == '"':
                self._read_double_quotes(word)
            elif char in "$`":
                was_dynamic, word.dynamic = word.dynamic, False
                self._read_dollar(word) if char == "$" else self._read_backticks(word)
                word.splits = word.splits or word.dynamic
                word.dynamic = word.dynamic or was_dynamic
            else:
                word.braced = word.braced or char == "{"
                if char in GLOB_CHARS and word.glob_at is None:
                    word.glob_at = len(word.text)
                word.text += char
                self.position += 1
        return word

    def _read_until(self, closing):
        end = self.source.find(closing, self.position + 1)
        if end < 0:
            raise UnreadableCommand(_UNCLOSED)
        text = self.source[self.position + 1:end]
        self.position = end + 1
        return text

    def _read_double_quotes(self, word):
        word.quoted = True
        self.position += 1
        while self.position < len(self.source):
            char = self.source[self.position]
            if char == '"':
                self.position += 1
                return
            if char == "\\" and self.source[self.position + 1:self.position + 2] in ('"', "\\", "$", "`", "\n"):
                word.text += self.source[self.position + 1].replace("\n", "")
                self.position += 2
            elif char == "$":
                self._read_dollar(word)
            elif char == "`":
                self._read_backticks(word)
            else:
                word.text += char
                self.position += 1
        raise UnreadableCommand(_UNCLOSED)

    def _read_dollar(self, word):
        start = self.position
        variable = _VARIABLE.match(self.source, self.position)
        if self.source.startswith("$((", self.position):
            self.position += 1
            self._nested(self._read_balanced("(", ")")).read_expansions()
        elif self._skip("$("):
            self._read_substitution()
        elif self.source.startswith("${", self.position):
            self.position += 1
            self._nested(self._read_balanced("{", "}")).read_expansions()
        elif self.source.startswith("$'", self.position):
            string = _ANSI_C_STRING.match(self.source, self.position)
            if not string:
                raise UnreadableCommand(_UNCLOSED)
            self.position = string.end()
        elif variable:
            self.position = variable.end()
        else:
            word.text += "$"
            self.position += 1
            return
        word.dynamic = True
        word.text += self.source[start:self.position]

    def _read_balanced(self, opening, closing):
        start = self.position + 1
        depth = 0
        while self.position < len(self.source):
            depth += {opening: 1, closing: -1}.get(self.source[self.position], 0)
            self.position += 1
            if depth == 0:
                return self.source[start:self.position - 1]
        raise UnreadableCommand(_UNCLOSED)

    def _read_backticks(self, word):
        body = self._read_until("`")
        self._nested(body).read_list(closing=None)
        word.dynamic = True
        word.text += f"`{body}`"
