package br.com.harogestao.service;

import br.com.harogestao.domain.Papel;
import br.com.harogestao.domain.StatusAprovacao;
import br.com.harogestao.domain.Usuario;
import br.com.harogestao.dto.vale.ValeRequest;
import br.com.harogestao.dto.vale.ValeResponse;
import br.com.harogestao.exception.BusinessRuleException;
import br.com.harogestao.exception.ResourceNotFoundException;
import br.com.harogestao.repository.EmpresaRepository;
import br.com.harogestao.repository.UsuarioRepository;
import br.com.harogestao.repository.ValeRepository;
import br.com.harogestao.security.UsuarioAutenticadoProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static br.com.harogestao.service.Fixtures.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ValeServiceTest {

    @Mock ValeRepository valeRepository;
    @Mock UsuarioRepository usuarioRepository;
    @Mock EmpresaRepository empresaRepository;
    @Mock UsuarioService usuarioService;
    @Mock FechamentoSemanaService fechamentoService;
    @Mock UsuarioAutenticadoProvider autenticado;

    ValeService service;
    final Usuario motoboy = usuario(10L, "Joao", Papel.MOTOBOY);
    final Usuario gestor = usuario(20L, "Gestor", Papel.GESTOR);
    final Usuario dono = usuario(30L, "Dono", Papel.DONO);

    @BeforeEach
    void setUp() {
        service = new ValeService(valeRepository, usuarioRepository, empresaRepository, usuarioService, fechamentoService, autenticado, CLOCK);
    }

    @Test
    void motoboySolicitaValeQueFicaPendenteComObservacao() {
        when(autenticado.atual()).thenReturn(logado(motoboy));
        when(usuarioService.buscarMotoboy(EMPRESA_ID, motoboy.getId())).thenReturn(motoboy);
        when(valeRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        ValeResponse r = service.criar(new ValeRequest(null, null, new BigDecimal("40.00"), "gasolina"));

        assertThat(r.status()).isEqualTo(StatusAprovacao.PENDENTE);
        assertThat(r.data()).isEqualTo(HOJE);
        assertThat(r.observacao()).isEqualTo("gasolina");
    }

    @Test
    void gestorNaoLancaValeComDataFutura() {
        when(autenticado.atual()).thenReturn(logado(gestor));
        when(usuarioService.buscarMotoboy(EMPRESA_ID, motoboy.getId())).thenReturn(motoboy);

        assertThatThrownBy(() -> service.criar(new ValeRequest(motoboy.getId(), HOJE.plusDays(1),
                new BigDecimal("20.00"), null)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("futuro");
    }

    @Test
    void valeLancadoPeloGestorJaEntraAprovado() {
        when(autenticado.atual()).thenReturn(logado(gestor));
        when(usuarioService.buscarMotoboy(EMPRESA_ID, motoboy.getId())).thenReturn(motoboy);
        when(valeRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        ValeResponse r = service.criar(new ValeRequest(motoboy.getId(), HOJE.minusDays(1), new BigDecimal("20.00"), null));

        assertThat(r.status()).isEqualTo(StatusAprovacao.APROVADO);
        assertThat(r.data()).isEqualTo(HOJE.minusDays(1));
    }

    @Test
    void gestorPrecisaInformarMotoboy() {
        when(autenticado.atual()).thenReturn(logado(gestor));

        assertThatThrownBy(() -> service.criar(new ValeRequest(null, null, BigDecimal.TEN, null)))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void valeDeOutraEmpresaNaoEEncontrado() {
        when(autenticado.atual()).thenReturn(logado(gestor));
        when(valeRepository.findByIdAndEmpresaId(7L, EMPRESA_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.excluir(7L)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void donoNaoLancaNemAlteraVales() {
        when(autenticado.atual()).thenReturn(logado(dono));

        assertThatThrownBy(() -> service.criar(new ValeRequest(motoboy.getId(), HOJE, BigDecimal.TEN, null)))
                .isInstanceOf(org.springframework.security.access.AccessDeniedException.class);
        assertThatThrownBy(() -> service.excluir(7L))
                .isInstanceOf(org.springframework.security.access.AccessDeniedException.class);
        assertThatThrownBy(() -> service.aprovar(7L))
                .isInstanceOf(org.springframework.security.access.AccessDeniedException.class);
    }

    @Test
    void gestorNaoLancaValeEmSemanaFechada() {
        when(autenticado.atual()).thenReturn(logado(gestor));
        when(usuarioService.buscarMotoboy(EMPRESA_ID, motoboy.getId())).thenReturn(motoboy);
        org.mockito.Mockito.doThrow(new BusinessRuleException("A semana já foi fechada"))
                .when(fechamentoService).exigirAberta(EMPRESA_ID, HOJE.minusDays(2));

        assertThatThrownBy(() -> service.criar(new ValeRequest(motoboy.getId(), HOJE.minusDays(2), BigDecimal.TEN, null)))
                .isInstanceOf(BusinessRuleException.class);
    }
}
