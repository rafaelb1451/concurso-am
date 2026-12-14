#!/usr/bin/env python3
"""Aplica pares (antigo, novo) a um arquivo de texto; cada 'antigo' deve ocorrer uma vez.
Uso: patch-txt.py arquivo.txt pares.txt   (pares: linhas 'antigo ==> novo')"""
import sys
p, q = sys.argv[1:3]
s = open(p, encoding='utf-8').read()
for ln in open(q, encoding='utf-8'):
    ln = ln.rstrip('\n')
    if not ln.strip() or '==>' not in ln: continue
    a, b = [x.strip() for x in ln.split('==>', 1)]
    n = s.count(a)
    if n != 1: print(f'pulado ({n}): {a}'); continue
    s = s.replace(a, b)
open(p, 'w', encoding='utf-8').write(s)
