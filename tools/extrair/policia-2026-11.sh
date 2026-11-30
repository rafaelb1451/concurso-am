#!/usr/bin/env bash
# Cadernos de polícia (FGV) baixados em 30/11/2026 de conhecimento.fgv.br.
# Uso: tools/extrair/policia-2026-11.sh <pasta-com-os-pdfs> <pasta-de-saida>
set -uo pipefail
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
# 2ª leva
$X --caderno "$D/investigador_policial_de_3a_classeinvest_tipo_1_revisada.pdf" --gabarito "$D/pcrj2021e2_gabarito_definitivo.pdf" \
   --secao "Investigador Policial de 3ª Classe – Tipo 1" --orgao PC-RJ --ano 2022 --cargo "Investigador Policial" --concurso PC-RJ \
   --rodape "Polícia Civil do Estado do Rio de Janeiro" --rodape "Investigador Policial de 3ª Classe" --saida "$O/l-pcrj-invest.json"
$X --caderno "$D/cabo-pmcnm001-tipo-1.pdf" --gabarito "$D/pmespcabo2022_gabarito_definitivo.pdf" \
   --secao "Cabo PM - TIPO 1" --orgao PM-SP --ano 2022 --cargo "Cabo PM" --concurso PM-SP \
   --rodape "CONCURSO PARA CABO DA POLÍCIA MILITAR DO ESTADO DE SÃO PAULO" --rodape "CABO PM" --alternativas 4 --saida "$O/l-pmsp-cabo.json"
$X --caderno "$D/delegado-de-policia-substitutocns101-tipo-1.pdf" --gabarito "$D/gabaritodefinitivo_pcgmpdelegado.pdf" \
   --secao "Delegado de Polícia Substituto – Prova Tipo 1" --orgao PC-MG --ano 2025 --cargo "Delegado de Polícia Substituto" --concurso PC-MG \
   --rodape "POLÍCIA CIVIL DO ESTADO DE MINAS GERAIS - PCMG" --rodape "DELEGADO DE POLÍCIA SUBSTITUTO" --saida "$O/l-pcmg-delegado.json"
$X --caderno "$D/cns101-delegado-de-policia-cns101-tipo-1.pdf" --gabarito "$D/gabaritos-definitivos-v3.pdf" \
   --secao "Delegado de Polícia - 1" --orgao PC-PR --ano 2026 --cargo "Delegado de Polícia" --concurso PC-PR \
   --rodape "POLÍCIA CIVIL DO PARANÁ" --rodape "DELEGADO DE POLÍCIA" --saida "$O/l-pcpr-delegado.json"
$X --caderno "$D/cadete_bm_do_1o_ano_do_curso_de_formacao_de_oficiaiscnm001_tipo_1_8461654891.pdf" --gabarito "$D/cbmerj2022_gabarito_definitivo_1.pdf" \
   --secao "Cadete BM do 1º ano do Curso de Formação de Oficiais – Tipo 1" --orgao CBM-RJ --ano 2022 --cargo "Cadete BM (CFO)" --concurso CBM-RJ \
   --rodape "CORPO DE BOMBEIROS MILITAR DO ESTADO DO RIO DE JANEIRO" --rodape "CADETE BM DO 1º ANO DO CURSO DE FORMAÇÃO DE OFICIAIS" --saida "$O/l-cbmrj.json"
