package br.com.harogestao.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Sobe a aplicação inteira (H2 + Flyway + segurança JWT) e percorre o fluxo real:
 * super admin cria empresa, dono cria gestor, gestor cria motoboy, motoboy registra o dia,
 * gestor aprova, folha e dashboard refletem os valores, e outra empresa não enxerga nada.
 */
@SpringBootTest
@AutoConfigureMockMvc
class FluxoCompletoIT {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;

    @Test
    void fluxoDoMotoboyAteODashboardDoDono() throws Exception {
        String sufixo = UUID.randomUUID().toString().substring(0, 8);
        String admin = login("admin@teste.com", "admin123");

        criarEmpresa(admin, "Haro " + sufixo, "dono-" + sufixo + "@haro.com");
        String dono = login("dono-" + sufixo + "@haro.com", "senha123");

        criarUsuario(dono, "Gestor", "gestor-" + sufixo + "@haro.com", "GESTOR");
        String gestor = login("gestor-" + sufixo + "@haro.com", "senha123");

        long motoboyId = criarUsuario(gestor, "João", "joao-" + sufixo + "@haro.com", "MOTOBOY");
        String motoboy = login("joao-" + sufixo + "@haro.com", "senha123");

        // Motoboy registra o dia: manhã + intermédio + noite e 20 entregas = 60 + 40 + 70 + 20.
        JsonNode jornada = body(perform(post("/api/jornadas"), motoboy,
                Map.of("turnos", new String[]{"MANHA", "TARDE", "NOITE"}, "quantidadeEntregas", 20))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location")));
        assertThat(jornada.get("status").asText()).isEqualTo("PENDENTE");
        assertThat(jornada.get("valorTotal").decimalValue()).isEqualByComparingTo("190");

        // Motoboy não pode aprovar o próprio registro nem ver a folha.
        perform(patch("/api/jornadas/" + jornada.get("id").asLong() + "/status"), motoboy, Map.of("status", "APROVADO"))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/folhas/semanal").header("Authorization", "Bearer " + motoboy))
                .andExpect(status().isForbidden());

        // Gestor aprova; a folha passa a mostrar o total.
        perform(patch("/api/jornadas/" + jornada.get("id").asLong() + "/status"), gestor, Map.of("status", "APROVADO"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APROVADO"));

        JsonNode folha = body(mvc.perform(get("/api/folhas/semanal").header("Authorization", "Bearer " + gestor))
                .andExpect(status().isOk()));
        assertThat(folha.get("totalGeral").decimalValue()).isEqualByComparingTo("190");
        assertThat(folha.get("motoboys").get(0).get("motoboyId").asLong()).isEqualTo(motoboyId);

        // Vale pedido pelo motoboy fica pendente.
        perform(post("/api/vales"), motoboy, Map.of("valor", 30, "observacao", "gasolina"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDENTE"));

        // Painel do motoboy mostra o ganho da semana.
        mvc.perform(get("/api/motoboy/painel").header("Authorization", "Bearer " + motoboy))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.entregasSemana").value(20));

        // Dashboard do dono: custo de motoboys entra sozinho como despesa.
        String hoje = folha.get("inicio").asText();
        String fim = folha.get("fim").asText();
        perform(post("/api/financeiro/lancamentos"), dono,
                Map.of("tipo", "RECEITA", "categoria", "Vendas", "valor", 1000, "data", hoje))
                .andExpect(status().isCreated());
        JsonNode dash = body(mvc.perform(get("/api/financeiro/dashboard").param("inicio", hoje).param("fim", fim)
                .header("Authorization", "Bearer " + dono)).andExpect(status().isOk()));
        assertThat(dash.get("custoMotoboys").decimalValue()).isEqualByComparingTo("190");
        assertThat(dash.get("saldo").decimalValue()).isEqualByComparingTo("810");

        // Dono herda o acesso do gestor (folha) e exporta em PDF e Excel.
        mvc.perform(get("/api/folhas/semanal/exportacao").param("formato", "PDF")
                        .header("Authorization", "Bearer " + dono))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF));
        mvc.perform(get("/api/financeiro/exportacao").param("inicio", hoje).param("fim", fim).param("formato", "XLSX")
                        .header("Authorization", "Bearer " + dono))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.containsString(".xlsx")));

        // Gestor não acessa o financeiro do dono.
        mvc.perform(get("/api/financeiro/dashboard").param("inicio", hoje).param("fim", fim)
                        .header("Authorization", "Bearer " + gestor))
                .andExpect(status().isForbidden());

        // Outra empresa não enxerga nem altera dados desta (isolamento multi-tenant).
        criarEmpresa(admin, "Outra " + sufixo, "outro-" + sufixo + "@x.com");
        String outroDono = login("outro-" + sufixo + "@x.com", "senha123");
        perform(patch("/api/jornadas/" + jornada.get("id").asLong() + "/status"), outroDono, Map.of("status", "REJEITADO"))
                .andExpect(status().isNotFound());
        JsonNode folhaOutra = body(mvc.perform(get("/api/folhas/semanal").header("Authorization", "Bearer " + outroDono))
                .andExpect(status().isOk()));
        assertThat(folhaOutra.get("motoboys")).isEmpty();
    }

    @Test
    void estoqueComContagemDiariaESemanal() throws Exception {
        String sufixo = UUID.randomUUID().toString().substring(0, 8);
        String admin = login("admin@teste.com", "admin123");
        criarEmpresa(admin, "Estoque " + sufixo, "dono-e-" + sufixo + "@haro.com");
        String dono = login("dono-e-" + sufixo + "@haro.com", "senha123");
        criarUsuario(dono, "Gestora", "gestora-" + sufixo + "@haro.com", "GESTOR");
        String gestor = login("gestora-" + sufixo + "@haro.com", "senha123");

        long salmao = body(perform(post("/api/estoque/itens"), gestor, Map.of("nome", "Salmão", "unidade", "kg",
                "estoqueMinimo", 5, "custoUnitario", 60, "contagemDiaria", true))
                .andExpect(status().isCreated())).get("id").asLong();
        long detergente = body(perform(post("/api/estoque/itens"), gestor, Map.of("nome", "Detergente", "unidade", "un",
                "estoqueMinimo", 4, "contagemDiaria", false))
                .andExpect(status().isCreated())).get("id").asLong();

        // Semanal: todos os itens.
        perform(post("/api/estoque/contagens"), gestor, Map.of("tipo", "SEMANAL",
                "itens", new Object[]{Map.of("itemId", salmao, "quantidade", 3), Map.of("itemId", detergente, "quantidade", 2)}))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.responsavel").value("Gestora"))
                .andExpect(jsonPath("$.itensAbaixoDoMinimo").value(2));

        // Diária: só salmão; reposição levou para 11 kg.
        perform(post("/api/estoque/contagens"), gestor, Map.of("tipo", "DIARIA",
                "itens", new Object[]{Map.of("itemId", salmao, "quantidade", 11)}))
                .andExpect(status().isCreated());
        perform(post("/api/estoque/contagens"), gestor, Map.of("tipo", "DIARIA",
                "itens", new Object[]{Map.of("itemId", detergente, "quantidade", 1)}))
                .andExpect(status().isUnprocessableEntity());

        // Quantidade atual é a mais recente; a última semanal continua como foi feita.
        mvc.perform(get("/api/estoque/itens").header("Authorization", "Bearer " + gestor))
                .andExpect(jsonPath("$[?(@.nome=='Salmão')].quantidadeAtual").value(11.0));
        mvc.perform(get("/api/estoque/contagens/ultima").param("tipo", "SEMANAL").header("Authorization", "Bearer " + gestor))
                .andExpect(jsonPath("$.itens[?(@.nome=='Salmão')].quantidade").value(3.0));

        // Lista de compras só com o detergente (salmão já está acima do mínimo).
        mvc.perform(get("/api/estoque/lista-compras").header("Authorization", "Bearer " + gestor))
                .andExpect(jsonPath("$.itens.length()").value(1))
                .andExpect(jsonPath("$.itens[0].nome").value("Detergente"));
    }

    @Test
    void loginInvalidoRetorna401SemRevelarDetalhes() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"admin@teste.com\",\"senha\":\"errada\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("E-mail ou senha inválidos"));
        mvc.perform(get("/api/usuarios/me")).andExpect(status().isUnauthorized());
    }

    @Test
    void sessaoCaiAoDesativarUsuarioOuTrocarSenha() throws Exception {
        String sufixo = UUID.randomUUID().toString().substring(0, 8);
        String admin = login("admin@teste.com", "admin123");
        criarEmpresa(admin, "Sessao " + sufixo, "dono-s-" + sufixo + "@haro.com");
        String dono = login("dono-s-" + sufixo + "@haro.com", "senha123");
        long motoboyId = criarUsuario(dono, "Pedro", "pedro-" + sufixo + "@haro.com", "MOTOBOY");
        String motoboy = login("pedro-" + sufixo + "@haro.com", "senha123");

        // Trocar a própria senha exige a atual e devolve um token novo; o antigo deixa de valer.
        perform(patch("/api/usuarios/me/senha"), motoboy, Map.of("senhaAtual", "errada", "novaSenha", "nova1234"))
                .andExpect(status().isUnprocessableEntity());
        String novo = body(perform(patch("/api/usuarios/me/senha"), motoboy,
                Map.of("senhaAtual", "senha123", "novaSenha", "nova1234"))
                .andExpect(status().isOk())).get("token").asText();
        mvc.perform(get("/api/usuarios/me").header("Authorization", "Bearer " + motoboy))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/usuarios/me").header("Authorization", "Bearer " + novo))
                .andExpect(status().isOk());

        // Dono desativa o motoboy: o token em uso para de funcionar na hora.
        perform(put("/api/usuarios/" + motoboyId), dono, Map.of("nome", "Pedro", "ativo", false))
                .andExpect(status().isOk());
        mvc.perform(get("/api/usuarios/me").header("Authorization", "Bearer " + novo))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void entregasDeJornadaRejeitadaNaoEntramNoTotal() throws Exception {
        String sufixo = UUID.randomUUID().toString().substring(0, 8);
        String admin = login("admin@teste.com", "admin123");
        criarEmpresa(admin, "Rejeitada " + sufixo, "dono-r-" + sufixo + "@haro.com");
        String dono = login("dono-r-" + sufixo + "@haro.com", "senha123");
        criarUsuario(dono, "Ana", "ana-" + sufixo + "@haro.com", "MOTOBOY");
        String motoboy = login("ana-" + sufixo + "@haro.com", "senha123");

        long jornada = body(perform(post("/api/jornadas"), motoboy, Map.of("turnos", new String[]{"NOITE"},
                "quantidadeEntregas", 12)).andExpect(status().isCreated())).get("id").asLong();
        mvc.perform(get("/api/motoboy/painel").header("Authorization", "Bearer " + motoboy))
                .andExpect(jsonPath("$.entregasTotalAteHoje").value(12));
        perform(patch("/api/jornadas/" + jornada + "/status"), dono, Map.of("status", "REJEITADO"))
                .andExpect(status().isOk());
        mvc.perform(get("/api/motoboy/painel").header("Authorization", "Bearer " + motoboy))
                .andExpect(jsonPath("$.entregasTotalAteHoje").value(0));
    }

    @Test
    void errosDeRequisicaoVoltamNoFormatoPadrao() throws Exception {
        String admin = login("admin@teste.com", "admin123");
        String sufixo = UUID.randomUUID().toString().substring(0, 8);
        criarEmpresa(admin, "Erros " + sufixo, "dono-x-" + sufixo + "@haro.com");
        String dono = login("dono-x-" + sufixo + "@haro.com", "senha123");

        mvc.perform(get("/api/financeiro/dashboard").header("Authorization", "Bearer " + dono))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Parâmetro obrigatório ausente: inicio"));
        mvc.perform(get("/api/financeiro/lancamentos").param("inicio", "2027-01-01").param("fim", "2027-01-31")
                        .param("sort", "naoExiste").header("Authorization", "Bearer " + dono))
                .andExpect(status().isBadRequest());
        mvc.perform(delete("/api/usuarios/me").header("Authorization", "Bearer " + dono))
                .andExpect(status().isMethodNotAllowed());
    }

    @Test
    void muitasSenhasErradasBloqueiamOLoginCom429() throws Exception {
        String email = "ninguem-" + UUID.randomUUID().toString().substring(0, 8) + "@haro.com";
        for (int i = 0; i < 5; i++) {
            mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                            .content(json.writeValueAsString(Map.of("email", email, "senha", "x"))))
                    .andExpect(status().isUnauthorized());
        }
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("email", email, "senha", "x"))))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists("Retry-After"));
    }

    @Test
    void gestorFechaSemanaEDonoReabre() throws Exception {
        String sufixo = UUID.randomUUID().toString().substring(0, 8);
        String admin = login("admin@teste.com", "admin123");
        criarEmpresa(admin, "Fecha " + sufixo, "dono-f-" + sufixo + "@haro.com");
        String dono = login("dono-f-" + sufixo + "@haro.com", "senha123");
        criarUsuario(dono, "Gestor", "gestor-f-" + sufixo + "@haro.com", "GESTOR");
        String gestor = login("gestor-f-" + sufixo + "@haro.com", "senha123");
        long motoboyId = criarUsuario(gestor, "Leo", "leo-f-" + sufixo + "@haro.com", "MOTOBOY");

        String semanaPassada = java.time.LocalDate.now(java.time.ZoneId.of("America/Sao_Paulo")).minusDays(7).toString();
        long valeId = body(perform(post("/api/vales"), gestor,
                Map.of("motoboyId", motoboyId, "data", semanaPassada, "valor", 20))
                .andExpect(status().isCreated())).get("id").asLong();

        // Vales são só do gestor: o dono consulta, mas não lança nem altera.
        perform(post("/api/vales"), dono, Map.of("motoboyId", motoboyId, "valor", 10)).andExpect(status().isForbidden());
        mvc.perform(delete("/api/vales/" + valeId).header("Authorization", "Bearer " + dono))
                .andExpect(status().isForbidden());

        // Semana em andamento não fecha; a passada fecha e trava as alterações.
        mvc.perform(post("/api/folhas/semanal/fechamento").param("data", java.time.LocalDate.now().toString())
                .header("Authorization", "Bearer " + gestor)).andExpect(status().isUnprocessableEntity());
        mvc.perform(post("/api/folhas/semanal/fechamento").param("data", semanaPassada)
                .header("Authorization", "Bearer " + gestor)).andExpect(status().isNoContent());
        mvc.perform(get("/api/folhas/semanal").param("data", semanaPassada).header("Authorization", "Bearer " + gestor))
                .andExpect(jsonPath("$.fechamento.fechadaPor").value("Gestor"));
        mvc.perform(delete("/api/vales/" + valeId).header("Authorization", "Bearer " + gestor))
                .andExpect(status().isUnprocessableEntity());

        // Só o dono reabre.
        mvc.perform(delete("/api/folhas/semanal/fechamento").param("data", semanaPassada)
                .header("Authorization", "Bearer " + gestor)).andExpect(status().isForbidden());
        mvc.perform(delete("/api/folhas/semanal/fechamento").param("data", semanaPassada)
                .header("Authorization", "Bearer " + dono)).andExpect(status().isNoContent());
        mvc.perform(delete("/api/vales/" + valeId).header("Authorization", "Bearer " + gestor))
                .andExpect(status().isNoContent());
    }

    @Test
    void faturamentoDoGerenteEntraNoDashboardComTaxaDoIfood() throws Exception {
        String sufixo = UUID.randomUUID().toString().substring(0, 8);
        String admin = login("admin@teste.com", "admin123");
        criarEmpresa(admin, "Fat " + sufixo, "dono-fat-" + sufixo + "@haro.com");
        String dono = login("dono-fat-" + sufixo + "@haro.com", "senha123");
        criarUsuario(dono, "Gerente", "ger-fat-" + sufixo + "@haro.com", "GESTOR");
        String gestor = login("ger-fat-" + sufixo + "@haro.com", "senha123");
        long motoId = criarUsuario(gestor, "Moto", "moto-fat-" + sufixo + "@haro.com", "MOTOBOY");
        String motoboy = login("moto-fat-" + sufixo + "@haro.com", "senha123");

        java.time.LocalDate hoje = java.time.LocalDate.now(java.time.ZoneId.of("America/Sao_Paulo"));
        String ontem = hoje.minusDays(1).toString();
        String velho = hoje.minusDays(3).toString();

        perform(post("/api/faturamento"), motoboy, Map.of("canais", Map.of("IFOOD", Map.of("valor", 1)))).andExpect(status().isForbidden());

        perform(post("/api/faturamento"), gestor, Map.of("data", ontem, "canais", Map.of(
                "IFOOD", Map.of("valor", 900, "pedidos", 20), "FOOD_99", Map.of("valor", 100), "TELEFONE", Map.of("valor", 500)),
                "diferencaCaixa", -1.5, "entregadores", java.util.List.of(Map.of("motoboyId", motoId, "entregas", 12))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.diferencaCaixa").value(-1.5))
                // O motoboy não lançou turno ontem: as 12 entregas do cupom aparecem como divergência.
                .andExpect(jsonPath("$.divergencias").value(1))
                .andExpect(jsonPath("$.conferencia[0].entregasLancadas").doesNotExist())
                .andExpect(jsonPath("$.total").value(1500))
                .andExpect(jsonPath("$.pedidos").value(20));
        perform(post("/api/faturamento"), gestor, Map.of("data", ontem, "canais", Map.of("IFOOD", Map.of("valor", 1))))
                .andExpect(status().isConflict());
        // Fora do prazo do gerente; o dono pode.
        perform(post("/api/faturamento"), gestor, Map.of("data", velho, "canais", Map.of("TELEFONE", Map.of("valor", 100))))
                .andExpect(status().isUnprocessableEntity());
        perform(post("/api/faturamento"), dono, Map.of("data", velho, "canais", Map.of("TELEFONE", Map.of("valor", 100))))
                .andExpect(status().isCreated());

        // iFood pagou 792 pelos 900 brutos de ontem (108 de taxa) e o 99 Food, 88 pelos 100 (12).
        perform(post("/api/faturamento/repasses"), gestor, Map.of("plataforma", "IFOOD", "inicio", ontem, "fim", ontem, "valorRecebido", 792))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.taxa").value(108.0));
        perform(post("/api/faturamento/repasses"), gestor, Map.of("plataforma", "FOOD_99", "inicio", ontem, "fim", ontem, "valorRecebido", 88))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.taxa").value(12.0));

        mvc.perform(get("/api/financeiro/dashboard").param("inicio", velho).param("fim", hoje.toString())
                        .header("Authorization", "Bearer " + dono))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.faturamento").value(1600.0))
                .andExpect(jsonPath("$.receitas").value(1600.0))
                .andExpect(jsonPath("$.taxasPlataformas").value(120.0))
                .andExpect(jsonPath("$.despesasTotais").value(120.0))
                .andExpect(jsonPath("$.diasSemFaturamento.length()").value(1));

        mvc.perform(get("/api/financeiro/resumo-gestor").header("Authorization", "Bearer " + gestor))
                .andExpect(jsonPath("$.faturamentoOntemLancado").value(true));
    }

    // ---------- helpers ----------

    private String login(String email, String senha) throws Exception {
        return body(mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("email", email, "senha", senha))))
                .andExpect(status().isOk())).get("token").asText();
    }

    private void criarEmpresa(String admin, String nome, String donoEmail) throws Exception {
        perform(post("/api/admin/empresas"), admin,
                Map.of("nome", nome, "donoNome", "Dono", "donoEmail", donoEmail, "donoSenha", "senha123"))
                .andExpect(status().isCreated());
    }

    private long criarUsuario(String token, String nome, String email, String papel) throws Exception {
        return body(perform(post("/api/usuarios"), token,
                Map.of("nome", nome, "email", email, "senha", "senha123", "papel", papel))
                .andExpect(status().isCreated())).get("id").asLong();
    }

    private ResultActions perform(MockHttpServletRequestBuilder req, String token, Object body) throws Exception {
        return mvc.perform(req.header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(body)));
    }

    private JsonNode body(ResultActions result) throws Exception {
        return json.readTree(result.andReturn().getResponse().getContentAsByteArray());
    }
}
