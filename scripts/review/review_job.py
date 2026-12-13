"""Job `publish` do workflow `review-code`: monta a revisão que o GitHub recebe."""

import json
import os
import re
import sys
from typing import Optional

# Início e tamanho do trecho no lado novo do diff; sem tamanho, o trecho tem uma linha.
_HUNK_HEADER = re.compile(r"^@@ -\d+(?:,\d+)? \+(\d+)(?:,(\d+))? @@", re.MULTILINE)


def review(findings: dict, files: list, head_sha: str) -> dict:
    """
    Corpo da revisão do PR, no formato da API do GitHub, a partir de [findings], o resultado
    estruturado do Claude, e de [files], itens da API de arquivos do diff até [head_sha].

    É sempre um comentário: não aprova nem pede mudanças. O achado cuja âncora está fora do diff vai
    para o corpo da revisão, porque o GitHub recusaria a revisão inteira por causa dele.
    """
    hunks = {file["filename"]: _hunks(file.get("patch")) for file in files}
    inline = []
    out_of_diff = []

    for finding in findings["comments"]:
        is_inline = _is_anchored(finding, hunks.get(finding["path"], []))
        (inline if is_inline else out_of_diff).append(finding)

    return {
        "commit_id": head_sha,
        "event": "COMMENT",
        "body": _review_body(findings["summary"], inline, out_of_diff),
        "comments": [_inline_comment(finding) for finding in inline],
    }


def _hunks(patch: Optional[str]) -> list:
    # A API omite o patch de arquivo binário ou grande demais.
    return [
        range(int(start), int(start) + int(count or 1))
        for start, count in _HUNK_HEADER.findall(patch or "")
    ]


def _is_anchored(finding: dict, hunks: list) -> bool:
    start_line = _start_line(finding)

    # O GitHub só aceita a faixa que começa e termina no mesmo trecho.
    return start_line <= finding["line"] and any(
        start_line in hunk and finding["line"] in hunk for hunk in hunks
    )


def _start_line(finding: dict) -> int:
    return finding.get("start_line") or finding["line"]


def _inline_comment(finding: dict) -> dict:
    comment = {
        "path": finding["path"],
        "line": finding["line"],
        "side": "RIGHT",
        "body": _labeled_body(finding),
    }

    # O GitHub recusa a faixa cujo início é igual ao fim.
    if _start_line(finding) != finding["line"]:
        comment["start_line"] = finding["start_line"]
        comment["start_side"] = "RIGHT"

    return comment


def _labeled_body(finding: dict) -> str:
    return f"**[{finding['severity']}]** {finding['body']}"


def _review_body(summary: str, inline: list, out_of_diff: list) -> str:
    sections = [summary]

    if not inline and not out_of_diff:
        sections.append("Nenhum achado.")

    if out_of_diff:
        sections.append("### Achados fora do diff")
        sections += [
            f"`{finding['path']}:{finding['line']}`\n\n{_labeled_body(finding)}"
            for finding in out_of_diff
        ]

    return "\n\n".join(section for section in sections if section)


def main(result_path: str) -> int:
    """
    Lê de [result_path] a saída JSON do Claude, do `GITHUB_EVENT_PATH` o evento e, do stdin, um item
    da API de arquivos por linha. Imprime a revisão e devolve o código de saída do job: sem achados
    estruturados, falha e não imprime revisão, para a falha não passar por PR sem achados.
    """
    findings = _findings(result_path)

    if findings is None:
        print("::error::o Claude não devolveu achados válidos; veja o job `review`", file=sys.stderr)

        return 1

    with open(os.environ["GITHUB_EVENT_PATH"], encoding="utf-8") as file:
        event = json.load(file)

    files = [json.loads(line) for line in sys.stdin if line.strip()]
    print(json.dumps(review(findings, files, event["pull_request"]["head"]["sha"])))

    return 0


def _findings(result_path: str) -> Optional[dict]:
    with open(result_path, encoding="utf-8") as file:
        try:
            result = json.load(file)
        except json.JSONDecodeError:
            return None

    return None if result.get("is_error") else result.get("structured_output")


if __name__ == "__main__":
    sys.exit(main(sys.argv[1]))
