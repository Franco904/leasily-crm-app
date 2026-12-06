import unittest

import guardrail_paths

# A lista do hook: o que, alterado, desliga ou adultera o próprio controle.
HOOK_LIST = (
    ".github/workflows/pr.yml",
    "scripts/githooks/pre-commit",
    "scripts/hooks/hook_process.py",
    "ci/gradle.properties",
    ".claude/settings.json",
    ".claude/settings.local.json",
    "CI/Gradle.properties",
)
# O que só a lista do CI cobre: o dev revisa no fim, com a label.
CI_ONLY = (
    "architecture/build.gradle.kts",
    "codeLayout/src/main/kotlin/Main.kt",
    "docs/guidelines/0002-all-tests.md",
    "scripts/format/format.sh",
    ".editorconfig",
    "app/.editorconfig",
    "Makefile",
    "build.gradle.kts",
    "settings.gradle.kts",
)
NEITHER = (
    "scripts/seed/seed.sql",
    "app/build.gradle.kts",
    "gradle/libs.versions.toml",
    "README.md",
    "docs/adr/0001-core-shared-kernel.md",
    ".claude/notas.md",
    ".claude/settings/x.md",
    "app/ci/Foo.kt",
    "architecture/build/classes/Foo.class",
    "codeLayout/build/tmp/x.txt",
    "architectureNotes.md",
)


class GuardrailPathsTest(unittest.TestCase):
    def test_deve_estar_na_lista_do_hook_quando_o_caminho_desliga_ou_adultera_o_controle(self):
        for path in HOOK_LIST:
            with self.subTest(path=path):
                self.assertTrue(guardrail_paths.is_hook_guardrail(path))

    def test_deve_ficar_fora_da_lista_do_hook_quando_so_o_ci_guarda_o_caminho(self):
        for path in CI_ONLY + NEITHER:
            with self.subTest(path=path):
                self.assertFalse(guardrail_paths.is_hook_guardrail(path))

    def test_deve_estar_na_lista_do_ci_quando_o_caminho_esta_na_do_hook_ou_e_revisado_no_fim(self):
        for path in HOOK_LIST + CI_ONLY:
            with self.subTest(path=path):
                self.assertTrue(guardrail_paths.is_ci_guardrail(path))

    def test_deve_ficar_fora_da_lista_do_ci_quando_o_caminho_nao_e_guardrail(self):
        for path in NEITHER:
            with self.subTest(path=path):
                self.assertFalse(guardrail_paths.is_ci_guardrail(path))

    def test_deve_conter_guardrail_do_hook_quando_a_pasta_guarda_um_item_dele(self):
        for path in ("", "scripts", ".github", ".claude"):
            with self.subTest(path=path):
                self.assertTrue(guardrail_paths.holds_hook_guardrail(path))

    def test_deve_nao_conter_guardrail_do_hook_quando_a_pasta_so_guarda_item_do_ci(self):
        for path in ("docs", "architecture", "codeLayout", "app", "scripts/format", "scripts/seed"):
            with self.subTest(path=path):
                self.assertFalse(guardrail_paths.holds_hook_guardrail(path))
