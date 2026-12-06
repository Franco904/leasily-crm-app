import json
import os
import subprocess
import sys
import tempfile
import unittest

import guardrail_job

SCRIPT = guardrail_job.__file__

# A lista do CI: a do hook mais o que o dev revisa no fim.
GUARDRAILS = (
    "architecture/build.gradle.kts",
    "codeLayout/src/main/kotlin/Main.kt",
    "docs/guidelines/0002-all-tests.md",
    ".github/workflows/pr.yml",
    "scripts/format/format.sh",
    "scripts/githooks/pre-commit",
    "scripts/hooks/hook_process.py",
    ".claude/settings.json",
    ".claude/settings.local.json",
    ".editorconfig",
    "app/.editorconfig",
    "Makefile",
    "build.gradle.kts",
    "settings.gradle.kts",
    "ci/gradle.properties",
)
OTHERS = (
    "scripts/seed/seed.sql",
    "app/build.gradle.kts",
    "gradle/libs.versions.toml",
    "README.md",
    "GLOSSARY.md",
    "AGENTS.md",
    "docs/adr/0001-core-shared-kernel.md",
    ".claude/notas.md",
    "app/src/main/Makefile.kt",
    "app/architecture/Foo.kt",
    "architecture/build/classes/Foo.class",
    "architectureNotes.md",
)


def pull_request(files, action="opened", label=None):
    event = {"action": action, "pull_request": {"changed_files": len(files)}}

    if label:
        event["label"] = {"name": label}

    return event


class GuardrailJobTest(unittest.TestCase):
    def failure(self, *paths, **event):
        files = [{"filename": path} for path in paths]

        return guardrail_job.failure(pull_request(files, **event), files)

    def test_deve_reprovar_quando_o_pr_toca_um_guardrail(self):
        for path in GUARDRAILS:
            with self.subTest(path=path):
                self.assertIn(path, self.failure("README.md", path))

    def test_deve_aprovar_quando_o_pr_nao_toca_guardrail(self):
        self.assertIsNone(self.failure(*OTHERS))

    def test_deve_reprovar_quando_o_arquivo_sai_de_um_guardrail(self):
        files = [{"filename": "docs/antiga.md", "previous_filename": "docs/guidelines/0012-comments.md"}]

        reason = guardrail_job.failure(pull_request(files), files)

        self.assertIn("docs/guidelines/0012-comments.md", reason)

    def test_deve_aprovar_quando_a_execucao_vem_da_aplicacao_da_label_de_liberacao(self):
        self.assertIsNone(self.failure("Makefile", action="labeled", label="guardrails-ok"))

    def test_deve_reprovar_quando_a_execucao_nao_vem_da_aplicacao_da_label_de_liberacao(self):
        events = (
            {"action": "labeled", "label": "Tarefa"},
            {"action": "unlabeled", "label": "guardrails-ok"},
            {"action": "synchronize"},
            {"action": "reopened"},
            {"action": "edited"},
        )

        for event in events:
            with self.subTest(event=event):
                self.assertIn("guardrails-ok", self.failure("Makefile", **event))

    def test_deve_reprovar_quando_a_lista_de_arquivos_vem_incompleta(self):
        files = [{"filename": "README.md"}]
        event = {"action": "opened", "pull_request": {"changed_files": 2}}

        self.assertIsNotNone(guardrail_job.failure(event, files))


class GuardrailJobProcessTest(unittest.TestCase):
    """Como o workflow roda o job: evento no `GITHUB_EVENT_PATH`, um arquivo por linha no stdin."""

    def run_job(self, *paths):
        files = [{"filename": path, "previous_filename": None} for path in paths]

        with tempfile.TemporaryDirectory() as directory:
            event_path = os.path.join(directory, "evento.json")

            with open(event_path, "w", encoding="utf-8") as file:
                json.dump(pull_request(files), file)

            return subprocess.run(
                [sys.executable, "-B", SCRIPT],
                input="".join(json.dumps(item) + "\n" for item in files),
                capture_output=True,
                text=True,
                env={**os.environ, "GITHUB_EVENT_PATH": event_path},
                check=False,
            )

    def test_deve_falhar_com_anotacao_de_erro_quando_o_pr_toca_um_guardrail(self):
        result = self.run_job("README.md", "Makefile")

        self.assertEqual(1, result.returncode, result.stderr)
        self.assertIn("::error::o PR altera guardrails: Makefile", result.stdout)

    def test_deve_falhar_quando_o_pr_toca_o_que_o_hook_libera_ao_agente(self):
        result = self.run_job("docs/guidelines/0012-comments.md")

        self.assertEqual(1, result.returncode, result.stderr)
        self.assertIn("docs/guidelines/0012-comments.md", result.stdout)

    def test_deve_terminar_com_sucesso_quando_o_pr_nao_toca_guardrail(self):
        result = self.run_job("README.md")

        self.assertEqual(0, result.returncode, result.stderr)
        self.assertEqual("", result.stdout)
