import json
import os
import subprocess
import sys
import unittest

HOOKS_DIR = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))


def run_hook(script, stdin):
    return subprocess.run(
        [sys.executable, "-B", os.path.join(HOOKS_DIR, script)],
        input=stdin,
        capture_output=True,
        text=True,
        env={
            **os.environ,
            "CLAUDE_PROJECT_DIR": os.path.dirname(os.path.dirname(HOOKS_DIR)),
            "PYTHONPATH": HOOKS_DIR,
        },
        check=False,
    )


class PreToolUseProcessTest(unittest.TestCase):
    def test_deve_negar_pela_saida_padrao_quando_o_comando_e_destrutivo(self):
        payload = {"tool_name": "Bash", "tool_input": {"command": "rm -rf /"}, "cwd": HOOKS_DIR}

        result = run_hook("preToolUse/pre_tool_use.py", json.dumps(payload))

        self.assertEqual(0, result.returncode)
        self.assertEqual("deny", json.loads(result.stdout)["hookSpecificOutput"]["permissionDecision"])

    def test_deve_ficar_mudo_quando_o_comando_e_permitido(self):
        payload = {"tool_name": "Bash", "tool_input": {"command": "ls"}, "cwd": HOOKS_DIR}

        result = run_hook("preToolUse/pre_tool_use.py", json.dumps(payload))

        self.assertEqual((0, "", ""), (result.returncode, result.stdout, result.stderr))

    def test_deve_bloquear_a_chamada_quando_a_entrada_e_ilegivel_ou_o_hook_falha(self):
        for stdin in ("", "não é json", "{}", '{"tool_name": "Bash", "tool_input": {}}', "[]"):
            with self.subTest(stdin=stdin):
                result = run_hook("preToolUse/pre_tool_use.py", stdin)

                self.assertEqual(2, result.returncode)
                self.assertIn("hook", result.stderr)


class PostToolUseProcessTest(unittest.TestCase):
    def test_deve_avisar_sem_bloquear_quando_o_texto_novo_usa_o_que_evitar(self):
        tool_input = {"file_path": "/x/notas.md", "content": "inquilino"}

        result = run_hook("postToolUse/post_tool_use.py", json.dumps({"tool_name": "Write", "tool_input": tool_input}))

        self.assertEqual(0, result.returncode)
        output = json.loads(result.stdout)["hookSpecificOutput"]
        self.assertEqual("PostToolUse", output["hookEventName"])
        self.assertIn("Hóspede", output["additionalContext"])
