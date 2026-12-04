from tests.hook_case import HookCase


class ShellEvasionsTest(HookCase):
    def test_deve_negar_comando_quando_a_opcao_do_shell_consome_valor_antes_do_script(self):
        self.assert_denied(
            "bash -euo pipefail -c 'rm -rf app'",
            "bash -o pipefail -c 'rm -rf app'",
            "bash +O extglob -c 'rm -rf app'",
            "bash --rcfile x -c 'rm -rf app'",
        )
        self.assert_allowed("bash -euo pipefail -c 'ls'", "bash -o pipefail scripts/x.sh")

    def test_deve_negar_remocao_recursiva_quando_a_expansao_pode_sair_da_raiz(self):
        self.assert_denied(
            "rm -rf build/.{.,}/app",
            "rm -rf build/.?/app",
            "rm -rf build/.*/app",
            "rm -rf {/etc/x,y}",
            f"cd /tmp && rm -rf {self.scratchpad_dir}/{{a,b}}",
        )
        self.assert_allowed("rm -rf build/x/*.tmp", "rm -rf build/[ab]/?")

    def test_deve_negar_remocao_recursiva_quando_o_til_vem_fora_de_aspas(self):
        self.scratchpad_dir = self.project_dir + "/build"

        self.assert_denied('rm -rf ~/"build"', "rm -rf ~/'x/build'", "rm -rf ~+/build", 'rm -rf ~"x"')
        self.assert_allowed("rm -rf build/'~x'", "rm -rf build/~")

    def test_deve_negar_comando_destrutivo_quando_o_wrapper_agrupa_opcoes(self):
        self.assert_denied(
            "sudo -Eu root rm -rf app",
            "sudo -nu root rm -rf app",
            "xargs -0I X rm -rf app",
            "env -iC app rm -rf build",
            "noglob rm -rf app",
            "nocorrect rm -rf app",
            "- rm -rf app",
            "repeat 1 rm -rf app",
            "chdir app; rm -rf build",
        )
        self.assert_allowed("sudo -uroot ls", "stdbuf -oL ls")

    def test_deve_negar_comando_quando_a_expansao_sem_aspas_pode_virar_opcao_destrutiva(self):
        self.assert_denied(
            "rm $(echo -rf) app",
            "F=-rf; rm $F app",
            "rm {-rf,app}",
            "find . $ACTION",
            "find . {-delete,-print}",
            "find . {a..z}",
        )
        self.assert_allowed('rm "$FILE"', "rm -- $FILE", 'find "$DIR" -name "*.kt"', "find . -exec ls {} +")

    def test_deve_negar_git_quando_a_opcao_vem_abreviada_ou_aponta_outro_repositorio(self):
        self.assert_denied(
            "git branch --del --forc local",
            "git --git-dir=/outro/.git branch -D x",
            "git --work-tree /outro branch -D x",
        )

    def test_deve_negar_comando_destrutivo_quando_o_shell_confunde_a_leitura(self):
        self.assert_denied(
            "echo $(case $y in a) rm -rf app;; esac)",
            "echo $(case $y in\n a) ls;; b) rm -rf app;; esac)",
            "echo [[ && rm -rf app",
        )
        self.assert_allowed(
            "echo $(case $y in a) ls;; esac) x",
            'if [[ -n "$A" && -n "$B" ]]; then ls; fi',
            "echo $'it\\'s'",
        )


    def test_deve_negar_comando_quando_a_opcao_do_wrapper_esconde_o_programa(self):
        self.assert_denied(
            "xargs --max-args 1 rm -rf app",
            "ls | xargs --max-procs 4 rm -rf",
            "nice --adjustment 5 rm -rf app",
            "/usr/bin/time -o t.log rm -rf app",
            "sudo --desconhecida valor rm -rf app",
        )
        self.assert_allowed("sudo -- ls", "env --ignore-environment ls", "nice --adjustment=5 ls", "xargs --null ls")

    def test_deve_negar_env_s_quando_a_opcao_e_do_proprio_env(self):
        self.assert_denied("env -iS 'ls'", "env --split-string='ls'")
        self.assert_allowed(
            "env LANG=C ls -lS",
            "env FOO=1 git log -S foo",
            "env LC_ALL=C sort -S 1G f",
            "env A=1 ./gradlew test -PfooS",
        )

    def test_deve_negar_git_destrutivo_quando_a_chave_pode_virar_opcao(self):
        self.assert_denied(
            "git push {-f,origin}",
            "git push origin {+main,dev}",
            "git reset {--hard,HEAD}",
            "git clean {-f,-d}",
        )

    def test_deve_ler_a_aritmetica_quando_vem_entre_parenteses_duplos(self):
        self.assert_denied("((x=1<<2))\nrm -rf app\n2\n", "(( $(rm -rf app) ))", "((rm -rf app) )")
        self.assert_allowed("((x = 1 << 3))", "if (( $# > 0 )); then ls; fi", "for ((i=1<<2;i<9;i++)); do ls; done")

    def test_deve_tratar_a_lista_como_dado_quando_vem_numa_atribuicao_de_array(self):
        self.assert_denied("files=($(rm -rf app))", "files=(a b); rm -rf app")
        self.assert_allowed(
            "files=($(git diff --name-only))",
            'arr=("$a" "$b")',
            'arr+=("$f")',
            "files=(*.kt)",
        )

    def test_deve_negar_comando_quando_o_shell_le_o_script_do_stdin_com_argumentos(self):
        self.assert_denied("bash -s -- a <<< 'rm -rf app'", "ls | bash -s a")


class ProtectedPathEvasionsTest(HookCase):
    def test_deve_negar_comando_quando_o_glob_ou_o_mv_alcancam_caminho_protegido(self):
        self.assert_denied(
            "rm scripts/h*/pre_tool_use.py",
            "echo {} > .claude/sett*.json",
            "cp x .claude/{settings.json,y}",
            "touch .claude/guard*",
            "mv .claude /tmp/x",
            "mv ./.claude/ /tmp/x",
            "mv scripts /tmp/x",
            "cp x scripts/{hooks,y}/z",
            "cp -R /tmp/x/. scripts/",
            "rsync -a /tmp/x/ .claude/",
            "ln -sfn /tmp/x scripts",
            "git mv scripts tools",
            "git checkout main -- scripts",
            "git restore .claude",
            'echo x > .claude/"settings.json"',
            "echo x > .claude/set\\tings.json",
            'echo x > scripts/"hooks"/hook_process.py',
            'echo x >.claude/guardrails-"unlocked"',
        )
        self.assert_allowed(
            "ls .claude", "ls .claude/worktrees/*", "grep -r x '.claude/*'", "mv a.md .claude/notas.md", "mv scripts/seed/a.sql b.sql",
            "cat scripts/*.sh",
            "cp scripts/seed/a.sql b.sql",
            "git checkout main",
        )
