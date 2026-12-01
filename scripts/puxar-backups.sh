#!/usr/bin/env bash
# Cópia FORA do servidor: traz os dumps do Postgres da VM para esta máquina. Se a VM se
# perder, os backups que ficaram só nela se perdem junto.
#
# Uso (na sua máquina, com a porta 22 liberada para o seu IP):
#   ./scripts/puxar-backups.sh [destino=~/qb-backups]
set -euo pipefail
DESTINO="${1:-$HOME/qb-backups}"
CHAVE="${QB_SSH_KEY:-$HOME/.ssh/qb-vm.key}"
HOST="${QB_HOST:-ubuntu@150.230.94.251}"
mkdir -p "$DESTINO"
ssh -i "$CHAVE" "$HOST" 'sudo tar -C /root/backups -cf - qb' | tar -C "$DESTINO" -xf -
ls -lt "$DESTINO/qb" | head -5
