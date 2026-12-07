#!/usr/bin/env bash
# Cópia diária do backup do Postgres para FORA da VM (e da Oracle), criptografada.
#
# Pega o dump mais recente de $BACKUP_DIR (gerado pelo backup-postgres.sh), criptografa com
# GPG (AES-256, senha BACKUP_EXT_SENHA) e envia com o rclone para um bucket externo
# (Backblaze B2 ou qualquer S3). O provedor só vê bytes cifrados.
#
# Configuração no .env da VM (ver docs/runbook.md §6):
#   BACKUP_EXT_TIPO=b2            # b2 ou s3
#   BACKUP_EXT_ID=...             # B2: keyID      | S3: access key
#   BACKUP_EXT_CHAVE=...          # B2: applicationKey | S3: secret key
#   BACKUP_EXT_BUCKET=nome-do-bucket
#   BACKUP_EXT_ENDPOINT=...       # só S3 (ex.: https://<conta>.r2.cloudflarestorage.com)
#   BACKUP_EXT_SENHA=...          # senha do GPG — GUARDE UMA CÓPIA FORA DA VM, sem ela não há restore
#
# A retenção fica no bucket (regra de ciclo de vida), não aqui: a chave da VM não precisa
# poder apagar nada, então quem invadir a VM não consegue destruir as cópias externas.
#
# Uso (root, na VM):
#   ./scripts/backup-externo.sh            # envia o dump mais recente
#   ./scripts/backup-externo.sh --testar   # baixa o mais recente, decifra e confere com pg_restore
# Cron (03:40 UTC, depois do backup das 03:10):
#   40 3 * * * /root/concurso-am/scripts/backup-externo.sh >> /root/backups/externo.log 2>&1
set -euo pipefail

cd "$(dirname "$0")/.."
DIR="${BACKUP_DIR:-$HOME/backups/qb}"
PASTA="qb"

valor() {
  grep -E "^$1=" .env 2>/dev/null | head -1 | cut -d= -f2- \
    | sed -e 's/^"//' -e 's/"$//' -e "s/^'//" -e "s/'$//" || true   # ausente = vazio (set -e)
}
falhar() { echo "$(date '+%F %T') FALHA: $*"; exit 1; }

TIPO="$(valor BACKUP_EXT_TIPO)"
BUCKET="$(valor BACKUP_EXT_BUCKET)"
SENHA="$(valor BACKUP_EXT_SENHA)"
[ -n "$TIPO" ] && [ -n "$BUCKET" ] && [ -n "$SENHA" ] && [ -n "$(valor BACKUP_EXT_ID)" ] \
  || falhar "cópia externa não configurada (BACKUP_EXT_* no .env)"
command -v rclone >/dev/null || falhar "rclone não instalado (apt install rclone)"

# remoto "qbext" montado por variáveis de ambiente: nenhuma chave em arquivo de config nem no `ps`
export RCLONE_CONFIG_QBEXT_TYPE="$TIPO"
case "$TIPO" in
  b2)
    export RCLONE_CONFIG_QBEXT_ACCOUNT="$(valor BACKUP_EXT_ID)"
    export RCLONE_CONFIG_QBEXT_KEY="$(valor BACKUP_EXT_CHAVE)"
    ;;
  s3)
    export RCLONE_CONFIG_QBEXT_PROVIDER="${BACKUP_EXT_PROVEDOR:-Other}"
    export RCLONE_CONFIG_QBEXT_ACCESS_KEY_ID="$(valor BACKUP_EXT_ID)"
    export RCLONE_CONFIG_QBEXT_SECRET_ACCESS_KEY="$(valor BACKUP_EXT_CHAVE)"
    export RCLONE_CONFIG_QBEXT_ENDPOINT="$(valor BACKUP_EXT_ENDPOINT)"
    ;;
  *) falhar "BACKUP_EXT_TIPO deve ser b2 ou s3 (veio '$TIPO')" ;;
esac
REMOTO="qbext:$BUCKET/$PASTA"
RCLONE=(rclone --config /dev/null -q --retries 3 --low-level-retries 5)

TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT
chmod 700 "$TMP"

# --------------------------------------------------------------- teste de restauração
if [ "${1:-}" = "--testar" ]; then
  ULT="$("${RCLONE[@]}" lsf "$REMOTO" --include 'qb-*.dump.gpg' | sort | tail -1)"
  [ -n "$ULT" ] || falhar "nenhuma cópia em $REMOTO"
  "${RCLONE[@]}" copyto "$REMOTO/$ULT" "$TMP/$ULT"
  gpg --batch --quiet --pinentry-mode loopback --passphrase-fd 3 \
      --output "$TMP/dump" --decrypt "$TMP/$ULT" 3<<<"$SENHA" \
    || falhar "não decifrou $ULT (senha errada?)"
  TABELAS="$(docker exec -i concurso-am-db-1 pg_restore --list < "$TMP/dump" | grep -c ' TABLE DATA ')"
  [ "$TABELAS" -ge 20 ] || falhar "$ULT decifrou mas só tem $TABELAS tabelas"
  echo "$(date '+%F %T') externo teste ok: $ULT ($(du -h "$TMP/dump" | cut -f1), $TABELAS tabelas com dados)"
  exit 0
fi

# --------------------------------------------------------------- envio
ULT="$(ls -t "$DIR"/qb-*.dump 2>/dev/null | head -1 || true)"   # || true: SIGPIPE do ls + pipefail
[ -n "$ULT" ] || falhar "nenhum dump em $DIR"
idade_h=$(( ($(date +%s) - $(stat -c %Y "$ULT")) / 3600 ))
[ "$idade_h" -le 26 ] || falhar "o dump mais recente tem ${idade_h} h — o backup-postgres.sh está rodando?"

NOME="$(basename "$ULT").gpg"
if "${RCLONE[@]}" lsf "$REMOTO/$NOME" 2>/dev/null | grep -q .; then
  echo "$(date '+%F %T') externo ok: $NOME já estava no bucket"
  exit 0
fi

gpg --batch --quiet --yes --pinentry-mode loopback --passphrase-fd 3 \
    --symmetric --cipher-algo AES256 --output "$TMP/$NOME" "$ULT" 3<<<"$SENHA"
"${RCLONE[@]}" copyto "$TMP/$NOME" "$REMOTO/$NOME"

# confere: o tamanho no bucket tem de bater com o arquivo enviado
local_b=$(stat -c %s "$TMP/$NOME")
remoto_b=$("${RCLONE[@]}" lsl "$REMOTO/$NOME" | awk '{print $1}')
[ "$local_b" = "$remoto_b" ] || falhar "tamanho no bucket ($remoto_b) difere do enviado ($local_b)"
echo "$(date '+%F %T') externo ok: $NOME ($(du -h "$TMP/$NOME" | cut -f1)) em $TIPO:$BUCKET/$PASTA"
