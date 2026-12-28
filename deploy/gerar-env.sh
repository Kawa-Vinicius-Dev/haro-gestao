#!/usr/bin/env bash
# Cria deploy/.env com senhas aleatórias. Uso: ./gerar-env.sh <dominio> <seu-email>
set -euo pipefail
cd "$(dirname "$0")"
[ $# -eq 2 ] || { echo "Uso: ./gerar-env.sh app.exemplo.com.br voce@exemplo.com" >&2; exit 1; }
# Trocar a senha no .env não troca a do Postgres já criado: sobrescrever derrubaria a API.
[ ! -e .env ] || { echo ".env já existe; não vou sobrescrever." >&2; exit 1; }
case "$1" in *://*|*/*) echo "O domínio vai sem https:// e sem barra." >&2; exit 1;; esac

umask 077
senha_admin="$(openssl rand -hex 10)"
cat > .env <<EOF
APP_DOMAIN=$1
POSTGRES_DB=haro_gestao
POSTGRES_USER=haro
POSTGRES_PASSWORD=$(openssl rand -hex 24)
JWT_SECRET=$(openssl rand -hex 48)
SUPER_ADMIN_EMAIL=$2
SUPER_ADMIN_PASSWORD=$senha_admin
BACKUP_UPLOAD_URL=
VERSAO=latest
EOF
if [ "$(awk '/^MemTotal/ {print $2}' /proc/meminfo)" -lt 2000000 ]; then
  echo "COMPOSE_FILE=docker-compose.yml:docker-compose.micro.yml" >> .env
  echo "VM com menos de 2 GB: usando o perfil de pouca memória."
fi
echo ".env criado. Senha inicial do super admin: $senha_admin"
echo "Troque-a na tela Conta depois do primeiro login."
