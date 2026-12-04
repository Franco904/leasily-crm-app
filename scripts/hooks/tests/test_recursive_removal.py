import os

from tests.hook_case import HookCase


class RecursiveRemovalTest(HookCase):
    def test_deve_negar_remocao_recursiva_quando_o_alvo_esta_fora_das_raizes(self):
        self.assert_denied(
            "rm -rf app/src",
            "rm -r app",
            "rm -R .",
            "rm --recursive /",
            "rm -fr ~",
            "rm app/src -r",
            "rm --recur app",
            "rm -rf app/rebuild",
            "rm -rf -- build/{a,b}",
        )

    def test_deve_orientar_o_usuario_a_rodar_o_comando_quando_nega(self):
        decision = self.respond_bash("rm -rf app/src")["hookSpecificOutput"]

        self.assertEqual("PreToolUse", decision["hookEventName"])
        self.assertEqual("deny", decision["permissionDecision"])
        self.assertIn("! rm -rf app/src", decision["permissionDecisionReason"])

    def test_deve_negar_remocao_recursiva_quando_o_alvo_escapa_da_raiz(self):
        os.symlink(os.path.join(self.project_dir, "app/src"), os.path.join(self.project_dir, "build/link"))

        self.assert_denied(
            "rm -rf build/../app/src",
            "rm -rf build/link",
            "rm -rf bui*",
            "rm -rf build/*/../../app",
            "rm -rf build/{a,../app}",
            "rm -rf build app/src",
            f"rm -rf {self.scratchpad_dir}",
            f"rm -rf {self.scratchpad_dir}/..",
            "rm -rf -- -x app",
        )

    def test_deve_permitir_remocao_recursiva_quando_todo_alvo_esta_em_build_ou_no_scratchpad(self):
        self.assert_allowed(
            "rm -rf build",
            "rm -rf app/build",
            "rm -rf app/build/tmp build/x",
            "rm -rf build/*",
            "rm -rf app/build/tmp/*.class",
            f"rm -rf {self.scratchpad_dir}/saida",
            f"rm -rf {self.scratchpad_dir}/*",
            f"rm -rf '{self.project_dir}/build'",
        )

    def test_deve_permitir_remocao_quando_nao_e_recursiva(self):
        self.assert_allowed("rm app/src/Foo.kt", "rm -f build.gradle", "ls -R app", "git rm --cached x", "rm --force app/src")

    def test_deve_negar_remocao_recursiva_no_scratchpad_quando_a_sessao_nao_tem_scratchpad(self):
        self.scratchpad_dir, scratchpad_dir = None, self.scratchpad_dir

        self.assert_denied(f"rm -rf {scratchpad_dir}/saida")
