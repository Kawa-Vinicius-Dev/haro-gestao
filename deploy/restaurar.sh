#!/usr/bin/env bash
# Restaura um backup por cima do banco atual. Uso: ./restaurar.sh haro-AAAA-MM-DD-HHMMSS.dump
set -euo pipefail
cd "$(dirname "$0")"
# Tudo passa pelo container de backup: os dumps são do root e o usuário da VM não consegue lê-los.
# </dev/null: sem isso o container consome a confirmação digitada.
no_backup() { docker compose run --rm --no-deps -T --entrypoint "$1" backup "${@:2}" </dev/null; }

if [ $# -ne 1 ]; then
  echo "Uso: ./restaurar.sh arquivo.dump. Disponíveis em deploy/backups:" >&2
  no_backup ls -1t /backups >&2
  exit 1
fi
arquivo="/backups/$(basename "$1")"
no_backup pg_restore --list "$arquivo" >/dev/null || { echo "Não é um backup válido: $1" >&2; exit 1; }

echo "Isto APAGA os dados atuais do banco e coloca no lugar os de: $(basename "$1")"
read -r -p "Digite RESTAURAR para continuar: " ok
[ "$ok" = "RESTAURAR" ] || { echo "Cancelado."; exit 1; }

echo "Backup de segurança do estado atual..."
# Se só o envio para fora falhar, a cópia local existe e o aviso aparece; parar aqui é o mais seguro.
docker compose run --rm --no-deps -T backup uma-vez </dev/null
docker compose stop api
# Uma transação só: se falhar no meio, o banco fica como estava.
if no_backup sh -c 'pg_restore --clean --if-exists --no-owner --single-transaction -d "$PGDATABASE" "$0"' "$arquivo"; then
  echo "Restaurado."
else
  echo "ERRO: o restore falhou e o banco ficou como estava." >&2
  falhou=1
fi
docker compose up -d --no-build --wait api
exit "${falhou:-0}"
