import os

from tests.hook_case import HookCase

PROTECTED = (
    ".claude/settings.json",
    ".claude/settings.local.json",
    "scripts/hooks/preToolUse/pre_tool_use.py",
    "scripts/hooks/tests/novo.py",
    ".claude/guardrails-unlocked",
)


class ProtectedWritesTest(HookCase):
    def test_deve_negar_escrita_quando_o_arquivo_e_protegido(self):
        for path in PROTECTED:
            for tool_name, key in (("Write", "file_path"), ("Edit", "file_path"), ("NotebookEdit", "notebook_path")):
                with self.subTest(path=path, tool_name=tool_name):
                    self.assertIsNotNone(self.respond(tool_name, {key: os.path.join(self.project_dir, path)}))

    def test_deve_negar_escrita_quando_o_caminho_protegido_vem_disfarcado(self):
        os.makedirs(os.path.join(self.project_dir, "scripts/hooks"))
        os.symlink(os.path.join(self.project_dir, ".claude"), os.path.join(self.project_dir, "atalho"))

        for path in (".Claude/Settings.json", "app/../.claude/settings.json", "atalho/settings.json"):
            with self.subTest(path=path):
                self.assertIsNotNone(self.respond("Write", {"file_path": f"{self.project_dir}/{path}"}))

    def test_deve_negar_escrita_quando_o_caminho_protegido_vem_com_espaco_nas_pontas(self):
        for path in (".claude/settings.json ", ".claude/settings.local.json\t", ".claude/guardrails-unlocked\n",
                     ".claude/settings.json﻿", ".claude/guardrails-unlocked ﻿ ", "scripts/hooks﻿"):
            for tool_name, key in (("Write", "file_path"), ("Edit", "file_path"), ("NotebookEdit", "notebook_path")):
                with self.subTest(path=path, tool_name=tool_name):
                    self.assertIsNotNone(self.respond(tool_name, {key: f" {self.project_dir}/{path}"}))

    def test_deve_permitir_escrita_quando_o_arquivo_nao_e_protegido(self):
        for path in (".claude/notas.md", "README.md", "app/src/settings.json", "docs/hooks/x.md", "scripts/seed/seed.sql"):
            with self.subTest(path=path):
                self.assertIsNone(self.respond("Write", {"file_path": os.path.join(self.project_dir, path)}))

    def test_deve_negar_comando_quando_cita_um_caminho_protegido(self):
        self.assert_denied(
            "cat .claude/settings.json > copia.json",
            "ls scripts/hooks | tee lista.txt",
            "cat .claude//settings.json | cp x y",
            "ls scripts/./hooks && cp x y",
            "touch .claude/guardrails-unlocked",
            "echo {} > .claude/settings.local.json",
            "rm scripts/hooks/preToolUse/pre_tool_use.py",
            "cp x ~/.claude/settings.json",
            "sed -i '' s/a/b/ .claude/\"settings.json\"",
            "tee SCRIPTS/HOOKS/x.py < y",
            "F=.claude/settings.json; cp x $F",
            "git checkout -- .claude/settings.json",
            "git add scripts/hooks && cp x y",
            "git show HEAD:.claude/settings.json > .claude/settings.json",
            "git diff --output=.claude/settings.json",
            "git -c core.pager=tee log scripts/hooks",
            "git add $(cp x .claude/settings.json)",
            "env cp x .claude/settings.json",
        )

    def test_deve_permitir_comando_que_cita_caminho_protegido_quando_nao_escreve_nele(self):
        self.assert_allowed(
            "git add scripts/hooks .claude/settings.json",
            "git diff --stat -- scripts/hooks",
            "git status .claude/settings.json",
            "git log -p scripts/hooks",
            "git show HEAD:.claude/settings.json",
            f"git -C {self.project_dir} diff scripts/hooks",
            "git add scripts/hooks && git status",
            "make test HOOKS=scripts/hooks",
            "cat .claude/notas.md",
            "scripts/format/format.sh",
            "ls scripts scripts/seed/*.sql",
            "ls .claude/worktrees",
        )

    def test_deve_permitir_comando_que_cita_caminho_protegido_quando_so_le_com_programa_de_leitura(self):
        self.assert_allowed(
            "cat .claude/settings.json",
            "ls scripts/hooks",
            "cat .claude//settings.json",
            "ls scripts/./hooks",
            "head -1 scripts/hooks/hook_process.py",
            "wc -l scripts/hooks/*.py",
            "grep -rn x scripts/hooks | head -5",
            "cat .claude/settings.json; echo ---; ls .claude .claude/*",
            "diff .claude/settings.json .claude/settings.local.json",
        )


class GuardFolderEntryTest(HookCase):
    def test_deve_negar_comando_quando_a_linha_entra_na_pasta_guarda_e_nao_so_le(self):
        self.assert_denied(
            "cd scripts && cp /tmp/x hooks/hook_process.py",
            "cd .claude && cp /tmp/x settings.json",
            "cd .claude; echo x > settings.json",
            "cd ./Scripts/ && touch x",
            "pushd .claude && rm settings.json",
            "builtin cd scripts && touch x",
            "if cd scripts; then touch x; fi",
            "cd app && cd ../scripts && touch x",
            f"cd {self.project_dir}/scripts && touch x",
            "cd scripts && ls > x",
        )

    def test_deve_permitir_comando_quando_a_linha_entra_na_pasta_guarda_e_so_le(self):
        self.assert_allowed(
            "cd scripts && ls",
            "cd .claude && cat notas.md | head -3",
            "cd scripts && git status 2>/dev/null && make test",
            "cd scripts/format && touch x",
            "cd app && touch x",
            "cd .claude/worktrees && touch x",
        )

    def test_deve_negar_comando_que_nao_so_le_quando_a_sessao_ja_esta_na_pasta_protegida(self):
        for directory in ("scripts", ".claude", "scripts/hooks/tests"):
            with self.subTest(directory=directory):
                cwd = os.path.join(self.project_dir, directory)

                self.assertIsNotNone(self.respond_bash("touch x", cwd=cwd))
                self.assertIsNone(self.respond_bash("ls", cwd=cwd))
                self.assertIsNotNone(self.respond_bash('cd "$DIR" && touch x', cwd=cwd))
                self.assertIsNone(self.respond_bash(f"cd {self.project_dir} && touch x", cwd=cwd))


    def test_deve_manter_a_sessao_na_pasta_protegida_quando_o_cd_nao_persiste(self):
        cwd = os.path.join(self.project_dir, "scripts")

        for command in (
            "(cd ..); touch x",
            "D=$(cd .. && pwd) && touch x",
            "D=`cd ..` && touch x",
            "cd .. | cat; touch x",
            "ls | cd ..; touch x",
            "cd .. && cd - && touch x",
            "pushd .. && popd && touch x",
        ):
            with self.subTest(command=command):
                self.assertIsNotNone(self.respond_bash(command, cwd=cwd))

        self.assert_denied("cd scripts && (cd /tmp) && touch x")

    def test_deve_permitir_comando_quando_ele_roda_fora_da_pasta_protegida(self):
        self.assert_allowed(
            "(cd scripts && ls) && touch x",
            "DIR=$(cd scripts && pwd); touch x",
            "pushd scripts && ls && popd && touch x",
            "cd scripts && ls && cd && touch x",
            "cd scripts && cd .. && touch x",
            "if cd scripts; then ls; fi",
            "for f in a; do cd scripts; ls; done",
            "{ cd scripts && ls; }",
            "cd scripts && ls; echo ok",
            f"cd {self.scratchpad_dir}/scripts && touch x",
            "cd app/scripts && touch x",
        )

    def test_deve_negar_comando_quando_a_entrada_na_pasta_vem_disfarcada(self):
        self.assert_denied(
            "time cd scripts && touch x",
            "FOO=1 cd scripts && touch x",
            "CDPATH= cd .claude && touch x",
            "command -p cd scripts && touch x",
            "noglob cd scripts && touch x",
            "cd .clau* && cp /tmp/x settings.json",
            "cd scr?pts && touch x",
            "cd {scripts,x} && touch x",
            "cd ~/.claude && touch x",
            "cd scripts && (touch x)",
            "(cd scripts && (touch x))",
            "cd scripts && echo $(touch x)",
        )


class ProtectedReadingTest(HookCase):
    def test_deve_permitir_comando_que_cita_caminho_protegido_quando_so_le(self):
        self.assert_allowed(
            "git ls-files scripts/hooks",
            "git grep -n x -- scripts/hooks",
            "git grep -n -e -O -- scripts/hooks",
            "git diff scripts/hooks |\nhead -5",
            "git check-ignore -v .claude/settings.local.json",
            "git diff scripts/hooks 2>&1",
            "git diff scripts/hooks >&2",
            "git diff scripts/hooks 2>/dev/null",
            "git diff scripts/hooks &>/dev/null",
            "git diff scripts/hooks | head -40",
            "git log --oneline scripts/hooks 2>&1 | tail -5 | wc -l",
            "git commit -m 'chore: scripts/hooks' -- app",
            "git add scripts/hooks && git commit -F mensagem.txt -- scripts/hooks",
            "git commit --amend --no-edit -- scripts/hooks .claude/settings.json",
        )

    def test_deve_negar_comando_que_cita_caminho_protegido_quando_pode_escrever(self):
        self.assert_denied(
            "git diff scripts/hooks > x",
            "git diff scripts/hooks 2> erro.txt",
            "git diff scripts/hooks >& x",
            "git diff scripts/hooks > 1",
            "git diff scripts/hooks | tee x",
            "git diff scripts/hooks | head > x",
            "git commit -F mensagem.txt -- scripts/hooks > x",
            "git commit -F mensagem.txt -- scripts/hooks && cp x y",
            "git commit --no-verify -F mensagem.txt -- scripts/hooks",
            "git commit -m 'chore: scripts/hooks'",
            "head -1 scripts/hooks/hook_process.py > x",
            "cat .claude/settings.json | tee x",
            "grep -r x scripts/hooks 2> erro.txt",
            "git grep -Ovim x -- scripts/hooks",
            "git grep -nOrm x -- scripts/hooks",
            "git grep -lOtouch x -- scripts/hooks",
            "git grep --open-files-in-pager=vim x -- scripts/hooks",
        )

    def test_deve_indicar_a_saida_por_arquivo_quando_nega_texto_que_cita_caminho_protegido(self):
        decision = self.respond_bash("python3 -c 'print(1)' scripts/hooks")["hookSpecificOutput"]

        self.assertIn("-F", decision["permissionDecisionReason"])
        self.assertIn("--body-file", decision["permissionDecisionReason"])
