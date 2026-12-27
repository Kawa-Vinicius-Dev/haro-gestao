package br.com.harogestao.service;

import br.com.harogestao.domain.CanalVenda;
import br.com.harogestao.domain.FaturamentoDia;
import br.com.harogestao.domain.Papel;
import br.com.harogestao.domain.RepassePlataforma;
import br.com.harogestao.domain.VendaCanal;
import br.com.harogestao.dto.faturamento.VendaCanalDto;
import br.com.harogestao.dto.faturamento.EntregasCupomDto;
import br.com.harogestao.domain.StatusAprovacao;
import br.com.harogestao.domain.TipoTurno;
import br.com.harogestao.domain.Usuario;
import br.com.harogestao.dto.faturamento.FaturamentoRequest;
import br.com.harogestao.dto.faturamento.RepasseRequest;
import br.com.harogestao.dto.faturamento.RepasseResponse;
import br.com.harogestao.exception.BusinessRuleException;
import br.com.harogestao.exception.ConflictException;
import br.com.harogestao.repository.EmpresaRepository;
import br.com.harogestao.repository.FaturamentoDiaRepository;
import br.com.harogestao.repository.JornadaRepository;
import br.com.harogestao.repository.RepassePlataformaRepository;
import br.com.harogestao.repository.UsuarioRepository;
import br.com.harogestao.security.UsuarioAutenticadoProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static br.com.harogestao.service.Fixtures.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class FaturamentoServiceTest {

    @Mock FaturamentoDiaRepository faturamentoRepository;
    @Mock RepassePlataformaRepository repasseRepository;
    @Mock JornadaRepository jornadaRepository;
    @Mock EmpresaRepository empresaRepository;
    @Mock UsuarioRepository usuarioRepository;
    @Mock UsuarioAutenticadoProvider autenticado;

    FaturamentoService service;
    final Usuario gestor = usuario(20L, "Gestor", Papel.GESTOR);
    final Usuario dono = usuario(30L, "Dono", Papel.DONO);

    @BeforeEach
    void setUp() {
        service = new FaturamentoService(faturamentoRepository, repasseRepository, jornadaRepository, empresaRepository,
                usuarioRepository, autenticado, CLOCK);
        when(usuarioRepository.getReferenceById(anyLong())).thenAnswer(inv ->
                inv.getArgument(0).equals(gestor.getId()) ? gestor : dono);
        when(faturamentoRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(repasseRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    private static FaturamentoRequest req(LocalDate data, String ifood, String outros) {
        return new FaturamentoRequest(data, Map.of(CanalVenda.IFOOD, new VendaCanalDto(new BigDecimal(ifood), 10),
                CanalVenda.TELEFONE, new VendaCanalDto(new BigDecimal(outros), null)), null, null, null);
    }

    private FaturamentoDia dia(LocalDate data, String ifood, String outros) {
        FaturamentoDia f = new FaturamentoDia();
        f.setId(data.toEpochDay());
        f.setEmpresa(empresa());
        f.setData(data);
        f.getCanais().put(CanalVenda.IFOOD, new VendaCanal(new BigDecimal(ifood), null));
        f.getCanais().put(CanalVenda.TELEFONE, new VendaCanal(new BigDecimal(outros), null));
        f.setLancadoPor(gestor);
        f.setLancadoEm(data.atTime(23, 0));
        return f;
    }

    @Test
    void gerenteLancaHojeComTotalPorCanal() {
        when(autenticado.atual()).thenReturn(logado(gestor));

        var r = service.lancar(req(null, "1200.50", "800"));

        assertThat(r.data()).isEqualTo(HOJE);
        assertThat(r.total()).isEqualByComparingTo("2000.50");
        assertThat(r.lancadoPor()).isEqualTo("Gestor");
        assertThat(r.pedidos()).isEqualTo(10);
    }

    @Test
    void gerenteCorrigeOntemMasNaoAnteontem() {
        when(autenticado.atual()).thenReturn(logado(gestor));

        service.lancar(req(HOJE.minusDays(1), "10", "10"));
        assertThatThrownBy(() -> service.lancar(req(HOJE.minusDays(2), "10", "10")))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("Peça ao dono");
    }

    @Test
    void donoCorrigeQualquerDiaERegistraQuemAlterou() {
        FaturamentoDia antigo = dia(HOJE.minusDays(10), "100", "100");
        when(autenticado.atual()).thenReturn(logado(dono));
        when(faturamentoRepository.buscar(antigo.getId(), EMPRESA_ID)).thenReturn(Optional.of(antigo));

        var r = service.atualizar(antigo.getId(), req(null, "150", "100"));

        assertThat(r.total()).isEqualByComparingTo("250");
        assertThat(r.atualizadoPor()).isEqualTo("Dono");
        assertThat(antigo.getAtualizadoEm()).isNotNull();
    }

    @Test
    void naoLancaDiaFuturoNemDuasVezesNoMesmoDia() {
        when(autenticado.atual()).thenReturn(logado(dono));
        assertThatThrownBy(() -> service.lancar(req(HOJE.plusDays(1), "1", "1"))).isInstanceOf(BusinessRuleException.class);

        when(faturamentoRepository.existsByEmpresaIdAndData(EMPRESA_ID, HOJE)).thenReturn(true);
        assertThatThrownBy(() -> service.lancar(req(HOJE, "1", "1"))).isInstanceOf(ConflictException.class);
    }

    @Test
    void listaAvisaDiasSemLancamentoAteOntem() {
        when(autenticado.atual()).thenReturn(logado(gestor));
        LocalDate inicio = HOJE.minusDays(4);
        when(faturamentoRepository.buscarPorPeriodo(EMPRESA_ID, inicio, HOJE)).thenReturn(List.of(
                dia(HOJE.minusDays(1), "100", "50"), dia(HOJE.minusDays(4), "200", "0")));
        when(faturamentoRepository.primeiroDia(EMPRESA_ID)).thenReturn(Optional.of(HOJE.minusDays(30)));

        var r = service.listar(inicio, HOJE);

        assertThat(r.total()).isEqualByComparingTo("350");
        assertThat(r.totalPorCanal().get(CanalVenda.IFOOD)).isEqualByComparingTo("300");
        // Hoje ainda não conta como falta.
        assertThat(r.diasSemLancamento()).containsExactly(HOJE.minusDays(3), HOJE.minusDays(2));
        assertThat(r.dias().getFirst().editavel()).isTrue();
        assertThat(r.dias().get(1).editavel()).isFalse();
    }

    @Test
    void taxaDoIfoodEBrutoDoPeriodoMenosRepasse() {
        when(autenticado.atual()).thenReturn(logado(gestor));
        LocalDate inicio = HOJE.minusDays(7);
        LocalDate fim = HOJE.minusDays(1);
        when(faturamentoRepository.buscarPorPeriodo(EMPRESA_ID, inicio, fim)).thenReturn(List.of(
                dia(inicio, "500", "300"), dia(inicio.plusDays(1), "500", "0")));
        when(repasseRepository.buscarSobrepostos(EMPRESA_ID, inicio, fim)).thenReturn(List.of());

        RepasseResponse r = service.lancarRepasse(new RepasseRequest(CanalVenda.IFOOD, inicio, fim, new BigDecimal("880.00"), null, null));

        assertThat(r.bruto()).isEqualByComparingTo("1000");
        assertThat(r.taxa()).isEqualByComparingTo("120");
        assertThat(r.percentualTaxa()).isEqualByComparingTo("12.0");
        assertThat(r.diasSemFaturamento()).isEqualTo(5);
    }

    @Test
    void repasseNaoSobrepoeOutroPeriodo() {
        when(autenticado.atual()).thenReturn(logado(gestor));
        RepassePlataforma existente = new RepassePlataforma();
        existente.setId(1L);
        existente.setPlataforma(CanalVenda.IFOOD);
        existente.setInicio(HOJE.minusDays(10));
        existente.setFim(HOJE.minusDays(4));
        when(repasseRepository.buscarSobrepostos(eq(EMPRESA_ID), any(), any())).thenReturn(List.of(existente));

        assertThatThrownBy(() -> service.lancarRepasse(new RepasseRequest(CanalVenda.IFOOD, HOJE.minusDays(5), HOJE.minusDays(1),
                BigDecimal.TEN, null, null))).isInstanceOf(ConflictException.class);
    }

    @Test
    void resumoSeparaTaxasEIfoodAReceber() {
        LocalDate inicio = HOJE.minusDays(6);
        RepassePlataforma repasse = new RepassePlataforma();
        repasse.setId(1L);
        repasse.setPlataforma(CanalVenda.IFOOD);
        repasse.setInicio(inicio);
        repasse.setFim(inicio.plusDays(2));
        repasse.setValorRecebido(new BigDecimal("270"));
        repasse.setLancadoEm(LocalDateTime.now(CLOCK));
        when(faturamentoRepository.buscarPorPeriodo(EMPRESA_ID, inicio, HOJE)).thenReturn(List.of(
                dia(inicio, "100", "50"), dia(inicio.plusDays(2), "200", "0"), dia(HOJE, "400", "100")));
        when(repasseRepository.buscarSobrepostos(EMPRESA_ID, inicio, HOJE)).thenReturn(List.of(repasse));

        FaturamentoService.Resumo r = service.resumo(EMPRESA_ID, inicio, HOJE);

        assertThat(r.total()).isEqualByComparingTo("850");
        assertThat(r.taxas()).isEqualByComparingTo("30");     // 300 bruto - 270 recebido
        assertThat(r.taxasPorDia()).containsKey(inicio.plusDays(2));
        assertThat(r.aReceber()).isEqualByComparingTo("400"); // hoje ainda sem repasse
    }

    @Test
    void repasseDeOutraPlataformaNoMesmoPeriodoNaoConflita() {
        when(autenticado.atual()).thenReturn(logado(gestor));
        RepassePlataforma ifood = new RepassePlataforma();
        ifood.setId(1L);
        ifood.setPlataforma(CanalVenda.IFOOD);
        ifood.setInicio(HOJE.minusDays(7));
        ifood.setFim(HOJE.minusDays(1));
        when(repasseRepository.buscarSobrepostos(eq(EMPRESA_ID), any(), any())).thenReturn(List.of(ifood));

        RepasseResponse r = service.lancarRepasse(new RepasseRequest(CanalVenda.FOOD_99, HOJE.minusDays(7), HOJE.minusDays(1),
                BigDecimal.TEN, null, null));

        assertThat(r.plataforma()).isEqualTo(CanalVenda.FOOD_99);
    }

    @Test
    void canalSemPlataformaNaoTemRepasse() {
        when(autenticado.atual()).thenReturn(logado(gestor));

        assertThatThrownBy(() -> service.lancarRepasse(new RepasseRequest(CanalVenda.TELEFONE, HOJE.minusDays(2), HOJE.minusDays(1),
                BigDecimal.TEN, null, null))).isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void conferenciaApontaMotoboyComEntregasDiferentesDoCupom() {
        Usuario joao = usuario(10L, "Joao", Papel.MOTOBOY);
        Usuario pedro = usuario(11L, "Pedro", Papel.MOTOBOY);
        when(autenticado.atual()).thenReturn(logado(gestor));
        when(usuarioRepository.findByIdAndEmpresaId(10L, EMPRESA_ID)).thenReturn(Optional.of(joao));
        when(usuarioRepository.findByIdAndEmpresaId(11L, EMPRESA_ID)).thenReturn(Optional.of(pedro));
        when(faturamentoRepository.buscar(any(), eq(EMPRESA_ID))).thenReturn(Optional.empty());
        when(jornadaRepository.buscarPorPeriodo(EMPRESA_ID, HOJE, HOJE)).thenReturn(List.of(
                jornada(1L, joao, HOJE, StatusAprovacao.APROVADO, 20, TipoTurno.NOITE),
                jornada(2L, pedro, HOJE, StatusAprovacao.PENDENTE, 19, TipoTurno.NOITE)));

        var r = service.lancar(new FaturamentoRequest(null, Map.of(CanalVenda.IFOOD, new VendaCanalDto(BigDecimal.TEN, null)),
                new BigDecimal("0.22"), List.of(new EntregasCupomDto(10L, 22), new EntregasCupomDto(11L, 19)), null));

        assertThat(r.diferencaCaixa()).isEqualByComparingTo("0.22");
        assertThat(r.divergencias()).isEqualTo(1);
        assertThat(r.conferencia()).extracting(c -> c.nome() + ":" + c.diferenca()).containsExactly("Joao:2", "Pedro:0");
    }

    @Test
    void naoAceitaMotoboyRepetidoNemQuemNaoEMotoboy() {
        when(autenticado.atual()).thenReturn(logado(gestor));
        when(usuarioRepository.findByIdAndEmpresaId(20L, EMPRESA_ID)).thenReturn(Optional.of(gestor));

        assertThatThrownBy(() -> service.lancar(new FaturamentoRequest(null, Map.of(CanalVenda.IFOOD, new VendaCanalDto(BigDecimal.TEN, null)),
                null, List.of(new EntregasCupomDto(20L, 5)), null))).isInstanceOf(BusinessRuleException.class);
    }
}
