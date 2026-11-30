#!/usr/bin/env bash
# Confere (e com --gravar corrige) o gabarito das provas importadas antes do pipeline novo.
# Uso: tools/extrair/verificar-antigas.sh <pasta-com-os-pdfs> [--gravar]
# Cada linha: caderno | gabarito | seção do gabarito | trecho do fundamento no banco | alternativas
set -uo pipefail
D="$1"; G="${2:-}"; T="$(dirname "$0")"
while IFS='|' read -r cad gab sec filtro alts; do
  [[ -z "$cad" || "$cad" == \#* ]] && continue
  out="$D/v-$(echo "$cad" | md5sum | cut -c1-8).json"
  python3 "$T/fgv-caderno.py" --caderno "$D/$cad" --gabarito "$D/$gab" --secao "$sec" --orgao X --ano 2000 \
    --cargo X --concurso X --alternativas "${alts:-5}" --saida "$out" >/dev/null || { echo "FALHOU extração: $cad"; continue; }
  node "$T/conferir-gabarito.mjs" "$out" "$filtro" $G | tail -1
done <<'LISTA'
aluno_oficial_da_pmns101_tipo_1.pdf|pmam2021_gabarito_definitivo_retificado_26.04.2022.pdf|Aluno Oficial PM – Tipo 1|PM-AM 2022 (FGV) — Aluno Oficial
aluno_soldado_da_pmnm001_tipo_1.pdf|pmam2021_gabarito_definitivo_retificado_26.04.2022.pdf|Aluno Soldado PM – Tipo 1|PM-AM 2022 (FGV) — Aluno Soldado
ns001_-_delegado_de_policia_-_4a_classe_prova_objetivans001_tipo_1.pdf|pcam2021e01_gabarito_definitivo.pdf|Delegado de Polícia - 4ª Classe – Tipo 1|PC-AM 2022 (FGV) — Delegado
investigador_de_policia_-_4a_classens100_tipo_1.pdf|pcam2021e02_gabarito_definitivo.pdf|Investigador de Polícia - 4ª Classe – Tipo 1|PC-AM 2022 (FGV) — Investigador
escrivao_de_policia_-_4a_classens200_tipo_1.pdf|pcam2021e02_gabarito_definitivo.pdf|Escrivão de Polícia - 4ª Classe – Tipo 1|PC-AM 2022 (FGV) — Escrivão
perito_criminal_-_4a_classe_processamento_de_dadosns308_tipo_1.pdf|pcam2021e02_gabarito_definitivo.pdf|Perito Criminal - 4ª Classe - Processamento de Dados – Tipo 1|PC-AM 2022 (FGV) — Perito
soldado_bombeiro_militarnm001_tipo_1.pdf|cbam2021_gabarito_definitivo.pdf|Soldado Bombeiro Militar – Tipo 1|CBM-AM 2021
tecnico_de_nivel_superiorns001_tipo_1.pdf|sspam2021_gabarito_definitivo.pdf|Técnico de Nível Superior – Tipo 1|SSP-AM 2021
assistente_administrativo_da_fazenda_estadualcnm001_tipo_1.pdf|sefazam2022_gabarito_definitivo.pdf|Assistente Administrativo da Fazenda Estadual – Tipo 1|SEFAZ-AM 2022 (FGV) — Assistente Administrativo
auditor_fiscal_de_tributos_estaduais_manhacns001_tipo_1.pdf|sefazam2022_gabarito_definitivo.pdf|Auditor Fiscal de Tributos Estaduais – Prova 1 – Tipo 1|Auditor Fiscal (Prova 1)
auditor_fiscal_de_tributos_estaduais_tardecns201_tipo_1.pdf|sefazam2022_gabarito_definitivo.pdf|Auditor Fiscal de Tributos Estaduais – Prova 2 – Tipo 1|Auditor Fiscal (Prova 2)
procurador-cns100-tipo-1.pdf|gabarito-definitivo-ale-am.pdf|Procurador - 1|ALE-AM 2025 (FGV) — Procurador
assessor-juridico-cns201-tipo-1.pdf|gabarito-definitivo-ale-am.pdf|Assessor Jurídico - 1|ALE-AM 2025 (FGV) — Assessor
analista-de-controle-cns202-tipo-1.pdf|gabarito-definitivo-ale-am.pdf|Analista de Controle - 1|ALE-AM 2025 (FGV) — Analista de Controle
tj_to_2022_-_tecnico_judiciario_-_apoio_judiciario_e_administrativo_tipo_1_4654131.pdf|tjto2022_gabarito_definitivo.pdf|Técnico Judiciário - Apoio Judiciário e Administrativo – Tipo 1|TJ-TO 2022
auditor_de_controle_externo_-_direitoauddireito_tipo_1.pdf|tceto2022_gabarito_definitivo_164151578464.pdf|Auditor de Controle Externo - Direito - TIPO 1|TCE-TO 2022
auditor-de-controle-externo-controle-externocns301-tipo-1.pdf|gabarito_definitivo_tcerr_10.03.2025.pdf|Auditor de Controle Externo - Controle Externo - TIPO 1|TCE-RR 2024
juiz_de_direito_substitutojuizsubst_tipo_1_-_revisada.pdf|tjap2022_gabarito_definitivo.pdf|Juiz de Direito Substituto – Tipo 1|TJ-AP 2022
analista-judiciario-apoio-especializado-administracaoadm-01-tipo-1.pdf|tjap2024_gabarito_definitivo.pdf|Analista Judiciário - Área Apoio Especializado - Especialidade Administração – TIPO 1|TJ-AP 2024 (FGV) — Analista Judiciário (Administração)
analista-judiciario-apoio-especializado-contadorcont-04-tipo-1.pdf|tjap2024_gabarito_definitivo.pdf|Analista Judiciário - Área Apoio Especializado - Especialidade Contador – TIPO 1|TJ-AP 2024 (FGV) — Analista Judiciário (Contador)
analista-judiciario-apoio-especializado-controle-internocoi-05-tipo-1.pdf|tjap2024_gabarito_definitivo.pdf|Analista Judiciário - Área Apoio Especializado - Especialidade Controle Interno – TIPO 1|TJ-AP 2024 (FGV) — Analista Judiciário (Controle Interno)
analista-judiciario-apoio-especializado-tecnologia-da-informacao-seguranca-da-informacaoseg-09-tipo-1.pdf|tjap2024_gabarito_definitivo.pdf|Analista Judiciário - Área Apoio Especializado - Especialidade Tecnologia da Informação - Segurança da Informação – TIPO 1|TJ-AP 2024 (FGV) — Analista Judiciário (TI
procurador-do-estado-do-acre-cns001-tipo-1.pdf|gabarito-definitivo-pge-ac.pdf|Procurador do Estado - Classe I - 1|PGE-AC 2026
analista-em-administracao-classe-acns001-tipo-1.pdf|gabarito-defintivo-dpe-ro_0.pdf|Analista em Administração - Classe A - Prova Tipo 1|DPE-RO
cns101-aluno-oficial-combatentecns101-tipo-1.pdf|pmac2023-gabaritos-definitivo-final-para-publicacao-1.pdf|Aluno Oficial Combatente - TIPO 1|PM-AC 2023
pgero_adm.pdf|pgero_gab.pdf|Analista da Procuradoria - Administrador – Tipo 1|PGE-RO
LISTA
