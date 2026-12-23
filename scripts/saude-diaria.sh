#!/usr/bin/env bash
# Relatório diário de saúde da produção, com semáforo (OK / ATENÇÃO / CRÍTICO), enviado por
# e-mail pelo SMTP do .env (scripts/enviar-alerta.sh). Só lê: não reinicia nem apaga nada.
#
# Uso (na VM, como root):
#   ./scripts/saude-diaria.sh              # monta, envia e registra
#   ./scripts/saude-diaria.sh --sem-enviar # só imprime na tela
#
# Cron (a VM roda em UTC; 10:00 UTC = 07:00 de Brasília):
#   0 10 * * * /root/concurso-am/scripts/saude-diaria.sh >> /root/backups/saude.log 2>&1
#
# Dead-man switch: se HC_PING_URL estiver no .env (Healthchecks.io), o script pinga no fim.
# Se a VM ou o cron morrer, o ping não chega e o Healthchecks avisa. Ver docs/runbook.md §5.
set -uo pipefail

cd "$(dirname "$0")/.."
ENVIAR=1
[ "${1:-}" = "--sem-enviar" ] && ENVIAR=0

BACKUPS="${BACKUP_DIR_LOGS:-/root/backups}"
DUMPS="${BACKUP_DIR:-$HOME/backups/qb}"
DB=concurso-am-db-1
APP=concurso-am-app-1
CADDY=concurso-am-caddy-1

valor() {
  grep -E "^$1=" .env 2>/dev/null | head -1 | cut -d= -f2- \
    | sed -e 's/^"//' -e 's/"$//' -e "s/^'//" -e "s/'$//"
}
DOMINIO="$(valor DOMINIO)"

# ------------------------------------------------------------------ semáforo
PIOR=0                # 0 OK, 1 ATENÇÃO, 2 CRÍTICO
LINHAS=()
ROTULO=("OK" "ATENÇÃO" "CRÍTICO")
item() {              # item <0|1|2> "título" "detalhe"
  local n="$1"; shift
  [ "$n" -gt "$PIOR" ] && PIOR="$n"
  LINHAS+=("$(printf '[%s] %s — %s' "${ROTULO[$n]}" "$1" "$2")")
}
DETALHES=()
detalhe() { DETALHES+=("$*"); }

AGORA=$(date +%s)
DESDE_24H="$(date -d '24 hours ago' '+%F %T')"

# ------------------------------------------------------------------ 1. /api/publico/status
STATUS="$(curl -fsS -m 20 "https://$DOMINIO/api/publico/status" 2>&1)"
if ! jq -e . >/dev/null 2>&1 <<<"$STATUS"; then
  item 2 "Status do app" "https://$DOMINIO/api/publico/status não respondeu: ${STATUS:0:150}"
else
  j() { jq -r "$1" <<<"$STATUS"; }
  falta=()
  [ "$(j .emailConfigurado)" = "true" ]       || falta+=("e-mail")
  [ "$(j .pagamentoConfigurado)" = "true" ]   || falta+=("pagamento")
  [ "$(j .chavePagamentoPresente)" = "true" ] || falta+=("token do PagBank")
  [ "$(j .tokenWebhookPresente)" = "true" ]   || falta+=("token do webhook")
  [ "$(j .loginGoogleConfigurado)" = "true" ] || falta+=("login Google")
  resumo="banco ok, $(j .questoes) questões, pagamento $(j .ambientePagamento)"
  if [ "$(j .ok)" != "true" ]; then
    item 2 "Status do app" "banco fora (ok=false)"
  elif [ ${#falta[@]} -gt 0 ]; then
    item 1 "Status do app" "$resumo; SEM: ${falta[*]}"
  elif [ "$(j .ambientePagamento)" != "producao" ] || [ "$(j '.alerta // empty')" != "" ]; then
    item 1 "Status do app" "$resumo; alerta: $(j '.alerta // "ambiente de pagamento não é produção"')"
  else
    item 0 "Status do app" "$resumo; e-mail, webhook e Google configurados"
  fi
fi

# ------------------------------------------------------------------ 2. disco
USO_DISCO=$(df --output=pcent / | tail -1 | tr -dc '0-9')
DISCO_TXT="$(df -h --output=used,size,avail / | tail -1 | awk '{print $1" de "$2" (livre "$3")"}')"
if   [ "$USO_DISCO" -ge 90 ]; then n=2
elif [ "$USO_DISCO" -ge 80 ]; then n=1
else n=0; fi
item "$n" "Disco /" "${USO_DISCO}% — $DISCO_TXT"
detalhe "Docker (docker system df):"
while IFS= read -r l; do detalhe "  $l"; done < <(docker system df --format '{{.Type}}: {{.Size}} (recuperável {{.Reclaimable}})' 2>&1)

# ------------------------------------------------------------------ 3. memória
read -r MEM_TOTAL MEM_DISP < <(free -m | awk '/^Mem:/{print $2, $7}')
PCT_DISP=$(( MEM_DISP * 100 / MEM_TOTAL ))
if   [ "$PCT_DISP" -lt 5 ];  then n=2
elif [ "$PCT_DISP" -lt 10 ]; then n=1
else n=0; fi
item "$n" "Memória" "${MEM_DISP} MB disponíveis de ${MEM_TOTAL} MB (${PCT_DISP}%)"

# ------------------------------------------------------------------ 3b. capacidade nas 24 h (sysstat)
# O sysstat amostra a cada 10 min; a VM está em UTC, como o timestamp do sadf.
SA_ARQS=()
for d in "$(date -d yesterday +%d)" "$(date +%d)"; do
  [ -f "/var/log/sysstat/sa$d" ] && SA_ARQS+=("/var/log/sysstat/sa$d")
done
if [ ${#SA_ARQS[@]} -gt 0 ] && command -v sadf >/dev/null; then
  cpu24="$(for f in "${SA_ARQS[@]}"; do sadf -d "$f" -- -u 2>/dev/null; done \
    | awk -F';' -v d="$DESDE_24H" '$3 >= d && $4 == "-1" {u = 100 - $10; s += u; c++; if (u > m) {m = u; t = substr($3, 12, 5)}; if (u >= 90) a++}
        END {if (c) printf "%.0f %.0f %s %d", s/c, m, t, a+0}')"
  mem24="$(for f in "${SA_ARQS[@]}"; do sadf -d "$f" -- -r 2>/dev/null; done \
    | awk -F';' -v d="$DESDE_24H" '$3 >= d && $5 ~ /^[0-9]+$/ {if (!c || $5 < m) m = $5; if ($11 > k) k = $11; c++}
        END {if (c) printf "%d %.0f", m/1024, k}')"
  load24="$(for f in "${SA_ARQS[@]}"; do sadf -d "$f" -- -q 2>/dev/null; done \
    | awk -F';' -v d="$DESDE_24H" '$3 >= d && $7 ~ /^[0-9.]+$/ {if ($7 > m) m = $7} END {printf "%.2f", m}')"
  if [ -n "$cpu24" ]; then
    read -r cpu_med cpu_pico cpu_hora cpu_quentes <<<"$cpu24"
    if   [ "$cpu_med" -ge 80 ]; then n=2
    elif [ "$cpu_med" -ge 50 ] || [ "$cpu_quentes" -ge 6 ]; then n=1
    else n=0; fi
    item "$n" "CPU (24 h)" "média ${cpu_med}%, pico ${cpu_pico}% às ${cpu_hora} UTC (média de 10 min; deploy compila na VM), $(( cpu_quentes * 10 )) min acima de 90%, load (5 min) máx. ${load24} em $(nproc) vCPU"
  fi
  if [ -n "$mem24" ]; then
    read -r mem_min_disp mem_commit <<<"$mem24"
    pct_min=$(( mem_min_disp * 100 / MEM_TOTAL ))
    if   [ "$pct_min" -lt 5 ];  then n=2
    elif [ "$pct_min" -lt 10 ]; then n=1
    else n=0; fi
    item "$n" "Memória (24 h)" "mínimo de ${mem_min_disp} MB disponíveis (${pct_min}%); compromisso máx. ${mem_commit}% (a VM não tem swap)"
  fi
else
  item 1 "Capacidade (24 h)" "sysstat sem dados (pacote sysstat instalado e habilitado?)"
fi
FORMA="$(curl -fsS -m 3 -H 'Authorization: Bearer Oracle' http://169.254.169.254/opc/v2/instance/ 2>/dev/null \
  | jq -r '"\(.shape), \(.shapeConfig.ocpus) OCPU, \(.shapeConfig.memoryInGBs) GB, rede \(.shapeConfig.networkingBandwidthInGbps) Gbps"' 2>/dev/null)"
[ -n "$FORMA" ] && detalhe "VM: $FORMA ($(nproc) vCPU visível; disco / de $(df -h --output=size / | tail -1 | tr -d ' '))"

# ------------------------------------------------------------------ 4. containers
pior_c=0; txt_c=()
for c in "$APP" "$DB" "$CADDY"; do
  info="$(docker inspect -f '{{.State.Status}}|{{if .State.Health}}{{.State.Health.Status}}{{else}}-{{end}}|{{.RestartCount}}|{{.State.OOMKilled}}|{{.State.StartedAt}}' "$c" 2>/dev/null)"
  if [ -z "$info" ]; then pior_c=2; txt_c+=("${c#concurso-am-}: NÃO EXISTE"); continue; fi
  IFS='|' read -r est saude reinicios oom inicio <<<"$info"
  idade_h=$(( (AGORA - $(date -d "$inicio" +%s)) / 3600 ))
  nome="${c#concurso-am-}"; nome="${nome%-1}"
  t="$nome $est"; [ "$saude" != "-" ] && t+="/$saude"
  t+=", no ar há ${idade_h} h"
  if [ "$est" != "running" ] || { [ "$saude" != "-" ] && [ "$saude" != "healthy" ]; } || [ "$oom" = "true" ]; then
    pior_c=2; [ "$oom" = "true" ] && t+=", MORTO POR FALTA DE MEMÓRIA"
  elif [ "$reinicios" -gt 0 ]; then
    [ "$pior_c" -lt 1 ] && pior_c=1; t+=", ${reinicios} reinício(s) pelo Docker"
  fi
  txt_c+=("$t")
done
item "$pior_c" "Containers" "$(IFS=';'; echo "${txt_c[*]}" | sed 's/;/; /g')"

# ------------------------------------------------------------------ 5. vigia (24 h)
if [ -f "$BACKUPS/vigia.log" ]; then
  recentes="$(awk -v d="$DESDE_24H" '$1 ~ /^[0-9]{4}-/ && ($1" "$2) >= d' "$BACKUPS/vigia.log")"
  falhas=$(grep -c 'status falhou' <<<"$recentes")
  reinic=$(grep -c 'reiniciando o app' <<<"$recentes")
  if   [ "$reinic" -gt 0 ]; then n=1
  elif [ "$falhas" -gt 2 ]; then n=1
  else n=0; fi
  item "$n" "Vigia (24 h)" "$falhas falha(s) do status, $reinic reinício(s) do app"
  [ -n "$recentes" ] && { detalhe "Vigia nas últimas 24 h:"; while IFS= read -r l; do detalhe "  $l"; done < <(tail -10 <<<"$recentes"); }
else
  item 1 "Vigia (24 h)" "sem $BACKUPS/vigia.log (o cron do vigia está instalado?)"
fi

# ------------------------------------------------------------------ 6. erros do app e 5xx (24 h)
LOG_APP="$(docker logs --since 24h "$APP" 2>&1)"
ERROS=$(grep -cE '^[0-9T:.+-]+ +ERROR ' <<<"$LOG_APP")
if   [ "$ERROS" -ge 50 ]; then n=2
elif [ "$ERROS" -gt 0 ];  then n=1
else n=0; fi
item "$n" "Erros no log do app (24 h)" "$ERROS linha(s) ERROR (o log recomeça a cada deploy)"
if [ "$ERROS" -gt 0 ]; then
  detalhe "ERROR mais frequentes no app:"
  while IFS= read -r l; do detalhe "  $l"; done < <(grep -E '^[0-9T:.+-]+ +ERROR ' <<<"$LOG_APP" \
    | sed -E 's/^[^ ]+ +ERROR [0-9]+ --- \[[^]]*\] \[[^]]*\] //' | cut -c1-160 | sort | uniq -c | sort -rn | head -5)
fi

DESDE_EPOCH=$(( AGORA - 86400 ))
ACESSOS="$(docker exec "$CADDY" sh -c 'cat /data/access.log; f=$(ls -t /data/access-*.log.gz 2>/dev/null | head -1); [ -n "$f" ] && zcat "$f"' 2>/dev/null \
  | jq -Rr --argjson d "$DESDE_EPOCH" 'fromjson? | select(.ts >= $d)
      | "\(.status) \(.ts | floor | strftime("%H:%M")) \(.request.method) \(.request.uri | split("?")[0] | .[0:70])"' 2>/dev/null)"
TOTAL_REQ=$(grep -c . <<<"$ACESSOS")
# 500/504 = erro do app; 502/503 = app fora do ar (todo deploy gera um minuto disso).
# Por isso 502/503 contam por MINUTOS distintos, não por requisição.
REQ_ERRO=$(grep -cE '^(500|504) ' <<<"$ACESSOS")
REQ_FORA=$(grep -cE '^(502|503) ' <<<"$ACESSOS")
MIN_FORA=$(grep -E '^(502|503) ' <<<"$ACESSOS" | awk '{print $2}' | sort -u | grep -c .)
if [ "$TOTAL_REQ" -eq 0 ]; then
  item 1 "Respostas 5xx (24 h)" "não consegui ler o access.log do Caddy (ou não houve acesso)"
else
  PCT_ERRO=$(awk -v a="$REQ_ERRO" -v b="$TOTAL_REQ" 'BEGIN{printf "%.2f", a*100/b}')
  if   [ "$REQ_ERRO" -ge 50 ] && awk -v p="$PCT_ERRO" 'BEGIN{exit !(p>=5)}'; then n=2
  elif [ "$MIN_FORA" -gt 15 ]; then n=2
  elif [ "$REQ_ERRO" -ge 10 ] || [ "$MIN_FORA" -gt 5 ]; then n=1
  else n=0; fi
  item "$n" "Respostas 5xx (24 h)" "$REQ_ERRO erro(s) 500/504 de $TOTAL_REQ requisições (${PCT_ERRO}%); $REQ_FORA de app fora do ar (502/503) em $MIN_FORA minuto(s) — cada deploy dá ~1-2"
  if [ $(( REQ_ERRO + REQ_FORA )) -gt 0 ]; then
    detalhe "5xx por minuto (UTC) e endereços mais afetados:"
    while IFS= read -r l; do detalhe "  $l"; done < <(grep -E '^5' <<<"$ACESSOS" | awk '{print $1, $2}' | sort | uniq -c | sort -k3 | tail -8)
    while IFS= read -r l; do detalhe "  $l"; done < <(grep -E '^5' <<<"$ACESSOS" | awk '{print $1, $3, $4}' | sort | uniq -c | sort -rn | head -5)
  fi
fi

# ------------------------------------------------------------------ 7. backup e restauração
ULT="$(ls -t "$DUMPS"/qb-*.dump 2>/dev/null | head -1)"
if [ -z "$ULT" ]; then
  item 2 "Backup" "nenhum dump em $DUMPS"
else
  idade_h=$(( (AGORA - $(stat -c %Y "$ULT")) / 3600 ))
  tam="$(du -h "$ULT" | cut -f1)"
  if   [ "$idade_h" -gt 26 ] || [ "$(stat -c %s "$ULT")" -lt 100000 ]; then n=2
  else n=0; fi
  item "$n" "Backup" "último dump há ${idade_h} h ($(basename "$ULT"), $tam)"
fi

ULT_RESTORE="$(grep -E 'restore ok|FALHA' "$BACKUPS/restore.log" 2>/dev/null | tail -1)"
if [ -z "$ULT_RESTORE" ]; then
  item 1 "Teste de restauração" "nunca rodou (sem $BACKUPS/restore.log)"
else
  data_r="$(awk '{print $1" "$2}' <<<"$ULT_RESTORE")"
  dias_r=$(( (AGORA - $(date -d "$data_r" +%s 2>/dev/null || echo 0)) / 86400 ))
  if   grep -q FALHA <<<"$ULT_RESTORE"; then n=2
  elif [ "$dias_r" -gt 8 ]; then n=1
  else n=0; fi
  item "$n" "Teste de restauração" "há ${dias_r} dia(s): ${ULT_RESTORE#* * }"
fi

# cópia externa (scripts/backup-externo.sh): envio diário e teste semanal no mesmo log
ULT_EXT="$(grep -E 'externo ok|FALHA' "$BACKUPS/externo.log" 2>/dev/null | grep -v 'teste ok' | tail -1)"
ULT_EXT_TESTE="$(grep -E 'externo teste ok' "$BACKUPS/externo.log" 2>/dev/null | tail -1)"
if [ -z "$(valor BACKUP_EXT_BUCKET)" ]; then
  item 1 "Cópia externa" "não configurada: se a VM se perder, os backups vão junto (docs/runbook.md §6)"
elif [ -z "$ULT_EXT" ]; then
  item 1 "Cópia externa" "configurada, mas ainda não rodou"
else
  idade_e=$(( (AGORA - $(date -d "$(awk '{print $1" "$2}' <<<"$ULT_EXT")" +%s 2>/dev/null || echo 0)) / 3600 ))
  if   grep -q FALHA <<<"$ULT_EXT" || [ "$idade_e" -gt 26 ]; then n=2
  else n=0; fi
  teste="nunca testada"
  [ -n "$ULT_EXT_TESTE" ] && teste="último teste de restauração em ${ULT_EXT_TESTE%% *}"
  item "$n" "Cópia externa" "há ${idade_e} h: ${ULT_EXT#* * }; $teste"
fi

# ------------------------------------------------------------------ 8. certificado TLS
FIM_CERT="$(echo | timeout 20 openssl s_client -connect "$DOMINIO:443" -servername "$DOMINIO" 2>/dev/null \
  | openssl x509 -noout -enddate 2>/dev/null | cut -d= -f2)"
if [ -z "$FIM_CERT" ]; then
  item 2 "Certificado TLS" "não consegui ler o certificado de $DOMINIO"
else
  dias_c=$(( ($(date -d "$FIM_CERT" +%s) - AGORA) / 86400 ))
  if   [ "$dias_c" -lt 7 ];  then n=2
  elif [ "$dias_c" -lt 20 ]; then n=1
  else n=0; fi
  item "$n" "Certificado TLS" "expira em $dias_c dia(s) ($(date -d "$FIM_CERT" +%F)); o Caddy renova sozinho ~30 dias antes"
fi

# ------------------------------------------------------------------ 9. banco e números do dia
PGU="$(docker exec "$DB" printenv POSTGRES_USER 2>/dev/null)"
PGB="$(docker exec "$DB" printenv POSTGRES_DB 2>/dev/null)"
SQL="$(docker exec -i "$DB" psql -X -q -At -F '|' -v ON_ERROR_STOP=1 -U "$PGU" -d "$PGB" 2>&1 <<'EOF'
BEGIN TRANSACTION READ ONLY;
SELECT pg_size_pretty(pg_database_size(current_database())),
       (SELECT count(*) FROM usuarios),
       (SELECT count(*) FROM usuarios WHERE criada_em >= now() - interval '24 hours'),
       (SELECT count(*) FROM attempts WHERE criada_em >= now() - interval '24 hours'),
       (SELECT count(DISTINCT usuario_id) FROM attempts WHERE criada_em >= now() - interval '24 hours'),
       (SELECT count(*) FROM assinaturas WHERE status = 'ATIVA'),
       (SELECT count(*) FROM assinaturas WHERE status = 'EM_ATRASO'),
       (SELECT count(*) FROM assinaturas WHERE criada_em >= now() - interval '24 hours'),
       (SELECT count(*) FROM eventos_pagamento WHERE processado_em >= now() - interval '24 hours'),
       (SELECT coalesce(string_agg(tipo || ' ' || n, ', ' ORDER BY n DESC), '-')
          FROM (SELECT tipo, count(*) n FROM eventos_pagamento
                 WHERE processado_em >= now() - interval '24 hours' GROUP BY tipo) t);
ROLLBACK;
EOF
)"
if IFS='|' read -r tam_db usu usu_novos resp alunos ativas atraso assin_novas webhooks tipos <<<"$(grep '|' <<<"$SQL")" && [ -n "$tam_db" ]; then
  item 0 "Banco" "$tam_db"
  item 0 "Uso (24 h)" "$usu_novos cadastro(s) (total $usu), $resp resposta(s) de $alunos aluno(s)"
  n=0; [ "$atraso" -gt 0 ] && n=1
  item "$n" "Assinaturas" "$ativas ativa(s), $atraso em atraso, $assin_novas nova(s) em 24 h; $webhooks evento(s) de pagamento: $tipos"
else
  item 1 "Banco" "consulta falhou: ${SQL:0:150}"
fi

# funil anônimo (tabela da V11; antes do deploy dela a consulta só falha e o item some)
FUNIL="$(docker exec -i "$DB" psql -X -q -At -F '|' -U "$PGU" -d "$PGB" 2>/dev/null <<'EOF2'
BEGIN TRANSACTION READ ONLY;
SELECT count(DISTINCT visitante) FILTER (WHERE tipo = 'visita'),
       count(DISTINCT visitante) FILTER (WHERE tipo = 'pratica_iniciada'),
       count(DISTINCT visitante) FILTER (WHERE tipo = 'planos_visto'),
       count(DISTINCT visitante) FILTER (WHERE tipo = 'checkout_iniciado')
  FROM eventos_funil WHERE criado_em >= now() - interval '24 hours';
ROLLBACK;
EOF2
)"
if IFS='|' read -r f_vis f_prat f_planos f_check <<<"$(grep '|' <<<"$FUNIL")" && [ -n "$f_vis" ]; then
  item 0 "Funil (24 h)" "$f_vis visitante(s), $f_prat começaram a prática grátis, $f_planos viram os planos, $f_check abriram o checkout (detalhes: Admin → Funil)"
fi

# ------------------------------------------------------------------ relatório
DIA="$(TZ=America/Sao_Paulo date '+%d/%m/%Y %H:%M')"
ASSUNTO="[QB] ${ROTULO[$PIOR]} — saúde diária $(TZ=America/Sao_Paulo date '+%d/%m')"
CORPO="$(
  echo "Saúde da produção ($DOMINIO) — $DIA (horário de Brasília)"
  echo "Resultado geral: ${ROTULO[$PIOR]}"
  echo
  printf '%s\n' "${LINHAS[@]}"
  echo
  printf '%s\n' "${DETALHES[@]}"
  echo
  echo "Gerado por scripts/saude-diaria.sh na VM. O que fazer em cada caso: docs/runbook.md §5."
)"

if [ "$ENVIAR" -eq 0 ]; then
  echo "Assunto: $ASSUNTO"; echo; echo "$CORPO"
  exit 0
fi

echo "$(date '+%F %T') saude-diaria: ${ROTULO[$PIOR]}"
printf '%s\n' "${LINHAS[@]}" | grep -v '^\[OK\]' | sed 's/^/  /'
scripts/enviar-alerta.sh "$ASSUNTO" <<<"$CORPO"

# dead-man switch: avisa o Healthchecks.io que o relatório rodou (/fail se crítico)
HC="$(valor HC_PING_URL)"
if [ -n "$HC" ]; then
  [ "$PIOR" -eq 2 ] && HC="$HC/fail"
  curl -fsS -m 15 --retry 3 -o /dev/null --data-raw "${ROTULO[$PIOR]}" "$HC" \
    || echo "$(date '+%F %T') ping do Healthchecks falhou"
fi
