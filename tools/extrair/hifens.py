"""Repõe o hífen que o pdftotext apaga no fim da linha ("jurídicoconstitucional", "fazêlo", "exempregador").

Só troca quando a forma com hífen existe no banco (ou no próprio lote) e a forma sem ele é mais rara, ou quando
o padrão é inequívoco (ex- + parentesco/cargo, verbo + pronome com acento, gerúndio + se).
"""
import collections
import json
import os
import re

RES = os.path.join(os.path.dirname(os.path.abspath(__file__)), '../../backend/src/main/resources')
PALAVRA = re.compile(r'[A-Za-zÀ-ÿ]+(?:-[A-Za-zÀ-ÿ]+)*')
NAO = {'preexistência', 'preexistente'}  # a forma sem hífen é a certa
FIXOS = [(re.compile(p, re.I), t) for p, t in [
    (r'\b(\w{2,}[áêô])(l[oa]s?)\b(?<!pêlo)(?<!pólo)', r'\1-\2'),
    (r'\b(\w{3,}(?:ando|endo|indo))(se|lhe|lhes|o|a|os|as)\b', r'\1-\2'),
    (r'\b(ex)(marid\w+|cônjuge\w*|companheir\w+|namorad\w+|espos\w+|empregad\w+|funcion[áa]ri\w+|administrador\w*|s[óo]ci\w+|prefeit\w+|servidor\w*|president\w+|mulher|governador\w*)\b', r'\1-\2'),
    (r'\b(sócio|diretor)(administrador\w*|gerente\w*|presidente)\b', r'\1-\2'),
    (r'\bsocialhistóric', 'social-históric'), (r'\b(isentar|tornar|tratar|encontrar|manter)se\b', r'\1-se'),
    (r'\b(Envolva|Diga|Mostre)me\b', r'\1-me'), (r'\bbananasprata\b', 'bananas-prata'), (r'\betnohistóri', 'etno-históri'),
    (r'\bmalestar\b', 'mal-estar'), (r'\bdomicílo', 'domicílio'), (r'\b(didático)(pedagógic\w+)', r'\1-\2'),
]]


def texto(q):
    return ' '.join([q['enunciado'], *q['alternativas']])


class Hifens:
    def __init__(self, lote):
        corpo = [q for f in ('seed-completo.json', 'seed-extra.json')
                 for q in json.load(open(os.path.join(RES, f), encoding='utf-8'))]
        self.c = collections.Counter(w.lower() for q in corpo + lote for w in PALAVRA.findall(texto(q)))
        com = {}
        for w, n in self.c.items():
            if '-' in w:
                com.setdefault(w.replace('-', ''), collections.Counter())[w] += n
        self.troca = {}
        for junto, formas in com.items():
            certo, n = formas.most_common(1)[0]
            if 0 < self.c[junto] <= 3 * n and len(junto) > 4 and junto not in NAO:
                self.troca[junto] = certo
        self.feitas = collections.Counter()

    def _palavra(self, m):
        w = m.group(0)
        certo = self.troca.get(w.lower())
        if not certo:
            return w
        self.feitas[certo] += 1
        saida, i = '', 0  # conserva maiúsculas
        for ch in certo:
            if ch == '-':
                saida += '-'
            else:
                saida += w[i]
                i += 1
        return saida

    def _um(self, t):
        t = PALAVRA.sub(self._palavra, t)
        for p, r in FIXOS:
            t = p.sub(r, t)
        return t

    def corrige(self, q):
        q['enunciado'] = self._um(q['enunciado'])
        q['alternativas'] = [self._um(x) for x in q['alternativas']]
