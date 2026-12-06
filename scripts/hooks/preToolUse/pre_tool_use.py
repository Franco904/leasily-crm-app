"""Hook `PreToolUse`: nega comando destrutivo, mudança nos guardrails e desvio deles."""

from typing import Optional

import hook_process
from preToolUse import destructive_commands, gh_bypass, guardrails, invocations, protected_paths
from preToolUse import shell_reader, switch_toggle
from preToolUse.removal_roots import RemovalRoots

_WRITE_TOOLS = {"Write": "file_path", "Edit": "file_path", "NotebookEdit": "notebook_path"}


def respond(payload: dict, project_dir: str) -> Optional[dict]:
    """Decisão `deny` para a chamada de ferramenta em [payload]; `None` deixa ela seguir."""
    tool_name, tool_input = payload["tool_name"], payload["tool_input"]

    if tool_name in _WRITE_TOOLS:
        return _respond_write(tool_input[_WRITE_TOOLS[tool_name]], project_dir)

    runs_command = tool_name == "Bash" or (tool_name == "Monitor" and "command" in tool_input)

    if runs_command:
        roots = RemovalRoots(project_dir, payload.get("scratchpad_dir"))

        return _respond_command(tool_input["command"], payload["cwd"], roots)

    return None


def _respond_write(path: str, project_dir: str) -> Optional[dict]:
    reason = protected_paths.write_reason(path)

    if reason:
        return hook_process.deny(f"{reason}. Peça ao usuário que faça a alteração")

    reason = guardrails.write_reason(path, project_dir)

    if reason:
        return hook_process.deny(f"{reason}. {guardrails.how_to_release(project_dir)}")

    return None


def _respond_command(source: str, cwd: str, roots: RemovalRoots) -> Optional[dict]:
    try:
        commands = shell_reader.parse(source)
        reason = _unreleasable_reason(source, commands, cwd, roots)
    except shell_reader.UnreadableCommand as e:
        reason = str(e)

    if reason:
        return hook_process.deny(f"{reason}. Só o usuário deve rodar: ! {source}")

    reason = guardrails.command_reason(commands, cwd, roots.project_dir)

    if reason:
        return hook_process.deny(f"{reason}. {guardrails.how_to_release(roots.project_dir)}")

    return None


def _unreleasable_reason(
    source: str, commands: list, cwd: str, roots: RemovalRoots
) -> Optional[str]:
    """Motivo, que nenhum interruptor libera, para negar a linha; `None` quando não há."""
    reason = protected_paths.command_reason(source, commands, cwd, roots.project_dir)

    if reason:
        return reason

    found = invocations.resolve(commands, cwd)

    return (
        switch_toggle.deny_reason(source, found)
        or gh_bypass.deny_reason(source, found)
        or destructive_commands.deny_reason(found, roots)
    )


if __name__ == "__main__":
    hook_process.run(respond)
