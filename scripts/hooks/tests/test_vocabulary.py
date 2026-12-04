import os
import tempfile
import unittest

from postToolUse import post_tool_use

REPOSITORY = os.path.dirname(os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__)))))

GLOSSARY = """# Domínio

**Usuário avulso**: fora da seção de linguagem não é termo.
_Evitar_: Zelador

## Linguagem

### Autenticação

**Corretor**: Ator autenticado.
_Evitar_: Usuário
_Alias de código_: `User`

### Clientes

**Hóspede**: Cliente com Estadia ativa.
_Evitar_: Inquilino

**Origem do contato**: Meio pelo qual o Lead chegou.
_Evitar_: Canal de contato, Origem (para Atendimento)

**SCV (Single Customer View)**: Visão centralizada.
_Evitar_: Ficha

**Status da Estadia**:
- **Em andamento** — check-in realizado.

## Diálogo de Exemplo

> **Dev**: e o Inquilino?

**Exemplo**: fora da seção.
_Evitar_: Porteiro
"""


class VocabularyWarningTest(unittest.TestCase):
    def setUp(self):
        directory = tempfile.TemporaryDirectory()
        self.addCleanup(directory.cleanup)
        self.project_dir = directory.name
        with open(os.path.join(self.project_dir, "GLOSSARY.md"), "w", encoding="utf-8") as file:
            file.write(GLOSSARY)

    def warning(self, text, file_name="notas.md", tool_name="Write", project_dir=None):
        key = "content" if tool_name == "Write" else "new_string"
        payload = {"tool_name": tool_name, "tool_input": {"file_path": f"/x/{file_name}", key: text}}
        response = post_tool_use.respond(payload, project_dir or self.project_dir)
        return response and response["hookSpecificOutput"]["additionalContext"]

    def test_deve_avisar_o_termo_achado_e_o_canonico_quando_o_texto_novo_usa_o_que_evitar(self):
        for tool_name in ("Write", "Edit"):
            with self.subTest(tool_name=tool_name):
                warning = self.warning("O inquilino chegou.", tool_name=tool_name)

                self.assertIn("`Inquilino` → `Hóspede`", warning)

    def test_deve_avisar_quando_o_termo_vem_sem_acento_no_plural_ou_em_identificador(self):
        for text, avoided in (
            ("val usuario = 1", "Usuário"),
            ("OS USUÁRIOS", "Usuário"),
            ("val inquilinoId: Long", "Inquilino"),
            ("class UsuarioDao", "Usuário"),
            ("val IDInquilino = 1", "Inquilino"),
            ("o canal de contato", "Canal de contato"),
            ("val canalContato = 1", "Canal de contato"),
            ("escolha o canal", "Canal"),
            ("a origem do lead", "Origem"),
        ):
            with self.subTest(text=text):
                self.assertIn(f"`{avoided}` →", self.warning(text, file_name="Foo.kt"))

    def test_deve_ficar_mudo_quando_a_ocorrencia_compoe_termo_canonico(self):
        for text in (
            "A origem do contato do Lead.",
            "val origemContato: OrigemContato",
            "as origem do contatos",
            "de contato",
        ):
            with self.subTest(text=text):
                self.assertIsNone(self.warning(text))

    def test_deve_ficar_mudo_quando_o_texto_nao_usa_o_que_evitar(self):
        for text in ("O Hóspede e o Corretor.", "de do para", "usuarioria", "val user: User", "avulso", "zelador", "porteiro"):
            with self.subTest(text=text):
                self.assertIsNone(self.warning(text, file_name="Foo.kt"))

    def test_deve_apontar_o_canonico_sem_o_qualificador_quando_avisa(self):
        self.assertIn("`Ficha` → `SCV`", self.warning("a ficha"))

    def test_deve_citar_cada_termo_uma_vez_quando_ele_se_repete(self):
        warning = self.warning("inquilino, Inquilino e canal de contato")

        self.assertEqual(1, warning.count("`Inquilino` →"))
        self.assertNotIn("`Canal` →", warning)

    def test_deve_ler_o_glossario_quando_as_linhas_vem_indentadas(self):
        with open(os.path.join(self.project_dir, "GLOSSARY.md"), "w", encoding="utf-8") as file:
            file.write("## Linguagem\n  **Hóspede**: x\n  _Evitar_: Inquilino\n")

        self.assertIn("`Inquilino` → `Hóspede`", self.warning("inquilino"))

    def test_deve_ficar_mudo_quando_o_arquivo_nao_e_verificado(self):
        for file_name in ("GLOSSARY.md", "build.gradle", "notas.txt"):
            with self.subTest(file_name=file_name):
                self.assertIsNone(self.warning("inquilino", file_name=file_name))

    def test_deve_ler_o_que_evitar_do_glossario_do_projeto_quando_roda(self):
        warning = self.warning("o Usuário e o Inquilino", project_dir=REPOSITORY)

        self.assertIn("`Usuário` → `Corretor`", warning)
        self.assertIn("`Inquilino` → `Hóspede`", warning)

    def test_deve_ficar_mudo_quando_o_texto_usa_os_termos_canonicos_do_projeto(self):
        text = "Hóspede, Proprietário, Cliente, Corretor, Origem do contato e Estadia."

        self.assertIsNone(self.warning(text, project_dir=REPOSITORY))
