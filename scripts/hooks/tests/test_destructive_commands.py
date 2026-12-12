from tests.hook_case import HookCase


class DestructiveCommandsTest(HookCase):
    def test_deve_negar_remocao_quando_vem_do_find(self):
        self.assert_denied(
            "find . -delete",
            "find build -name '*.class' -delete",
            r"find . -exec rm {} \;",
            "find . -execdir rm -f {} +",
            r"find . -ok /bin/rm {} ';'",
            r"find . -exec sh -c 'rm -rf app' \;",
            r"find . -name x -exec ls {} \; -delete",
        )

    def test_deve_permitir_find_quando_so_le(self):
        self.assert_allowed("find . -name '*.kt'", "find . -exec grep -l x {} +", "find . -name rm")

    def test_deve_negar_git_quando_descarta_trabalho(self):
        self.assert_denied(
            "git clean -f",
            "git clean -fdx",
            "git clean -d --force",
            "git reset --hard",
            "git reset --hard HEAD~1",
            "git reset --har origin/main",
            "git -C /tmp reset --hard",
            "git -c core.x=1 --no-pager reset -q --hard",
            "git push --force",
            "git push -f origin main",
            "git push -uf origin main",
            "git push --forc",
            "git push --mirror",
            "git push --mirr origin",
            "git push origin +main",
            "git push origin +HEAD:main",
            "git push --force-with-lease --force",
            "git push --force-with-lease -f",
        )

    def test_deve_permitir_git_quando_preserva_o_trabalho(self):
        self.assert_allowed(
            "git clean -n",
            "git clean -nd",
            "git reset HEAD~1",
            "git reset --soft HEAD~1",
            "git push",
            "git push -u origin chore/x",
            "git push --force-with-lease",
            "git push --force-with-lease=main:abc123 origin main",
            "git push --force-if-includes --force-with-lease",
            "git push --follow-tags",
            "git push -o ci.skip origin main",
            "git push -o +opcao origin main",
            "git clean -n -e -fora",
            "git clean -n -- -f",
            "git checkout -f main",
            "git commit -m 'git reset --hard' -- app",
        )
