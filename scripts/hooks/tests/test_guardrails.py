import os

from tests.hook_case import HookCase

# A lista do hook: o agente não escreve nestes sem o interruptor.
GUARDRAILS = (
    ".github/workflows/pr.yml",
    "scripts/githooks/pre-commit",
    "ci/gradle.properties",
)
# Só o CI guarda: o hook deixa o agente alterar.
LEFT_TO_THE_CI = (
    "architecture/src/test/java/NovaRuleTest.kt",
    "codeLayout/build.gradle.kts",
    "docs/standards/all-tests.md",
    "scripts/format/format.sh",
    ".editorconfig",
    "app/.editorconfig",
    "Makefile",
    "build.gradle.kts",
    "settings.gradle.kts",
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
            "architecture/src", "codeLayout", "docs/standards", "docs/adr", ".github/workflows",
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
        os.symlink(self.in_project("ci"), self.in_project("atalho"))
        disguised = (
            "app/../ci/gradle.properties",
            "atalho/gradle.properties",
            "CI/gradle.properties",
            ".GitHub/Workflows/novo.yml",
            ".claude/worktrees/ramo/ci/gradle.properties",
            ".claude/worktrees/ramo/.github/workflows/pr.yml",
        )

        for path in disguised:
            with self.subTest(path=path):
                self.assertIsNotNone(self.write_response(self.in_project(path)))

    def test_deve_negar_escrita_quando_o_caminho_vem_relativo_ou_com_espaco_nas_pontas(self):
        for path in ("ci/gradle.properties", f" {self.in_project('ci/gradle.properties')}\n"):
            with self.subTest(path=path):
                self.assertIsNotNone(self.write_response(path))

    def test_deve_permitir_escrita_quando_o_arquivo_nao_e_guardrail_do_hook(self):
        outside = os.path.join(self.scratchpad_dir, "ci/gradle.properties")
        paths = [self.in_project(path) for path in OTHERS + LEFT_TO_THE_CI] + [outside]

        for path in paths:
            for tool in WRITE_TOOLS:
                with self.subTest(path=path, tool=tool[0]):
                    self.assertIsNone(self.write_response(path, tool))


class GuardrailCommandTest(GuardrailCase):
    def test_deve_negar_comando_quando_o_redirecionamento_escreve_num_guardrail(self):
        self.assert_denied(
            "echo x > ci/gradle.properties",
            "echo x >> .github/workflows/pr.yml",
            "git log &> ci/log.txt",
            "echo x 2>scripts/githooks/erro.txt",
            "echo x >| scripts/githooks/pre-commit",
            "cat <> ci/gradle.properties",
            "cat > .github/workflows/novo.yml <<'FIM'\nx\nFIM",
        )

    def test_deve_negar_comando_quando_um_programa_de_escrita_alcanca_um_guardrail(self):
        self.assert_denied(
            "rm ci/gradle.properties",
            "rm -f .github/workflows/pr.yml",
            "mv ci/gradle.properties antigo.properties",
            "mv README.md ci/README.md",
            "cp README.md ci/gradle.properties",
            "cp /tmp/pr.yml .github/workflows/",
            "cp -t ci README.md",
            "cp --target-directory=ci README.md",
            "ln -sf README.md ci/gradle.properties",
            "rsync -a /tmp/x/ scripts/githooks/",
            "echo x | tee -a README.md ci/gradle.properties",
            "truncate -s 0 ci/gradle.properties",
            "sed -i '' s/a/b/ ci/gradle.properties",
            "sed -i.bak -e s/a/b/ scripts/githooks/pre-commit",
            "sed --in-place=.bak s/a/b/ .github/workflows/pr.yml",
            "git mv ci/gradle.properties ci/antigo.properties",
            "git rm -r ci",
            "git checkout main -- scripts/githooks",
            "git restore --source=main ci/gradle.properties",
            "git restore --staged --worktree ci/gradle.properties",
            "git restore -SW ci/gradle.properties",
            "git -C .github restore workflows",
        )

    def test_deve_negar_comando_quando_o_alvo_contem_um_guardrail(self):
        self.assert_denied(
            "git restore .",
            "git checkout -- .",
            "mv .github github-antigo",
            "mv scripts /tmp/scripts-antigos",
            "git rm -r --cached .github",
            "mv c? /tmp",
            "mv .gith* /tmp",
        )

    def test_deve_negar_comando_quando_o_guardrail_e_alcancado_por_outro_caminho(self):
        self.assert_denied(
            "cd .github/workflows && rm pr.yml",
            "cd ci; echo x > gradle.properties",
            "bash -c 'rm ci/gradle.properties'",
            "env rm ./ci/gradle.properties",
            "find . -name x -exec rm ci/gradle.properties \\;",
            "bash -c 'echo x > ci/gradle.properties'",
            "sh -c 'cd ci && echo x > gradle.properties'",
            "git checkout main scripts/githooks",
            f"rm {self.project_dir}/ci/gradle.properties",
            "(cd ci && tee gradle.properties)",
        )

    def test_deve_permitir_comando_quando_so_le_executa_ou_copia_de_um_guardrail(self):
        self.assert_allowed(
            "cat ci/gradle.properties .github/workflows/pr.yml",
            "ls ci scripts/githooks",
            "grep -r TODO ci",
            "cp ci/gradle.properties /tmp/gradle.properties",
            "cp -r .github/workflows app/src",
            "cp README.md .",
            "cat ci/gradle.properties > saida.txt",
            "cat < ci/gradle.properties",
            "sed -n 1,10p ci/gradle.properties",
            "sed s/a/b/ ci/gradle.properties > saida.txt",
            "git diff -- ci .github/workflows",
            "git add ci scripts/githooks",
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
            "echo 'rm ci/gradle.properties'",
        )

    def test_deve_permitir_comando_quando_altera_o_que_so_o_ci_guarda(self):
        self.assert_allowed(
            "echo x > Makefile",
            "echo x >> docs/standards/comments.md",
            "echo x >| .editorconfig",
            "cat > architecture/src/Nova.kt <<'FIM'\nx\nFIM",
            "rm Makefile",
            "rm -f architecture/src/Nova.kt",
            "mv settings.gradle.kts antigo.kts",
            "mv README.md docs/standards/README.md",
            "cp README.md Makefile",
            "ln -sf README.md Makefile",
            "rsync -a /tmp/x/ docs/standards/",
            "truncate -s 0 Makefile",
            "sed -i '' s/a/b/ Makefile",
            "sed -i.bak -e s/a/b/ .editorconfig",
            "git mv Makefile Makefile.antigo",
            "git rm -r codeLayout",
            "git checkout main -- docs/standards",
            "git restore --source=main Makefile",
            "git -C docs restore standards",
            "cd docs/standards && rm comments.md",
            "cd architecture; echo x > build.gradle.kts",
            "bash -c 'rm Makefile'",
            "mv docs documentos",
            "rm *.kts",
            "mv Make* /tmp",
            "find architecture -name '*.kt' -exec sed -i '' s/a/b/ {} +",
            "find docs/standards -type f -exec truncate -s 0 {} \\;",
            "rm -rf architecture/build",
            "./gradlew :architecture:test > architecture/build/log.txt 2>&1",
        )

    def plant_copy(self):
        copy = os.path.join(self.scratchpad_dir, "copia")
        os.makedirs(os.path.join(copy, "ci"))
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
            f"cp -R {copy}/ci/ .",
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
            "find ci -name '*.properties' -exec sed -i '' s/a/b/ {} +",
            "find .github/workflows -type f -exec truncate -s 0 {} \\;",
            "find . -name pre-commit -exec sed -i '' s/a/b/ {} \\;",
            "find -L ci -exec mv {} /tmp \\;",
        )

    def test_deve_permitir_comando_quando_o_find_so_le_ou_escreve_longe_dos_guardrails(self):
        self.assert_allowed(
            "find app/src -name '*.kt' -exec sed -i '' s/a/b/ {} +",
            "find ci -name '*.properties' -exec cp {} /tmp \\;",
            "find ci -type f -exec grep -l x {} +",
        )

    def test_deve_negar_comando_quando_o_pathspec_do_git_alcanca_um_guardrail(self):
        self.assert_denied(
            "git restore :/",
            "git restore ':/ci/gradle.properties'",
            "git checkout main -- ':(top)scripts/githooks'",
            "git checkout main -- '*.properties'",
            "git checkout main ':/'",
            "cd app && git restore ':/'",
        )
        self.assert_allowed("git rm 'app/src/*.kt'", "git checkout main -- 'app/src/*.kt'")

    def test_deve_negar_comando_quando_o_alvo_usa_a_pasta_atual_ou_a_do_projeto(self):
        self.assert_denied(
            'echo x > "$PWD/ci/gradle.properties"',
            "echo x > $CLAUDE_PROJECT_DIR/ci/gradle.properties",
            'cd ci && echo x > "${PWD}/gradle.properties"',
            'rm "${CLAUDE_PROJECT_DIR}/ci/gradle.properties"',
        )
        self.assert_allowed(
            'echo x > "$PWD/saida.txt"',
            "echo x > $PWDX/ci/gradle.properties",
            'echo x > "$PWD/$ALVO"',
            'echo x > "$ALVO/../ci/gradle.properties"',
        )


class PreCommitBypassTest(GuardrailCase):
    def test_deve_negar_comando_quando_pula_ou_troca_o_hook_do_git(self):
        self.assert_denied(
            "git commit --no-verify -m x -- app",
            "git commit --no-verif -m x -- app",
            "git commit -n -m x -- app",
            "git commit -anm x -- app",
            "git commit -S -n -m x -- app",
            "git merge --no-verify ramo",
            "git push --no-verify",
            "git -c core.hooksPath=/dev/null commit -m x -- app",
            "git -c CORE.HOOKSPATH= commit -m x -- app",
            "git --config-env=core.hooksPath=VAZIO commit -m x -- app",
            "git config core.hooksPath /dev/null",
            "git config --local core.hooksPath x",
            "git config --unset core.hooksPath",
            "git config set core.hooksPath x",
            "GIT_CONFIG_COUNT=1 GIT_CONFIG_KEY_0=core.hooksPath GIT_CONFIG_VALUE_0=x git commit -m x -- app",
            "export GIT_CONFIG_PARAMETERS=\"'core.hooksPath'='x'\"",
        )

    def test_deve_permitir_comando_quando_o_hook_do_git_continua_valendo(self):
        self.assert_allowed(
            "git commit -m x -- app",
            "git commit -m -n -- app",
            "git commit -F mensagem.txt -- app",
            "git commit --amend --no-edit -- app",
            "git commit -uno -m x -- app",
            "git merge -n ramo",
            "git log -n 3",
            "git config core.hooksPath",
            "git config --get core.hooksPath",
            "git config get core.hooksPath",
            "git config user.name x",
            "git commit -m 'explica o core.hooksPath' -- app",
            "make hooks",
        )
