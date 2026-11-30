#!/usr/bin/env bash
# Deploy do zero numa VM Ubuntu 24.04. Rode como root, com acesso SSH (sudo -i).
# ATENCAO: o Run Command da OCI NAO suporta imagem Ubuntu (so Oracle Linux/CentOS/Windows),
# entao este script precisa de shell na VM.
#
# Regra de ouro: NUNCA sobrescreve um .env existente. Se o .env já existe, ele é
# preservado e o script só atualiza código e containers. Para regravar de propósito:
#   FORCE_ENV=1 ./scripts/deploy-fresh.sh
set -euo pipefail

export DEBIAN_FRONTEND=noninteractive
apt-get update -qq
apt-get install -y -qq docker.io docker-compose-v2 git curl

systemctl enable --now docker

cd /root
if [ ! -d concurso-am ]; then
  git clone https://github.com/rafaelb1451/concurso-am.git concurso-am
fi
cd concurso-am
git fetch -q origin
git checkout -q main
git pull -q --ff-only

if [ -f .env ] && [ "${FORCE_ENV:-0}" != "1" ]; then
  echo "== .env existente preservado (use FORCE_ENV=1 para regravar)"
else
  DOMINIO="${DOMINIO:?defina DOMINIO}"
  POSTGRES_PASSWORD="${POSTGRES_PASSWORD:?defina POSTGRES_PASSWORD}"
  ASAAS_API_KEY="${ASAAS_API_KEY:?defina ASAAS_API_KEY (sem ela o checkout fica desabilitado)}"
  ASAAS_BASE_URL="${ASAAS_BASE_URL:-https://api.asaas.com/v3}"
  ASAAS_WEBHOOK_TOKEN="${ASAAS_WEBHOOK_TOKEN:-}"
  SMTP_HOST="${SMTP_HOST:-smtp.suite.uol}"
  SMTP_USERNAME="${SMTP_USERNAME:-}"
  SMTP_PASSWORD="${SMTP_PASSWORD:-}"
  SMTP_FROM="${SMTP_FROM:-}"
  GOOGLE_CLIENT_ID="${GOOGLE_CLIENT_ID:-}"
  DEEPSEEK_API_KEY="${DEEPSEEK_API_KEY:-}"
  SEO_BASE_URL="${SEO_BASE_URL:-https://${DOMINIO}}"

  if [ -n "$SMTP_USERNAME" ] && [ -z "$SMTP_PASSWORD" ]; then
    echo "ERRO: SMTP_USERNAME definido sem SMTP_PASSWORD; o cadastro falharia no envio." >&2
    exit 1
  fi

  if [ -f .env ]; then
    cp .env ".env.bak.$(date +%Y%m%d%H%M%S)"
    echo "== .env anterior guardado em .env.bak.*"
  fi

  cat > .env <<ENV
DOMINIO=${DOMINIO}
POSTGRES_DB=qb
POSTGRES_USER=qb
POSTGRES_PASSWORD=${POSTGRES_PASSWORD}
DB_POOL_SIZE=12
DDL_AUTO=validate
FLYWAY_ENABLED=true
ASAAS_API_KEY=${ASAAS_API_KEY}
ASAAS_BASE_URL=${ASAAS_BASE_URL}
ASAAS_WEBHOOK_TOKEN=${ASAAS_WEBHOOK_TOKEN}
SMTP_HOST=${SMTP_HOST}
SMTP_PORT=587
SMTP_USERNAME=${SMTP_USERNAME}
SMTP_PASSWORD=${SMTP_PASSWORD}
SMTP_FROM=${SMTP_FROM}
SMTP_STARTTLS=true
SMTP_SSL=false
GOOGLE_CLIENT_ID=${GOOGLE_CLIENT_ID}
VITE_GOOGLE_CLIENT_ID=${GOOGLE_CLIENT_ID}
CONCURSO_APP_URL=https://${DOMINIO}
SEO_BASE_URL=${SEO_BASE_URL}
DEEPSEEK_API_KEY=${DEEPSEEK_API_KEY}
ENV
  chmod 600 .env
fi


# ------------------------------------------------------------------ validacao do .env
# O bug que zerou o Asaas uma vez: a mesma chave escrita duas vezes no heredoc e a
# ultima ocorrencia (vazia) vencia. Aqui a gente falha antes de subir.
for chave in DOMINIO POSTGRES_PASSWORD ASAAS_API_KEY; do
  grep -q "^$chave=." .env || { echo "ERRO: $chave vazio no .env" >&2; exit 1; }
done

duplicadas=$(grep -c -E '^(ASAAS_API_KEY|ASAAS_BASE_URL|ASAAS_WEBHOOK_TOKEN)=' .env || true)
if [ "${duplicadas:-0}" -gt 3 ]; then
  echo "ERRO: variaveis ASAAS_* aparecem duplicadas no .env (a ultima ocorrencia vence)." >&2
  echo "      Deixe apenas uma ocorrencia de cada e rode de novo." >&2
  exit 1
fi

base=$(grep -E '^ASAAS_BASE_URL=' .env | tail -1 | cut -d= -f2-)
chave=$(grep -E '^ASAAS_API_KEY=' .env | tail -1 | cut -d= -f2-)
token=$(grep -E '^ASAAS_WEBHOOK_TOKEN=' .env | tail -1 | cut -d= -f2-)

case "$base" in
  *sandbox*)
    case "$chave" in
      *hmlg*) : ;;
      *) echo "AVISO: base de sandbox com chave que nao parece de sandbox (nao tem 'hmlg')." ;;
    esac ;;
  *)
    case "$chave" in
      *hmlg*)
        echo "ERRO: chave de sandbox com ASAAS_BASE_URL de producao (vai dar invalid_environment)." >&2
        echo "      Use ASAAS_BASE_URL=https://api-sandbox.asaas.com/v3 ou troque a chave." >&2
        exit 1 ;;
    esac ;;
esac

[ -n "$token" ] || echo "AVISO: ASAAS_WEBHOOK_TOKEN vazio - o webhook vai responder 401 e nao libera acesso."

if [ -n "$(grep -E '^SMTP_USERNAME=.' .env | cut -d= -f2-)" ] \
   && [ -z "$(grep -E '^SMTP_PASSWORD=.' .env | cut -d= -f2-)" ]; then
  echo "AVISO: SMTP_USERNAME sem SMTP_PASSWORD - o cadastro vai falhar no envio (503)."
fi

echo "== .env validado (asaas base: ${base:-vazio}, chave: $([ -n "$chave" ] && echo presente || echo VAZIA), token webhook: $([ -n "$token" ] && echo presente || echo VAZIO))"

docker compose up -d --build
echo "=== DEPLOY CONCLUIDO ==="
docker compose ps

echo
echo "Valide:"
echo "  curl -fsS https://\$(grep -E '^DOMINIO=' .env | cut -d= -f2-)/api/publico/materias >/dev/null && echo OK"
echo "  docker compose logs --tail=40 app | grep -iE 'smtp|asaas|started'"
