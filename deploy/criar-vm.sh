#!/usr/bin/env bash
# Tenta criar a VM do Haro na Oracle Cloud até aparecer vaga. Roda no seu computador, com a OCI CLI já
# configurada (oci setup bootstrap). Uso: ./criar-vm.sh      Para parar: Ctrl+C
#
# - Só cria: não há nenhum comando aqui que altere, pare ou encerre algo que já existe.
# - No máximo uma VM: antes de cada tentativa confere se já existe uma "haro-gestao".
# - Só shapes do Always Free, dentro da cota: A1 com 1 OCPU e 4 GB ou, sem vaga, E2.1.Micro.
# - Uma tentativa a cada 10 a 12 minutos, alternando os tamanhos. A Oracle limita bem a criação de VMs:
#   duas tentativas com 1 minuto de diferença já dão "TooManyRequests". Se acontecer, espera mais.
set -uo pipefail

NOME=haro-gestao
SUBNET="${SUBNET:-public subnet-haro}"
CHAVE="${CHAVE:-$HOME/.ssh/haro-gestao}"
CONFIG="${OCI_CLI_CONFIG_FILE:-$HOME/.oci/config}"
INTERVALO="${INTERVALO:-600}"

log() { echo "$(date '+%d/%m %H:%M') $*"; }
parar() { log "PAROU: $*" >&2; exit 1; }
# --no-retry: quem controla o ritmo das chamadas é este script.
api() { oci --no-retry "$@" 2>"$ERRO"; }
# Chave de API nova leva alguns minutos para valer em todos os servidores da Oracle: enquanto isso, a
# mesma chave funciona numa chamada e dá 401 na seguinte. Por isso o 401 só encerra depois de insistir.
chave_recusada() { grep -q '"status": 401' "$ERRO"; }
consultar() {
  local saida n
  for n in $(seq 40); do
    if saida="$(api "$@")"; then printf '%s' "$saida"; return 0; fi
    chave_recusada || ! grep -q '"status":' "$ERRO" || return 1
    log "A Oracle ainda não aceitou a chave (ou a rede falhou). Tentando de novo em 30 s ($n/40)." >&2
    sleep "${ESPERA_CHAVE:-30}"
  done
  return 1
}
# A CLI escreve a palavra null (ou nada) quando a consulta não acha resultado.
vazio() { [ -z "$1" ] || [ "$1" = null ]; }

command -v oci >/dev/null || parar "a OCI CLI não está instalada."
[ -r "$CONFIG" ] || parar "a OCI CLI não está configurada. Rode: oci setup bootstrap"
TENANCY="$(awk -F= '$1 ~ /^ *tenancy *$/ {gsub(/ /, "", $2); print $2; exit}' "$CONFIG")"
[ -n "$TENANCY" ] || parar "não achei a tenancy em $CONFIG."

exec 9>"${TMPDIR:-/tmp}/criar-vm-haro.lock"
flock -n 9 || parar "este script já está rodando em outro terminal."
ERRO="$(mktemp)"
trap 'rm -f "$ERRO"' EXIT
trap 'echo; log "Interrompido."; exit 130' INT TERM

# Imprime "id estado shape nome" das instâncias que não foram encerradas. Falha se a consulta falhar.
instancias() {
  api compute instance list --compartment-id "$TENANCY" --all --output json \
    --query "data[?\"lifecycle-state\"!='TERMINATED' && \"lifecycle-state\"!='TERMINATING'].join(' ', [id, \"lifecycle-state\", shape, \"display-name\"])" \
    | tr -d '[]",' | sed 's/^ *//' | grep -v '^$' || [ "${PIPESTATUS[0]}" -eq 0 ]
}

entregar() {
  local id="$1" ip=""
  log "VM encontrada. Esperando o IP público..."
  for _ in $(seq 20); do
    ip="$(api compute instance list-vnics --instance-id "$id" --query 'data[0]."public-ip"' --raw-output)"
    vazio "$ip" || break
    sleep "${ESPERA_IP:-15}"
  done
  vazio "$ip" && parar "a VM existe, mas ainda sem IP público. Veja em Compute > Instances."
  log "PRONTO! IP público: $ip"
  echo "Para entrar (espere uns 2 minutos): ssh -i $CHAVE ubuntu@$ip"
  command -v notify-send >/dev/null && notify-send "VM do Haro criada" "IP: $ip"
  exit 0
}

log "Conferindo a conta..."
SUBNET_ID="$(consultar network subnet list --compartment-id "$TENANCY" --all --display-name "$SUBNET" --query 'data[0].id' --raw-output)"
if vazio "$SUBNET_ID"; then
  cat "$ERRO" >&2
  chave_recusada && parar "a Oracle recusou a chave por 20 minutos. Confira em ~/.oci/config."
  parar "não achei a subnet \"$SUBNET\"."
fi
AD="$(consultar iam availability-domain list --compartment-id "$TENANCY" --query 'data[0].name' --raw-output)"
vazio "$AD" && { cat "$ERRO" >&2; parar "não consegui ler o availability domain."; }

imagem() {
  consultar compute image list --compartment-id "$TENANCY" --operating-system "Canonical Ubuntu" \
    --operating-system-version 24.04 --shape "$1" --sort-by TIMECREATED --sort-order DESC \
    --query 'data[0].id' --raw-output
}
IMG_A1="$(imagem VM.Standard.A1.Flex)"
IMG_MICRO="$(imagem VM.Standard.E2.1.Micro)"
vazio "$IMG_A1" && vazio "$IMG_MICRO" && { cat "$ERRO" >&2; parar "não achei a imagem do Ubuntu 24.04."; }

if [ ! -f "$CHAVE" ]; then
  mkdir -p "$(dirname "$CHAVE")" && chmod 700 "$(dirname "$CHAVE")"
  ssh-keygen -q -t ed25519 -N "" -C "$NOME" -f "$CHAVE" || parar "não consegui criar a chave SSH."
  log "Chave SSH criada em $CHAVE. Guarde uma cópia: sem ela não dá para entrar na VM."
fi

espera=$INTERVALO
recusas=0
# Resultado: 1 sem vaga ou falha passageira; 2 excesso de chamadas (o shape nem foi avaliado).
# Se criar, entrega o IP e encerra. Erro que não se resolve sozinho também encerra.
tentar() {
  local shape="$1" imagem="$2" lista; shift 2
  vazio "$imagem" && return 1
  # Se não der para conferir o que existe, não cria: é isto que garante uma VM só.
  if ! lista="$(instancias)"; then log "Não consegui conferir as instâncias; tento depois."; return 1; fi
  local existente; existente="$(awk -v n="$NOME" '$4 == n {print $1; exit}' <<<"$lista")"
  [ -n "$existente" ] && entregar "$existente"
  # Cota grátis: 2 Micro; para A1, só cria se não houver outra. Vale também se a conta virar paga.
  local usadas; usadas="$(awk -v s="$shape" '$3 == s' <<<"$lista" | grep -c .)"
  case "$shape" in
    *A1.Flex) [ "$usadas" -eq 0 ] || { log "$shape: já existe uma; não crio outra."; return 1; } ;;
    *) [ "$usadas" -lt 2 ] || { log "$shape: as 2 grátis já estão em uso."; return 1; } ;;
  esac

  local id
  id="$(api compute instance launch --compartment-id "$TENANCY" --availability-domain "$AD" \
    --display-name "$NOME" --shape "$shape" --image-id "$imagem" --subnet-id "$SUBNET_ID" \
    --assign-public-ip true --ssh-authorized-keys-file "$CHAVE.pub" "$@" --query data.id --raw-output)"
  if [ $? -eq 0 ] && ! vazio "$id"; then log "Vaga encontrada: $shape"; entregar "$id"; fi

  if chave_recusada; then
    recusas=$((recusas + 1))
    [ "$recusas" -lt 10 ] || { cat "$ERRO" >&2; parar "a Oracle recusou a chave 10 vezes seguidas."; }
    log "$shape: chave recusada desta vez; tento depois."
    return 1
  fi
  recusas=0
  if ! grep -qE 'TooManyRequests|"status": 429' "$ERRO"; then espera=$INTERVALO; fi
  if grep -qiE 'out of (host )?capacity' "$ERRO"; then
    log "$shape: sem vaga."
  elif grep -qE 'TooManyRequests|"status": 429' "$ERRO"; then
    espera=$((espera * 2)); [ "$espera" -gt 3600 ] && espera=3600
    log "A Oracle pediu para ir mais devagar; próxima espera: $((espera / 60)) min."
    return 2
  elif grep -qE 'LimitExceeded|QuotaExceeded' "$ERRO"; then
    log "$shape: fora da cota da conta agora."
  elif grep -qE '"status": 4[0-9][0-9]' "$ERRO"; then
    cat "$ERRO" >&2; parar "a Oracle recusou o pedido. Insistir não resolve."
  else
    log "$shape: falha passageira (rede ou Oracle)."
  fi
  return 1
}

log "Tudo certo. Deixe este terminal aberto e o computador ligado. Ctrl+C para parar."
proximo=A1
while true; do
  if [ "$proximo" = A1 ]; then
    tentar VM.Standard.A1.Flex "$IMG_A1" --shape-config '{"ocpus": 1, "memoryInGBs": 4}'
    # Barrado por excesso de chamadas: repete o mesmo tamanho na próxima.
    [ $? -eq 2 ] || proximo=MICRO
  else
    tentar VM.Standard.E2.1.Micro "$IMG_MICRO"
    [ $? -eq 2 ] || proximo=A1
  fi
  sleep $((espera + RANDOM % 120))
done
