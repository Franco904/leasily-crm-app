"""
O agente que alternasse o interruptor dos guardrails se liberaria sozinho: só o dev deve rodar
`make guardrails-toggle`, com `!`. O interruptor não libera.
"""

from typing import Optional

TARGET = "guardrails-toggle"


def deny_reason(source: str, found: list) -> Optional[str]:
    """Motivo para negar a linha [source], que executa [found]; `None` quando ela pode rodar."""
    # As palavras entram sem as aspas que partiriam o nome do alvo no texto da linha.
    texts = [source] + [arg.text for invocation in found for arg in invocation.args]

    if any(TARGET in text.casefold() for text in texts):
        return (
            f"comando que cita o alvo `{TARGET}`, que alterna o interruptor dos guardrails "
            "(texto que o cita vai por arquivo, com `git commit -F` ou `gh pr create --body-file`)"
        )

    return None
