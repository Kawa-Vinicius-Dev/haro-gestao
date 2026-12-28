#!/usr/bin/env bash
# Prepara uma VM Ubuntu ou Oracle Linux (8 ou 9) da Oracle: swap, firewall local e Docker.
# Pode rodar mais de uma vez. Uso: ./preparar-vm.sh (com o usuário ubuntu ou opc, que têm sudo)
set -euo pipefail

# O Oracle Linux já vem com um swap, às vezes pequeno: soma mais 2 GB se o total for menor que isso.
if [ "$(awk '/^SwapTotal/ {print $2}' /proc/meminfo)" -lt 2000000 ] && [ ! -e /swapfile ]; then
  # dd e não fallocate: em XFS (Oracle Linux) o swapon pode recusar arquivo criado por fallocate.
  sudo dd if=/dev/zero of=/swapfile bs=1M count=2048 status=none
  sudo chmod 600 /swapfile
  sudo mkswap /swapfile
  sudo swapon /swapfile
  grep -q '^/swapfile ' /etc/fstab || echo '/swapfile none swap sw 0 0' | sudo tee -a /etc/fstab >/dev/null
fi

. /etc/os-release
if command -v firewall-cmd >/dev/null; then
  # Oracle Linux usa firewalld.
  sudo firewall-cmd --permanent --add-service=http --add-service=https
  sudo firewall-cmd --reload
else
  # A imagem Ubuntu da Oracle rejeita tudo menos SSH no iptables. Só a regra nova é gravada em
  # rules.v4 (sem netfilter-persistent save), para não congelar as regras dinâmicas do Docker.
  regra='-A INPUT -p tcp -m multiport --dports 80,443 -j ACCEPT'
  if [ -f /etc/iptables/rules.v4 ] && ! sudo grep -qF -- "$regra" /etc/iptables/rules.v4; then
    sudo sed -i "0,/^-A INPUT/s//$regra\n-A INPUT/" /etc/iptables/rules.v4
  fi
  sudo iptables -C INPUT -p tcp -m multiport --dports 80,443 -j ACCEPT 2>/dev/null \
    || sudo iptables -I INPUT -p tcp -m multiport --dports 80,443 -j ACCEPT
fi

if ! command -v docker >/dev/null; then
  case "$ID" in
    ol)
      # O get.docker.com não aceita Oracle Linux; os pacotes do CentOS da mesma versão funcionam.
      sudo curl -fsSL https://download.docker.com/linux/centos/docker-ce.repo -o /etc/yum.repos.d/docker-ce.repo
      # Só o repositório do Docker e o base: carregar todos os da Oracle estoura a memória de uma VM de 1 GB.
      sudo dnf install -y --disablerepo='*' --enablerepo="docker-ce-stable,ol${VERSION_ID%%.*}_baseos_latest,ol${VERSION_ID%%.*}_appstream" \
        docker-ce docker-ce-cli containerd.io docker-compose-plugin
      sudo systemctl enable --now docker
      ;;
    *) curl -fsSL https://get.docker.com | sudo sh ;;
  esac
fi
sudo usermod -aG docker "$USER"
echo "Pronto. Saia e entre de novo no SSH para usar o docker sem sudo."
