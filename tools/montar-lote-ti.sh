#!/usr/bin/env bash
# Converte backend/lotes/fontes/ti-fcc-NN.txt em lote JSON, equilibra o gabarito e mede a dificuldade.
#   tools/montar-lote-ti.sh 02 [semente]
set -euo pipefail
cd "$(dirname "$0")/.."
n="$1"; sem="${2:-$((10#$n))}"
node tools/extrair/texto-para-lote.mjs "backend/lotes/fontes/ti-fcc-$n.txt" "backend/lotes/fontes/lote-ti-fcc-$n.json" \
  --materia "Tecnologia da Informação" --banca FCC --concursos TRF4-TI,DPE-AM-TI --verificado "$(date +%F)"
node tools/balancear-lote.mjs "backend/lotes/fontes/lote-ti-fcc-$n.json" "$sem"
node tools/relatorio-dificuldade.mjs "backend/lotes/fontes/lote-ti-fcc-$n.json" | sed -n 1,6p
