import json
import os
import subprocess
import unittest

PROJECT_DIR = os.path.dirname(os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__)))))


class RegistrationTest(unittest.TestCase):
    """Roda os comandos como o Claude Code os roda, a partir das settings versionadas."""

    def run_registered(self, event, payload):
        with open(os.path.join(PROJECT_DIR, ".claude", "settings.json"), encoding="utf-8") as file:
            settings = json.load(file)

        [group] = settings.get("hooks", {}).get(event, [{"matcher": "", "hooks": []}])
        self.assertTrue(group["hooks"], f"hook `{event}` sem registro")
        [hook] = group["hooks"]
        result = subprocess.run(
            ["sh", "-c", hook["command"]],
            input=json.dumps(payload),
            capture_output=True,
            text=True,
            cwd=PROJECT_DIR,
            env={**os.environ, "CLAUDE_PROJECT_DIR": PROJECT_DIR},
            check=False,
        )
        self.assertEqual(0, result.returncode, result.stderr)

        return group["matcher"].split("|"), hook, json.loads(result.stdout)["hookSpecificOutput"]

    def test_deve_negar_e_bloquear_em_falha_quando_roda_o_hook_registrado_antes_da_ferramenta(self):
        payload = {"tool_name": "Bash", "tool_input": {"command": "rm -rf /"}, "cwd": PROJECT_DIR}

        tools, hook, output = self.run_registered("PreToolUse", payload)

        self.assertEqual("deny", output["permissionDecision"])
        self.assertEqual("block", hook["onFailure"])
        self.assertEqual({"Bash", "Monitor", "Write", "Edit", "NotebookEdit"}, set(tools))

    def test_deve_avisar_quando_roda_o_hook_registrado_depois_da_ferramenta(self):
        tool_input = {"file_path": "/x/notas.md", "content": "inquilino"}

        tools, _, output = self.run_registered("PostToolUse", {"tool_name": "Write", "tool_input": tool_input})

        self.assertIn("Hóspede", output["additionalContext"])
        self.assertEqual({"Write", "Edit"}, set(tools))
