import json
import os
import subprocess
import sys
import tempfile
import unittest

import review_job

SCRIPT = review_job.__file__
HEAD_SHA = "a1b2c3"
# Lado novo: linhas 10 a 13 no primeiro trecho (a 11 e a 12 são novas) e 40 a 41 no segundo.
PATCH = """@@ -10,3 +10,4 @@ class Estadia
 contexto
-removida
+nova
+outra
 contexto
@@ -30,2 +40,2 @@
 contexto
+nova
\\ No newline at end of file"""
FILES = [{"filename": "app/Estadia.kt", "patch": PATCH}]


def finding(**fields):
    return {
        "path": "app/Estadia.kt",
        "line": 11,
        "severity": "should fix",
        "body": "Nome vago",
        **fields,
    }


class ReviewTest(unittest.TestCase):
    def review(self, *comments, files=FILES, summary=""):
        return review_job.review({"summary": summary, "comments": list(comments)}, files, HEAD_SHA)

    def test_deve_publicar_o_achado_inline_com_a_etiqueta_de_severidade(self):
        for severity in ("must fix", "should fix", "nitpick", "question"):
            with self.subTest(severity=severity):
                self.assertEqual(
                    [
                        {
                            "path": "app/Estadia.kt",
                            "line": 11,
                            "side": "RIGHT",
                            "body": f"**[{severity}]** Nome vago",
                        }
                    ],
                    self.review(finding(severity=severity))["comments"],
                )

    def test_deve_ancorar_a_faixa_quando_o_achado_tem_mais_de_uma_linha(self):
        comment = self.review(finding(start_line=10, line=13))["comments"][0]

        self.assertEqual(10, comment["start_line"])
        self.assertEqual("RIGHT", comment["start_side"])
        self.assertEqual(13, comment["line"])

    def test_nao_deve_enviar_o_inicio_da_faixa_quando_ela_tem_uma_linha_so(self):
        for start_line in (11, None):
            with self.subTest(start_line=start_line):
                comment = self.review(finding(start_line=start_line, line=11))["comments"][0]

                self.assertNotIn("start_line", comment)
                self.assertNotIn("start_side", comment)

    def test_deve_preservar_o_bloco_de_sugestao(self):
        body = "Nome vago\n\n```suggestion\n    val diaria = 1\n```"

        self.assertEqual(
            f"**[should fix]** {body}", self.review(finding(body=body))["comments"][0]["body"]
        )

    def test_deve_publicar_como_comentario_no_commit_revisado_mesmo_com_must_fix(self):
        review = self.review(finding(severity="must fix"))

        self.assertEqual(("COMMENT", HEAD_SHA), (review["event"], review["commit_id"]))

    def test_deve_levar_ao_corpo_da_revisao_o_achado_com_ancora_fora_do_diff(self):
        out_of_diff = (
            finding(path="README.md"),
            finding(line=9),
            finding(line=14),
            finding(line=39),
            finding(line=42),
            finding(start_line=9, line=11),
            finding(start_line=13, line=40),
            finding(start_line=12, line=11),
        )

        for comment in out_of_diff:
            with self.subTest(comment=comment):
                review = self.review(finding(line=13, body="No diff"), comment)

                self.assertEqual(["**[should fix]** No diff"], [it["body"] for it in review["comments"]])
                self.assertIn(f"{comment['path']}:{comment['line']}", review["body"])
                self.assertIn("**[should fix]** Nome vago", review["body"])

    def test_deve_aceitar_ancora_nas_bordas_de_cada_trecho_do_diff(self):
        for line in (10, 13, 40, 41):
            with self.subTest(line=line):
                self.assertEqual(1, len(self.review(finding(line=line))["comments"]))

    def test_deve_ancorar_so_na_linha_do_trecho_quando_o_cabecalho_omite_o_tamanho(self):
        files = [{"filename": "app/Estadia.kt", "patch": "@@ -1 +1 @@\n-antiga\n+nova"}]

        review = self.review(finding(line=1), finding(line=2), files=files)

        self.assertEqual([1], [comment["line"] for comment in review["comments"]])

    def test_deve_levar_ao_corpo_o_achado_de_arquivo_removido(self):
        files = [{"filename": "app/Estadia.kt", "patch": "@@ -1,2 +0,0 @@\n-antiga\n-antiga"}]

        review = self.review(finding(line=0), finding(line=1), files=files)

        self.assertEqual([], review["comments"])

    def test_deve_levar_ao_corpo_o_achado_de_arquivo_sem_patch(self):
        review = self.review(finding(), files=[{"filename": "app/Estadia.kt", "patch": None}])

        self.assertEqual([], review["comments"])
        self.assertIn("app/Estadia.kt:11", review["body"])

    def test_deve_abrir_o_corpo_com_o_resumo_da_revisao(self):
        review = self.review(finding(), summary="Sem critérios de aceitação")

        self.assertTrue(review["body"].startswith("Sem critérios de aceitação"))

    def test_deve_publicar_a_revisao_quando_nao_ha_achados(self):
        review = self.review()

        self.assertEqual([], review["comments"])
        self.assertIn("Nenhum achado", review["body"])

    def test_nao_deve_dizer_que_nao_ha_achados_quando_ha_um_dentro_ou_fora_do_diff(self):
        for comment in (finding(), finding(path="README.md")):
            with self.subTest(comment=comment):
                self.assertNotIn("Nenhum achado", self.review(comment)["body"])


class ReviewJobProcessTest(unittest.TestCase):
    """Como o workflow roda o job: evento no `GITHUB_EVENT_PATH`, um arquivo por linha no stdin."""

    def run_job(self, result):
        event = {"pull_request": {"head": {"sha": HEAD_SHA}}}

        with tempfile.TemporaryDirectory() as directory:
            event_path = os.path.join(directory, "evento.json")
            result_path = os.path.join(directory, "resultado.json")

            with open(event_path, "w", encoding="utf-8") as file:
                json.dump(event, file)

            with open(result_path, "w", encoding="utf-8") as file:
                file.write(result)

            return subprocess.run(
                [sys.executable, "-B", SCRIPT, result_path],
                input="".join(json.dumps(item) + "\n" for item in FILES),
                capture_output=True,
                text=True,
                env={**os.environ, "GITHUB_EVENT_PATH": event_path},
                check=False,
            )

    def test_deve_imprimir_a_revisao_quando_o_resultado_e_valido(self):
        findings = {"summary": "Resumo", "comments": [finding()]}

        job = self.run_job(json.dumps({"is_error": False, "structured_output": findings}))

        self.assertEqual(0, job.returncode, job.stderr)
        self.assertEqual(review_job.review(findings, FILES, HEAD_SHA), json.loads(job.stdout))

    def test_deve_falhar_sem_imprimir_revisao_quando_o_resultado_e_invalido(self):
        findings = {"summary": "", "comments": []}
        results = (
            "",
            "{cortado",
            json.dumps({"is_error": False, "result": "sem achados estruturados"}),
            json.dumps({"is_error": True, "structured_output": findings}),
            json.dumps({"is_error": True, "subtype": "error_max_budget_usd"}),
        )

        for result in results:
            with self.subTest(result=result):
                job = self.run_job(result)

                self.assertEqual(1, job.returncode)
                self.assertEqual("", job.stdout)
                self.assertIn("::error::", job.stderr)
