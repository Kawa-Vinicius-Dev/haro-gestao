# Mesma versão maior do Postgres do serviço db: pg_dump mais antigo que o servidor falha.
FROM postgres:16-alpine
RUN apk add --no-cache curl
COPY backup.sh /usr/local/bin/backup.sh
ENTRYPOINT ["sh", "/usr/local/bin/backup.sh"]
