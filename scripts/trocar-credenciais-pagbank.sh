#!/usr/bin/env bash
# Grava (ou troca) o token do PagBank no .env da VM e cadastra o webhook das assinaturas
# recorrentes, sem que o token apareça na tela, no histórico do shell ou nos logs.
#
# Uso (na VM):
#   cd /root/concurso-am && sudo ./scripts/trocar-credenciais-pagbank.sh
#   PAGBANK_BASE_URL=https://sandbox.api.pagseguro.com ./scripts/trocar-credenciais-pagbank.sh   # sandbox
#
# O script:
#   1. pede o token (Enter em branco mantém o atual e só refaz o cadastro do webhook);
#   2. confere o token contra o PagBank ANTES de gravar;
#   3. cadastra https://SEU-DOMINIO/api/webhooks/pagbank nas preferências de notificação das
#      assinaturas: sem isso a renovação mensal não chega e o aluno perde o acesso;
#   4. guarda cópia do .env, grava, recria só o container do app e espera ficar healthy.
#
# Token de produção: conta PagBank > Vendas > Integrações > Gerar Token (exige homologação aprovada).
# O MESMO token autentica os webhooks: gerar outro no painel exige rodar este script de novo.
set -euo pipefail

cd "$(dirname "$0")/.."
[ -f .env ] || { echo "ERRO: .env não encontrado." >&2; exit 1; }

valor_atual() { { grep -E "^$1=" .env || true; } | tail -1 | cut -d= -f2- | sed -e "s/^['\"]//" -e "s/['\"]$//" -e 's/\$\$/$/g'; }

BASE_URL="${PAGBANK_BASE_URL:-$(valor_atual PAGBANK_BASE_URL)}"
BASE_URL="${BASE_URL:-https://api.pagseguro.com}"
case "$BASE_URL" in
  https://sandbox.api.pagseguro.com) ASSINATURAS_URL=https://sandbox.api.assinaturas.pagseguro.com ;;
  https://api.pagseguro.com)         ASSINATURAS_URL=https://api.assinaturas.pagseguro.com ;;
  *) echo "ERRO: PAGBANK_BASE_URL inesperada: $BASE_URL" >&2; exit 1 ;;
esac
APP_URL="$(valor_atual CONCURSO_APP_URL)"; APP_URL="${APP_URL%/}"
case "$APP_URL" in
  https://*) : ;;
  *) echo "ERRO: CONCURSO_APP_URL precisa ser https (está '$APP_URL')." >&2; exit 1 ;;
esac

echo "Base do PagBank: $BASE_URL"
read -rsp "Token do PagBank (Enter mantém o atual): " NOVO; echo
TOKEN="${NOVO:-$(valor_atual PAGBANK_TOKEN)}"
[ -n "$TOKEN" ] || { echo "ERRO: nenhum token informado nem gravado." >&2; exit 1; }

# O cabeçalho vai pela entrada padrão (-H @-) para o token não aparecer na lista de processos.
pagbank() { # $1 = método, $2 = url, $3 = corpo (opcional)
  printf 'Authorization: Bearer %s\n' "$TOKEN" | curl -sS -m 30 -o /dev/null -w '%{http_code}' \
    -X "$1" -H @- -H 'Content-Type: application/json' ${3:+--data "$3"} "$2" || true
}

# Consulta um checkout que não existe: 401/403 = token recusado; 400/404 = token aceito.
CODIGO=$(pagbank GET "$BASE_URL/checkouts/CHEC_00000000-0000-0000-0000-000000000000")
case "$CODIGO" in
  200|400|404) echo "Token aceito pelo PagBank." ;;
  401|403) echo "ERRO: o PagBank recusou o token (HTTP $CODIGO). Nada foi alterado." >&2
           echo "      O token de sandbox não vale em produção (e vice-versa)." >&2; exit 1 ;;
  *) echo "ERRO: não consegui conferir o token (HTTP $CODIGO). Nada foi alterado." >&2; exit 1 ;;
esac

WEBHOOK="$APP_URL/api/webhooks/pagbank"
CODIGO=$(pagbank PUT "$ASSINATURAS_URL/preferences/notifications" "{\"urls\":[\"$WEBHOOK\"]}")
WEBHOOK_OK=1
case "$CODIGO" in
  2*) echo "Webhook das assinaturas cadastrado: $WEBHOOK" ;;
  *) WEBHOOK_OK=0
     echo "AVISO: o PagBank recusou o cadastro do webhook das assinaturas (HTTP $CODIGO)." >&2
     echo "       A 1ª cobrança funciona, mas a RENOVAÇÃO do cartão não vai liberar acesso." >&2
     echo "       Confira se Pagamentos Recorrentes está liberado na conta (PJ, tipo Vendedor)." >&2 ;;
esac

BACKUP=".env.bak-$(date +%Y%m%d-%H%M%S)"
cp -p .env "$BACKUP"; chmod 600 "$BACKUP"

gravar() { # $1 = nome, $2 = valor (sem escape)
  local escapado="${2//\$/\$\$}"
  local tmp; tmp=$(mktemp)
  grep -vE "^$1=" .env > "$tmp" || true
  printf "%s=%s\n" "$1" "$escapado" >> "$tmp"
  cat "$tmp" > .env; rm -f "$tmp"
}

gravar PAGBANK_TOKEN "$TOKEN"
gravar PAGBANK_BASE_URL "$BASE_URL"
chmod 600 .env
unset NOVO TOKEN
echo "Cópia do .env anterior: $BACKUP"

echo "Recriando o app (restart não recarrega o .env)..."
docker compose up -d --force-recreate app >/dev/null
for _ in $(seq 1 40); do
  ESTADO=$(docker inspect -f '{{.State.Health.Status}}' "$(docker compose ps -q app)" 2>/dev/null || echo "?")
  [ "$ESTADO" = "healthy" ] && break
  sleep 3
done
echo "App: $ESTADO"
docker compose logs --tail=200 app 2>/dev/null | grep -m1 "DIAGNOSTICO" || true
[ "$ESTADO" = "healthy" ] || { echo "ERRO: o app não ficou healthy. Para voltar: cp $BACKUP .env && docker compose up -d --force-recreate app" >&2; exit 1; }
[ "$WEBHOOK_OK" = 1 ] || { echo "Token gravado, mas o webhook das assinaturas NÃO foi cadastrado (veja o aviso acima)." >&2; exit 1; }
echo "Pronto."
