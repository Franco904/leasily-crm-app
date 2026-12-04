"""Contrato de processo e de resposta dos hooks do Claude Code."""

import json
import os
import sys
from typing import Callable, Optional

_BLOCKING_EXIT_CODE = 2


def run(respond: Callable[[dict, str], Optional[dict]]) -> None:
    """
    Liga [respond] ao processo do hook: entrada JSON no stdin, resposta JSON no stdout.

    Qualquer falha de [respond] sai com o código 2, o único que o Claude Code trata como bloqueio.
    """
    try:
        payload = json.load(sys.stdin)
        response = respond(payload, os.environ["CLAUDE_PROJECT_DIR"])
    except Exception as e:
        print(f"hook falhou: {type(e).__name__}: {e}", file=sys.stderr)
        sys.exit(_BLOCKING_EXIT_CODE)

    if response:
        print(json.dumps(response, ensure_ascii=False))


def deny(reason: str) -> dict:
    return _response("PreToolUse", permissionDecision="deny", permissionDecisionReason=reason)


def add_context(context: str) -> dict:
    return _response("PostToolUse", additionalContext=context)


def _response(event: str, **fields: str) -> dict:
    return {"hookSpecificOutput": {"hookEventName": event, **fields}}
