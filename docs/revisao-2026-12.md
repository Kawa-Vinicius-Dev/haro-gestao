# Revisão técnica – dezembro de 2026

Revisão do código como um todo (API e front-end), com o que foi encontrado, o impacto e o que foi feito.
Severidade: **alta** = dado errado, falha de segurança ou erro 500 em uso normal; **média** = risco real
em produção ou em escala; **baixa** = robustez e qualidade.

## API (Spring Boot)

| # | Sev. | Achado | Impacto | Correção |
|---|------|--------|---------|----------|
| 1 | Alta | `somarEntregasAte` somava jornadas **rejeitadas** | O motoboy via um total de entregas maior que o real | Query passa a excluir `REJEITADO`; teste de integração |
| 2 | Alta | Token continuava válido depois de desativar o usuário, suspender a empresa ou trocar a senha (até 12 h) | Ex-funcionário seguia com acesso | Claim `ver` + coluna `token_versao`; validador no `JwtDecoder` checa usuário ativo, empresa ativa e versão (cache de 30 s) |
| 3 | Alta | Sem limite de tentativas de login | Força bruta de senha | `LoginThrottle`: 5 falhas/e-mail e 20/IP em 15 min → 429 + `Retry-After`; IP real via `forward-headers-strategy: native` atrás do Caddy |
| 4 | Média | Tempo de resposta do login revelava se o e-mail existe | Enumeração de usuários | BCrypt contra um hash falso quando o e-mail não existe |
| 5 | Média | Troca da própria senha não pedia a senha atual | Sessão esquecida aberta = conta tomada | `PATCH /usuarios/me/senha` exige a atual, revoga as outras sessões e devolve token novo |
| 6 | Média | Parâmetro faltando, `sort` inválido, método errado e content-type errado caíam no handler genérico (500) | Erro 500 em uso comum, alarme falso nos logs | Handlers para 400/404/405/415 no `GlobalExceptionHandler` |
| 7 | Média | N+1: turnos de cada jornada e itens de cada contagem carregados um a um; resumo do gestor carregava listas só para contar; contagem buscava item a item | Lentidão conforme a loja cresce | `default_batch_fetch_size: 100`, `countBy…` e `findByIdIn…` |
| 8 | Média | `autoSizeColumn` do Apache POI sem fontes na imagem JRE | Exportação Excel pode falhar no Docker | `fontconfig` + `fonts-dejavu-core` e `-Djava.awt.headless=true` no Dockerfile |
| 9 | Baixa | Vale aceitava data futura | Vale caindo em semana errada | Validação no service (422) |
| 10 | Baixa | "pescado" e "Pescado " viravam duas categorias | Dashboard por categoria fragmentado | Normalização (reaproveita a grafia existente) + `GET /financeiro/categorias` para autocompletar |

Também: telefone opcional no usuário (migration `V2`), usado no atalho de WhatsApp da equipe.

**Testes:** 56 no backend (unitários + integração com H2), incluindo revogação de sessão, 429 no login,
entregas rejeitadas, erros padronizados, categoria e vale futuro.

## Front-end (React)

| # | Sev. | Achado | Correção |
|---|------|--------|----------|
| 1 | Alta | Números lidos com `replace(',', '.')`: "1.234,56" virava `NaN` | Máscaras em `lib/mask.ts` (com testes): moeda estilo maquininha, decimal com vírgula ou ponto, inteiro, telefone |
| 2 | Alta | Gestor no celular não chegava em Equipe, Valores e Lista de compras (fora da barra inferior) | Barra inferior com "Mais" e contadores de pendências |
| 3 | Média | `window.confirm` (some em PWA instalado em alguns navegadores, não segue o visual) | `ConfirmProvider` com diálogo próprio |
| 4 | Média | Painel (Sheet) sem Esc, sem prender o foco e rolando o fundo | Esc, focus trap, devolve o foco, trava a rolagem e deixa o fundo `inert`; renderizado em portal |
| 5 | Média | Sem tela de conta: ninguém trocava a própria senha | "Minha conta" com troca de senha (pede a atual) |
| 6 | Média | Formulários sem validação no cliente; erro só depois de ir ao servidor | Validação por campo com mensagem e `aria-invalid` |
| 7 | Baixa | Spinner solto em todas as telas | Skeletons no formato da tela |
| 8 | Baixa | React Query tentava de novo erros 4xx | Retry só para rede e 5xx |

### Usabilidade (referências: Saipos, MarketMan, apps de maquininha)

- **Contagem de estoque:** campos já preenchidos, Enter pula para o próximo item, barra de progresso, filtro "a conferir" e "abaixo do mínimo", mostra o valor anterior quando muda e **rascunho salvo no aparelho** (não perde a contagem se o celular bloquear).
- **Valores em dinheiro:** digitação da direita para a esquerda (1 → 0,01), teclado numérico, sugestões rápidas de vale (R$ 20/50/100).
- **Entregas:** botões +5 e +10 além do +/−.
- **Turnos e vales:** aprovar direto da lista, filtro de pendentes, total da semana.
- **Lista de compras:** ticar o que já está no carrinho e enviar a lista pelo WhatsApp.
- **Equipe:** busca, ativos/inativos, edição com telefone e atalho para WhatsApp.
- **Lançamentos:** categorias já usadas viram chips de um toque.
- **Visual:** Inter self-hosted, avatares, ícones por contexto, estados vazios com ação, animações curtas que respeitam `prefers-reduced-motion`.

## Decidido em 22/12

- **Fechamento da semana:** o gestor fecha a folha depois que a semana termina (quarta) e sem nada pendente. A partir daí turnos e vales da semana ficam só leitura (422 na API, botões somem no front). Só o dono reabre. Tabela `fechamento_semana` (migração V3), endpoints `POST` e `DELETE /api/folhas/semanal/fechamento?data=`.
- **Vales só do gestor:** lançar, aprovar, rejeitar, editar e excluir vale é do gestor. O dono consulta. Como o dono herda `ROLE_GESTOR`, os endpoints usam `hasRole('GESTOR') and !hasRole('DONO')` e o service confere de novo.

## Pendências

- **Rate limit com várias instâncias:** o limitador é em memória (ok para uma instância na Oracle). Com mais de uma, mover para Redis ou para o Caddy.

**Testes do front:** 17 (máscaras, formatação e seletor de turnos), além de typecheck e build.
