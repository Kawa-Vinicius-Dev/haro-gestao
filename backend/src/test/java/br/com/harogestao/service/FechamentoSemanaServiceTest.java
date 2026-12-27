package br.com.harogestao.service;

import br.com.harogestao.domain.FechamentoSemana;
import br.com.harogestao.domain.Papel;
import br.com.harogestao.domain.StatusAprovacao;
import br.com.harogestao.domain.Usuario;
import br.com.harogestao.exception.BusinessRuleException;
import br.com.harogestao.exception.ConflictException;
import br.com.harogestao.repository.*;
import br.com.harogestao.security.UsuarioAutenticadoProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Optional;

import static br.com.harogestao.service.Fixtures.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FechamentoSemanaServiceTest {

    @Mock FechamentoSemanaRepository fechamentoRepository;
    @Mock JornadaRepository jornadaRepository;
    @Mock ValeRepository valeRepository;
    @Mock EmpresaRepository empresaRepository;
    @Mock UsuarioRepository usuarioRepository;
    @Mock UsuarioAutenticadoProvider autenticado;

    FechamentoSemanaService service;
    final Usuario gestor = usuario(20L, "Gestor", Papel.GESTOR);
    final Usuario dono = usuario(30L, "Dono", Papel.DONO);

    /** HOJE é quinta 07/01/2027: a semana anterior foi de 31/12 a 06/01. */
    static final LocalDate SEMANA_PASSADA = HOJE.minusDays(7);
    static final LocalDate FIM_SEMANA_PASSADA = HOJE.minusDays(1);

    @BeforeEach
    void setUp() {
        service = new FechamentoSemanaService(fechamentoRepository, jornadaRepository, valeRepository,
                empresaRepository, usuarioRepository, autenticado, CLOCK);
    }

    @Test
    void naoFechaSemanaQueAindaNaoTerminou() {
        when(autenticado.atual()).thenReturn(logado(gestor));

        assertThatThrownBy(() -> service.fechar(HOJE))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("depois de terminar");
        verify(fechamentoRepository, never()).save(any());
    }

    @Test
    void naoFechaComRegistrosPendentes() {
        when(autenticado.atual()).thenReturn(logado(gestor));
        when(jornadaRepository.contarPorStatusNoPeriodo(EMPRESA_ID, StatusAprovacao.PENDENTE, SEMANA_PASSADA, FIM_SEMANA_PASSADA))
                .thenReturn(2L);
        when(valeRepository.contarPorStatusNoPeriodo(EMPRESA_ID, StatusAprovacao.PENDENTE, SEMANA_PASSADA, FIM_SEMANA_PASSADA))
                .thenReturn(1L);

        assertThatThrownBy(() -> service.fechar(FIM_SEMANA_PASSADA))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("3 registros pendentes");
    }

    @Test
    void naoFechaDuasVezes() {
        when(autenticado.atual()).thenReturn(logado(gestor));
        when(fechamentoRepository.existsByEmpresaIdAndInicio(EMPRESA_ID, SEMANA_PASSADA)).thenReturn(true);

        assertThatThrownBy(() -> service.fechar(SEMANA_PASSADA)).isInstanceOf(ConflictException.class);
    }

    @Test
    void gestorFechaSemanaTerminadaSemPendencias() {
        when(autenticado.atual()).thenReturn(logado(gestor));
        when(usuarioRepository.getReferenceById(gestor.getId())).thenReturn(gestor);

        service.fechar(SEMANA_PASSADA.plusDays(3));

        ArgumentCaptor<FechamentoSemana> salvo = ArgumentCaptor.forClass(FechamentoSemana.class);
        verify(fechamentoRepository).save(salvo.capture());
        assertThat(salvo.getValue().getInicio()).isEqualTo(SEMANA_PASSADA);
        assertThat(salvo.getValue().getFechadaPor()).isEqualTo(gestor);
    }

    @Test
    void semanaFechadaBloqueiaAlteracoes() {
        when(fechamentoRepository.existsByEmpresaIdAndInicio(EMPRESA_ID, SEMANA_PASSADA)).thenReturn(true);

        assertThatThrownBy(() -> service.exigirAberta(EMPRESA_ID, FIM_SEMANA_PASSADA))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("31/12/2026 a 06/01/2027");
    }

    @Test
    void donoReabreSemanaFechada() {
        FechamentoSemana f = new FechamentoSemana();
        when(autenticado.atual()).thenReturn(logado(dono));
        when(fechamentoRepository.buscar(EMPRESA_ID, SEMANA_PASSADA)).thenReturn(Optional.of(f));

        service.reabrir(FIM_SEMANA_PASSADA);

        verify(fechamentoRepository).delete(f);
    }

    @Test
    void reabrirSemanaAbertaFalha() {
        when(autenticado.atual()).thenReturn(logado(dono));
        when(fechamentoRepository.buscar(EMPRESA_ID, SEMANA_PASSADA)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.reabrir(SEMANA_PASSADA)).isInstanceOf(BusinessRuleException.class);
    }
}
