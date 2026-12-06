import os

from tests.hook_case import HookCase

GUARDRAILS = (
    "architecture/src/test/java/NovaRuleTest.kt",
    "codeLayout/build.gradle.kts",
    "docs/guidelines/0002-all-tests.md",
    ".github/workflows/pr.yml",
    "scripts/format/format.sh",
    "scripts/githooks/pre-commit",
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
    "docs/adr/0001-core-shared-kernel.md",
    "app/src/main/architecture/Foo.kt",
)
WRITE_TOOLS = (("Write", "file_path"), ("Edit", "file_path"), ("NotebookEdit", "notebook_path"))


class GuardrailCase(HookCase):
    """Projeto com as pastas dos guardrails plantadas."""

    def setUp(self):
        super().setUp()
        for path in (
            "architecture/src", "codeLayout", "docs/guidelines", "docs/adr", ".github/workflows",
            "scripts/format", "scripts/githooks", "scripts/seed", "ci", ".claude/worktrees/ramo",
        ):
            os.makedirs(os.path.join(self.project_dir, path), exist_ok=True)
        for path in ("Makefile", "build.gradle.kts"):
            with open(os.path.join(self.project_dir, path), "w", encoding="utf-8"):
                pass

    def write_response(self, path, tool=("Write", "file_path")):
        tool_name, key = tool

        return self.respond(tool_name, {key: path})

    def in_project(self, path):
        return os.path.join(self.project_dir, path)


class GuardrailWriteTest(GuardrailCase):
    def test_deve_negar_escrita_quando_o_arquivo_e_guardrail(self):
        for path in GUARDRAILS:
            for tool in WRITE_TOOLS:
                with self.subTest(path=path, tool=tool[0]):
                    self.assertIsNotNone(self.write_response(self.in_project(path), tool))

    def test_deve_negar_escrita_quando_o_guardrail_vem_disfarcado(self):
        os.symlink(self.in_project("architecture"), self.in_project("atalho"))
        disguised = (
            "app/../Makefile",
            "atalho/src/Nova.kt",
            "makefile",
            "Docs/Guidelines/0013-naming.md",
            ".claude/worktrees/ramo/architecture/Nova.kt",
            ".claude/worktrees/ramo/Makefile",
        )

        for path in disguised:
            with self.subTest(path=path):
                self.assertIsNotNone(self.write_response(self.in_project(path)))

    def test_deve_negar_escrita_quando_o_caminho_vem_relativo_ou_com_espaco_nas_pontas(self):
        for path in ("Makefile", f" {self.in_project('Makefile')}\n"):
            with self.subTest(path=path):
                self.assertIsNotNone(self.write_response(path))

    def test_deve_permitir_escrita_quando_o_arquivo_nao_e_guardrail(self):
        outside = os.path.join(self.scratchpad_dir, "architecture/Nova.kt")

        for path in [self.in_project(path) for path in OTHERS] + [outside]:
            with self.subTest(path=path):
                self.assertIsNone(self.write_response(path))


class GuardrailCommandTest(GuardrailCase):
    def test_deve_negar_comando_quando_o_redirecionamento_escreve_num_guardrail(self):
        self.assert_denied(
            "echo x > Makefile",
            "echo x >> docs/guidelines/0012-comments.md",
            "git log &> ci/log.txt",
            "echo x 2>codeLayout/erro.txt",
            "echo x >| .editorconfig",
            "cat <> Makefile",
            "cat > architecture/src/Nova.kt <<'FIM'\nx\nFIM",
        )

    def test_deve_negar_comando_quando_um_programa_de_escrita_alcanca_um_guardrail(self):
        self.assert_denied(
            "rm Makefile",
            "rm -f architecture/src/Nova.kt",
            "mv settings.gradle.kts antigo.kts",
            "mv README.md ci/README.md",
            "cp README.md Makefile",
            "cp /tmp/build.gradle.kts .",
            "cp -t ci README.md",
            "cp --target-directory=ci README.md",
            "ln -sf README.md Makefile",
            "rsync -a /tmp/x/ docs/guidelines/",
            "echo x | tee -a README.md Makefile",
            "truncate -s 0 Makefile",
            "sed -i '' s/a/b/ Makefile",
            "sed -i.bak -e s/a/b/ .editorconfig",
            "sed --in-place=.bak s/a/b/ docs/guidelines/0012-comments.md",
            "git mv Makefile Makefile.antigo",
            "git rm -r codeLayout",
            "git checkout main -- docs/guidelines",
            "git restore --source=main Makefile",
            "git restore --staged --worktree Makefile",
            "git restore -SW Makefile",
            "git -C docs restore guidelines",
        )

    def test_deve_negar_comando_quando_o_alvo_contem_um_guardrail(self):
        self.assert_denied(
            "git restore .",
            "git checkout -- .",
            "mv docs documentos",
            "mv scripts /tmp/scripts-antigos",
            "git rm -r --cached .github",
            "rm *.kts",
            "mv Make* /tmp",
        )

    def test_deve_negar_comando_quando_o_guardrail_e_alcancado_por_outro_caminho(self):
        self.assert_denied(
            "cd docs/guidelines && rm 0012-comments.md",
            "cd architecture; echo x > build.gradle.kts",
            "bash -c 'rm Makefile'",
            "env rm ./Makefile",
            "find . -name x -exec rm Makefile \\;",
            "bash -c 'echo x > Makefile'",
            "sh -c 'cd ci && echo x > gradle.properties'",
            "git checkout main docs/guidelines",
            f"rm {self.project_dir}/Makefile",
            "(cd ci && tee gradle.properties)",
        )

    def test_deve_permitir_comando_quando_so_le_executa_ou_copia_de_um_guardrail(self):
        self.assert_allowed(
            "cat Makefile docs/guidelines/0012-comments.md",
            "ls architecture codeLayout",
            "grep -r TODO architecture",
            "cp Makefile /tmp/Makefile",
            "cp -r docs/guidelines app/src",
            "cp README.md .",
            "cat Makefile > saida.txt",
            "cat < Makefile",
            "sed -n 1,10p Makefile",
            "sed s/a/b/ Makefile > saida.txt",
            "git diff -- architecture docs/guidelines",
            "git add Makefile architecture",
            "git checkout main",
            "git checkout -b chore/guardrails",
            "git checkout ci/ajuste",
            "git restore --staged .",
            "git restore app/src",
            "rm app/src/Foo.kt",
            "mv app/src/A.kt app/src/B.kt",
            "make format",
            "scripts/format/format.sh",
            "cd architecture && ../gradlew test",
            "echo 'rm Makefile'",
        )

    def plant_copy(self):
        copy = os.path.join(self.scratchpad_dir, "copia")
        os.makedirs(os.path.join(copy, "docs/guidelines"))
        with open(os.path.join(copy, "Makefile"), "w", encoding="utf-8"):
            pass

        return copy

    def test_deve_negar_comando_quando_copia_o_conteudo_de_uma_pasta_sobre_um_guardrail(self):
        copy = self.plant_copy()

        self.assert_denied(
            f"cp -R {copy}/. .",
            f"cp -R {copy}/ .",
            f"rsync -a {copy}/ .",
            f"cp {copy}/* .",
            f"cp -R {copy}/* .",
            f"cp -R {copy}/docs/ .",
        )

    def test_deve_permitir_comando_quando_copia_o_conteudo_de_uma_pasta_longe_dos_guardrails(self):
        copy = self.plant_copy()

        self.assert_allowed(
            f"cp -R {copy}/. app/src",
            f"rsync -a {copy}/ app/src",
            f"mv {copy}/ app/src",
            f"mv {copy}/ .",
        )

    def test_deve_negar_comando_quando_o_find_entrega_a_um_programa_de_escrita_o_que_acha_num_guardrail(self):
        self.assert_denied(
            "find architecture -name '*.kt' -exec sed -i '' s/a/b/ {} +",
            "find docs/guidelines -type f -exec truncate -s 0 {} \\;",
            "find . -name Makefile -exec sed -i '' s/a/b/ {} \\;",
            "find -L ci -exec mv {} /tmp \\;",
        )

    def test_deve_permitir_comando_quando_o_find_so_le_ou_escreve_longe_dos_guardrails(self):
        self.assert_allowed(
            "find app/src -name '*.kt' -exec sed -i '' s/a/b/ {} +",
            "find architecture -name '*.kt' -exec cp {} /tmp \\;",
            "find architecture -type f -exec grep -l x {} +",
        )

    def test_deve_negar_comando_quando_o_pathspec_do_git_alcanca_um_guardrail(self):
        self.assert_denied(
            "git restore :/",
            "git restore ':/Makefile'",
            "git checkout main -- ':(top)docs/guidelines'",
            "git checkout main -- '*.kts'",
            "git checkout main ':/'",
            "cd app && git restore ':/'",
        )
        self.assert_allowed("git rm 'app/src/*.kt'", "git checkout main -- 'app/src/*.kt'")

    def test_deve_permitir_comando_quando_escreve_na_saida_de_build_de_um_modulo_de_regra(self):
        self.assert_allowed(
            "rm -rf architecture/build",
            "rm -rf codeLayout/build",
            "./gradlew :architecture:test > architecture/build/log.txt 2>&1",
            "echo x | tee codeLayout/build/x.log",
        )
        self.assert_denied("rm codeLayout/build.gradle.kts", "echo x > architecture/buildNotes.md")

    def test_deve_negar_comando_quando_o_alvo_usa_a_pasta_atual_ou_a_do_projeto(self):
        self.assert_denied(
            'echo x > "$PWD/Makefile"',
            "echo x > $CLAUDE_PROJECT_DIR/Makefile",
            'cd ci && echo x > "${PWD}/gradle.properties"',
            'rm "${CLAUDE_PROJECT_DIR}/Makefile"',
        )
        self.assert_allowed(
            'echo x > "$PWD/saida.txt"',
            "echo x > $PWDX/Makefile",
            'echo x > "$PWD/$ALVO"',
            'echo x > "$ALVO/../Makefile"',
        )


class PreCommitBypassTest(GuardrailCase):
    def test_deve_negar_comando_quando_pula_ou_troca_o_hook_do_git(self):
        self.assert_denied(
            "git commit --no-verify -m x",
            "git commit --no-verif -m x",
            "git commit -n -m x",
            "git commit -anm x",
            "git commit -S -n -m x",
            "git merge --no-verify ramo",
            "git push --no-verify",
            "git -c core.hooksPath=/dev/null commit -m x",
            "git -c CORE.HOOKSPATH= commit -m x",
            "git --config-env=core.hooksPath=VAZIO commit -m x",
            "git config core.hooksPath /dev/null",
            "git config --local core.hooksPath x",
            "git config --unset core.hooksPath",
            "git config set core.hooksPath x",
            "GIT_CONFIG_COUNT=1 GIT_CONFIG_KEY_0=core.hooksPath GIT_CONFIG_VALUE_0=x git commit -m x",
            "export GIT_CONFIG_PARAMETERS=\"'core.hooksPath'='x'\"",
        )

    def test_deve_permitir_comando_quando_o_hook_do_git_continua_valendo(self):
        self.assert_allowed(
            "git commit -m x",
            "git commit -m -n",
            "git commit -F mensagem.txt -- app",
            "git commit --amend --no-edit",
            "git commit -uno -m x",
            "git merge -n ramo",
            "git log -n 3",
            "git config core.hooksPath",
            "git config --get core.hooksPath",
            "git config get core.hooksPath",
            "git config user.name x",
            "git commit -m 'explica o core.hooksPath'",
            "make hooks",
        )
