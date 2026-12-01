#!/usr/bin/env python3
"""Converte a coletânea "Questões Confea/Crea por norma" (PDF -> pdftotext -layout) em lote JSON.

Uso:
    pdftotext -layout questoes-confea-crea-por-norma.pdf crea.txt
    python3 -I tools/extrair/crea-pdf.py crea.txt backend/lotes/crea-normas.json

Formato do texto: seções por norma ("N questões. Gabarito no fim da seção."), cada questão com
"Questão N", uma linha de cabeçalho "BANCA - ÓRGÃO - Cargo - ANO | Banca: ... | Ano: AAAA |
Gran Questões QNNNN", o enunciado, alternativas "A) ..." ou "( ) Certo ( ) Errado", e no fim
da seção "Gabarito – <norma>" seguido de "1-D 2-Certo ...".
"""
import json
import re
import sys

ASSUNTOS = {
    "4.950-A": "Lei 4.950-A/1966 — Salário mínimo profissional",
    "5.194": "Lei 5.194/1966 — Exercício das profissões",
    "6.496": "Lei 6.496/1977 — ART e Mútua",
    "6.839": "Lei 6.839/1980 — Registro de empresas",
    "23.569": "Decreto 23.569/1933",
    "218/1973": "Resolução Confea 218/1973 — Atividades por modalidade",
    "1.121": "Resolução Confea 1.121/2019 — Registro de pessoa jurídica",
    "1.137": "Resolução Confea 1.137/2023 — ART, acervo técnico e CAT",
    "1.050": "Resolução Confea 1.050/2013 — Regularização de obra concluída",
    "1.073": "Resolução Confea 1.073/2016 — Atribuições profissionais",
    "1.007": "Resolução Confea 1.007/2003 — Registro de profissionais",
    "1.002": "Resolução Confea 1.002/2002 — Código de Ética",
    "1.090": "Resolução Confea 1.090/2017 — Cancelamento de registro",
}
RODAPE = re.compile(r"^Legislação do Sistema Confea/Crea – questões por norma\s+pág\. \d+\s*$")
SECAO = re.compile(r"^\s*(\d+) questões\. Gabarito no fim da seção\.")
QUESTAO = re.compile(r"^\s*Questão (\d+)\s*$")
ALT = re.compile(r"^\s{1,6}([A-E])\)\s?(.*)$")
GAB = re.compile(r"^\s*Gabarito – (.+)$")


def assunto_de(norma):
    for chave, nome in ASSUNTOS.items():
        if chave in norma:
            return nome
    return norma.strip()


def limpa(t):
    return re.sub(r"\s+", " ", t).strip()


def main(entrada, saida):
    linhas = [l.rstrip("\n") for l in open(entrada, encoding="utf-8")]
    linhas = [l.replace("\f", "") for l in linhas]
    linhas = [l for l in linhas if not RODAPE.match(l)]
    questoes, secao, norma, atual, gabarito = [], [], None, None, None
    i = 0
    while i < len(linhas):
        l = linhas[i]
        m = SECAO.match(l)
        if m:
            norma = " ".join(x.strip() for x in linhas[max(0, i - 3):i] if x.strip())
            secao = []
            i += 1
            continue
        g = GAB.match(l)
        if g:
            if atual:
                secao.append(atual)
                atual = None
            # gabarito pode quebrar em várias linhas
            texto = ""
            j = i + 1
            while j < len(linhas) and linhas[j].strip() and not SECAO.match(linhas[j]):
                if re.match(r"^\s*\d+-", linhas[j]):
                    texto += " " + linhas[j]
                elif texto:
                    break
                j += 1
            resp = dict(re.findall(r"(\d+)-(Certo|Errado|[A-E])", texto))
            for q in secao:
                q["resposta"] = resp.get(q["numero"])
                q["norma"] = norma
            questoes.extend(secao)
            secao = []
            i = j
            continue
        q = QUESTAO.match(l)
        if q and norma:
            if atual:
                secao.append(atual)
            atual = {"numero": q.group(1), "cab": [], "corpo": [], "alts": [], "ce": False}
            i += 1
            # cabeçalho: até a linha que contém "Gran" + "Q<numero>"
            while i < len(linhas):
                atual["cab"].append(linhas[i].strip())
                if re.search(r"Q\d{5,}\s*$", linhas[i]):
                    i += 1
                    break
                i += 1
            continue
        if atual is not None:
            a = ALT.match(l)
            if "( ) Certo" in l and "( ) Errado" in l:
                atual["ce"] = True
            elif a:
                atual["alts"].append(a.group(2))
            elif atual["alts"] and l.strip() and l.startswith("   "):
                atual["alts"][-1] += " " + l.strip()
            elif l.strip():
                atual["corpo"].append(l.strip())
        i += 1

    lote, problemas = [], []
    for q in questoes:
        cab = limpa(" ".join(q["cab"]))
        m = re.match(r"(.+?) \| Banca: (.+?) \| Ano: (\d{4}) \|.*?(Q\d+)$", cab)
        if not m:
            problemas.append(("cabecalho", q["norma"], q["numero"], cab[:120]))
            continue
        prefixo, banca_completa = m.group(1), m.group(2).strip()
        if prefixo.startswith(banca_completa + " - "):
            # o nome da banca tem " - " (ex.: "Instituto Access - Instituto de Acesso ...")
            partes = [banca_completa.split(" - ")[0]] + [
                p.strip() for p in prefixo[len(banca_completa) + 3:].split(" - ")]
        else:
            partes = [p.strip() for p in prefixo.split(" - ")]
        banca_curta = partes[0][:40]
        orgao = (partes[1] if len(partes) > 2 else "")[:80]
        cargo = (" - ".join(partes[2:-1]) if len(partes) > 3 else "")[:80].rstrip(" -:")
        ano = int(m.group(3))
        enunciado = limpa(" ".join(q["corpo"]))
        if q["ce"]:
            alternativas = ["Certo", "Errado"]
            mapa = {"Certo": 0, "Errado": 1}
        else:
            alternativas = [limpa(a) for a in q["alts"]]
            mapa = {letra: k for k, letra in enumerate("ABCDE")}
        r = q.get("resposta")
        if r not in mapa or mapa[r] >= len(alternativas) or len(alternativas) < 2 or len(enunciado) < 15:
            problemas.append(("resposta/alternativas", q["norma"], q["numero"], r, len(alternativas)))
            continue
        lote.append({
            "materia": "Legislação Profissional",
            "assunto": assunto_de(q["norma"]),
            "enunciado": enunciado,
            "alternativas": alternativas,
            "correta": mapa[r],
            "dificuldade": 2,
            "origem": "PROVA",
            "banca": banca_curta,
            "ano": ano,
            "orgao": orgao,
            "cargo": cargo,
            "concursos": ["CREA-AM"],
            "fundamento": assunto_de(q["norma"]).split(" — ")[0],
            "referencia": m.group(4),
        })
    json.dump(lote, open(saida, "w", encoding="utf-8"), ensure_ascii=False, indent=1)
    print(f"{len(questoes)} lidas, {len(lote)} no lote, {len(problemas)} com problema")
    for p in problemas[:30]:
        print("  ", p)


if __name__ == "__main__":
    main(sys.argv[1], sys.argv[2])
