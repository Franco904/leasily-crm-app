import os
import subprocess

from tests.hook_case import HookCase


class CommitPathsTest(HookCase):
    def test_deve_negar_commit_quando_nao_traz_caminhos(self):
        self.assert_denied(
            "git commit -m x",
            "git commit -F mensagem.txt",
            "git commit --allow-empty -m x",
            "git commit -a -m x",
            "git commit --amend --no-edit",
            "git commit --amend -m x",
            "git commit -m x --",
            "git commit --amend -uno",
            "git commit --amend -uno -m x",
            "git commit --amend -Sabc -m x",
            'git commit -m "$(cat mensagem.txt)"',
            "git -C app commit -m x",
            "git add app && git commit -m x",
            "bash -c 'git commit -m x'",
        )

    def test_deve_negar_commit_quando_inclui_o_stage_alem_dos_caminhos(self):
        self.assert_denied(
            "git commit -i -m x -- a",
            "git commit -ai -m x -- a",
            "git commit --include -m x -- a",
            "git commit --inc -m x -- a",
            "git commit --amend --include -m x -- a",
        )

    def test_deve_permitir_commit_quando_traz_caminhos(self):
        self.assert_allowed(
            "git commit -m x -- app",
            "git commit -F mensagem.txt -- app/src build",
            'git commit -m "$(cat mensagem.txt)" -- app',
            "git commit --amend --no-edit -- app",
            "git commit -m x -- $ARQUIVOS",
            "git -C app commit -m x -- .",
            "git commit -m 'usa -i' -- app",
            "git commit -m i -- app",
        )

    def test_deve_permitir_commit_quando_so_reescreve_a_mensagem(self):
        self.assert_allowed(
            "git commit --amend --only -m x",
            "git commit --amend -o -m x",
            "git commit --amend -o -uno -m x",
        )

    def test_deve_permitir_comando_sem_commit_quando_cita_a_palavra(self):
        self.assert_allowed("git log --grep commit", "git status", "echo git commit")

    def test_deve_permitir_commit_sem_caminhos_quando_ha_merge_em_andamento(self):
        subprocess.run(["git", "init", "-q", self.project_dir], check=True)
        git_dir = subprocess.run(
            ["git", "-C", self.project_dir, "rev-parse", "--git-dir"],
            capture_output=True, text=True, check=True,
        ).stdout.strip()
        self.assert_denied("git commit -m x")

        with open(os.path.join(self.project_dir, git_dir, "MERGE_HEAD"), "w") as file:
            file.write("0" * 40 + "\n")

        self.assert_allowed("git commit -m x", "git commit --no-edit")

    def test_deve_indicar_os_caminhos_quando_nega_commit(self):
        decision = self.respond_bash("git commit -m x")["hookSpecificOutput"]

        self.assertIn("-- <caminhos>", decision["permissionDecisionReason"])

    def test_deve_indicar_como_proceder_quando_nega_commit_com_include(self):
        reason = self.respond_bash("git commit -i -m x -- a")["hookSpecificOutput"][
            "permissionDecisionReason"
        ]

        self.assertIn("-i", reason)
        self.assertIn("-- <caminhos>", reason)
