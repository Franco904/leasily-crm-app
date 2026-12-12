from tests.hook_case import HookCase


class CommandNestingTest(HookCase):
    def test_deve_negar_comando_destrutivo_quando_vem_composto_com_outros(self):
        self.assert_denied(
            "ls && rm -rf app",
            "true; rm -rf app",
            "ls | rm -rf app",
            "ls||rm -rf app",
            "ls & rm -rf app",
            "ls\nrm -rf app",
            "(rm -rf app)",
            "{ rm -rf app; }",
            "echo $(rm -rf app)",
            'echo "`rm -rf app`"',
            "diff <(rm -rf app) x",
            "if true; then rm -rf app; fi",
            "for f in a b; do rm -rf app; done",
            "FOO=bar rm -rf app",
            "ls > out.txt; rm -rf app",
            "2>/dev/null rm -rf app",
            "ls # comentário\nrm -rf app",
            "r\\\nm -rf app",
        )

    def test_deve_negar_comando_destrutivo_quando_vem_atras_de_um_wrapper(self):
        self.assert_denied(
            "sudo rm -rf app",
            "sudo -u root rm -rf app",
            "sudo -uroot rm -rf app",
            "env FOO=1 rm -rf app",
            "env -i -u HOME rm -rf app",
            "command rm -rf app",
            "nohup rm -rf app",
            "time rm -rf app",
            "nice -n 5 rm -rf app",
            "timeout 10 rm -rf app",
            "/bin/rm -rf app",
            "\\rm -rf app",
            "ls | xargs rm -rf build",
            "ls | xargs -n 1 -I {} rm -r {}",
            'bash -c "rm -rf app"',
            "sh -lc 'ls && rm -rf app'",
            "sudo bash -c \"zsh -c 'rm -rf app'\"",
            "bash <<EOF\nrm -rf app\nEOF",
            "bash <<< 'rm -rf app'",
        )

    def test_deve_permitir_comando_quando_o_destrutivo_e_apenas_texto(self):
        self.assert_allowed(
            "git commit -m 'fix: nega rm -rf app' -- app",
            'echo "ls && rm -rf app"',
            "git commit -m \"$(cat <<'EOF'\nfix: nega `rm -rf app` e $(rm -rf app)\nrm -rf app\nEOF\n)\" -- app",
            "cat > notas.md <<EOF\nrm -rf app\nEOF",
            "ls # rm -rf app",
            "grep -rn 'rm -rf' .",
            "command -v rm",
            "command -v eval",
            "ls # it's && rm -rf app",
            "cat <<-EOF\n\trm -rf app\n\tEOF\nls",
            "for f in a b; do echo $f; done",
            "echo $((1 + 2)) ${HOME} \"$PWD\"",
        )

    def test_deve_negar_comando_destrutivo_quando_o_heredoc_sem_aspas_o_executa(self):
        self.assert_denied("cat <<EOF\n$(rm -rf app)\nEOF", "cat <<-EOF\n\ttexto\n\tEOF\nrm -rf app")
        self.assert_denied("echo $((1 + $(rm -rf app)))")
