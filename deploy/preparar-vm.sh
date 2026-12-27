#!/usr/bin/env bash
# Prepara uma VM Ubuntu 24.04 da Oracle: swap, firewall local e Docker. Pode rodar mais de uma vez.
# Uso: ./preparar-vm.sh (com o usuário ubuntu, que tem sudo)
set -euo pipefail

if ! swapon --show | grep -q .; then
  sudo fallocate -l 2G /swapfile
  sudo chmod 600 /swapfile
  sudo mkswap /swapfile
  sudo swapon /swapfile
  grep -q '^/swapfile ' /etc/fstab || echo '/swapfile none swap sw 0 0' | sudo tee -a /etc/fstab >/dev/null
fi

# A imagem Ubuntu da Oracle rejeita tudo menos SSH no iptables. Só a regra nova é gravada em
# rules.v4 (sem netfilter-persistent save), para não congelar as regras dinâmicas do Docker.
regra='-A INPUT -p tcp -m multiport --dports 80,443 -j ACCEPT'
if [ -f /etc/iptables/rules.v4 ] && ! sudo grep -qF -- "$regra" /etc/iptables/rules.v4; then
  sudo sed -i "0,/^-A INPUT/s//$regra\n-A INPUT/" /etc/iptables/rules.v4
fi
sudo iptables -C INPUT -p tcp -m multiport --dports 80,443 -j ACCEPT 2>/dev/null \
  || sudo iptables -I INPUT -p tcp -m multiport --dports 80,443 -j ACCEPT

if ! command -v docker >/dev/null; then
  curl -fsSL https://get.docker.com | sudo sh
fi
sudo usermod -aG docker "$USER"
echo "Pronto. Saia e entre de novo no SSH para usar o docker sem sudo."
