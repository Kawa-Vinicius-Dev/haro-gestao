package br.com.harogestao.service;

import br.com.harogestao.domain.*;
import br.com.harogestao.dto.jornada.AtualizarJornadaRequest;
import br.com.harogestao.dto.jornada.JornadaResponse;
import br.com.harogestao.dto.jornada.PainelMotoboyResponse;
import br.com.harogestao.dto.jornada.RegistrarJornadaRequest;
import br.com.harogestao.exception.BusinessRuleException;
import br.com.harogestao.exception.ConflictException;
import br.com.harogestao.exception.ResourceNotFoundException;
import br.com.harogestao.repository.EmpresaRepository;
import br.com.harogestao.repository.JornadaRepository;
import br.com.harogestao.repository.UsuarioRepository;
import br.com.harogestao.security.UsuarioAutenticadoProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static br.com.harogestao.service.Fixtures.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class JornadaServiceTest {

    @Mock JornadaRepository jornadaRepository;
    @Mock UsuarioRepository usuarioRepository;
    @Mock EmpresaRepository empresaRepository;
    @Mock UsuarioService usuarioService;
    @Mock ConfiguracaoPagamentoService configuracaoService;
    @Mock FechamentoSemanaService fechamentoService;
    @Mock UsuarioAutenticadoProvider autenticado;

    JornadaService service;

    final Usuario motoboy = usuario(10L, "Joao", Papel.MOTOBOY);
    final Usuario outroMotoboy = usuario(11L, "Pedro", Papel.MOTOBOY);
    final Usuario gestor = usuario(20L, "Gestor", Papel.GESTOR);

    @BeforeEach
    void setUp() {
        service = new JornadaService(jornadaRepository, usuarioRepository, empresaRepository, usuarioService,
                configuracaoService, fechamentoService, autenticado, CLOCK);
    }

    @Test
    void motoboyRegistraHojeComoPendenteEComValoresDaConfiguracao() {
        when(autenticado.atual()).thenReturn(logado(motoboy));
        when(usuarioService.buscarMotoboy(EMPRESA_ID, motoboy.getId())).thenReturn(motoboy);
        when(configuracaoService.buscar(EMPRESA_ID)).thenReturn(configuracao());
        when(jornadaRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        // Mesmo que mande outro dia e outro motoboy, o motoboy só registra o próprio dia de hoje.
        JornadaResponse r = service.registrar(new RegistrarJornadaRequest(99L, HOJE.minusDays(3),
                Set.of(TipoTurno.MANHA, TipoTurno.TARDE, TipoTurno.NOITE), 25, null));

        assertThat(r.data()).isEqualTo(HOJE);
        assertThat(r.motoboyId()).isEqualTo(motoboy.getId());
        assertThat(r.status()).isEqualTo(StatusAprovacao.PENDENTE);
        assertThat(r.valorTurnos()).isEqualByComparingTo("175.00");
        assertThat(r.valorEntregas()).isEqualByComparingTo("25.00");
        assertThat(r.valorTotal()).isEqualByComparingTo("200.00");
    }

    @Test
    void gestorLancaPeloMotoboyEJaEntraAprovado() {
        when(autenticado.atual()).thenReturn(logado(gestor));
        when(usuarioService.buscarMotoboy(EMPRESA_ID, motoboy.getId())).thenReturn(motoboy);
        when(configuracaoService.buscar(EMPRESA_ID)).thenReturn(configuracao());
        when(jornadaRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        JornadaResponse r = service.registrar(new RegistrarJornadaRequest(motoboy.getId(), HOJE.minusDays(2),
                Set.of(TipoTurno.NOITE), 10, "esqueceu de lançar"));

        assertThat(r.data()).isEqualTo(HOJE.minusDays(2));
        assertThat(r.status()).isEqualTo(StatusAprovacao.APROVADO);
        assertThat(r.valorTotal()).isEqualByComparingTo("80.00");
    }

    @Test
    void donoTambemLancaComoGestor() {
        Usuario dono = usuario(30L, "Dono", Papel.DONO);
        when(autenticado.atual()).thenReturn(logado(dono));
        when(usuarioService.buscarMotoboy(EMPRESA_ID, motoboy.getId())).thenReturn(motoboy);
        when(configuracaoService.buscar(EMPRESA_ID)).thenReturn(configuracao());
        when(jornadaRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        JornadaResponse r = service.registrar(new RegistrarJornadaRequest(motoboy.getId(), null,
                Set.of(TipoTurno.MANHA), 0, null));

        assertThat(r.status()).isEqualTo(StatusAprovacao.APROVADO);
    }

    @Test
    void gestorPrecisaInformarMotoboy() {
        when(autenticado.atual()).thenReturn(logado(gestor));

        assertThatThrownBy(() -> service.registrar(new RegistrarJornadaRequest(null, HOJE,
                Set.of(TipoTurno.MANHA), 0, null)))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void naoPermiteLancarDiaFuturo() {
        when(autenticado.atual()).thenReturn(logado(gestor));
        when(usuarioService.buscarMotoboy(EMPRESA_ID, motoboy.getId())).thenReturn(motoboy);

        assertThatThrownBy(() -> service.registrar(new RegistrarJornadaRequest(motoboy.getId(), HOJE.plusDays(1),
                Set.of(TipoTurno.MANHA), 0, null)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("futuros");
    }

    @Test
    void naoPermiteDoisRegistrosNoMesmoDia() {
        when(autenticado.atual()).thenReturn(logado(motoboy));
        when(usuarioService.buscarMotoboy(EMPRESA_ID, motoboy.getId())).thenReturn(motoboy);
        when(jornadaRepository.existsByMotoboyIdAndData(motoboy.getId(), HOJE)).thenReturn(true);

        assertThatThrownBy(() -> service.registrar(new RegistrarJornadaRequest(null, null,
                Set.of(TipoTurno.MANHA), 3, null)))
                .isInstanceOf(ConflictException.class);
        verify(jornadaRepository, never()).save(any());
    }

    @Test
    void edicaoMantemValorAntigoDosTurnosQueJaExistiam() {
        Jornada jornada = jornada(1L, motoboy, HOJE.minusDays(1), StatusAprovacao.APROVADO, 5, TipoTurno.MANHA);
        jornada.getTurnos().put(TipoTurno.MANHA, new BigDecimal("55.00")); // valor antes do reajuste
        when(autenticado.atual()).thenReturn(logado(gestor));
        when(jornadaRepository.findByIdAndEmpresaId(1L, EMPRESA_ID)).thenReturn(Optional.of(jornada));
        when(configuracaoService.buscar(EMPRESA_ID)).thenReturn(configuracao());

        JornadaResponse r = service.atualizar(1L, new AtualizarJornadaRequest(
                Set.of(TipoTurno.MANHA, TipoTurno.NOITE), 8, null));

        assertThat(r.valorTurnos()).isEqualByComparingTo("125.00"); // 55 (antigo) + 70 (atual)
        assertThat(r.quantidadeEntregas()).isEqualTo(8);
    }

    @Test
    void motoboyNaoEditaRegistroJaAprovado() {
        Jornada jornada = jornada(1L, motoboy, HOJE, StatusAprovacao.APROVADO, 5, TipoTurno.MANHA);
        when(autenticado.atual()).thenReturn(logado(motoboy));
        when(jornadaRepository.findByIdAndEmpresaId(1L, EMPRESA_ID)).thenReturn(Optional.of(jornada));

        assertThatThrownBy(() -> service.atualizar(1L, new AtualizarJornadaRequest(Set.of(TipoTurno.NOITE), 1, null)))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void motoboyNaoAcessaRegistroDeOutroMotoboy() {
        Jornada jornada = jornada(1L, outroMotoboy, HOJE, StatusAprovacao.PENDENTE, 5, TipoTurno.MANHA);
        when(autenticado.atual()).thenReturn(logado(motoboy));
        when(jornadaRepository.findByIdAndEmpresaId(1L, EMPRESA_ID)).thenReturn(Optional.of(jornada));

        assertThatThrownBy(() -> service.atualizar(1L, new AtualizarJornadaRequest(Set.of(TipoTurno.NOITE), 1, null)))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void registroDeOutraEmpresaNaoEEncontrado() {
        when(autenticado.atual()).thenReturn(logado(gestor));
        when(jornadaRepository.findByIdAndEmpresaId(eq(5L), eq(EMPRESA_ID))).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.aprovar(5L)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void gestorAprovaRegistroPendente() {
        Jornada jornada = jornada(1L, motoboy, HOJE, StatusAprovacao.PENDENTE, 5, TipoTurno.MANHA);
        when(autenticado.atual()).thenReturn(logado(gestor));
        when(jornadaRepository.findByIdAndEmpresaId(1L, EMPRESA_ID)).thenReturn(Optional.of(jornada));

        assertThat(service.aprovar(1L).status()).isEqualTo(StatusAprovacao.APROVADO);
        assertThat(jornada.getAprovadoEm()).isNotNull();
    }

    @Test
    void painelMostraSemanaDeQuintaAQuartaSemRejeitados() {
        when(autenticado.atual()).thenReturn(logado(motoboy));
        when(jornadaRepository.findByMotoboyIdAndDataBetweenOrderByDataAsc(motoboy.getId(), HOJE, HOJE.plusDays(6)))
                .thenReturn(List.of(
                        jornada(1L, motoboy, HOJE, StatusAprovacao.PENDENTE, 10, TipoTurno.MANHA),
                        jornada(2L, motoboy, HOJE, StatusAprovacao.REJEITADO, 99, TipoTurno.NOITE)));
        when(jornadaRepository.somarEntregasAte(motoboy.getId(), HOJE)).thenReturn(140L);

        PainelMotoboyResponse painel = service.painelDoMotoboy();

        assertThat(painel.inicioSemana()).isEqualTo(HOJE);
        assertThat(painel.dataPagamento()).isEqualTo(HOJE.plusDays(7));
        assertThat(painel.ganhoSemana()).isEqualByComparingTo("70.00");
        assertThat(painel.entregasSemana()).isEqualTo(10);
        assertThat(painel.entregasTotalAteHoje()).isEqualTo(140L);
        assertThat(painel.jornadaHoje().id()).isEqualTo(1L);
    }

    @Test
    void naoAlteraTurnoDeSemanaFechada() {
        Jornada jornada = jornada(5L, motoboy, HOJE.minusDays(2), StatusAprovacao.APROVADO, 10, TipoTurno.NOITE);
        when(autenticado.atual()).thenReturn(logado(gestor));
        when(jornadaRepository.findByIdAndEmpresaId(5L, EMPRESA_ID)).thenReturn(java.util.Optional.of(jornada));
        doThrow(new BusinessRuleException("A semana já foi fechada"))
                .when(fechamentoService).exigirAberta(EMPRESA_ID, HOJE.minusDays(2));

        assertThatThrownBy(() -> service.excluir(5L)).isInstanceOf(BusinessRuleException.class);
        verify(jornadaRepository, never()).delete(any());
    }
}
