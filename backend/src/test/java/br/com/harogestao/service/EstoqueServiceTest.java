package br.com.harogestao.service;

import br.com.harogestao.domain.*;
import br.com.harogestao.dto.estoque.ContagemDetalheResponse;
import br.com.harogestao.dto.estoque.ContagemRequest;
import br.com.harogestao.dto.estoque.ItemEstoqueRequest;
import br.com.harogestao.dto.estoque.ListaComprasResponse;
import br.com.harogestao.exception.BusinessRuleException;
import br.com.harogestao.exception.ConflictException;
import br.com.harogestao.repository.ContagemEstoqueRepository;
import br.com.harogestao.repository.EmpresaRepository;
import br.com.harogestao.repository.ItemEstoqueRepository;
import br.com.harogestao.repository.UsuarioRepository;
import br.com.harogestao.security.UsuarioAutenticadoProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static br.com.harogestao.service.Fixtures.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EstoqueServiceTest {

    @Mock ItemEstoqueRepository itemRepository;
    @Mock ContagemEstoqueRepository contagemRepository;
    @Mock EmpresaRepository empresaRepository;
    @Mock UsuarioRepository usuarioRepository;
    @Mock UsuarioAutenticadoProvider autenticado;

    EstoqueService service;
    final Usuario gestor = usuario(20L, "Gestor", Papel.GESTOR);

    @BeforeEach
    void setUp() {
        service = new EstoqueService(itemRepository, contagemRepository, empresaRepository, usuarioRepository,
                autenticado, CLOCK);
        when(autenticado.atual()).thenReturn(logado(gestor));
    }

    @Test
    void contagemAtualizaQuantidadeAtualECalculaVariacaoContraAnterior() {
        ItemEstoque salmao = item(1L, "Salmão", "kg", "5", "60.00", true);
        salmao.setQuantidadeAtual(new BigDecimal("3"));
        when(itemRepository.findByIdInAndEmpresaIdAndAtivoTrue(List.of(1L), EMPRESA_ID)).thenReturn(List.of(salmao));
        when(empresaRepository.getReferenceById(EMPRESA_ID)).thenReturn(empresa());
        when(usuarioRepository.getReferenceById(gestor.getId())).thenReturn(gestor);
        when(contagemRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        ContagemEstoque anterior = new ContagemEstoque();
        anterior.setRealizadaEm(LocalDateTime.now(CLOCK).minusDays(1));
        anterior.adicionar(ContagemEstoqueItem.de(salmao, new BigDecimal("3")));
        when(contagemRepository.buscarAnteriores(any(), any(), any(), any())).thenReturn(List.of(anterior));

        // Chegou reposição: de 3 kg para 11 kg.
        ContagemDetalheResponse r = service.registrarContagem(new ContagemRequest(TipoContagem.DIARIA, null,
                List.of(new ContagemRequest.Item(1L, new BigDecimal("11")))));

        assertThat(salmao.getQuantidadeAtual()).isEqualByComparingTo("11");
        assertThat(r.responsavel()).isEqualTo("Gestor");
        ContagemDetalheResponse.Linha linha = r.itens().getFirst();
        assertThat(linha.quantidadeAnterior()).isEqualByComparingTo("3");
        assertThat(linha.variacao()).isEqualByComparingTo("8");
        assertThat(linha.abaixoDoMinimo()).isFalse();
        assertThat(linha.valor()).isEqualByComparingTo("660.00");
    }

    @Test
    void contagemDiariaRecusaItemQueSoESemanal() {
        ItemEstoque aguaSanitaria = item(2L, "Água sanitária", "L", "2", null, false);
        when(itemRepository.findByIdInAndEmpresaIdAndAtivoTrue(List.of(2L), EMPRESA_ID)).thenReturn(List.of(aguaSanitaria));
        when(empresaRepository.getReferenceById(EMPRESA_ID)).thenReturn(empresa());
        when(usuarioRepository.getReferenceById(gestor.getId())).thenReturn(gestor);

        assertThatThrownBy(() -> service.registrarContagem(new ContagemRequest(TipoContagem.DIARIA, null,
                List.of(new ContagemRequest.Item(2L, BigDecimal.ONE)))))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("diária");
    }

    @Test
    void listaDeComprasTrazSoItensAbaixoDoMinimoComQuantoFalta() {
        ItemEstoque arroz = item(1L, "Arroz", "kg", "20", "6.00", false);
        arroz.setQuantidadeAtual(new BigDecimal("12"));
        ItemEstoque nori = item(2L, "Nori", "pct", "5", null, false);
        nori.setQuantidadeAtual(new BigDecimal("8"));
        ItemEstoque semContagem = item(3L, "Shoyu", "L", "3", null, false);
        when(itemRepository.findByEmpresaIdAndAtivoTrueOrderByNomeAsc(EMPRESA_ID))
                .thenReturn(List.of(arroz, nori, semContagem));

        ListaComprasResponse lista = service.listaDeCompras();

        assertThat(lista.itens()).singleElement().satisfies(i -> {
            assertThat(i.nome()).isEqualTo("Arroz");
            assertThat(i.quantidadeSugerida()).isEqualByComparingTo("8");
            assertThat(i.custoEstimado()).isEqualByComparingTo("48.00");
        });
        assertThat(lista.custoEstimado()).isEqualByComparingTo("48.00");
    }

    @Test
    void naoPermiteItemComNomeRepetido() {
        when(itemRepository.existsByEmpresaIdAndNomeIgnoreCaseAndAtivoTrue(EMPRESA_ID, "Salmão")).thenReturn(true);

        assertThatThrownBy(() -> service.criarItem(new ItemEstoqueRequest(" Salmão ", "kg", BigDecimal.ONE, null, true)))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void exclusaoDeItemELogica() {
        ItemEstoque item = item(1L, "Salmão", "kg", "5", null, true);
        when(itemRepository.findByIdAndEmpresaIdAndAtivoTrue(1L, EMPRESA_ID)).thenReturn(Optional.of(item));

        service.excluirItem(1L);

        assertThat(item.isAtivo()).isFalse();
    }

    private static ItemEstoque item(Long id, String nome, String unidade, String minimo, String custo, boolean diario) {
        ItemEstoque i = new ItemEstoque();
        i.setId(id);
        i.setEmpresa(empresa());
        i.setNome(nome);
        i.setUnidade(unidade);
        i.setEstoqueMinimo(new BigDecimal(minimo));
        i.setCustoUnitario(custo == null ? null : new BigDecimal(custo));
        i.setContagemDiaria(diario);
        return i;
    }
}
