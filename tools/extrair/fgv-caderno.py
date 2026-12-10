#!/usr/bin/env python3
"""Caderno FGV (PDF) + gabarito (PDF) -> questões no formato do seed-extra.

Versão Linux do pipeline (usa o `pdftotext` do poppler, sem dependência Python):

    python3 tools/extrair/fgv-caderno.py \\
        --caderno caderno.pdf --gabarito gabarito.pdf --secao "Oficial Investigador - 1" \\
        --orgao PC-PI --ano 2026 --cargo "Oficial Investigador" --concurso PC-PI \\
        --total 80 --saida lote.json

Regras (as mesmas aprendidas em tools/extrair/README.md):
- o gabarito é por TIPO de caderno: --secao escolhe o bloco certo do gabarito;
- a questão é identificada pela ordem dos blocos (A)…(E), não pelo número impresso
  (o número às vezes cai no rodapé e some); a contagem tem de bater com --total;
- anulada ("*") fica de fora;
- questão que depende de figura/tabela/gráfico fica de fora (o texto sozinho não resolve);
- texto-base compartilhado ("As questões … referem-se ao texto a seguir") é anexado ao
  enunciado das questões da mesma matéria que falam do texto.
A saída sai sem assunto: depois rodar limpar-rodape, corrigir-colagem e classificar-provas.
"""
import argparse
import json
import re
import subprocess
import sys

MATERIA_INICIO = re.compile(
    r'(?i:^CONHECIMENTOS (?:GERAIS|ESPEC[ÍI]FICOS|B[ÁA]SICOS|COMUNS)$)|^(Conhecimentos|L[íi]ngua|Racioc[íi]nio|Matem[áa]tica|Inform[áa]tica|No[çc][õo]es|Direito|'
    r'Legisla[çc][ãa]o|Criminologia|Medicina|Contabilidade|Estat[íi]stica|Atualidades|Realidade|'
    r'[ÉE]tica|Hist[óo]ria|Geografia|F[íi]sica|Qu[íi]mica|Biologia|Administra[çc][ãa]o|Arquivologia|'
    r'Estatuto|Lei Org|Seguran[çc]a|Tecnologia|Criminal[íi]stica|Psicologia|Sociologia)')
AGRUPADORES = re.compile(r'^Conhecimentos (Gerais|Espec[íi]ficos|B[áa]sicos|Comuns)$', re.I)
OPCAO = re.compile(r'^\(?([A-E])\)\s*(.*)$')  # aceita o erro de digitação "A)" do caderno
LETRAS = 'ABCDE'  # trocado por --alternativas (PM-SP usa 4: A–D)
DEPENDE_DE_IMAGEM = re.compile(
    r'(figura|imagem|gr[áa]fico|tabela|quadro|charge|tirinha|cartum|cartaz|an[úu]ncio|propaganda|foto|ilustra[çc][ãa]o|planilha a seguir|'
    r'mapa a seguir|esquema a seguir|diagrama a seguir)', re.I)
TEXTO_BASE = re.compile(r'refere[m]?-se ao texto|leia o texto|texto a seguir|textos a seguir', re.I)


def pdf_texto(caminho, layout=False):
    return subprocess.run(['pdftotext', '-enc', 'UTF-8'] + (['-layout'] if layout else []) + [caminho, '-'],
                          check=True, capture_output=True, text=True).stdout


def caderno_texto(caminho):
    """Caderno em duas colunas: extrai página a página, coluna esquerda e depois a direita.

    O `pdftotext` sem recorte mistura as colunas (a questão 31 sai antes da 30 e o número
    some), o que desalinha o gabarito."""
    info = subprocess.run(['pdfinfo', caminho], check=True, capture_output=True, text=True).stdout
    paginas = int(re.search(r'Pages:\s+(\d+)', info).group(1))
    larg, alt = map(float, re.search(r'Page size:\s+([\d.]+) x ([\d.]+)', info).groups())
    meio = int(larg / 2)
    partes = []
    for p in range(1, paginas + 1):
        for x, w in ((0, meio), (meio, int(larg) - meio + 1)):
            partes.append(subprocess.run(
                ['pdftotext', '-enc', 'UTF-8', '-r', '72', '-f', str(p), '-l', str(p),
                 '-x', str(x), '-y', '0', '-W', str(w), '-H', str(int(alt) + 1), caminho, '-'],
                check=True, capture_output=True, text=True).stdout)
    return '\n'.join(partes)


def limpa_docencia(texto):
    """Cadernos de professor (MT 2025, MG 2023): código do item depois do número ("12 (M1CDGP0402_02)"),
    "Módulo I/II" como cabeçalho e prova discursiva no fim."""
    texto = re.split(r'\nM[óo]dulo III ', texto)[0]
    texto = re.sub(r'(?m)^(\d{1,2}) \([A-Z0-9]{8,}_\d+\)', r'\1\n', texto)
    texto = re.sub(r'(?mi)^m[óo]dulo I\b.*$', 'Conhecimentos Gerais', texto)
    return re.sub(r'(?mi)^m[óo]dulo II\b.*$', 'Conhecimentos Específicos', texto)


def gabarito(texto, secao):
    """Bloco do gabarito (texto em -layout) cujo título começa com `secao`.

    No modo layout cada linha de números é seguida da linha de respostas na mesma ordem."""
    linhas = texto.splitlines()
    try:
        ini = next(i for i, l in enumerate(linhas) if l.strip().lower().startswith(secao.lower()))
    except StopIteration:
        sys.exit(f'seção "{secao}" não encontrada no gabarito')
    gab, nums = {}, None
    for l in linhas[ini + 1:]:
        t = l.split()
        if not t:
            continue
        # formato do Diário Oficial (PM-SP 2025): "1-C  2-A ... 10 - C"
        pares = re.findall(r'(?<!\d)(\d{1,3})\s*-\s*([A-E*])(?![A-Za-z])', l)
        if pares and len(pares) * 2 >= len(t) / 2 and re.fullmatch(r'[\s\dA-E*-]+', l):
            gab.update((int(n), r) for n, r in pares)
            continue
        if all(re.fullmatch(r'\d{1,3}', x) for x in t):
            nums = [int(x) for x in t]
        elif nums and all(re.fullmatch(r'[A-E*]', x) for x in t):
            if len(t) != len(nums):
                sys.exit(f'gabarito desalinhado na linha: {l.strip()}')
            gab.update(zip(nums, t))
            nums = None
        elif gab:
            break  # próxima seção / rodapé
    return gab


def titulo(l):
    """'LÍNGUA PORTUGUESA' -> 'Língua Portuguesa'; 'NOÇÕES DE DIREITO' -> 'Noções de Direito'."""
    pequenas = {'de', 'da', 'do', 'das', 'dos', 'e', 'a', 'o', 'em', 'à'}
    ps = l.lower().split()
    return ' '.join(p if (k and p in pequenas) else p[:1].upper() + p[1:] for k, p in enumerate(ps))


INSTRUCAO = re.compile(
    r'(?:pr[óo]ximas|[àa]s|as) (?:pr[óo]ximas )?(duas|tr[êe]s|quatro|cinco) (?:pr[óo]ximas )?quest[õo]es|pr[óo]ximas (duas|tr[êe]s) quest|'
    r'QUESTIONS (\d+) TO (\d+)|ANSWER THE (\w+) QUESTIONS', re.I)
QUANTAS = {'two': 2, 'three': 3, 'four': 4, 'five': 5, 'six': 6, 'duas': 2, 'três': 3, 'tres': 3, 'quatro': 4, 'cinco': 5}


def compartilhados(texto, rodapes):
    """{n: texto} dos blocos com alcance declarado ("...responder às próximas duas questões", "QUESTIONS 35 TO 40").

    O parágrafo da instrução e o que vem até o número da primeira questão valem para todas do alcance."""
    linhas = [l.strip().replace('\f', '') for l in texto.splitlines()]
    out = {}
    for i, l in enumerate(linhas):
        m = INSTRUCAO.search(l) or (INSTRUCAO.search(l + ' ' + linhas[i + 1]) if i + 1 < len(linhas) and l
                                    and not INSTRUCAO.search(linhas[i + 1]) else None)
        if not m:
            continue
        ini = i
        while ini and linhas[ini - 1] and not re.match(r'^\(?[A-E]\)|^em [A-ZÀ-Ö]\w+$|^Conhec|.*[.)]$', linhas[ini - 1]):
            ini -= 1
        fim = next((j for j in range(i + 1, min(i + 160, len(linhas))) if re.fullmatch(r'\d{1,2}', linhas[j])
                    and (not m.group(3) or linhas[j] == m.group(3))
                    and not any(OPCAO.match(x) for x in linhas[i:j])), None)
        if fim is None:
            continue
        n = int(linhas[fim])
        qtd = int(m.group(4)) - int(m.group(3)) + 1 if m.group(3) else (
            int(m.group(5)) if (m.group(5) or '').isdigit() else QUANTAS[(m.group(1) or m.group(2) or m.group(5)).lower()])
        base = ' '.join(x for x in linhas[ini:fim] if not eh_lixo(x, rodapes))
        base = re.sub(r'^(em [A-Z]\w+|Especializado \([^)]*\)|Língua Portuguesa)\s+', '', base)
        base = re.sub(r'^[^.:]{0,160}?(?:quest[õo]es(?: a seguir)?|questions(?: that follow| \d+ to \d+))(?:,? (?:tratam|referem-se)[^.:]*)?\s*[.:]?\s*', '', base, flags=re.I)
        for k in range(n, n + qtd):
            out[k] = base
    return out


def eh_lixo(l, rodapes):
    return (not l or re.fullmatch(r'\d{1,3}', l) or re.fullmatch(r'P[ÁA]GINA \d+', l, re.I)
            or (len(l) < 90 and re.search(r'P[áa]gina \d+', l, re.I))
            or re.match(r'^[A-Z]{2,5}\d{3} - ', l)
            or l in rodapes or l.startswith('\f'))


def questoes(texto, rodapes):
    linhas = [l.strip().replace('\f', '') for l in texto.splitlines()]
    # duas opções na mesma linha ("(A) # @ $ (B) # @ $ NOT"): separa
    sep = []
    for l in linhas:
        sep.extend(re.split(r'\s+(?=\([B-E]\)\s)', l) if OPCAO.match(l) else [l])
    linhas = sep
    # pula a capa: começa no primeiro cabeçalho de matéria seguido de questão
    out, materia, texto_base = [], None, None
    divergencias = []
    buf = []          # linhas acumuladas antes de (A)
    atual = None      # questão em montagem: {enun, opcoes{}, ultima}
    comecou = False

    def fecha():
        nonlocal atual
        if atual and len(atual['opcoes']) == len(LETRAS):
            out.append(atual)
        atual = None

    i = 0
    while i < len(linhas):
        l = linhas[i]
        # cabeçalho de matéria
        if l.isupper() and len(l) > 3 and MATERIA_INICIO.match(titulo(l)):
            l = linhas[i] = titulo(l)
        if (MATERIA_INICIO.match(l) and len(l) <= 70 and not re.search(r'[.,;:?]$', l) and not (l.endswith(')') and '(' not in l)
                and (i == 0 or eh_lixo(linhas[i - 1], rodapes) or AGRUPADORES.match(linhas[i - 1])
                     or linhas[i - 1].isupper()
                     or re.search(r'[.?!”"]$', linhas[i - 1]))):
            nome = l
            # cabeçalho em mais de uma linha: "Tecnologia e Sistemas de Informação e" + "Segurança…",
            # "Direito Penal (incluindo Legislação Penal" + "Especial)"
            while i + 1 < len(linhas) and linhas[i + 1] and len(nome) < 160 and (
                    re.search(r'\s(e|de|da|do)$', nome) or nome.count('(') > nome.count(')')
                    or re.match(r'^e [A-ZÀ-Ö]', linhas[i + 1])):
                nome += ' ' + linhas[i + 1]
                i += 1
            fecha()
            comecou = True
            # "Conhecimentos Específicos" sem subtítulo (PM-SP): a matéria fica genérica e o
            # classificador decide questão a questão
            materia, texto_base, buf = nome, None, []
            i += 1
            continue
        if not comecou:
            i += 1
            continue
        m = OPCAO.match(l)
        if m:
            letra, resto = m.groups()
            if letra not in LETRAS:
                i += 1
                continue
            if letra == 'A':
                fecha()
                # conferência: o número impresso antes do enunciado tem de ser o da ordem; números de
                # tabela no enunciado são ignorados, só pula de questão (esperado+1..+3) é erro
                impressos = [int(x) for x in buf if re.fullmatch(r'\d{1,3}', x)]
                esperado = len(out) + 1
                if esperado not in impressos and any(esperado < n <= esperado + 3 for n in impressos):
                    divergencias.append((esperado, impressos[-1], ' '.join(buf)[-120:]))
                # texto-base: o que vem antes do número da 1ª pergunta do bloco, se for longo
                k = max((j for j, x in enumerate(buf) if x == str(esperado)), default=-1)
                pre = ' '.join(x for x in buf[:k] if not eh_lixo(x, rodapes)) if k > 0 else ''
                if len(pre) > 300:
                    texto_base = re.sub(r'^(As quest[õo]es .{0,80}?(seguir|abaixo):?)\s*', '', pre)
                    enun = ' '.join(x for x in buf[k + 1:] if not eh_lixo(x, rodapes))
                else:
                    enun = ' '.join(x for x in buf if not eh_lixo(x, rodapes))
                atual = {'materia': materia, 'enun': enun, 'opcoes': {'A': resto}, 'ultima': 'A',
                         'texto_base': texto_base}
                buf = []
            elif atual:
                atual['opcoes'][letra] = resto
                atual['ultima'] = letra
            i += 1
            continue
        if atual and not eh_lixo(l, rodapes):
            ult = atual['ultima']
            anterior = atual['opcoes'][ult]
            # ';' só encerra se a linha seguinte começar outra frase (enumerações dentro da opção)
            terminou = (re.search(r'[.?!”"]$', anterior) or (anterior.endswith(';') and l[:1].isupper())) \
                and (ult == LETRAS[-1] or l[:1].isupper())
            if ult != LETRAS[-1] or not terminou:
                # entre (A) e (E) toda linha é continuação da opção, mesmo depois de ponto final
                atual['opcoes'][ult] = anterior + ' ' + l
                i += 1
                continue
            # (E) terminou: a linha já é da próxima questão
            fecha()
            buf.append(l)
        elif atual and eh_lixo(l, rodapes) and atual['ultima'] == LETRAS[-1]:
            # linha em branco/rodapé encerra a (E); o número da próxima questão vai para o buffer
            fecha()
            buf.append(l)
        elif not atual:
            buf.append(l)
        i += 1
    fecha()
    return out, divergencias


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument('--caderno', required=True)
    ap.add_argument('--gabarito', required=True)
    ap.add_argument('--secao', required=True)
    ap.add_argument('--orgao', required=True)
    ap.add_argument('--ano', type=int, required=True)
    ap.add_argument('--cargo', required=True)
    ap.add_argument('--concurso', required=True)
    ap.add_argument('--total', type=int, help='quantidade de questões (padrão: a do gabarito)')
    ap.add_argument('--rodape', action='append', default=[], help='linha de rodapé/cabeçalho a descartar')
    ap.add_argument('--so-declarados', action='store_true',
                    help='texto-base só quando o caderno diz a que questões ele serve')
    ap.add_argument('--ate', type=int, help='usa só as N primeiras questões (extração quebra depois delas)')
    ap.add_argument('--rodape-re', action='append', default=[], help='o mesmo, por expressão regular (linha inteira)')
    ap.add_argument('--alternativas', type=int, default=5, choices=(4, 5))
    ap.add_argument('--saida', required=True)
    a = ap.parse_args()
    global LETRAS
    LETRAS = 'ABCDE'[:a.alternativas]

    txt = limpa_docencia(caderno_texto(a.caderno))
    for padrao in a.rodape_re:
        txt = re.sub(rf'(?m)^[^\S\n]*(?:{padrao})[^\S\n]*$', '', txt)
    rodapes = set(a.rodape) | {'FGV CONHECIMENTO', 'FGV'}
    qs, divergencias = questoes(txt, rodapes)
    if a.ate:  # bloco quebrado no fim do caderno: aproveita só o trecho conferido
        qs, divergencias = qs[:a.ate], [d for d in divergencias if d[0] <= a.ate]
    if divergencias:
        print(f'número impresso diferente da ordem (esperado, impresso): {divergencias[:10]}', file=sys.stderr)
        sys.exit(1)
    gab = gabarito(pdf_texto(a.gabarito, layout=True), a.secao)
    a.total = a.ate or a.total or max(gab)
    if len(qs) != a.total:
        print(f'ATENÇÃO: {len(qs)} blocos (A)–(E) encontrados, esperado {a.total}', file=sys.stderr)
        sys.exit(1)
    saida, fora = [], {'anulada': [], 'imagem': []}
    comp = compartilhados(txt, rodapes)
    todas = []  # inclusive anuladas e com figura: usado por conferir-gabarito.mjs
    for n, q in enumerate(qs, start=1):
        r = gab.get(n)
        todas.append({'n': n, 'status': 'anulada' if r in (None, '*') else 'ok',
                      'enunciado': (q['texto_base'] + ' ' if q['texto_base'] else '') + q['enun'],
                      'enun': q['enun'], 'texto_base': q['texto_base'] or '',
                      'alternativas': [q['opcoes'].get(x, '') for x in LETRAS],
                      'correta': LETRAS.index(r) if r not in (None, '*') else -1})
        if r is None or r == '*':
            fora['anulada'].append(n)
            continue
        enun = q['enun']
        if n in comp:  # o trecho pode ter vindo grudado no enunciado da primeira do bloco
            corte = enun.find(comp[n][-40:])
            enun = enun[corte + 40:].strip() if corte >= 0 else enun
        if any(not q['opcoes'][x].strip() for x in LETRAS) or len(enun.strip()) < 15:
            fora['imagem'].append(n)  # alternativa/enunciado vazio: era fórmula ou imagem no PDF
            continue
        if DEPENDE_DE_IMAGEM.search(comp.get(n, '') + ' ' + enun + ' ' + ' '.join(q['opcoes'].values())) and \
                re.search(r'(a seguir|abaixo|apresentad[oa]|mostrad[oa]|ilustrad[oa])', comp.get(n, '') + ' ' + enun, re.I):
            fora['imagem'].append(n)
            continue
        if n in comp:
            enun = comp[n] + '\n\n' + enun
        elif q['texto_base'] and not a.so_declarados and re.search(r'\btexto\b|“', enun):
            enun = q['texto_base'] + '\n\n' + enun
        saida.append({
            'materia': q['materia'], 'assunto': '', 'origem': 'PROVA', 'banca': 'FGV',
            'ano': a.ano, 'orgao': a.orgao, 'cargo': a.cargo,
            'fundamento': f'Prova oficial {a.orgao} {a.ano} (FGV) — {a.cargo}',
            'dificuldade': 2, 'enunciado': enun.strip(),
            'alternativas': [q['opcoes'][x].strip() for x in LETRAS],
            'correta': LETRAS.index(r), 'explicacao': '', 'concursos': [a.concurso],
        })
    with open(a.saida, 'w', encoding='utf-8') as fh:
        json.dump(saida, fh, ensure_ascii=False, indent=2)
    with open(re.sub(r'\.json$', '', a.saida) + '.todas.json', 'w', encoding='utf-8') as fh:
        json.dump(todas, fh, ensure_ascii=False, indent=2)
    por_materia = {}
    for q in saida:
        por_materia[q['materia']] = por_materia.get(q['materia'], 0) + 1
    print(f'{a.orgao} {a.cargo}: {len(saida)} questões · anuladas {fora["anulada"]} · '
          f'com figura/tabela {fora["imagem"]}')
    for m, k in por_materia.items():
        print(f'  {k:3} {m}')


if __name__ == '__main__':
    main()
