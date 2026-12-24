package br.com.harogestao.service;

import br.com.harogestao.domain.Papel;
import br.com.harogestao.domain.TipoLancamento;
import br.com.harogestao.dto.financeiro.LancamentoRequest;
import br.com.harogestao.repository.EmpresaRepository;
import br.com.harogestao.repository.JornadaRepository;
import br.com.harogestao.repository.LancamentoRepository;
import br.com.harogestao.repository.UsuarioRepository;
import br.com.harogestao.repository.ValeRepository;
import br.com.harogestao.security.UsuarioAutenticadoProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static br.com.harogestao.service.Fixtures.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FinanceiroServiceTest {

    @Mock LancamentoRepository lancamentoRepository;
    @Mock JornadaRepository jornadaRepository;
    @Mock ValeRepository valeRepository;
    @Mock EmpresaRepository empresaRepository;
    @Mock UsuarioRepository usuarioRepository;
    @Mock EstoqueService estoqueService;
    @Mock FaturamentoService faturamentoService;
    @Mock UsuarioAutenticadoProvider autenticado;

    FinanceiroService service;

    @BeforeEach
    void setUp() {
        service = new FinanceiroService(lancamentoRepository, jornadaRepository, valeRepository, empresaRepository,
                usuarioRepository, estoqueService, faturamentoService, autenticado, CLOCK);
        when(autenticado.atual()).thenReturn(logado(usuario(30L, "Dono", Papel.DONO)));
        when(lancamentoRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void categoriaReaproveitaAGrafiaJaExistente() {
        when(lancamentoRepository.buscarCategorias(EMPRESA_ID, TipoLancamento.DESPESA)).thenReturn(List.of("Pescado"));

        var r = service.criar(new LancamentoRequest(TipoLancamento.DESPESA, "  pescado ", null,
                new BigDecimal("300.00"), HOJE));

        assertThat(r.categoria()).isEqualTo("Pescado");
    }

    @Test
    void categoriaNovaGanhaPrimeiraLetraMaiusculaEEspacosUnicos() {
        when(lancamentoRepository.buscarCategorias(EMPRESA_ID, TipoLancamento.DESPESA)).thenReturn(List.of());

        var r = service.criar(new LancamentoRequest(TipoLancamento.DESPESA, "gás   de cozinha", null,
                new BigDecimal("120.00"), HOJE));

        assertThat(r.categoria()).isEqualTo("Gás de cozinha");
    }
}
