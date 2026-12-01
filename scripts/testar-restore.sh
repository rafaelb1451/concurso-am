#!/usr/bin/env bash
# Prova que o backup mais recente restaura: cria um banco temporário, restaura o dump,
# confere as tabelas principais e apaga o banco temporário. Não toca no banco da aplicação.
#
# Uso: sudo ./scripts/testar-restore.sh
# Cron sugerido (domingo 04:30): 30 4 * * 0 /root/concurso-am/scripts/testar-restore.sh >> /root/backups/restore.log 2>&1
set -euo pipefail

cd "$(dirname "$0")/.."
DIR="${BACKUP_DIR:-$HOME/backups/qb}"
DB=concurso-am-db-1
ULT="$(ls -t "$DIR"/qb-*.dump 2>/dev/null | head -1)"
[ -n "$ULT" ] || { echo "$(date '+%F %T') FALHA: nenhum backup em $DIR"; exit 1; }

U="$(docker exec "$DB" printenv POSTGRES_USER)"
B="$(docker exec "$DB" printenv POSTGRES_DB)"
TMP=qb_restore_test

docker exec "$DB" psql -U "$U" -d "$B" -qc "DROP DATABASE IF EXISTS $TMP" -c "CREATE DATABASE $TMP"
trap 'docker exec "$DB" psql -U "$U" -d "$B" -qc "DROP DATABASE IF EXISTS $TMP" >/dev/null' EXIT

docker exec -i "$DB" pg_restore -U "$U" -d "$TMP" --no-owner < "$ULT"
CONTAGEM="$(docker exec "$DB" psql -U "$U" -d "$TMP" -Atc \
  "select (select count(*) from questions)||' questoes, '||(select count(*) from usuarios)||' usuarios, '||(select count(*) from assinaturas)||' assinaturas'")"
QUESTOES="${CONTAGEM%% *}"
if [ "${QUESTOES:-0}" -lt 1000 ]; then
  echo "$(date '+%F %T') FALHA: $ULT restaurou só $CONTAGEM"
  exit 1
fi
echo "$(date '+%F %T') restore ok: $(basename "$ULT") -> $CONTAGEM"
