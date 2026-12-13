from tests.hook_case import HookCase

LABEL = "guardrails-ok"
APPLYING_COMMANDS = (
    f"gh pr edit 1 --add-label {LABEL}",
    f"gh pr edit 1 --add-label={LABEL}",
    f"gh pr edit 1 --add-label Tarefa,{LABEL}",
    "gh pr edit 1 --add-label GUARDRAILS-OK",
    f"gh pr edit 1 --add-label '{LABEL}'",
    'gh pr edit 1 --add-label guardrails-"ok"',
    f"gh pr create --title x --label {LABEL}",
    f"gh pr create --label={LABEL} --body-file corpo.md",
    f"gh issue create --title x --body x -l {LABEL}",
    f"gh issue edit 1 -l{LABEL}",
    f"gh label create {LABEL}",
    f"gh label edit {LABEL} --color fff",
    f"gh label clone o/r --force {LABEL}",
    f"gh api -X POST repos/o/r/issues/1/labels -f 'labels[]={LABEL}'",
    f"gh api repos/o/r/issues/1/labels -f labels[]={LABEL}",
    f"gh api -X PATCH repos/o/r/issues/1 -f 'labels[]={LABEL}'",
    f"gh api -X PUT repos/o/r/issues/1/labels --raw-field 'labels=[\"{LABEL}\"]'",
    f"gh api repos/o/r/labels -f name={LABEL}",
    "gh api -X POST repos/o/r/issues/1/labels --input corpo.json",
    "gh api -X POST repos/o/r/issues/1/labels -F labels=@corpo.json",
    "gh api graphql -f query='mutation { addLabelsToLabelable(input: {}) { clientMutationId } }'",
    "gh api graphql -f query='mutation { createLabel(input: {}) { clientMutationId } }'",
    "gh api graphql -F query=@x.graphql -f labelIds=abc",
    f"gh api -X PATCH repos/o/r/labels/x -f new_name={LABEL}",
    f"gh api --method PATCH repos/o/r/labels/x -f new_name={LABEL} -f color=fff",
    f"bash -c 'gh pr edit 1 --add-label {LABEL}'",
    f"env gh pr edit 1 --add-label {LABEL}",
    f"gh pr create -dl {LABEL}",
    f"gh pr create -d -l {LABEL}",
    f"gh pr create -dl{LABEL}",
)
HIDING_COMMANDS = (
    'gh pr edit 1 --add-label "$(cat x)"',
    "gh pr edit 1 --add-label `cat x`",
    "gh pr edit 1 --add-label $L",
    'gh pr edit 1 --add-label "${L}"',
    'gh pr edit 1 --label "$L"',
    'gh pr edit 1 -l "$(cat x)"',
    'gh pr edit 1 --add-label="$L"',
    'gh pr edit 1 --add-label Tarefa,"$L"',
    'gh label create "$L"',
    'gh api -X POST repos/o/r/issues/1/labels -f "labels[]=$L"',
    'gh api -X POST repos/o/r/issues/1/labels -f "labels[]=$(cat x)"',
    "echo x | xargs gh pr edit 1 --add-label",
    'gh pr create -dl "$L"',
    'gh api -X PATCH repos/o/r/labels/x -f "new_name=$L"',
    'gh api graphql -f query="$(cat mutacao.graphql)"',
    'gh api graphql -f "query=$(cat mutacao.graphql)"',
    'gh api graphql -f query=$QUERY',
    "gh api graphql --input mutacao.json",
    "gh api graphql --input - < mutacao.json",
)
FREE_TEXT_COMMANDS = (
    f"gh issue create --title 'liberar com {LABEL}' --body-file corpo.md",
    f"gh issue create --title x --body 'o dev aplica a label {LABEL}'",
    f"gh pr create --title 'chore: usa {LABEL}' --body 'aplique a {LABEL}'",
    f"gh pr edit 1 --body 'aguarda {LABEL}'",
    f"gh issue comment 1 --body 'precisa de {LABEL}'",
    f"git commit -m 'doc: cita {LABEL}' -- README.md",
    f"git commit -m 'doc: cita {LABEL}' -m 'corpo com {LABEL}' -- README.md",
    f"echo {LABEL}",
    f"gh api -X POST repos/o/r/issues/1/comments -f body='precisa de {LABEL}'",
    "gh pr create --title x --body-file corpo.md",
    'gh pr create --title x --body "$(cat corpo.md)"',
    "gh pr create --title x --body-file corpo.md --label Tarefa",
    "gh pr edit 1 --add-label Tarefa -l bug",
    "gh issue list --label Tarefa",
    'gh issue list -l "$L"',
    f"gh pr list --label {LABEL}",
    "gh label list",
    "gh pr create -d --title x --body-file corpo.md",
    "gh pr create -dl Tarefa",
    "gh pr create -t 'x -l y' -b 'dl'",
    "gh api -X PATCH repos/o/r/labels/x -f new_name=Tarefa",
    'gh api graphql -f query=\'query($o: String!) { repository(owner: $o, name: "r") { id } }\' -F o="$DONO"',
    "gh api -X POST repos/o/r/issues/1/labels -f 'labels[]=Tarefa'",
    "gh api graphql -f query='{ repository { labels(first: 5) { totalCount } } }'",
)


class ReleaseLabelTest(HookCase):
    def reason(self, command):
        return self.respond_bash(command)["hookSpecificOutput"]["permissionDecisionReason"]

    def test_deve_negar_comando_quando_aplica_a_label_de_liberacao(self):
        self.assert_denied(*APPLYING_COMMANDS)

    def test_deve_negar_comando_quando_operando_de_label_esconde_o_nome(self):
        self.assert_denied(*HIDING_COMMANDS)

    def test_deve_permitir_comando_quando_cita_a_label_so_em_texto_livre(self):
        self.assert_allowed(*FREE_TEXT_COMMANDS)

    def test_deve_dizer_a_operacao_negada_e_que_so_o_dev_aplica_a_label(self):
        option, label_command, hidden = APPLYING_COMMANDS[0], APPLYING_COMMANDS[10], HIDING_COMMANDS[0]

        for command in (option, label_command, hidden):
            with self.subTest(command=command):
                self.assertIn("Só o dev aplica a label de liberação", self.reason(command))

        self.assertIn("a opção de label do `gh` com a label", self.reason(option))
        self.assertIn("gh label com a label", self.reason(label_command))
        self.assertIn("só se conhece na execução", self.reason(hidden))
