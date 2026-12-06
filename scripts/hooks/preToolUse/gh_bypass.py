"""
O que o agente faria no GitHub, com as credenciais do dev, para passar por cima do job
`Guardrails`. O interruptor não libera.
"""

import re
from typing import Optional

import guardrail_job
from preToolUse.invocations import Invocation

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
_API_FIELD_OPTIONS = ("-f", "-F", "--field", "--raw-field", "--input")
_API_METHOD_OPTIONS = ("-X", "--method")
_API_OPTIONS_WITH_VALUE = {
    *_API_FIELD_OPTIONS, *_API_METHOD_OPTIONS, "-H", "--header", "-q", "--jq", "-t", "--template",
    "--hostname", "--cache", "-p", "--preview",
}


def deny_reason(source: str, found: list) -> Optional[str]:
    """Motivo para negar a linha [source], que executa [found]; `None` quando ela pode rodar."""
    # As palavras entram sem as aspas que partiriam o nome da label no texto da linha.
    texts = [source] + [arg.text for invocation in found for arg in invocation.args]

    if any(guardrail_job.RELEASE_LABEL in text.casefold() for text in texts):
        return (
            f"comando que cita a label `{guardrail_job.RELEASE_LABEL}` (texto que a cita vai por "
            "arquivo, com `git commit -F` ou `gh pr create --body-file`)"
        )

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

    return None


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
