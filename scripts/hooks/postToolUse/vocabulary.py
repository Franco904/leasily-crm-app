"""O que o glossário manda evitar, procurado num texto."""

import re
import unicodedata
from dataclasses import dataclass, field

_SECTION_HEADING = "## Linguagem"
_AVOID_LABEL = "_Evitar_:"
_TERM = re.compile(r"\*\*(.+?)\*\*")
_QUALIFIER = re.compile(r"\s*\(.*?\)")
# As preposições da diretriz de nomes (0013): o código escreve o termo sem elas.
_PREPOSITIONS = {"de", "da", "do", "das", "dos", "em", "no", "na", "nos", "nas", "para", "com"}


@dataclass
class _Term:
    name: str
    avoided: list = field(default_factory=list)


def avoided_usages(text: str, glossary: str) -> list:
    """
    Pares (achado, canônico) do que [text] usa e o [glossary], em markdown, manda evitar.

    Valem os negritos que abrem linha na seção de linguagem e as entradas de `_Evitar_` que os
    seguem, sem o qualificador entre parênteses. De uma entrada com várias palavras, cada palavra
    também conta, salvo preposição e palavra que compõe termo canônico. Ocorrência dentro de termo
    canônico não conta. Ignora caixa e acento, separa camelCase e aceita plural com `s`.
    """
    terms = _parse(glossary)
    words = _words(text)
    canonical_forms = [form for term in terms for form in _forms(term.name)]
    canonical_words = {word for form in canonical_forms for word in form}
    covered = {index for form in canonical_forms for span in _spans(words, form) for index in span}
    usages = []

    for term in terms:
        for entry in term.avoided:
            claimed = {
                index
                for form in _forms(entry)
                for span in _spans(words, form)
                if not covered.issuperset(span)
                for index in span
            }

            if claimed:
                usages.append((entry, term.name))

            parts = entry.split()

            for part in parts if len(parts) > 1 else []:
                form = _words(part)

                if set(form) & (_PREPOSITIONS | canonical_words):
                    continue

                if any(not (covered | claimed).issuperset(span) for span in _spans(words, form)):
                    usages.append((part, term.name))

    return usages


def _parse(glossary: str) -> list:
    # O formato é validado pelo teste do glossário no módulo :architecture, não aqui
    terms = []
    in_section = False

    for line in map(str.strip, glossary.splitlines()):
        if line.startswith("## "):
            in_section = line == _SECTION_HEADING
            continue

        if not in_section:
            continue

        term = _TERM.match(line)

        if term:
            terms.append(_Term(_QUALIFIER.sub("", term.group(1))))
        elif line.startswith(_AVOID_LABEL) and terms:
            entries = _QUALIFIER.sub("", line[len(_AVOID_LABEL):]).split(",")
            terms[-1].avoided += [entry.strip() for entry in entries if entry.strip()]

    return terms


def _words(text):
    decomposed = unicodedata.normalize("NFD", text)
    plain = "".join(char for char in decomposed if not unicodedata.combining(char))
    plain = re.sub(r"([a-z0-9])([A-Z])", r"\1 \2", plain)
    plain = re.sub(r"([A-Z]+)([A-Z][a-z])", r"\1 \2", plain)
    return re.findall(r"[a-z0-9]+", plain.lower())


def _forms(term):
    """As palavras do termo como aparecem na prosa e, sem as preposições, no código."""
    words = _words(term)
    without_prepositions = [word for word in words if word not in _PREPOSITIONS]
    return [form for form in (words, without_prepositions) if form]


def _spans(words, form):
    for start in range(len(words) - len(form) + 1):
        found = words[start:start + len(form)]
        if all(word in (expected, expected + "s") for word, expected in zip(found, form)):
            yield range(start, start + len(form))
