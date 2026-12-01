#!/usr/bin/env bash
# Troca a chave da API e/ou o token do webhook do Asaas no .env da VM, sem que os valores
# apareçam na tela, no histórico do shell ou nos logs.
#
# Uso (na VM):
#   cd /root/concurso-am && sudo ./scripts/trocar-credenciais-asaas.sh
#
# O script:
#   1. pede a nova chave e o novo token (Enter em branco mantém o valor atual);
#   2. confere a chave contra o Asaas (GET /myAccount) ANTES de gravar;
#   3. guarda cópia do .env (.env.bak-AAAAMMDD-HHMMSS, permissão 600);
#   4. grava sem aspas, escapando "$" como "$$" (o Compose interpola "$" no .env);
#   5. recria só o container do app e espera ficar healthy.
#
# Depois, cole o MESMO token no painel do Asaas: Integrações > Webhooks > Token de autenticação.
set -euo pipefail

cd "$(dirname "$0")/.."
[ -f .env ] || { echo "ERRO: .env não encontrado." >&2; exit 1; }

valor_atual() { grep -E "^$1=" .env | tail -1 | cut -d= -f2- | sed -e "s/^['\"]//" -e "s/['\"]$//" -e 's/\$\$/$/g'; }

BASE_URL="$(valor_atual ASAAS_BASE_URL)"
BASE_URL="${BASE_URL:-https://api.asaas.com/v3}"

echo "Base do Asaas: $BASE_URL"
read -rsp "Nova ASAAS_API_KEY (Enter mantém a atual): " NOVA_CHAVE; echo
read -rsp "Novo ASAAS_WEBHOOK_TOKEN (Enter mantém o atual): " NOVO_TOKEN; echo

if [ -z "$NOVA_CHAVE" ] && [ -z "$NOVO_TOKEN" ]; then
  echo "Nada para trocar."; exit 0
fi

if [ -n "$NOVA_CHAVE" ]; then
  case "$NOVA_CHAVE" in
    '$aact_prod_'*) [[ "$BASE_URL" == *sandbox* ]] && { echo "ERRO: chave de PRODUÇÃO com base de sandbox." >&2; exit 1; } ;;
    '$aact_hmlg_'*|'$aact_'*) [[ "$BASE_URL" != *sandbox* ]] && echo "AVISO: a chave não parece de produção, mas a base é de produção." ;;
    *) echo "AVISO: a chave não começa com \$aact_ (formato usual do Asaas)." ;;
  esac
  CODIGO=$(curl -s -o /dev/null -w '%{http_code}' -H "access_token: $NOVA_CHAVE" "$BASE_URL/myAccount" || true)
  if [ "$CODIGO" != "200" ]; then
    echo "ERRO: o Asaas recusou a nova chave (HTTP $CODIGO). Nada foi alterado." >&2
    exit 1
  fi
  echo "Chave aceita pelo Asaas."
fi

if [ -n "$NOVO_TOKEN" ] && [ "${#NOVO_TOKEN}" -lt 16 ]; then
  echo "ERRO: use um token com pelo menos 16 caracteres." >&2; exit 1
fi

BACKUP=".env.bak-$(date +%Y%m%d-%H%M%S)"
cp -p .env "$BACKUP"; chmod 600 "$BACKUP"

gravar() { # $1 = nome, $2 = valor (sem escape)
  local escapado="${2//\$/\$\$}"
  local tmp; tmp=$(mktemp)
  grep -vE "^$1=" .env > "$tmp" || true
  # sem aspas: com aspas simples o Compose não interpreta "$$" e a chave chegaria errada
  printf "%s=%s\n" "$1" "$escapado" >> "$tmp"
  cat "$tmp" > .env; rm -f "$tmp"
}

[ -n "$NOVA_CHAVE" ] && gravar ASAAS_API_KEY "$NOVA_CHAVE"
[ -n "$NOVO_TOKEN" ] && gravar ASAAS_WEBHOOK_TOKEN "$NOVO_TOKEN"
chmod 600 .env
unset NOVA_CHAVE NOVO_TOKEN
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
echo "Pronto. Se trocou o token, atualize-o também no painel do Asaas (Webhooks)."
