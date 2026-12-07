#!/usr/bin/env bash
# Devolve disco do Docker sem tocar no que importa:
#   - build cache: mantém só os últimos LIMITE_CACHE (padrão 5GB) — o próximo build continua rápido;
#   - imagens órfãs (<none>, "dangling") de builds antigos e tags antigas do GHCR.
# NÃO usa `image prune -a`: isso apagaria a qb-concurso:rollback (nenhum container a usa) e o
# rollback do deploy ficaria sem imagem. Volumes (banco!) nunca são tocados.
#
# Uso: sudo ./scripts/limpar-docker.sh
# Roda no fim do scripts/deploy.sh e no cron semanal:
#   0 5 * * 0 /root/concurso-am/scripts/limpar-docker.sh >> /root/backups/prune.log 2>&1
set -uo pipefail

LIMITE_CACHE="${LIMITE_CACHE:-5GB}"
antes=$(df --output=used -B1G / | tail -1 | tr -dc '0-9')
docker builder prune -f --keep-storage "$LIMITE_CACHE" >/dev/null
# tags do GHCR (uma por deploy): só desmarca; a imagem em uso continua como qb-concurso:latest
# e a anterior como :rollback; as demais viram órfãs e saem no prune abaixo
docker images --format '{{.Repository}}:{{.Tag}}' "${QB_IMAGEM_CI:-ghcr.io/rafaelb1451/concurso-am}" \
  | xargs -r docker rmi >/dev/null 2>&1 || true
docker image prune -f >/dev/null
depois=$(df --output=used -B1G / | tail -1 | tr -dc '0-9')
echo "$(date '+%F %T') limpeza docker: ${antes}G -> ${depois}G usados; disco em $(df --output=pcent / | tail -1 | tr -d ' ')"
docker image inspect qb-concurso:rollback >/dev/null 2>&1 \
  && echo "  qb-concurso:rollback preservada" || echo "  (sem qb-concurso:rollback)"
