# Deploy em produção

Tudo roda em Docker numa VM da Oracle Cloud: Caddy (HTTPS e front), API e Postgres, num domínio só.

## 1. VM na Oracle

1. Compute > Instances > Create instance, na **home region** da conta.
   - Imagem: Ubuntu 24.04. Shape: `VM.Standard.A1.Flex` (ARM), **1 OCPU e 4 GB**.
   - Marque "Assign a public IPv4 address" e cadastre a sua chave SSH.
2. Na Security List da subnet, adicione duas ingress rules: origem `0.0.0.0/0`, TCP, portas 80 e 443.

O Always Free dá hoje 2 OCPUs e 12 GB de A1 no total ([limites](https://docs.oracle.com/en-us/iaas/Content/FreeTier/resourceref.htm)).
Não use tudo: a Oracle pode recuperar uma VM em que, por 7 dias, CPU (percentil 95), rede **e** memória
ficam todas abaixo de 20%. Parada, a stack ocupa uns 450 MB além do sistema, então com 12 GB ela seria
considerada ociosa. Com 4 GB o corte é 0,8 GB. Confira com `free -m` depois de subir.

## 2. Domínio

Crie um registro `A` de `app.seudominio.com.br` para o IP público da VM. Sem domínio, um subdomínio
grátis do DuckDNS também funciona. O DNS precisa resolver **antes** de subir a stack, porque o
Let's Encrypt valida o domínio pela porta 80/443.

## 3. Subir o sistema

```bash
git clone https://github.com/Kawa-Vinicius-Dev/haro-gestao.git
cd haro-gestao/deploy
./preparar-vm.sh                # swap, firewall e Docker; depois saia e entre de novo no SSH
./gerar-env.sh app.seudominio.com.br voce@exemplo.com
docker compose up -d --build --wait
curl https://app.seudominio.com.br/actuator/health   # {"status":"UP"}
```

O `gerar-env.sh` mostra a senha inicial do super admin. Guarde uma cópia do `.env` fora da VM e nunca
o commite: o repositório é público.

## 4. Primeiro acesso

1. Abra `https://app.seudominio.com.br`, entre como super admin e troque a senha na tela Conta.
2. Crie a empresa com o dono. O dono cadastra o gestor e os motoboys.
3. Cadastre os itens de estoque.

## Backup

Um dump na subida e um por dia em `deploy/backups/` (guarda 14). Isso não protege contra perder a VM:

1. Crie um bucket **privado** no Object Storage.
2. Crie nele uma Pre-Authenticated Request do tipo bucket, só com "Permit object writes". Anote o vencimento.
3. Coloque a URL (termina em `/o/`) em `BACKUP_UPLOAD_URL` no `.env` e rode `docker compose up -d backup`.
4. Confira com `docker compose logs backup` e crie uma lifecycle rule para apagar cópias antigas.

```bash
docker compose run --rm --no-deps backup uma-vez   # backup agora
./restaurar.sh                                     # lista os backups
./restaurar.sh haro-2027-01-07-030000.dump         # restaura (faz um backup do estado atual antes)
```

## Atualizar e voltar atrás

```bash
docker compose run --rm --no-deps backup uma-vez
git pull && docker compose up -d --build --wait
```

Se der errado: `git checkout <commit-anterior> && docker compose up -d --build --wait`. Se a versão nova
trouxe migration, restaure também o backup feito antes de atualizar.

## Problemas comuns

| Sintoma | Onde olhar |
|---|---|
| Sem certificado HTTPS | `docker compose logs web`; DNS apontando para o IP e portas 80/443 na Security List |
| "Sem conexão com o servidor" no front | `docker compose ps` e `docker compose logs api` |
| API não fica healthy | `docker compose logs api` |
