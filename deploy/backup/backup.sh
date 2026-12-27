#!/bin/sh
# Dump na subida do container e depois uma vez por dia. Com "uma-vez" como argumento, faz um só e sai.
set -u
umask 077
MANTER="${BACKUP_MANTER:-14}"

fazer_backup() {
  nome="haro-$(date +%F-%H%M%S).dump"
  # Grava em .tmp e só renomeia se o dump terminou: um dump pela metade nunca passa por backup bom.
  if ! pg_dump -Fc -f "/backups/$nome.tmp"; then
    echo "ERRO: pg_dump falhou, nenhum backup gerado" >&2
    rm -f "/backups/$nome.tmp"
    return 1
  fi
  mv "/backups/$nome.tmp" "/backups/$nome"
  echo "Backup gerado: $nome"
  ls -1t /backups/haro-*.dump | tail -n "+$((MANTER + 1))" | xargs -r rm -f

  # Cópia fora da VM: URL de escrita (PAR) de um bucket do OCI Object Storage, terminada em /o/
  if [ -n "${BACKUP_UPLOAD_URL:-}" ]; then
    if curl -fsS --retry 3 --max-time 600 -T "/backups/$nome" "${BACKUP_UPLOAD_URL%/}/$nome" >/dev/null; then
      echo "Backup enviado para fora da VM: $nome"
    else
      echo "ERRO: falha ao enviar $nome para fora da VM" >&2
      return 1
    fi
  fi
}

if [ "${1:-}" = "uma-vez" ]; then
  fazer_backup
  exit $?
fi

trap 'exit 0' TERM INT
while true; do
  # Se falhar, tenta de novo em 10 min em vez de esperar o dia seguinte.
  if fazer_backup; then espera=86400; else espera=600; fi
  sleep "$espera" &
  wait $!
done
