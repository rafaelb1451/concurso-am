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
  PAGBANK_TOKEN="${PAGBANK_TOKEN:?defina PAGBANK_TOKEN (sem ele o checkout fica desabilitado)}"
  PAGBANK_BASE_URL="${PAGBANK_BASE_URL:-https://api.pagseguro.com}"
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
PAGBANK_TOKEN=${PAGBANK_TOKEN}
PAGBANK_BASE_URL=${PAGBANK_BASE_URL}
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
# Um bug que zerou a chave do gateway uma vez: a mesma chave escrita duas vezes no heredoc e a
# ultima ocorrencia (vazia) vencia. Aqui a gente falha antes de subir.
for chave in DOMINIO POSTGRES_PASSWORD PAGBANK_TOKEN; do
  grep -q "^$chave=." .env || { echo "ERRO: $chave vazio no .env" >&2; exit 1; }
done

duplicadas=$(grep -c -E '^(PAGBANK_TOKEN|PAGBANK_BASE_URL)=' .env || true)
if [ "${duplicadas:-0}" -gt 2 ]; then
  echo "ERRO: variaveis PAGBANK_* aparecem duplicadas no .env (a ultima ocorrencia vence)." >&2
  echo "      Deixe apenas uma ocorrencia de cada e rode de novo." >&2
  exit 1
fi

base=$(grep -E '^PAGBANK_BASE_URL=' .env | tail -1 | cut -d= -f2-)
case "$base" in
  *sandbox*) echo "AVISO: PAGBANK_BASE_URL aponta para o sandbox - nenhum pagamento sera' real." ;;
esac

if [ -n "$(grep -E '^SMTP_USERNAME=.' .env | cut -d= -f2-)" ] \
   && [ -z "$(grep -E '^SMTP_PASSWORD=.' .env | cut -d= -f2-)" ]; then
  echo "AVISO: SMTP_USERNAME sem SMTP_PASSWORD - o cadastro vai falhar no envio (503)."
fi

echo "== .env validado (pagbank base: ${base:-vazio})"

docker compose up -d --build
echo "=== DEPLOY CONCLUIDO ==="
docker compose ps

echo
echo "Falta cadastrar o webhook das assinaturas (sem ele o cartao nao renova o acesso):"
echo "  ./scripts/trocar-credenciais-pagbank.sh"
echo
echo "Valide:"
echo "  curl -fsS https://\$(grep -E '^DOMINIO=' .env | cut -d= -f2-)/api/publico/materias >/dev/null && echo OK"
echo "  docker compose logs --tail=40 app | grep -iE 'smtp|pagbank|started'"
