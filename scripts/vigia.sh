#!/usr/bin/env bash
# Vigia do app: o Docker só reinicia container que MORRE; container travado ("unhealthy")
# fica parado para sempre. Este script, rodado pelo cron a cada 5 minutos, confere o endpoint
# público de status e, depois de 3 falhas seguidas, reinicia o app, registra o incidente e
# manda e-mail (scripts/enviar-alerta.sh). Quando o status volta, manda o aviso de recuperação.
#
# Uso: sudo ./scripts/vigia.sh
# Cron: */5 * * * * /root/concurso-am/scripts/vigia.sh >> /root/backups/vigia.log 2>&1
set -uo pipefail

cd "$(dirname "$0")/.."
DOMINIO="$(grep -E '^DOMINIO=' .env | cut -d= -f2-)"
ESTADO=/tmp/qb-vigia-falhas
ALERTADO=/tmp/qb-vigia-alertado   # existe enquanto houver incidente já avisado por e-mail

if curl -fsS -m 20 "https://$DOMINIO/api/publico/status" | grep -q '"ok":true'; then
  if [ -s "$ESTADO" ]; then
    echo "$(date '+%F %T') voltou ao normal depois de $(cat "$ESTADO") falha(s)"
  fi
  : > "$ESTADO"
  if [ -f "$ALERTADO" ]; then
    printf '%s\n' "O status de https://$DOMINIO voltou a responder em $(date '+%F %T') (UTC)." \
      "Incidente aberto em: $(cat "$ALERTADO")." "" \
      "Últimas linhas do vigia:" "$(tail -8 /root/backups/vigia.log 2>/dev/null)" \
      | scripts/enviar-alerta.sh "[QB] OK — app recuperado" && rm -f "$ALERTADO"
  fi
  exit 0
fi

FALHAS=$(( $(cat "$ESTADO" 2>/dev/null || echo 0) + 1 ))
echo "$FALHAS" > "$ESTADO"
echo "$(date '+%F %T') status falhou ($FALHAS seguida(s))"
if [ "$FALHAS" -ge 3 ]; then
  echo "$(date '+%F %T') reiniciando o app"
  docker compose restart app
  echo 0 > "$ESTADO"
  [ -f "$ALERTADO" ] || date '+%F %T' > "$ALERTADO"
  {
    echo "O /api/publico/status de https://$DOMINIO falhou 3 vezes seguidas (15 min)."
    echo "O vigia reiniciou o app em $(date '+%F %T') (UTC). Incidente aberto em: $(cat "$ALERTADO")."
    echo "Se continuar falhando, este aviso se repete a cada 15 min; quando voltar, chega um \"app recuperado\"."
    echo
    echo "Containers:"
    docker ps -a --format '  {{.Names}}: {{.Status}}' 2>&1
    echo
    echo "Disco: $(df -h --output=pcent,avail / | tail -1)   Memória livre: $(free -m | awk '/^Mem:/{print $7}') MB"
    echo
    echo "Últimas 30 linhas do app antes do reinício:"
    docker compose logs --no-color --tail=30 app 2>&1 | cut -c1-220
    echo
    echo "O que fazer: docs/runbook.md §5."
  } | scripts/enviar-alerta.sh "[QB] CRÍTICO — app reiniciado pelo vigia"
fi
