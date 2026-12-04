import os
import subprocess

from tests.hook_case import HookCase


class BranchDeletionTest(HookCase):
    def setUp(self):
        super().setUp()
        self.git("init", "-q", "-b", "main")
        self.git("commit", "-q", "--allow-empty", "-m", "base")
        self.git("update-ref", "refs/remotes/origin/main", "HEAD")
        self.git("branch", "publicada")
        self.git("switch", "-q", "-c", "local")
        self.git("commit", "-q", "--allow-empty", "-m", "só local")
        self.git("switch", "-q", "main")

    def git(self, *args):
        identity = ["-c", "user.name=teste", "-c", "user.email=teste@exemplo.invalid"]
        env = {**os.environ, "GIT_CONFIG_GLOBAL": os.devnull, "GIT_CONFIG_NOSYSTEM": "1"}
        subprocess.run(["git", "-C", self.project_dir, *identity, *args], env=env, check=True)

    def test_deve_negar_exclusao_forcada_quando_a_branch_tem_commit_ausente_de_todo_remoto(self):
        self.assert_denied(
            "git branch -D local",
            "git branch -D publicada local",
            "git branch -d -f local",
            "git branch --delete --force local",
            "git branch -qD local",
            f"git -C {self.project_dir} branch -D local",
        )

    def test_deve_negar_exclusao_forcada_quando_nao_consegue_conferir_a_branch(self):
        self.assert_denied("git branch -D inexistente", "git -C /nao/existe branch -D publicada")

    def test_deve_negar_exclusao_forcada_quando_o_repositorio_nao_e_conferivel(self):
        self.addCleanup(os.chdir, os.getcwd())
        os.chdir(self.project_dir)

        self.assert_denied(
            "cd app && git branch -D publicada",
            "git --git-dir=/outro/.git branch -D publicada",
            "git --work-tree /outro branch -D publicada",
        )

    def test_deve_permitir_exclusao_quando_nenhum_commit_se_perde(self):
        self.assert_allowed(
            "git branch -D publicada",
            "git branch -Dr origin/main",
            "git branch -d local",
            "git branch -m local outra",
            "git branch --list",
        )
