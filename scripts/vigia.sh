#!/usr/bin/env bash
# Vigia do app: o Docker só reinicia container que MORRE; container travado ("unhealthy")
# fica parado para sempre. Este script, rodado pelo cron a cada 5 minutos, confere o endpoint
# público de status e, depois de 3 falhas seguidas, reinicia o app e registra o incidente.
#
# Uso: sudo ./scripts/vigia.sh
# Cron: */5 * * * * /root/concurso-am/scripts/vigia.sh >> /root/backups/vigia.log 2>&1
set -uo pipefail

cd "$(dirname "$0")/.."
DOMINIO="$(grep -E '^DOMINIO=' .env | cut -d= -f2-)"
ESTADO=/tmp/qb-vigia-falhas

if curl -fsS -m 20 "https://$DOMINIO/api/publico/status" | grep -q '"ok":true'; then
  if [ -s "$ESTADO" ]; then
    echo "$(date '+%F %T') voltou ao normal depois de $(cat "$ESTADO") falha(s)"
  fi
  : > "$ESTADO"
  exit 0
fi

FALHAS=$(( $(cat "$ESTADO" 2>/dev/null || echo 0) + 1 ))
echo "$FALHAS" > "$ESTADO"
echo "$(date '+%F %T') status falhou ($FALHAS seguida(s))"
if [ "$FALHAS" -ge 3 ]; then
  echo "$(date '+%F %T') reiniciando o app"
  docker compose restart app
  echo 0 > "$ESTADO"
fi
