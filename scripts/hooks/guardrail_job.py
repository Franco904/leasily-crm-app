"""Job `Guardrails` do CI: reprova o PR que toca os caminhos dos guardrails."""

import json
import os
import sys
from typing import Optional

import guardrail_paths

RELEASE_LABEL = "guardrails-ok"
_HOW_TO_RELEASE = (
    f"Só o dev deve liberar, aplicando a label `{RELEASE_LABEL}` "
    "(reaplique se ela já estiver no PR)"
)


def failure(event: dict, files: list) -> Optional[str]:
    """
    Motivo para reprovar o PR do [event], o payload do GitHub, que altera [files], itens da API de
    arquivos do PR; `None` quando ele passa.

    O PR que toca um guardrail da lista do CI só passa na execução disparada pela aplicação da
    label de liberação: push, reabertura e troca de base posteriores voltam a reprovar.
    """
    if event["action"] == "labeled" and event["label"]["name"] == RELEASE_LABEL:
        return None

    # A API lista no máximo 3000 arquivos: o que ficou de fora pode ser um guardrail.
    if len(files) < event["pull_request"]["changed_files"]:
        return f"a lista de arquivos do PR veio incompleta. {_HOW_TO_RELEASE}"

    names = [file.get(key) for file in files for key in ("filename", "previous_filename")]
    touched = sorted({name for name in names if name and guardrail_paths.is_ci_guardrail(name)})

    if not touched:
        return None

    return f"o PR altera guardrails: {', '.join(touched)}. {_HOW_TO_RELEASE}"


def main() -> int:
    """
    Lê o evento do `GITHUB_EVENT_PATH` e, do stdin, um item da API de arquivos por linha. Devolve o
    código de saída do job.
    """
    with open(os.environ["GITHUB_EVENT_PATH"], encoding="utf-8") as file:
        event = json.load(file)

    reason = failure(event, [json.loads(line) for line in sys.stdin if line.strip()])

    if reason is None:
        return 0

    print(f"::error::{reason}")

    return 1


if __name__ == "__main__":
    sys.exit(main())
