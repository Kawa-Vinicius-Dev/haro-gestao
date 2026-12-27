package br.com.harogestao.controller;

import br.com.harogestao.config.CorsProperties;
import br.com.harogestao.config.JwtProperties;
import br.com.harogestao.config.SecurityConfig;
import br.com.harogestao.domain.StatusAprovacao;
import br.com.harogestao.domain.TipoTurno;
import br.com.harogestao.dto.jornada.JornadaResponse;
import br.com.harogestao.security.JsonAuthenticationEntryPoint;
import br.com.harogestao.security.SessaoTokenValidator;
import br.com.harogestao.service.JornadaService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(JornadaController.class)
@Import({SecurityConfig.class, JsonAuthenticationEntryPoint.class})
@EnableConfigurationProperties({JwtProperties.class, CorsProperties.class})
class JornadaControllerTest {

    @Autowired MockMvc mvc;
    @MockitoBean JornadaService jornadaService;
    @MockitoBean SessaoTokenValidator sessaoTokenValidator;

    private static final JornadaResponse RESPOSTA = new JornadaResponse(1L, 10L, "João", LocalDate.of(2027, 1, 7),
            List.of(new JornadaResponse.TurnoValor(TipoTurno.MANHA, new BigDecimal("60.00"))), 5,
            new BigDecimal("1.00"), new BigDecimal("60.00"), new BigDecimal("5.00"), new BigDecimal("65.00"),
            StatusAprovacao.PENDENTE, null);

    @Test
    void registraJornadaERetorna201ComLocation() throws Exception {
        when(jornadaService.registrar(any())).thenReturn(RESPOSTA);

        mvc.perform(post("/api/jornadas").with(jwt().authorities(() -> "ROLE_MOTOBOY"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"turnos\":[\"MANHA\"],\"quantidadeEntregas\":5}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/api/jornadas/1"))
                .andExpect(jsonPath("$.valorTotal").value(65.00))
                .andExpect(jsonPath("$.turnos[0].tipo").value("MANHA"));
    }

    @Test
    void semTurnoRetorna400ComErrosDeCampo() throws Exception {
        mvc.perform(post("/api/jornadas").with(jwt().authorities(() -> "ROLE_MOTOBOY"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"turnos\":[],\"quantidadeEntregas\":-1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.length()").value(2));
        verifyNoInteractions(jornadaService);
    }

    @Test
    void motoboyNaoAprova() throws Exception {
        mvc.perform(patch("/api/jornadas/1/status").with(jwt().authorities(() -> "ROLE_MOTOBOY"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"APROVADO\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void decisaoNaoAceitaPendente() throws Exception {
        mvc.perform(patch("/api/jornadas/1/status").with(jwt().authorities(() -> "ROLE_GESTOR"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"PENDENTE\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void semTokenRetorna401() throws Exception {
        mvc.perform(post("/api/jornadas").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }
}
