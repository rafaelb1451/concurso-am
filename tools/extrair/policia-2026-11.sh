#!/usr/bin/env bash
# Cadernos de polícia (FGV) baixados em 30/11/2026 de conhecimento.fgv.br.
# Uso: tools/extrair/policia-2026-11.sh <pasta-com-os-pdfs> <pasta-de-saida>
set -euo pipefail
D="$1"; O="$2"; X="python3 $(dirname "$0")/fgv-caderno.py"
$X --caderno "$D/oficial-investigador-cns100-tipo-1.pdf" --gabarito "$D/pc-pi-investigador-e-perito-2025.pdf" \
   --secao "Oficial Investigador - 1" --orgao PC-PI --ano 2026 --cargo "Oficial Investigador" --concurso PC-PI \
   --rodape "POLÍCIA CIVIL DO ESTADO DO PIAUÍ – PCPI" --rodape "OFICIAL INVESTIGADOR" --saida "$O/l-pcpi.json"
$X --caderno "$D/cns201-agente-de-policia-judiciaria-cns201-tipo-1.pdf" --gabarito "$D/gabaritos-definitivos-v3.pdf" \
   --secao "Agente de Polícia Judiciária - 1" --orgao PC-PR --ano 2026 --cargo "Agente de Polícia Judiciária" --concurso PC-PR \
   --rodape "POLÍCIA CIVIL DO PARANÁ" --rodape "AGENTE DE POLÍCIA JUDICIÁRIA" --saida "$O/l-pcpr-agente.json"
$X --caderno "$D/cns301-papiloscopista-policial-cns301-tipo-1.pdf" --gabarito "$D/gabaritos-definitivos-v3.pdf" \
   --secao "Papiloscopista Policial - 1" --orgao PC-PR --ano 2026 --cargo "Papiloscopista Policial" --concurso PC-PR \
   --rodape "POLÍCIA CIVIL DO PARANÁ" --rodape "PAPILOSCOPISTA POLICIAL" --saida "$O/l-pcpr-papilo.json"
$X --caderno "$D/investigador-de-policia-icns401-tipo-1.pdf" --gabarito "$D/gabaritodefinitivo_pcgmpinvestigador.pdf" \
   --secao "Investigador de Polícia I – Prova Tipo 1" --orgao PC-MG --ano 2025 --cargo "Investigador de Polícia I" --concurso PC-MG \
   --rodape "POLÍCIA CIVIL DO ESTADO DE MINAS GERAIS – PCMG" --rodape "INVESTIGADOR DE POLÍCIA I" \
   --rodape "MÓDULO I - CONHECIMENTOS BÁSICOS" --rodape "MÓDULO II - CONHECIMENTOS ESPECÍFICOS" --saida "$O/l-pcmg.json"
$X --caderno "$D/inspetor_de_policia_de_6a_classeinspetor_tipo_1_revisada.pdf" --gabarito "$D/pcrj2021e1_gabarito_definitivo.pdf" \
   --secao "Inspetor de Polícia de 6ª Classe – Tipo 1" --orgao PC-RJ --ano 2022 --cargo "Inspetor de Polícia" --concurso PC-RJ \
   --rodape "Polícia Civil do Estado do Rio de Janeiro" --rodape "Inspetor de Polícia de 6ª Classe" --saida "$O/l-pcrj.json"
