import os
import shutil
import subprocess

import guardrail_paths
from tests.test_guardrails import GuardrailCase

# `scripts/hooks/guardrail_paths.py` está dois níveis abaixo da raiz do repositório.
MAKEFILE = os.path.join(os.path.dirname(guardrail_paths.__file__), "..", "..", "Makefile")
SWITCH = ".claude/guardrails-unlocked"


class GuardrailToggleTest(GuardrailCase):
    """O alvo `guardrails-toggle` do `Makefile`, rodado no projeto descartável que o hook lê."""

    def setUp(self):
        super().setUp()
        shutil.copy(MAKEFILE, os.path.join(self.project_dir, "Makefile"))

    def toggle(self):
        return subprocess.run(
            ["make", "--no-print-directory", "guardrails-toggle"],
            cwd=self.project_dir,
            capture_output=True,
            text=True,
            check=False,
        )

    def switch_exists(self):
        return os.path.exists(os.path.join(self.project_dir, SWITCH))

    def test_deve_criar_o_interruptor_e_dizer_liberado_quando_ele_nao_existe(self):
        result = self.toggle()

        self.assertEqual(0, result.returncode, result.stderr)
        self.assertEqual("liberado\n", result.stdout)
        self.assertTrue(self.switch_exists())

    def test_deve_apagar_o_interruptor_e_dizer_bloqueado_quando_ele_existe(self):
        self.toggle()

        result = self.toggle()

        self.assertEqual(0, result.returncode, result.stderr)
        self.assertEqual("bloqueado\n", result.stdout)
        self.assertFalse(self.switch_exists())

    def test_deve_voltar_a_liberar_quando_alterna_pela_terceira_vez(self):
        for _ in range(2):
            self.toggle()

        result = self.toggle()

        self.assertEqual("liberado\n", result.stdout)
        self.assertTrue(self.switch_exists())

    def test_deve_liberar_e_voltar_a_bloquear_o_hook_quando_o_alvo_alterna_o_interruptor(self):
        guardrail = self.in_project("ci/gradle.properties")

        self.assertIsNotNone(self.write_response(guardrail))

        self.toggle()
        self.assertIsNone(self.write_response(guardrail))

        self.toggle()
        self.assertIsNotNone(self.write_response(guardrail))
