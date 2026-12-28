# Deploy em produção

Tudo roda em Docker numa VM da Oracle Cloud: Caddy (HTTPS e front), API e Postgres, num domínio só.

## 1. VM na Oracle

1. Compute > Instances > Create instance, na **home region** da conta.
   - Imagem: Ubuntu 24.04. Shape: `VM.Standard.A1.Flex` (ARM), **1 OCPU e 4 GB**.
   - Marque "Assign a public IPv4 address" e cadastre a sua chave SSH.
2. Na Security List da subnet, adicione duas ingress rules: origem `0.0.0.0/0`, TCP, portas 80 e 443.

Sem capacidade de A1 na região? O sistema também roda numa `VM.Standard.E2.1.Micro` (1 GB, Intel), com um perfil de
pouca memória que o `gerar-env.sh` ativa sozinho. É mais lenta para subir e tem pouca folga.

Para não ficar clicando em Create, `deploy/criar-vm.sh` tenta sozinho a cada 10 minutos, pelo seu computador, até
aparecer vaga. Precisa da [OCI CLI](https://docs.oracle.com/en-us/iaas/Content/API/SDKDocs/cliinstall.htm) configurada com
`oci setup bootstrap`. Ele cria no máximo uma VM e nunca altera as que já existem.

O Always Free dá hoje 2 OCPUs e 12 GB de A1 no total ([limites](https://docs.oracle.com/en-us/iaas/Content/FreeTier/resourceref.htm)).
Não use tudo: a Oracle pode recuperar uma VM em que, por 7 dias, CPU (percentil 95), rede **e** memória
ficam todas abaixo de 20%. Parada, a stack ocupa uns 450 MB além do sistema, então com 12 GB ela seria
considerada ociosa. Com 4 GB o corte é 0,8 GB. Confira com `free -m` depois de subir.
Na Micro a memória não conta, só CPU e rede: com pouco uso ela pode ser considerada ociosa. Configure o
backup fora da VM (abaixo) antes de usar de verdade.

## 2. Domínio

Crie um registro `A` de `app.seudominio.com.br` para o IP público da VM. Sem domínio, um subdomínio
grátis do DuckDNS também funciona. O DNS precisa resolver **antes** de subir a stack, porque o
Let's Encrypt valida o domínio pela porta 80/443.

## 3. Subir o sistema

No Oracle Linux, instale o git antes: `sudo dnf install -y git`.

```bash
git clone https://github.com/Kawa-Vinicius-Dev/haro-gestao.git
cd haro-gestao/deploy
./preparar-vm.sh                # Ubuntu ou Oracle Linux: swap, firewall e Docker; depois saia e entre de novo no SSH
./gerar-env.sh app.seudominio.com.br voce@exemplo.com
docker compose up -d --wait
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

Cada merge na `main` publica imagens novas (workflow "Publicar imagens"). Espere ele terminar e rode:

```bash
docker compose run --rm --no-deps backup uma-vez
git pull && docker compose pull && docker compose up -d --wait
docker image prune -f
```

Se der errado, coloque em `VERSAO` no `.env` o sha completo do commit anterior e rode
`docker compose up -d --wait`. Se a versão nova trouxe migration, restaure também o backup feito antes.

## Problemas comuns

| Sintoma | Onde olhar |
|---|---|
| Sem certificado HTTPS | `docker compose logs web`; DNS apontando para o IP e portas 80/443 na Security List |
| "Sem conexão com o servidor" no front | `docker compose ps` e `docker compose logs api` |
| API não fica healthy | `docker compose logs api` |
