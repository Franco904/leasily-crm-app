"""Hook `PreToolUse`: nega comando destrutivo e escrita nos arquivos dos guardrails."""

from typing import Optional

import hook_process
from preToolUse import destructive_commands, invocations, protected_paths, shell_reader
from preToolUse.removal_roots import RemovalRoots

_WRITE_TOOLS = {"Write": "file_path", "Edit": "file_path", "NotebookEdit": "notebook_path"}


def respond(payload: dict, project_dir: str) -> Optional[dict]:
    """Decisão `deny` para a chamada de ferramenta em [payload]; `None` deixa ela seguir."""
    tool_name, tool_input = payload["tool_name"], payload["tool_input"]

    if tool_name in _WRITE_TOOLS:
        return _respond_write(tool_input[_WRITE_TOOLS[tool_name]])

    runs_command = tool_name == "Bash" or (tool_name == "Monitor" and "command" in tool_input)

    if runs_command:
        roots = RemovalRoots(project_dir, payload.get("scratchpad_dir"))

        return _respond_command(tool_input["command"], payload["cwd"], roots)

    return None


def _respond_write(path: str) -> Optional[dict]:
    reason = protected_paths.write_reason(path)

    if reason:
        return hook_process.deny(f"{reason}. Peça ao usuário que faça a alteração")

    return None


def _respond_command(source: str, cwd: str, roots: RemovalRoots) -> Optional[dict]:
    try:
        reason = _command_reason(source, cwd, roots)
    except shell_reader.UnreadableCommand as e:
        reason = str(e)

    if reason:
        return hook_process.deny(f"{reason}. Só o usuário deve rodar: ! {source}")

    return None


def _command_reason(source: str, cwd: str, roots: RemovalRoots) -> Optional[str]:
    commands = shell_reader.parse(source)
    reason = protected_paths.command_reason(source, commands, cwd, roots.project_dir)

    return reason or destructive_commands.deny_reason(invocations.resolve(commands, cwd), roots)


if __name__ == "__main__":
    hook_process.run(respond)
