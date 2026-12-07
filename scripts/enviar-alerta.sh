#!/usr/bin/env bash
# Envia um e-mail de texto puro pelo SMTP do .env (o mesmo que o app usa).
# Destino: ALERTA_EMAIL, senão SUPORTE_EMAIL, senão SMTP_FROM.
#
# Uso: scripts/enviar-alerta.sh "assunto" < corpo.txt
#
# Segredo nunca vai para a linha de comando nem para o log: o usuário/senha do SMTP chegam ao
# curl pela entrada padrão (-K -). Sem SMTP completo, o script avisa e sai com código 2.
set -uo pipefail

cd "$(dirname "$0")/.."
ASSUNTO="${1:?uso: enviar-alerta.sh \"assunto\" < corpo}"

valor() {
  grep -E "^$1=" .env 2>/dev/null | head -1 | cut -d= -f2- \
    | sed -e 's/^"//' -e 's/"$//' -e "s/^'//" -e "s/'$//"
}

HOST="$(valor SMTP_HOST)"; PORTA="$(valor SMTP_PORT)"; PORTA="${PORTA:-587}"
USUARIO="$(valor SMTP_USERNAME)"; SENHA="$(valor SMTP_PASSWORD)"
DE="$(valor SMTP_FROM)"; DE="${DE:-$USUARIO}"
PARA="$(valor ALERTA_EMAIL)"; PARA="${PARA:-$(valor SUPORTE_EMAIL)}"; PARA="${PARA:-$DE}"
SSL="$(valor SMTP_SSL)"

if [ -z "$HOST" ] || [ -z "$USUARIO" ] || [ -z "$SENHA" ] || [ -z "$PARA" ]; then
  echo "$(date '+%F %T') alerta NÃO enviado (SMTP incompleto no .env): $ASSUNTO" >&2
  exit 2
fi

# o endereço puro (sem "Nome <...>") para o envelope SMTP
endereco() { sed -E 's/.*<([^>]+)>.*/\1/' <<<"$1"; }

if [ "$SSL" = "true" ] || [ "$PORTA" = "465" ]; then
  URL="smtps://$HOST:$PORTA"
else
  URL="smtp://$HOST:$PORTA"
fi

MSG="$(mktemp)"
trap 'rm -f "$MSG"' EXIT
{
  printf 'From: QB Monitor <%s>\r\n' "$(endereco "$DE")"
  printf 'To: %s\r\n' "$PARA"
  printf 'Subject: =?UTF-8?B?%s?=\r\n' "$(printf '%s' "$ASSUNTO" | base64 -w0)"
  printf 'Date: %s\r\n' "$(LC_ALL=C date -R)"
  printf 'Message-ID: <qb-monitor-%s-%s@%s>\r\n' "$(date +%s)" "$$" "$(hostname)"
  printf 'MIME-Version: 1.0\r\nContent-Type: text/plain; charset=UTF-8\r\nContent-Transfer-Encoding: 8bit\r\n\r\n'
  sed 's/$/\r/'
} > "$MSG"

# -K - : as credenciais entram pela entrada padrão, fora do `ps` e do histórico
# (aspas e barras na senha são escapadas para o formato do arquivo de config do curl)
esc() { sed -e 's/\\/\\\\/g' -e 's/"/\\"/g' <<<"$1"; }
if printf 'user = "%s:%s"\n' "$(esc "$USUARIO")" "$(esc "$SENHA")" | curl -sS -m 60 --ssl-reqd -K - \
     --url "$URL" --mail-from "$(endereco "$DE")" --mail-rcpt "$(endereco "$PARA")" \
     --upload-file "$MSG"; then
  echo "$(date '+%F %T') alerta enviado para $(endereco "$PARA"): $ASSUNTO"
else
  echo "$(date '+%F %T') FALHA ao enviar alerta: $ASSUNTO" >&2
  exit 1
fi
