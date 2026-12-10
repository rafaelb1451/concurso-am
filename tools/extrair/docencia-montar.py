#!/usr/bin/env python3
"""Cadernos de professor (SEDUC-MT 2025, SEDUC-SP 2026, SEE-MG 2023) já extraídos -> um lote só.

    python3 tools/extrair/docencia-montar.py saida.json pasta-com-os-json [excluir.json]

Cada JSON vem do fgv-caderno.py (com o .todas.json ao lado, de onde sai o número da questão). A matéria é
decidida pela posição na prova; a parte comum, igual em todos os cadernos do concurso, entra uma vez só.
Ficam fora: história/geografia de Mato Grosso, questão que cita figura/mapa/texto que não veio e o que está em
excluir.json ({"mt-filosofiapeb005": [12, 13]}).
"""
import glob
import json
import os
import re
import sys
import unicodedata

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from assuntos import assunto  # noqa: E402
from hifens import Hifens  # noqa: E402

DISC = {'biologia': 'Biologia', 'filosofia': 'Filosofia', 'fisica': 'Física', 'geografia': 'Geografia', 'historia': 'História',
        'ingles': 'Inglês', 'quimica': 'Química', 'sociologia': 'Sociologia', 'educacao': 'Conhecimentos Pedagógicos',
        'cns102': 'Biologia', 'cns105': 'Filosofia', 'cns106': 'Física', 'cns107': 'Geografia', 'cns108': 'História',
        'cns109': 'Inglês', 'cns112': 'Química', 'cns113': 'Sociologia'}
ESTADUAL = re.compile(r'(Lei|Decreto|Resolução)[^.]{0,25}(Estadual|SEE)|Lei n[ºo°] ?(10\.111|15\.293|7\.109|869)|Estado de (Minas Gerais|Mato Grosso|São Paulo)|'
                      r'Currículo (Referência|Paulista)|CEE/|mineir[oa]|Minas Gerais', re.I)
SEM_MATERIAL = re.compile(r'(figura|imagem|imagens|gr[áa]fico|tabela|quadro|charge|tirinha|cartum|cartaz|foto(grafia)?|mapa|'
                          r'esquema|diagrama|ilustra[çc][ãa]o|infográfico|pintura|heredograma|circuito)s?\b[^.]{0,60}(a seguir|abaixo|acima|ao lado)|'
                          r'(observe|analise|veja) (a|o|as|os) (figura|imagem|imagens|gr[áa]fico|tabela|mapa|charge|quadro|foto)|'
                          r'(a seguir|abaixo)[^.]{0,30}(figura|gr[áa]fico|mapa|tabela)|'
                          r'\b[AaNn]a? [Ff]igura\b|\bo gráfico (mostra|representa)|como ilustra|interpretação do gráfico|A Tabela fornece|'
                          r'Elaborado pelo autor', re.I)


SOBRESCRITO = str.maketrans('-0123456789', '⁻⁰¹²³⁴⁵⁶⁷⁸⁹')


def simbolos(t):
    """Marcador e espaço das fontes Symbol/Wingdings (U+F0B7, U+F020)."""
    t = re.sub('[\U0001d400-\U0001d7ff]+', lambda m: unicodedata.normalize('NFKC', m[0]), t)  # 𝑃𝑏𝑆 -> PbS
    t = re.sub(r'[x×] ?10(-?\d{1,2})(?= |$|\))', lambda m: '× 10' + m[1].translate(SOBRESCRITO), t)  # 5,2 x 106 g
    t = re.sub(r'\b(k?m/s|g|m|cm)2\b', r'\1²', t)
    t = re.sub(r'\s*(Leia o texto a seguir|Texto|As três questões)[^.]{0,30}(próximas|referem-se)[^.]{0,60}\.?$', '', t)
    t = re.sub(r'^\s*(PROFESSOR DE ENSINO FUNDAMENTAL E ENSINO MÉDIO – [A-ZÀ-Ö –]+(?= [A-Z“])|em (Física|Química|Biologia|Filosofia|História|Geografia|Sociologia|Inglês|Educação Especial)|Conteúdo|Educacional|Especializado \([^)]*\)) +(?=[A-ZÀ-Ö“])', '', t)
    return re.sub(r'[ \t]+', ' ', t.replace('\uf0b7', '•').replace('\uf020', ' ').replace('\uf0a7', '•')).strip()


EXCLUIR = {
    'mg-cns112': [42, 49], 'sp-quimica-cns205': [22, 31], 'mg-cns109': [41, 42, 43, 44, 45],
    'mt-inglespeb009': [47, 48, 49, 50], 'mt-historiapeb008': [25, 37], 'mt-geografiapeb007': [16, 17, 46],
    'sp-fisica-cns202': [25], 'mt-fisicapeb006': [17, 18], 'mt-filosofiapeb005': [22],
}


def materia(conc, disc, n, atual):
    if conc == 'mt':
        if 11 <= n <= 15:
            return None
        if n <= 3:
            return 'Legislação Educacional'
        return 'Filosofia' if n <= 10 else 'Conhecimentos Pedagógicos' if n <= 30 else DISC[disc]
    if conc == 'sp':
        return 'Conhecimentos Pedagógicos' if n <= 10 else DISC[disc]
    if 31 <= n <= 34:  # didática e currículo, comum aos cadernos
        return 'Conhecimentos Pedagógicos'
    if n <= 30:
        return {'Raciocínio Lógico Matemático': 'Raciocínio Lógico-Matemático'}.get(atual, atual)
    return DISC.get(disc, 'Conhecimentos Pedagógicos')


def main():
    # exclusões de leitura: figura/quadrinho/estrutura essencial, fórmula quebrada
    excluir = json.load(open(sys.argv[3], encoding='utf-8')) if len(sys.argv) > 3 else EXCLUIR
    saida, vistos, fora = [], set(), {}
    for arq in sorted(glob.glob(os.path.join(sys.argv[2], '*.json'))):
        if arq.endswith('.todas.json'):
            continue
        nome = os.path.basename(arq)[:-5]
        conc, resto = nome.split('-', 1)
        disc = re.match(r'[a-z]+(\d{3})?', resto).group(0)
        disc = re.sub(r'peb\d+$', '', disc)
        nums = {}
        for t in json.load(open(arq.replace('.json', '.todas.json'), encoding='utf-8')):
            nums.setdefault((t['enun'].strip()[-25:], tuple(x.strip() for x in t['alternativas'])), t['n'])
        for q in json.load(open(arq, encoding='utf-8')):
            n = nums[(q['enunciado'][-25:], tuple(q['alternativas']))]
            def sai(motivo):
                fora.setdefault(motivo, []).append(f'{nome}:{n}')
            m = materia(conc, disc, n, q['materia'])
            if m is None:
                sai('estadual')
                continue
            if n in excluir.get(nome, []):
                sai('leitura')
                continue
            q['enunciado'] = simbolos(q['enunciado'])
            q['alternativas'] = [simbolos(x) for x in q['alternativas']]
            chave = re.sub(r'\W+', '', q['enunciado'].lower())[:300] + re.sub(r'\W+', '', q['alternativas'][0].lower())
            if chave in vistos:
                continue
            vistos.add(chave)
            txt = q['enunciado'] + ' ' + ' '.join(q['alternativas'])
            if SEM_MATERIAL.search(q['enunciado']):
                sai('material ausente')
                continue
            if re.search(r'[-]|sublinhad|negrito|in bold|bolded|destacad[oa]s? n', txt):
                sai('símbolo ou destaque perdido')
                continue
            if m in ('Legislação Educacional', 'Conhecimentos Pedagógicos') and ESTADUAL.search(txt):
                sai('estadual')
                continue
            if re.search(r'13\.005|Plano Nacional de Educação|CEB n[ºo°] ?3/2018', txt):
                sai('norma substituída')  # PNE 2014-2024 e diretrizes do ensino médio de 2018
                continue
            q['materia'] = m
            q['n'] = f'{nome}:{n}'
            saida.append(q)
    hif = Hifens(saida)
    for q in saida:
        hif.corrige(q)
        del q['n']
        q['assunto'] = assunto(q)
    json.dump(saida, open(sys.argv[1], 'w', encoding='utf-8'), ensure_ascii=False, indent=2)
    for k, v in fora.items():
        print(len(v), k, ' '.join(v)[:900])
    tot = {}
    for q in saida:
        tot[q['materia']] = tot.get(q['materia'], 0) + 1
    print(len(saida), tot)


if __name__ == '__main__':
    main()
