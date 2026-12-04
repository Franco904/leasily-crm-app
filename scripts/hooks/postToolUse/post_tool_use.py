"""Hook `PostToolUse`: avisa, sem bloquear, quando o texto novo usa o que o glossário manda evitar."""

import os
from typing import Optional

import hook_process
from postToolUse import vocabulary

_CHECKED_EXTENSIONS = (".md", ".kt")
_GLOSSARY_FILE = "GLOSSARY.md"
_NEW_TEXT_FIELDS = {"Write": "content", "Edit": "new_string"}


def respond(payload: dict, project_dir: str) -> Optional[dict]:
    """`additionalContext` com cada termo achado e o canônico; `None` quando não há o que avisar."""
    tool_name, tool_input = payload["tool_name"], payload["tool_input"]

    if tool_name not in _NEW_TEXT_FIELDS:
        return None

    if not _is_checked(tool_input["file_path"]):
        return None

    new_text = tool_input[_NEW_TEXT_FIELDS[tool_name]]
    usages = vocabulary.avoided_usages(new_text, _read_glossary(project_dir))

    if not usages:
        return None

    found = "; ".join(f"`{avoided}` → `{canonical}`" for avoided, canonical in usages)

    return hook_process.add_context(f"O texto novo usa o que o {_GLOSSARY_FILE} manda evitar: {found}.")


def _is_checked(path: str) -> bool:
    return path.endswith(_CHECKED_EXTENSIONS) and os.path.basename(path) != _GLOSSARY_FILE


def _read_glossary(project_dir: str) -> str:
    with open(os.path.join(project_dir, _GLOSSARY_FILE), encoding="utf-8") as file:
        return file.read()


if __name__ == "__main__":
    hook_process.run(respond)
