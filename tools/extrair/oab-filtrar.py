#!/usr/bin/env python3
"""Exame de Ordem: decide a matéria pela posição na prova e tira o que a lei já mudou.

    python3 tools/extrair/oab-filtrar.py saida.json lote-oab-16.json lote-oab-17.json ...

A ordem e a quantidade por matéria são fixas em cada fase do exame (LAYOUT); conferido questão a questão
com um classificador por palavra-chave nos 31 cadernos (12/2026). Ficam fora Ética/Estatuto da OAB e
Direito Internacional (não caem em nenhum certame do banco).

VENCIDA: (matéria, padrão, exame): questão da matéria que casa com o padrão e é de exame ANTERIOR ao número
fica de fora, porque a regra cobrada mudou depois. É conservador de propósito: perde questão boa, mas não
publica gabarito superado (docs/criterios-juridicos.md). 99 = qualquer exame.
"""
import json
import os
import re
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from assuntos import assunto  # noqa: E402
from hifens import Hifens  # noqa: E402

ORDEM = ['Ética', 'Filosofia', 'Direito Constitucional', 'Direitos Humanos', 'Direito Eleitoral', 'Internacional',
         'Direito Financeiro', 'Direito Tributário', 'Direito Administrativo', 'Direito Ambiental', 'Direito Civil',
         'Direito da Criança e do Adolescente', 'Direito do Consumidor', 'Direito Empresarial',
         'Direito Processual Civil', 'Direito Penal', 'Direito Processual Penal', 'Direito Previdenciário',
         'Direito do Trabalho', 'Direito Processual do Trabalho']
LAYOUT = [(22, [10, 2, 7, 3, 0, 2, 0, 4, 6, 2, 7, 2, 2, 5, 6, 6, 5, 0, 6, 5]),
          (37, [8, 2, 7, 2, 0, 2, 0, 5, 6, 2, 7, 2, 2, 5, 7, 6, 6, 0, 6, 5]),
          (99, [8, 2, 6, 2, 2, 2, 2, 5, 5, 2, 6, 2, 2, 4, 6, 6, 6, 2, 5, 5])]
FORA = {'Ética', 'Internacional'}
C, A, T, V, E, PC, P, PP, TR, PT = ('Direito Constitucional', 'Direito Administrativo', 'Direito Tributário',
    'Direito Civil', 'Direito Empresarial', 'Direito Processual Civil', 'Direito Penal', 'Direito Processual Penal',
    'Direito do Trabalho', 'Direito Processual do Trabalho')
ECA = 'Direito da Criança e do Adolescente'
VENCIDA = [
    ('*', r'8\.666|10\.520|12\.462|Lei n[ºo°]? ?6\.815|CPC/73|Novo C(PC|ódigo de Processo)|EIRELI|individual de responsabilidade limitada', 99),
    (C, r'nacionalidade', 39), (C, r'foro|prerrogativa de fun|infraç(ão|ões) pena(l|is) comu|crime comum', 45),
    (C, r'coligaç|cláusula de|aposentad|previdenci|precatóri|guarda municipal', 34),
    (A, r'licita|pregão|inexigib|contrato administrativo|dispensa|concorrência', 38), (A, r'improbidade', 34),
    (A, r'aposentad|pensão|previd|agência reguladora|acumula', 32),
    (T, r'diferencial|DIFAL|e-?commerce', 35), (T, r'embarcaç|aeronave|helicópter|lancha|iate|causa mortis|ITCMD|ITD\b', 41),
    (T, r'leasing|arrendamento|ISS\b|Serviços de Qualquer', 24), (T, r'combust|energia elétrica|telecom', 36),
    (V, r'incapa|deficiên|interdi|curatela|enfermidade mental', 18), (V, r'união estável|companheir', 24),
    (V, r'70 anos|setenta|separação (legal|obrigatória)', 41), (V, r'desconsidera', 32), (V, r'juros|correção monetária', 42),
    (V, r'divórcio|nome|prenome|registro civil', 36), (V, r'alienação parental|guarda compart', 36), (V, r'alienação fiduciária', 40),
    (ECA, r'adoção|adotar|acolhiment|família substituta|poder familiar|entrega', 25), (ECA, r'viaj|viagem|embar', 29),
    (ECA, r'Conselho Tutelar.*(recond|mandato|reelei|eleiç)', 31), (ECA, r'infiltra|pornogr', 25),
    ('Direito do Consumidor', r'\bSAC\b|superendivid|cadastro positivo', 35),
    (E, r'recuperaç|falência|falid', 32), (E, r'quórum|três quartos|administrador não sóci|deliberaç|assembleia', 37),
    (E, r'nome empresarial|denominação|firma', 36), (E, r'prazo de (vigência|proteção)', 32), (E, r'desconsidera', 32),
    (E, r'transportador|duplicata.*(eletr|escritur)|microempre|pequeno porte', 32), (E, r'alienação fiduciária', 40),
    (PC, r'.', 20), (PC, r'citaç|intercorrente', 33), (PC, r'foro de eleiç|eleição de foro|feriado', 42),
    (PC, r'depositário infiel|honorários.*(equidade|Fazenda)', 35),
    (TR, r'.', 25), (PT, r'.', 25), (TR, r'teletrabalho|home office|vale.alimenta|auxílio.alimenta', 36),
    (TR, r'paternidade|contribuição (sindical|assistencial|confederativa)|extrapatrimonial|dano moral|ultrativ', 99),
    (PT, r'gratuidade|justiça gratuita|hipossufici', 44), (PT, r'correção monetária|juros|índice|SELIC|IPCA', 99),
    (P, r'arma', 32), (P, r'estelionat|explosiv', 33), (P, r'progress|livramento|hediond|saída temporária|trabalho externo', 99),
    (P, r'estupr|violação sexual|libidinos|sexual|importuna', 28), (P, r'feminicíd|condição (do|de) sexo', 43),
    (P, r'injúria', 38), (P, r'30 anos|40 anos|unificaç|persecução', 32), (P, r'celular|eletrônic|fraude', 34),
    (P, r'embriag|veículo automotor|direção de veíc|trânsito', 27), (P, r'maconha|uso pessoal|consumo (próprio|pessoal)|para uso', 42),
    (P, r'legítima defesa', 32), (P, r'suspensão condicional do processo|sursis', 32), (P, r'racis|homofob|transf[oó]b', 38),
    (PP, r'preventiva|custódia|arquiv|de ofício|colabora|persecução|captação|segund[ao] (instância|grau)|estupr|'
         r'estelionat|domiciliar|prerrogativa|deputad|prefeit|vereador|cautelar|cadeia|garantias|videoconf|drogas|sexual|'
         r'trânsito em julgado|execução provisória|interceptaç|júri|suspensão condicional', 32),
    (PP, r'progress|livramento|saída temporária|hediond', 99), (PP, r'prerrogativa|deputad|senador|prefeit', 45),
    ('Direitos Humanos', r'estrangeir|migra|refugiad', 24),
    ('Direito Ambiental', r'licenciament|licença|EIA|impacto ambiental|agrotóx', 47), ('Direito Ambiental', r'CAR\b|PRA\b|Cadastro', 32),
    ('Direito Eleitoral', r'inelegib|ficha limpa', 46),
]

# Lidas uma a uma (exames até o 32º): gabarito superado ou texto embaralhado que a VENCIDA não pega.
# (exame, questão, começo do enunciado): o 20º tem dois cadernos (nacional e Salvador).
EXCLUIR = [
    (16, 20, 'Como é sabido'),  # voto do preso provisório
    (16, 61, 'Felipe, menor'),  # prescrição executória (STF, Tema 788)
    (20, 21, 'Você, advogado, foi'),  # ratificação do protocolo do PIDESC
    (20, 37, 'Joana e Alcindo'), (23, 67, 'No dia 31 de dezembro'),  # enunciado embaralhado
    (21, 67, 'Luciana e Carla'),  # abuso de autoridade (Lei 13.491/2017)
    (23, 23, 'A massa falida X'),  # ordem de pagamento na falência
    (23, 48, 'Marcel, durante'),  # voto plural (Lei 14.195/2021)
    (24, 32, 'Um Estado da Fed'),  # valor mínimo de PPP
    (25, 44, 'Petrônio, servidor'),  # margem do consignado
    (25, 52, 'Aline e Alfredo'),  # divórcio extrajudicial com filhos
    (27, 19, 'Você, como advogado'),  # coligação proporcional
    (27, 35, 'Ao visitar a página'),  # Marco Civil, art. 19 (STF, 2025)
    (28, 70, 'A sociedade empresária Beta'),  # dispensa coletiva (STF, Tema 638)
    (29, 53, 'Na vigência do Código'),  # coisa julgada inconstitucional
    (30, 75, 'Edimilson é vigia'),  # periculosidade do motociclista
    (32, 31, 'A União, diante'),  # juros compensatórios (Lei 14.620/2023)
]


def materia(exame, n):
    soma = 0
    for nome, q in zip(ORDEM, next(l for lim, l in LAYOUT if exame <= lim)):
        soma += q
        if n <= soma:
            return nome


def main():
    saida, fora, total = [], {}, {}
    lidas = []
    for arq in sys.argv[2:]:
        for q in json.load(open(arq, encoding='utf-8')):
            exame = int(re.search(r'(\d+)º', q['cargo']).group(1))
            n = q.pop('n')
            q['materia'] = m = materia(exame, n)
            if any((exame, n) == x[:2] and q['enunciado'].startswith(x[2]) for x in EXCLUIR):
                lidas.append(n)
                continue
            if m in FORA:
                continue
            txt = q['enunciado'] + ' ' + ' '.join(q['alternativas'])
            if any(exame < lim and mm in ('*', m) and re.search(p, txt, re.I | re.S) for mm, p, lim in VENCIDA):
                fora[m] = fora.get(m, 0) + 1
                continue
            total[m] = total.get(m, 0) + 1
            saida.append(q)
    print(f'excluídas na leitura: {len(lidas)} de {len(EXCLUIR)}')
    hif = Hifens(saida)
    for q in saida:
        hif.corrige(q)
        q['assunto'] = assunto(q)
    json.dump(saida, open(sys.argv[1], 'w', encoding='utf-8'), ensure_ascii=False, indent=2)
    for m in ORDEM:
        print(f'{total.get(m, 0):4} entram · {fora.get(m, 0):4} fora  {m}')
    print(len(saida))


if __name__ == '__main__':
    main()
