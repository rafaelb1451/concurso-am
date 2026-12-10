#!/usr/bin/env bash
# 1ª fase do Exame de Ordem (FGV), exames XVI a 47º, baixados em 09/12/2026 de oab.fgv.br.
# Nomes esperados: oab<id>-cad.pdf e oab<id>-gabdef.pdf (ou -gabpre.pdf), <id> = número do exame no site.
# Uso: tools/extrair/oab-2026-12.sh <pasta-com-os-pdfs> <pasta-de-saida>
# Depois: python3 tools/extrair/oab-filtrar.py lote.json <pasta-de-saida>/*.json  e  anexar-lote.mjs
set -uo pipefail
X="$(dirname "$0")/oab-caderno.py"
D="$1"; O="$2"
r(){ python3 "$X" --caderno $D/oab$1-cad${5:-}.pdf --gabarito $(ls $D/oab$1-gabdef.pdf 2>/dev/null || echo $D/oab$1-gabpre${5:-}.pdf) --exame $2 --ano $3 --anuladas "${4:-}" --saida $O/$1${5:-}.json 2>&1 | grep -v Syntax; }
r 615 16 2015; r 616 17 2015 20,76; r 617 18 2015; r 621 20 2016; r 621 20 2016 9 -ssa; r 624 21 2016 7,67; r 625 22 2017; r 626 23 2017; r 627 24 2017 71; r 628 25 2018; r 629 26 2018; r 630 27 2018 41; r 631 28 2019 37; r 632 29 2019 20,34; r 633 30 2019 20,30,57; r 634 31 2020; r 635 32 2021; r 636 33 2021; r 637 34 2022 63; r 638 35 2022; r 639 36 2022; r 640 37 2023; r 641 38 2023; r 642 39 2023; r 643 40 2024 5,46; r 644 41 2024; r 646 43 2025; r 647 44 2025; r 649 46 2026; r 650 47 2026
