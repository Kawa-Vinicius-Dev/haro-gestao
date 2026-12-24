package br.com.harogestao.service;

import br.com.harogestao.domain.*;
import br.com.harogestao.dto.folha.FolhaSemanalResponse;
import br.com.harogestao.repository.JornadaRepository;
import br.com.harogestao.repository.ValeRepository;
import br.com.harogestao.security.UsuarioAutenticadoProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static br.com.harogestao.service.Fixtures.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FolhaServiceTest {

    @Mock JornadaRepository jornadaRepository;
    @Mock ValeRepository valeRepository;
    @Mock UsuarioAutenticadoProvider autenticado;
    @Mock FechamentoSemanaService fechamentoService;

    @Test
    void somaTurnosEEntregasPorDiaEIgnoraRejeitados() {
        Usuario joao = usuario(10L, "Joao", Papel.MOTOBOY);
        Usuario gestor = usuario(20L, "Gestor", Papel.GESTOR);
        when(autenticado.atual()).thenReturn(logado(gestor));
        when(jornadaRepository.buscarPorPeriodo(EMPRESA_ID, HOJE, HOJE.plusDays(6))).thenReturn(List.of(
                jornada(1L, joao, HOJE, StatusAprovacao.APROVADO, 20, TipoTurno.MANHA, TipoTurno.TARDE, TipoTurno.NOITE),
                jornada(2L, joao, HOJE.plusDays(1), StatusAprovacao.PENDENTE, 5, TipoTurno.NOITE),
                jornada(3L, joao, HOJE.plusDays(2), StatusAprovacao.REJEITADO, 50, TipoTurno.MANHA)));

        Vale aprovado = vale(joao, "50.00", StatusAprovacao.APROVADO);
        Vale pendente = vale(joao, "30.00", StatusAprovacao.PENDENTE);
        Usuario ana = usuario(11L, "Ana", Papel.MOTOBOY);
        Vale soVale = vale(ana, "80.00", StatusAprovacao.APROVADO);
        when(valeRepository.buscarPorPeriodo(EMPRESA_ID, HOJE, HOJE.plusDays(6))).thenReturn(List.of(aprovado, pendente, soVale));

        FolhaService service = new FolhaService(jornadaRepository, valeRepository, fechamentoService, autenticado, CLOCK);
        FolhaSemanalResponse folha = service.gerar(HOJE.plusDays(3));

        assertThat(folha.inicio()).isEqualTo(HOJE);
        assertThat(folha.dataPagamento()).isEqualTo(HOJE.plusDays(7));
        // Ana só pegou vale: aparece na folha sem dias, e o vale entra no total de vales.
        assertThat(folha.motoboys()).extracting(FolhaSemanalResponse.FolhaMotoboy::nome).containsExactly("Ana", "Joao");
        assertThat(folha.motoboys().getFirst().dias()).isEmpty();
        assertThat(folha.totalVales()).isEqualByComparingTo("130.00");
        FolhaSemanalResponse.FolhaMotoboy linha = folha.motoboys().get(1);
        assertThat(linha.dias()).hasSize(2);
        assertThat(linha.dias().getFirst().total()).isEqualByComparingTo("195.00"); // 60+45+70+20
        assertThat(linha.totalEntregas()).isEqualTo(25);
        assertThat(linha.total()).isEqualByComparingTo("270.00"); // 195 + 70 + 5
        assertThat(linha.diasPendentes()).isEqualTo(1);
        assertThat(linha.totalVales()).isEqualByComparingTo("50.00"); // só aprovados, sem descontar
        assertThat(folha.totalGeral()).isEqualByComparingTo("270.00");
    }

    private static Vale vale(Usuario motoboy, String valor, StatusAprovacao status) {
        Vale v = new Vale();
        v.setMotoboy(motoboy);
        v.setData(HOJE);
        v.setValor(new BigDecimal(valor));
        v.setStatus(status);
        return v;
    }
}
