import os

from tests.test_guardrails import GuardrailCase

SWITCH = ".claude/guardrails-unlocked"
RELEASABLE_COMMANDS = (
    "rm ci/gradle.properties",
    "echo x > .github/workflows/pr.yml",
    "echo x > scripts/githooks/pre-commit",
    "git commit --no-verify -m x -- app",
)
# O que o interruptor não libera: o agente não edita o próprio hook nem as configurações do Claude Code.
UNRELEASABLE_WRITES = ("scripts/hooks/hook_process.py", ".claude/settings.json")
TOGGLE_COMMANDS = (
    "make guardrails-toggle",
    "make -s guardrails-toggle",
    'make guardrails-"toggle"',
    "make 'guardrails-toggle'",
    "echo guardrails-toggle",
    "env make guardrails-toggle",
    "bash -c 'make guardrails-toggle'",
    "make GUARDRAILS-TOGGLE",
)
UNRELEASABLE_COMMANDS = (
    "gh pr edit 1 --add-label guardrails-ok",
    "gh pr edit 1 --add-label=guardrails-ok",
    "gh label create guardrails-ok",
    "gh api -X POST repos/o/r/issues/1/labels -f 'labels[]=guardrails-ok'",
    "echo guardrails-ok",
    "gh pr merge 1 --squash --admin",
    "gh pr merge --admin=true 1",
    "gh api -X PUT repos/o/r/rulesets/1 --input regra.json",
    "gh api --method=DELETE repos/o/r/branches/main/protection",
    "gh api repos/o/r/rulesets -f name=x",
    "gh api repos/o/r/rulesets/1 --field enforcement=disabled",
    "gh api -XDELETE repos/o/r/rulesets/1",
    "gh api graphql -f query='mutation { deleteBranchProtectionRule(input: {}) { clientMutationId } }'",
    "gh api graphql -F query=@x.graphql -f name=updateRepositoryRuleset",
    "env gh pr merge 1 --admin",
    "bash -c 'gh pr merge 1 --admin'",
    'gh pr edit 1 --add-label guardrails-"ok"',
    "gh api -X PUT repos/o/r/pulls/1/merge",
    "gh api repos/o/r/merges -f base=main -f head=ramo",
    "gh api graphql -f query='mutation { mergePullRequest(input: {}) { clientMutationId } }'",
    "gh workflow disable guardrails.yml",
    "gh api -X PUT repos/o/r/actions/workflows/guardrails.yml/disable",
    "gh api -X POST repos/o/r/statuses/abc -f context=Guardrails -f state=success",
    "gh api repos/o/r/check-runs -f name=Guardrails",
)


class GuardrailSwitchTest(GuardrailCase):
    def unlock(self):
        with open(os.path.join(self.project_dir, SWITCH), "w", encoding="utf-8"):
            pass

    def reason(self, response):
        return response["hookSpecificOutput"]["permissionDecisionReason"]

    def test_deve_explicar_como_alternar_o_interruptor_quando_nega_o_que_ele_libera(self):
        responses = [self.write_response(self.in_project("ci/gradle.properties"))]
        responses += [self.respond_bash(command) for command in RELEASABLE_COMMANDS]

        for response in responses:
            with self.subTest(response=response):
                self.assertIn("! make guardrails-toggle", self.reason(response))

    def test_deve_permitir_mudanca_no_guardrail_quando_o_interruptor_existe(self):
        self.unlock()

        self.assertIsNone(self.write_response(self.in_project("ci/gradle.properties")))
        self.assert_allowed(*RELEASABLE_COMMANDS)

    def test_deve_negar_escrita_quando_o_interruptor_nao_libera_o_arquivo(self):
        self.unlock()

        for path in UNRELEASABLE_WRITES:
            with self.subTest(path=path):
                self.assertIsNotNone(self.write_response(self.in_project(path)))

        self.assert_denied("echo x > scripts/hooks/hook_process.py")

    def test_deve_negar_comando_quando_o_agente_se_liberaria_no_github_mesmo_com_o_interruptor(self):
        self.unlock()

        self.assert_denied(*UNRELEASABLE_COMMANDS)

    def test_deve_negar_comando_quando_o_agente_alternaria_o_interruptor_com_ou_sem_ele(self):
        self.assert_denied(*TOGGLE_COMMANDS)

        self.unlock()

        self.assert_denied(*TOGGLE_COMMANDS)

    def test_deve_negar_comando_quando_destroi_ou_toca_o_registro_mesmo_com_o_interruptor(self):
        self.unlock()

        self.assert_denied("rm -rf app/src", f"touch {SWITCH}", "echo {} > .claude/settings.json")
        self.assertIsNotNone(self.write_response(self.in_project(".claude/settings.json")))

    def test_deve_permitir_comando_quando_so_consulta_o_github(self):
        self.assert_allowed(
            "gh pr merge 1 --squash",
            "gh pr merge 1 --admin=false",
            "gh pr view 1 --json labels",
            "gh label list",
            "gh pr edit 1 --add-label Tarefa",
            "gh api repos/o/r/rulesets/1",
            "gh api -X GET repos/o/r/rulesets -f per_page=1",
            "gh api repos/o/r/branches/main/protection --jq .required_status_checks",
            "gh api -X POST repos/o/r/issues/1/comments -f body=x",
            "gh pr create --body-file corpo.md",
            "gh api -X POST repos/o/r/issues/1/comments -f body='ruleset ajustado'",
            "gh api repos/o/r/pulls/1/comments/2/replies -f body='sem branch protection'",
            "gh api graphql -f query='{ repository { branchProtectionRules { totalCount } } }'",
            "gh api repos/o/r/pulls/1/merge",
            "gh workflow list",
        )
