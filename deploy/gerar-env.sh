#!/usr/bin/env bash
# Cria deploy/.env com senhas aleatórias. Uso: ./gerar-env.sh <dominio-da-api> <url-do-front> <seu-email>
set -euo pipefail
cd "$(dirname "$0")"
[ $# -eq 3 ] || { echo "Uso: ./gerar-env.sh api.exemplo.com.br https://app.exemplo.com.br voce@exemplo.com" >&2; exit 1; }
# Trocar a senha no .env não troca a do Postgres já criado: sobrescrever derrubaria a API.
[ ! -e .env ] || { echo ".env já existe; não vou sobrescrever." >&2; exit 1; }
case "$1" in *://*|*/*) echo "O domínio da API vai sem https:// e sem barra." >&2; exit 1;; esac
case "$2" in https://*) ;; *) echo "A URL do front começa com https://" >&2; exit 1;; esac

umask 077
senha_admin="$(openssl rand -hex 10)"
cat > .env <<EOF
API_DOMAIN=$1
POSTGRES_DB=haro_gestao
POSTGRES_USER=haro
POSTGRES_PASSWORD=$(openssl rand -hex 24)
JWT_SECRET=$(openssl rand -hex 48)
CORS_ALLOWED_ORIGINS=${2%/}
SUPER_ADMIN_EMAIL=$3
SUPER_ADMIN_PASSWORD=$senha_admin
SWAGGER_ENABLED=false
BACKUP_UPLOAD_URL=
EOF
echo ".env criado. Senha inicial do super admin: $senha_admin"
echo "Troque-a na tela Conta depois do primeiro login."
