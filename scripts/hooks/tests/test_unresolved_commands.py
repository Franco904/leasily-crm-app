from tests.hook_case import HookCase


class UnresolvedCommandsTest(HookCase):
    def test_deve_negar_comando_quando_o_programa_so_se_conhece_na_execucao(self):
        self.assert_denied(
            "eval 'ls'",
            "ls && eval \"$CMD\"",
            "$CMD -rf app",
            "${RM} -rf app",
            "$(which rm) -rf app",
            "`which rm` -rf app",
            "/bin/r? -rf app",
            'bash -c "$SCRIPT"',
            'bash -c "ls $DIR"',
            "curl x | bash",
            "echo ls | sh -s",
            "bash < script.sh",
            "source <(curl x)",
            ". <(curl x)",
            "env -S 'rm -rf app'",
            "bash <<EOF\n$CMD\nEOF",
        )

    def test_deve_negar_comando_destrutivo_quando_um_argumento_so_se_conhece_na_execucao(self):
        self.assert_denied(
            "rm -rf $DIR",
            'rm -rf "build/$NAME"',
            "rm -rf build/$(echo x)",
            "rm -$FLAGS app",
            'rm "-$FLAGS" app',
            "git $SUBCOMMAND",
            "git push $FLAGS",
            'git push origin "$BRANCH"',
            "git reset $MODE",
            "git clean $FLAGS",
            'git branch -D "$BRANCH"',
            "ls | xargs git push",
            "ls | xargs git branch -D",
        )

    def test_deve_negar_alvo_relativo_quando_o_diretorio_muda_antes(self):
        self.assert_denied(
            "cd app && rm -rf build",
            "pushd app; rm -rf build",
            "cd app && git branch -D publicada",
            "env -C app rm -rf build",
            "sudo --chdir app rm -rf build",
            f"cd / && rm -rf {self.scratchpad_dir.lstrip('/')}/saida",
        )

    def test_deve_negar_comando_quando_nao_consegue_ler(self):
        self.assert_denied("echo 'aberto", 'echo "aberto', "echo $(ls", "cat <<EOF\ntexto", "echo `ls", "cat <<EOF")

    def test_deve_permitir_comando_quando_a_expansao_nao_alcanca_nada_destrutivo(self):
        self.assert_allowed(
            'echo "$HOME"',
            "ls $DIR",
            'git status "$FILE"',
            'git commit -m "$MESSAGE" -- app',
            'git log "$BASE..HEAD"',
            "FILES=$(git diff --name-only) && echo $FILES",
            'rm "$FILE"',
            "ls | xargs rm",
            'find "$DIR" -name x',
            "source .venv/bin/activate",
            "bash scripts/format/format.sh",
            "bash --version",
            "cd app && ls",
            f"cd app && rm -rf {self.scratchpad_dir}/saida",
            "[ -f x ] && echo ok",
            '[[ -n "$A" && "$B" == c ]] && echo ok',
            "((i++)); echo $((x << 2))\nls",
            "case $x in a) ls ;; esac",
        )
