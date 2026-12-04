# Haro Gestão

Sistema de gestão para restaurantes delivery: motoboys (turnos, entregas, vales e folha semanal), estoque (contagens diárias e semanais, lista de compras) e financeiro do dono (receitas, despesas e dashboard). Multi-tenant desde o início, para ser revendido a outras empresas.

| Parte | Tecnologia | Onde roda |
|---|---|---|
| API | Java 21, Spring Boot 3.5, Spring Security (JWT), JPA, Flyway | VM ARM Oracle Cloud (Docker Compose + Caddy) |
| Banco | PostgreSQL 16 | Mesma VM, com backup diário |
| Front | React 19 + Vite + TypeScript, Tailwind 4, TanStack Query, Recharts | Vercel |

## Papéis

| Papel | O que faz |
|---|---|
| `SUPER_ADMIN` | Cadastra as empresas clientes e o dono de cada uma. Não vê dados operacionais. |
| `DONO` | Financeiro, dashboard e relatórios. Herda **todas** as permissões do gestor (`ROLE_DONO > ROLE_GESTOR`). Cadastra gestores e motoboys. |
| `GESTOR` | Aprova turnos e vales, lança pelo motoboy, gera a folha semanal, cuida do estoque, cadastra motoboys. |
| `MOTOBOY` | Registra só o dia de hoje (turnos + total de entregas), pede vale, vê ganho da semana e do mês. |

O token JWT leva `sub` (id do usuário), `papel` e `empresaId`. Todo acesso a dados filtra pela empresa do token (`findByIdAndEmpresaId`), então trocar o `id` na URL de outra empresa retorna 404.

## Regras de negócio

**Motoboys**
- Turnos: manhã, intermédio (`TARDE`) e noite, mais um valor por entrega. Padrão R$ 60 / 45 / 70 / 1, editável por gestor e dono em `PUT /api/configuracao-pagamento`.
- Os valores são copiados para a jornada no registro: reajustes não mudam pagamentos passados. Ao editar, turnos que já existiam mantêm o valor antigo.
- Semana de pagamento de quinta a quarta, paga na quinta seguinte (`SemanaPagamento`).
- Registro do motoboy entra `PENDENTE`; registro lançado por gestor ou dono já entra `APROVADO`. Um registro por motoboy por dia.
- Vale tem observação, é aprovado pelo gestor e só gestor ou dono edita ou exclui. Não é descontado da folha: aparece como informação.
- Folha semanal: por motoboy e por dia, valor de cada turno, entregas, total do dia, total do motoboy e total geral. Rejeitados ficam fora; pendentes entram sinalizados.

**Estoque**
- Contagem semanal tem todos os itens; a diária só os marcados com `contagemDiaria`.
- Cada contagem é um registro imutável com data/hora e o gestor responsável; nome, unidade, mínimo e custo do item são copiados para o histórico.
- `quantidadeAtual` do item é sempre a contagem mais recente, de qualquer tipo (reposição pode levar o salmão de 3 kg para 11 kg). A última semanal continua como foi feita.
- Cada contagem mostra a variação contra a contagem anterior do mesmo tipo.
- Lista de compras: itens abaixo do mínimo, quanto falta e custo estimado.
- Exclusão de item é lógica, para não quebrar o histórico.

**Financeiro**
- Dono lança receitas e despesas com categoria livre.
- O custo com motoboys entra sozinho no dashboard a partir das jornadas aprovadas.
- Dashboard traz totais, despesas e receitas por categoria, série diária e comparação com o período anterior de mesmo tamanho.

## API

Swagger em `/swagger-ui.html` quando `SWAGGER_ENABLED=true` (padrão em desenvolvimento).

| Recurso | Endpoints |
|---|---|
| Auth | `POST /api/auth/login` |
| Super admin | `GET/POST /api/admin/empresas`, `PUT /api/admin/empresas/{id}` |
| Usuários | `GET /api/usuarios/me`, `GET/POST /api/usuarios`, `PUT /api/usuarios/{id}` (nome, telefone, ativo), `PATCH /api/usuarios/me/senha` (exige a senha atual, devolve token novo), `PATCH /api/usuarios/{id}/senha` (gestor/dono redefine), `GET /api/usuarios/motoboys` |
| Valores | `GET/PUT /api/configuracao-pagamento` |
| Jornadas | `POST /api/jornadas`, `PUT /api/jornadas/{id}`, `PATCH /api/jornadas/{id}/status`, `DELETE /api/jornadas/{id}`, `GET /api/jornadas?inicio&fim`, `GET /api/jornadas/pendentes` |
| Motoboy | `GET /api/motoboy/painel`, `GET /api/motoboy/ganhos?mes=2027-01`, `GET /api/motoboy/vales?inicio&fim` |
| Vales | `POST /api/vales`, `PUT /api/vales/{id}`, `PATCH /api/vales/{id}/status`, `DELETE /api/vales/{id}`, `GET /api/vales?inicio&fim`, `GET /api/vales/pendentes` |
| Folha | `GET /api/folhas/semanal?data`, `GET /api/folhas/semanal/exportacao?data&formato=PDF\|XLSX` |
| Estoque | `GET/POST /api/estoque/itens`, `PUT/DELETE /api/estoque/itens/{id}`, `POST/GET /api/estoque/contagens`, `GET /api/estoque/contagens/ultima?tipo`, `GET /api/estoque/contagens/{id}`, `GET /api/estoque/contagens/{id}/exportacao`, `GET /api/estoque/lista-compras`, `GET /api/estoque/lista-compras/exportacao` |
| Financeiro | `GET/POST /api/financeiro/lancamentos`, `PUT/DELETE /api/financeiro/lancamentos/{id}`, `GET /api/financeiro/dashboard?inicio&fim`, `GET /api/financeiro/exportacao`, `GET /api/financeiro/resumo-gestor`, `GET /api/financeiro/categorias?tipo` |

Erros seguem um corpo único: `timestamp`, `status`, `message`, `path`, `errors` (400 validação, 401, 403, 404, 409 duplicidade, 422 regra de negócio).

## Segurança

- Sessão: JWT HS256 com a versão do token (`ver`). Desativar um usuário, trocar a senha ou suspender a empresa derruba os tokens já emitidos (cache de 30 s por usuário).
- Login: no máximo 5 senhas erradas por e-mail e 20 por IP a cada 15 min (429 + `Retry-After`). O tempo de resposta é o mesmo para e-mail existente ou não.
- Multi-tenant: toda consulta filtra pela empresa do token; recurso de outra empresa responde 404.
- Erros sempre no formato `{timestamp, status, message, path, errors}`; nada de stack trace.

A revisão completa, com o que foi encontrado e corrigido, está em [`docs/revisao-2026-12.md`](docs/revisao-2026-12.md).

## Rodando localmente

```bash
docker compose -f docker-compose.dev.yml up -d   # Postgres em localhost:5432
cd backend
JWT_SECRET=$(openssl rand -base64 48) \
SUPER_ADMIN_EMAIL=admin@local SUPER_ADMIN_PASSWORD=admin123 \
./mvnw spring-boot:run
```

Testes (H2 em modo PostgreSQL, incluindo um fluxo completo ponta a ponta): `./mvnw verify`.

## Deploy na Oracle Cloud (Always Free)

1. Crie uma instância **Ampere A1** (ARM) com Ubuntu 24.04. O Always Free permite até 4 OCPUs e 24 GB; 1 OCPU e 6 GB sobram para este sistema.
2. Na VCN, libere as portas 80 e 443 na Security List. Na VM: `sudo iptables -I INPUT -p tcp -m multiport --dports 80,443 -j ACCEPT && sudo netfilter-persistent save`.
3. Aponte um domínio (ou um DuckDNS grátis) para o IP público da VM.
4. Instale o Docker: `curl -fsSL https://get.docker.com | sh && sudo usermod -aG docker $USER`.
5. Clone o repositório, entre em `deploy/`, copie `.env.example` para `.env` e preencha.
6. `docker compose up -d --build`. O Caddy emite o certificado HTTPS sozinho.
7. Para atualizar: `git pull && docker compose up -d --build api`.

Backups diários do Postgres ficam em `deploy/backups/` (mantém 14). Copie-os para fora da VM de tempos em tempos.

## Front-end

Mobile-first (barra inferior no celular, menu lateral no desktop) e instalável como app (manifest PWA).

| Visão | Telas |
|---|---|
| Motoboy | Meu dia (marca turnos, total de entregas e vê o valor do dia), Ganhos por mês, Vales |
| Gerente | Início (custos do dia/semana, pendências para aprovar), Turnos, Folha semanal (PDF/Excel/impressão), Vales, Estoque (itens, contagem diária e semanal pré-preenchidas, histórico com variação), Lista de compras, Equipe, Valores |
| Dono | Dashboard (receitas, despesas, resultado, margem, motoboys, gráfico diário, despesas por categoria, comparação com período anterior), Lançamentos, Relatórios, Equipe, Valores e botão **Ver como gerente** |
| Super admin | Empresas clientes (criar com dono, suspender) |

```bash
cd frontend
npm install
npm run dev        # http://localhost:5173, faz proxy de /api para localhost:8080
npm test && npm run build
```

Na Vercel: root directory `frontend`, framework Vite e variável `VITE_API_URL` com a URL da API. O `vercel.json` já redireciona as rotas da SPA.

## Fora do escopo por enquanto

- Várias lojas por dono (o modelo já é multi-tenant por empresa; lojas entram depois, gerenciadas pelo super admin).
- Relatório de ponto (v2).
- Integração com PDV/iFood para receitas e baixa automática por ficha técnica.
