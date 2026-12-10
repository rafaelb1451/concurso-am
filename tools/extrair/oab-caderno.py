#!/usr/bin/env python3
"""Caderno da 1ª fase do Exame de Ordem (FGV, 80 questões, alternativas A–D) -> questões em JSON.

    python3 tools/extrair/oab-caderno.py --caderno cad.pdf --gabarito gab.pdf --exame 47 --ano 2026 \\
        [--anuladas 20,76] --saida lote.json

Diferenças para o fgv-caderno.py: não há cabeçalho de matéria e a questão é ancorada no número impresso
("12" ou "Questão 12"). A ordem das matérias é fixa, então tools/extrair/oab-filtrar.py decide a
matéria depois. O gabarito é sempre o do Tipo 1. O questionário de percepção (depois da 80) é ignorado.
Página cuja fonte não tem tabela de caracteres (texto embaralhado) derruba só as questões dela.
"""
import argparse
import importlib.util
import json
import os
import re
import sys

_s = importlib.util.spec_from_file_location('fgv', os.path.join(os.path.dirname(__file__), 'fgv-caderno.py'))
fgv = importlib.util.module_from_spec(_s)
_s.loader.exec_module(fgv)

OPCAO = re.compile(r'^\(?([A-D])\)\s*(.*)$')
NUMERO = re.compile(r'^(?:Quest[ãa]o\s+)?(\d{1,2})$', re.I)
LIXO = re.compile(r'EXAME D[EO] ORDEM UNIFICADO|^(?:Tipo )?(?:Branca?|Verde|Amarel[ao]|Azul)\b.{0,30}P[áa]gina|'
                  r'^P[áa]gina \d+|P[ÁA]GINA \d+$|^Prova Objetiva|^FGV|Caderno de Prova|^TIPO 1|^Realiza[çc][ãa]o$', re.I)
# rodapé que o recorte das colunas parte ao meio: "11 NIFICADO – TIPO 01 – BRANCA DA EM 02/04/2017"
RODAPE = re.compile(r'\s*\b\d{0,2} ?\w*IFICADO – TIPO 0?1 – BRANCA.*$')
EMBARALHADO = re.compile(r'[ŽĞƐĂŵƵƚ]')


def gabarito_tipo1(texto):
    """As 80 primeiras respostas do arquivo são as do Tipo 1 (o primeiro bloco)."""
    gab, nums = {}, None
    for l in texto.splitlines():
        t = l.split()
        if t and all(re.fullmatch(r'\d{1,2}', x) for x in t) and len(t) >= 5:
            nums = [int(x) for x in t]
        elif nums and t and all(re.fullmatch(r'[A-D*X]', x) for x in t):
            if len(t) != len(nums):
                sys.exit(f'gabarito desalinhado: {l.strip()}')
            for n, r in zip(nums, t):
                gab.setdefault(n, r)
            nums = None
            if len(gab) == 80:
                return gab
    sys.exit(f'gabarito com {len(gab)} respostas')


def questoes(texto):
    linhas = []
    for l in texto.splitlines():
        l = l.strip().replace('\f', '')
        if not l or LIXO.search(l):
            linhas.append('')
        else:
            linhas.append(l)
    achadas, i, n = {}, 0, 1
    while n <= 80:
        # início: o número esperado numa linha só dele, com a opção A antes do próximo número
        ini = next((j for j in range(i, len(linhas)) if (m := NUMERO.match(linhas[j])) and int(m.group(1)) == n), None)
        if ini is None:
            n += 1
            continue
        enun, op, ult, j = [], {}, None, ini + 1
        while j < len(linhas):
            l = linhas[j]
            m, k = OPCAO.match(l), NUMERO.match(l)
            if m and m.group(1) == 'ABCD'[len(op)] if len(op) < 4 else False:
                ult = m.group(1)
                op[ult] = m.group(2)
            elif k and int(k.group(1)) in (n + 1, n + 2):
                break
            elif l and ult is None:
                enun.append(l)
            elif l:
                if ult == 'D' and re.search(r'[.!?”"]$', op['D']) and linhas[j - 1] == '':
                    break
                op[ult] += ' ' + l
            j += 1
        if len(op) == 4:
            achadas[n] = (RODAPE.sub('', ' '.join(enun)), [RODAPE.sub('', op[x]).strip() for x in 'ABCD'])
            i = ini + 1
        n += 1
    return achadas


def main():
    ap = argparse.ArgumentParser()
    for x in ('caderno', 'gabarito', 'saida'):
        ap.add_argument('--' + x, required=True)
    ap.add_argument('--exame', type=int, required=True)
    ap.add_argument('--ano', type=int, required=True)
    ap.add_argument('--anuladas', default='')
    a = ap.parse_args()
    qs = questoes(fgv.caderno_texto(a.caderno))
    gab = gabarito_tipo1(fgv.pdf_texto(a.gabarito, layout=True))
    for x in filter(None, a.anuladas.split(',')):
        gab[int(x)] = '*'
    saida, fora = [], {'sem bloco': [n for n in range(1, 81) if n not in qs], 'anulada': [], 'imagem': [],
                       'texto ilegível': []}
    for n, (enun, alts) in sorted(qs.items()):
        tudo = enun + ' ' + ' '.join(alts)
        if gab[n] in '*X':
            fora['anulada'].append(n)
        elif EMBARALHADO.search(tudo):
            fora['texto ilegível'].append(n)
        elif len(enun) < 40 or any(len(x) < 2 for x in alts) or max(map(len, alts)) > 900:
            fora['imagem'].append(n)
        else:
            saida.append({
                'n': n, 'materia': '', 'assunto': '', 'origem': 'PROVA', 'banca': 'FGV', 'ano': a.ano,
                'orgao': 'OAB', 'cargo': f'Exame de Ordem {a.exame}º (1ª fase)',
                'fundamento': f'Prova oficial OAB {a.ano} (FGV) — {a.exame}º Exame de Ordem, 1ª fase',
                'dificuldade': 2, 'enunciado': enun, 'alternativas': alts, 'correta': 'ABCD'.index(gab[n]),
                'explicacao': '', 'concursos': [f'OAB-{a.ano}']})
    with open(a.saida, 'w', encoding='utf-8') as fh:
        json.dump(saida, fh, ensure_ascii=False, indent=2)
    print(f'{a.exame}º exame: {len(saida)} questões', {k: v for k, v in fora.items() if v})


if __name__ == '__main__':
    main()
