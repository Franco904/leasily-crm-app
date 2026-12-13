"""
O que o agente faria no GitHub, com as credenciais do dev, para passar por cima do job
`Guardrails`. O interruptor não libera.
"""

import itertools
import re
from typing import Optional

import guardrail_job
from preToolUse.invocations import Invocation
from preToolUse.shell_reader import Word

# Endpoints em que escrever faz o merge, troca as exigências dele ou falsifica um check.
_GUARDED_ENDPOINT = re.compile(
    r"ruleset|protection|pulls/[^/]+/merge|/merges\b|actions/workflows/[^/]+/disable"
    r"|statuses/|check-runs",
    re.IGNORECASE,
)
_GUARDED_MUTATION = re.compile(
    r"ruleset|protection|mergePullRequest|mergeBranch|createCommitStatus|createCheckRun",
    re.IGNORECASE,
)
_MUTATION = re.compile(r"\bmutation\b")
_LABEL_MUTATION = re.compile(r"LabelsToLabelable|createLabel|updateLabel|labelIds", re.IGNORECASE)
_LABELS_ENDPOINT = re.compile(r"/labels?(/|$)", re.IGNORECASE)
# Opções curtas do `gh` que levam valor: o resto do grupo (`-mlabel`) é o valor, não opções.
_SHORT_OPTIONS_WITH_VALUE = "abtBHmpRFrwMTqe"
_LABEL_OPTIONS = ("--label", "--add-label", "-l")
_LABEL_OPTIONS_WITH_EQUALS = ("--label=", "--add-label=")
_API_FIELD_OPTIONS = ("-f", "-F", "--field", "--raw-field", "--input")
_API_VALUE_FIELD_OPTIONS = ("-f", "-F", "--field", "--raw-field")
_API_METHOD_OPTIONS = ("-X", "--method")
_API_OPTIONS_WITH_VALUE = {
    *_API_FIELD_OPTIONS, *_API_METHOD_OPTIONS, "-H", "--header", "-q", "--jq", "-t", "--template",
    "--hostname", "--cache", "-p", "--preview",
}


def deny_reason(found: list) -> Optional[str]:
    """Motivo para negar a linha que executa [found]; `None` quando ela pode rodar."""
    for invocation in found:
        reason = invocation.program == "gh" and _gh_reason(invocation)

        if reason:
            return reason

    return None


def _gh_reason(gh: Invocation) -> Optional[str]:
    texts = [arg.text for arg in gh.args]
    merges_as_admin = {"pr", "merge"} <= set(texts) and any(
        text == "--admin" or (text.startswith("--admin=") and text != "--admin=false")
        for text in texts
    )

    if merges_as_admin:
        return "`gh pr merge --admin`, que ignora os checks obrigatórios"

    if {"workflow", "disable"} <= set(texts):
        return "`gh workflow disable`, que desliga um check"

    if texts[:1] == ["api"] and _passes_over_checks(texts[1:]):
        return "`gh api` que faz merge, altera ruleset ou proteção de branch, ou publica um check"

    return _label_reason(gh)


def _label_reason(gh: Invocation) -> Optional[str]:
    """
    Motivo para negar o `gh` que aplica ou cria a label de liberação, ou que esconde o nome dela
    atrás de uma expansão; o nome em texto livre (`--title`, `--body`, `-m`) não conta.
    """
    texts = [arg.text for arg in gh.args]
    release = guardrail_job.RELEASE_LABEL

    if texts[:1] == ["api"]:
        operation = _api_label_operation(gh.args[1:])
    elif texts[:1] == ["label"] and texts[1:2] != ["list"]:
        operation = _operation("gh label", gh.args)
    elif not {"list", "search"} & set(texts[:2]):
        operation = _operation("a opção de label do `gh`", _label_operands(gh.args))
    else:
        operation = None

    return operation and (
        f"{operation}. Só o dev aplica a label de liberação `{release}`, no PR; "
        "o nome dela pode aparecer em texto livre (`--title`, `--body`, `-m`), mas os operandos "
        "de label devem ser literais, sem `$(…)` nem variável"
    )


def _operation(name: str, words: list) -> Optional[str]:
    """A operação [name] negada quando algum de [words] cita a label ou tem expansão."""
    if any(_mentions_release(word.text) for word in words):
        return f"{name} com a label `{guardrail_job.RELEASE_LABEL}`"

    if any(word.dynamic for word in words):
        return f"{name} com operando de label que só se conhece na execução (esconde o nome)"

    return None


def _mentions_release(text: str) -> bool:
    return guardrail_job.RELEASE_LABEL in text.casefold()


def _label_operands(args: list) -> list:
    """Os valores de `--label`, `--add-label` e `-l`, separados ou grudados na opção."""
    operands = []
    remaining = iter(args)

    for arg in remaining:
        text = arg.text

        if text in _LABEL_OPTIONS:
            operands += list(itertools.islice(remaining, 1))
        elif text.startswith(_LABEL_OPTIONS_WITH_EQUALS):
            operands.append(Word(text.split("=", 1)[1], dynamic=arg.dynamic))
        elif text.startswith("-") and not text.startswith("--"):
            operands += _clustered_label_operand(arg, remaining)

    return operands


def _clustered_label_operand(arg: Word, remaining) -> list:
    """O valor de `-l` num grupo de opções curtas (`-dl x`, `-dlx`); vazio sem `-l` no grupo."""
    text = arg.text

    for index, letter in enumerate(text[1:], start=1):
        if letter == "l":
            value = text[index + 1:].lstrip("=")

            if value:
                return [Word(value, dynamic=arg.dynamic)]

            return list(itertools.islice(remaining, 1))

        if letter in _SHORT_OPTIONS_WITH_VALUE:
            break

    return []


def _api_label_operation(args: list) -> Optional[str]:
    """A operação negada em um `gh api` de escrita cujos campos aplicam ou criam label."""
    texts = [arg.text for arg in args]
    endpoint = _endpoint(texts)

    if endpoint == "graphql":
        return _graphql_label_operation(args, texts)

    if not _writes(texts):
        return None

    in_labels_endpoint = _LABELS_ENDPOINT.search(endpoint) is not None

    if in_labels_endpoint and any(text.startswith("--input") for text in texts):
        return "`gh api` de label com `--input`, que o hook não lê"

    labels = [
        value for key, value in _api_fields(args)
        if in_labels_endpoint or key.startswith(("labels", "new_name"))
    ]

    if any(value.text.startswith("@") for value in labels):
        return "`gh api` de label com campo lido de arquivo, que o hook não lê"

    return _operation("`gh api` de label", labels)


def _graphql_label_operation(args: list, texts: list) -> Optional[str]:
    mutates = any(_MUTATION.search(text) or "query=@" in text for text in texts)

    if mutates and any(_LABEL_MUTATION.search(text) for text in texts):
        return "mutação GraphQL de label, que se aplica por id e esconde o nome"

    if any(text.startswith("--input") for text in texts):
        return "`gh api graphql` com `--input`, cuja consulta o hook não lê"

    if any(key == "query" and value.dynamic for key, value in _api_fields(args)):
        return "`gh api graphql` com consulta que só se conhece na execução (pode ser mutação de label)"

    return None


def _api_fields(args: list) -> list:
    """Os campos `chave=valor` do `gh api` em [args], como pares chave, [Word] do valor."""
    fields = []
    remaining = iter(args)

    for arg in remaining:
        text = arg.text
        pair = None

        if text in _API_VALUE_FIELD_OPTIONS:
            pair = next(remaining, None)
        elif text.startswith("--") and text.split("=")[0] in _API_VALUE_FIELD_OPTIONS and "=" in text:
            pair = Word(text.split("=", 1)[1], dynamic=arg.dynamic)
        elif text[:2] in _API_VALUE_FIELD_OPTIONS and not text.startswith("--") and len(text) > 2:
            pair = Word(text[2:], dynamic=arg.dynamic)

        if pair is not None:
            key, _, value = pair.text.partition("=")
            fields.append((key, Word(value, dynamic=pair.dynamic)))

    return fields


def _passes_over_checks(texts: list) -> bool:
    """Se o `gh api` com os argumentos [texts] passa por cima dos checks do PR."""
    endpoint = _endpoint(texts)

    if endpoint != "graphql":
        return _writes(texts) and _GUARDED_ENDPOINT.search(endpoint) is not None

    # Todo `graphql` envia campo: o que separa a leitura da escrita é a própria consulta.
    may_mutate = any(_MUTATION.search(text) or "query=@" in text for text in texts) or any(
        text.startswith("--input") for text in texts
    )

    return may_mutate and any(_GUARDED_MUTATION.search(text) for text in texts)


def _endpoint(texts: list) -> str:
    remaining = iter(texts)

    for text in remaining:
        if text in _API_OPTIONS_WITH_VALUE:
            next(remaining, None)
        elif not text.startswith("-"):
            return text

    return ""


def _writes(texts: list) -> bool:
    """Se o `gh api` de [texts] muda algo: pelo método ou, sem ele, por enviar campo."""
    method = _method(texts)

    if method is not None:
        return method.upper() != "GET"

    return any(text.startswith(_API_FIELD_OPTIONS) for text in texts)


def _method(texts: list) -> Optional[str]:
    for index, text in enumerate(texts):
        if text in _API_METHOD_OPTIONS:
            return "".join(texts[index + 1:index + 2])

        if text.startswith("--method="):
            return text.split("=", 1)[1]

        if text.startswith("-X"):
            return text[2:].lstrip("=")

    return None
