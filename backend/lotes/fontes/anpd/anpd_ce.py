"""Auxiliar dos geradores de lotes autorais C/E do certame ANPD (Cebraspe).
Uso: from anpd_ce import Lote ; L=Lote(materia); L.q(assunto,fundamento,enunciado,True|False,explicacao,dificuldade); L.salvar(caminho)
"""
import json, sys
from trocas import TROCAS
HOJE = '2026-12-21'
class Lote:
    def __init__(self, materia):
        self.m = materia; self.itens = []
    def q(self, a, f, e, c, x, d=2):
        assert d in (1, 2, 3) and len(e) >= 15 and x and f and a
        self.itens.append((a, f, e, c, x, d))
    def salvar(self, caminho):
        out = []
        for a, f, e, c, x, d in self.itens:
            if c:
                for velho, novo, expl in TROCAS:
                    if velho in e:
                        e, c, x = e.replace(velho, novo), False, expl
                        break
            out.append({"materia": self.m, "assunto": a, "origem": "AUTORAL", "banca": "CEBRASPE", "ano": None,
                        "orgao": None, "cargo": None, "fundamento": f, "dificuldade": d, "enunciado": e,
                        "alternativas": ["Certo", "Errado"], "correta": 0 if c else 1,
                        "explicacao": ("Item certo. " if c else "Item errado. ") + x,
                        "concursos": ["ANPD"], "precedente": None, "verificadoEm": HOJE})
        json.dump(out, open(caminho, 'w', encoding='utf-8'), ensure_ascii=False, indent=2)
        open(caminho, 'a').write('\n')
        print(caminho.split('/')[-1], len(out), 'certos', sum(1 for o in out if o['correta'] == 0))
