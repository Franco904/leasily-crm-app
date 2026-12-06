"""
O que uma linha de comando escreve, move ou apaga, pelo que se lê dela: redirecionamento e os
programas de escrita conhecidos. O que um script ou outro programa faz fica fora do alcance.
"""

import glob
import os
import re
from dataclasses import dataclass, replace

from preToolUse import directory_walk, git_command, invocations, shell_reader
from preToolUse.invocations import Invocation

# Programas que gravam em todo operando; os que apagam ou movem levam junto o que há dentro dele.
_WRITES_OPERANDS = {"tee", "truncate"}
_TAKES_OPERANDS = {"rm"}
_COPIERS = {"mv", "cp", "ln", "rsync"}
# No `rsync`, o `-t` preserva datas.
_COPIERS_WITH_TARGET_OPTION = {"mv", "cp", "ln"}
_GIT_PATH_SUBCOMMANDS = {"mv", "rm", "checkout", "restore"}
# O `git` expande o glob do pathspec mesmo entre aspas.
_PATHSPEC_GLOB = re.compile(r"[*?\[]")
# As variáveis cujo valor o hook conhece.
_KNOWN_VARIABLE = re.compile(r"\$\{(PWD|CLAUDE_PROJECT_DIR)\}|\$(PWD|CLAUDE_PROJECT_DIR)(?!\w)")
# Opções do `find` que vêm antes dos pontos de partida.
_FIND_LEADING_OPTIONS = {"-H", "-L", "-P", "-E", "-X", "-d", "-s", "-x"}
_FIND_EXPRESSION_STARTS = {"(", ")", "!"}


@dataclass(frozen=True)
class Target:
    path: str
    # A operação alcança o que há dentro de [path], se ele for uma pasta.
    takes_contents: bool = False


def targets(commands: list, cwd: str, project_dir: str) -> list:
    """Os caminhos absolutos que [commands], rodados em [cwd], alteram, inclusive em `bash -c`."""
    found = []

    for walked in directory_walk.walk(commands, cwd):
        step = _with_known_variables(walked, project_dir)
        found += _all(step.command.write_targets, step.directory)
        found += _invocation_targets(step, project_dir)

        for script in invocations.nested_scripts(step.command, step.words):
            found += targets(shell_reader.parse(script), step.directory, project_dir)

    return found


def _with_known_variables(step: directory_walk.Step, project_dir: str) -> directory_walk.Step:
    values = {"PWD": step.directory, "CLAUDE_PROJECT_DIR": project_dir}
    command = replace(
        step.command,
        words=[_expanded(word, values) for word in step.command.words],
        write_targets=[_expanded(word, values) for word in step.command.write_targets],
    )

    return replace(step, command=command, words=[_expanded(word, values) for word in step.words])


def _expanded(word: shell_reader.Word, values: dict) -> shell_reader.Word:
    """[word] com as variáveis de [values] no lugar, quando é só delas que ela depende."""
    if not word.dynamic:
        return word

    text = _KNOWN_VARIABLE.sub(lambda found: values[found[1] or found[2]], word.text)

    if "$" in text or "`" in text:
        return word

    glob_at = None if word.glob_at is None else word.glob_at + len(text) - len(word.text)

    return replace(word, text=text, glob_at=glob_at, dynamic=False)


def _invocation_targets(step: directory_walk.Step, project_dir: str) -> list:
    """O que o programa do comando, ou o que o `find -exec` dele roda, altera."""
    if not step.words:
        return []

    program, *args = step.words
    name = os.path.basename(program.text)

    if name != "find":
        return _program_targets(Invocation(name, args, step.directory), project_dir)

    run_by_find = [
        found for found in invocations.resolve([step.command], step.directory) if found.runs_from_find
    ]
    found = [target for run in run_by_find for target in _program_targets(run, project_dir)]
    placeholder = os.path.normpath(os.path.join(step.directory, "{}"))

    if all(target.path != placeholder for target in found):
        return found

    # O `{}` é o que o `find` achar a partir dos pontos de partida.
    return found + _all(_find_starts(args), step.directory, takes_contents=True)


def _find_starts(args: list) -> list:
    while args and args[0].text in _FIND_LEADING_OPTIONS:
        args = args[1:]

    starts = []

    for arg in args:
        if arg.text.startswith("-") or arg.text in _FIND_EXPRESSION_STARTS:
            break

        starts.append(arg)

    return starts or [shell_reader.Word(".")]


def _program_targets(invocation: Invocation, project_dir: str) -> list:
    directory = invocation.cwd

    if invocation.program in _TAKES_OPERANDS:
        return _all(invocation.operands(), directory, takes_contents=True)

    if invocation.program in _WRITES_OPERANDS:
        return _all(invocation.operands(), directory)

    if invocation.program == "sed" and _edits_in_place(invocation):
        return _all(invocation.operands(), directory)

    if invocation.program in _COPIERS:
        return _copy_targets(invocation)

    if invocation.program == "git":
        return _git_targets(invocation, project_dir)

    return []


def _edits_in_place(sed: Invocation) -> bool:
    return sed.has_short("i", with_value="ef") or sed.has_long("--in-place", shortest=4)


def _copy_targets(copy: Invocation) -> list:
    """O destino, o que nasce dentro dele quando é pasta e, no `mv`, também as origens."""
    destination, sources = _destination_and_sources(copy)

    if destination is None:
        return []

    found = []

    for path in _paths(destination, copy.cwd):
        found.append(Target(path))

        if os.path.isdir(path):
            found += [target for source in sources for target in _landing(copy, source, path)]

    if copy.program == "mv":
        found += _all(sources, copy.cwd, takes_contents=True)

    return found


def _landing(copy: Invocation, source: shell_reader.Word, folder: str) -> list:
    """O que a cópia de [source] cria ou sobrescreve dentro da pasta [folder]."""
    text = source.path()
    copies_contents = copy.program != "mv" and (
        text.endswith("/") or os.path.basename(text) in (".", "..")
    )

    if copies_contents:
        return [Target(folder, takes_contents=True)]

    return [
        Target(os.path.join(folder, os.path.basename(path)), takes_contents=os.path.isdir(path))
        for path in _paths(source, copy.cwd)
    ]


def _destination_and_sources(copy: Invocation) -> tuple:
    operands = copy.operands()

    if copy.program in _COPIERS_WITH_TARGET_OPTION:
        folder = _target_option(copy)

        if folder is not None:
            return folder, [operand for operand in operands if operand is not folder]

    # O `ln` de um operando só cria o link no diretório atual.
    if copy.program == "ln" and len(operands) == 1:
        return shell_reader.Word("."), operands

    if len(operands) < 2:
        return None, []

    return operands[-1], operands[:-1]


def _target_option(copy: Invocation):
    """A pasta do `-t` ou do `--target-directory`; `None` sem nenhum dos dois."""
    for index, arg in enumerate(copy.args):
        if arg.text.startswith("--target-directory="):
            return shell_reader.Word(arg.text.split("=", 1)[1])

        is_short = arg.text[:1] == "-" and arg.text[:2] != "--" and arg.text.endswith("t")

        if (is_short or arg.text == "--target-directory") and index + 1 < len(copy.args):
            return copy.args[index + 1]

    return None


def _git_targets(git: Invocation, project_dir: str) -> list:
    run = git_command.subcommand(git)

    if run is None or run.program not in _GIT_PATH_SUBCOMMANDS or run.cwd is None:
        return []

    if run.program == "restore" and _only_unstages(run):
        return []

    texts = [arg.text for arg in run.args]
    after_separator = run.args[texts.index("--") + 1:] if "--" in texts else None
    # No `checkout`, antes do `--` o argumento também pode ser uma branch.
    may_be_branch = run.program == "checkout" and after_separator is None
    operands = run.operands() if run.program != "checkout" or may_be_branch else after_separator
    found = [_pathspec_target(word, run.cwd, project_dir) for word in operands if _is_pathspec(word)]
    paths = _all([word for word in operands if not _is_pathspec(word)], run.cwd, takes_contents=True)

    if may_be_branch:
        paths = [target for target in paths if os.path.exists(target.path)]

    return found + paths


def _only_unstages(restore: Invocation) -> bool:
    staged = restore.has_short("S", with_value="s") or restore.has_long("--staged", shortest=4)
    worktree = restore.has_short("W", with_value="s") or restore.has_long("--worktree", shortest=3)

    return staged and not worktree


def _is_pathspec(word: shell_reader.Word) -> bool:
    """Se [word] chega ao `git` com mágica (`:/`) ou com um glob que o shell não expandiu."""
    if word.dynamic:
        return False

    quoted_glob = word.glob_at is None and _PATHSPEC_GLOB.search(word.text) is not None

    return word.text.startswith(":") or quoted_glob


def _pathspec_target(word: shell_reader.Word, directory: str, project_dir: str) -> Target:
    # A mágica pode partir da raiz do repositório.
    if word.text.startswith(":"):
        return Target(project_dir, takes_contents=True)

    literal = word.text[:_PATHSPEC_GLOB.search(word.text).start()]
    folder = literal[:literal.rfind("/") + 1]

    return Target(os.path.normpath(os.path.join(directory, folder or ".")), takes_contents=True)


def _all(words: list, directory, takes_contents: bool = False) -> list:
    return [Target(path, takes_contents) for word in words for path in _paths(word, directory)]


def _paths(word, directory) -> list:
    """
    Os caminhos absolutos que [word] vira em [directory], com o glob expandido pelo que há no
    disco. Vazio quando só se sabe na execução.
    """
    if word.dynamic or directory is None or not word.text:
        return []

    path = os.path.normpath(os.path.join(directory, word.path()))

    if word.glob_at is None:
        return [path]

    return glob.glob(path) or [path]
