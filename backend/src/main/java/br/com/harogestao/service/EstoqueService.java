package br.com.harogestao.service;

import br.com.harogestao.domain.ContagemEstoque;
import br.com.harogestao.domain.ContagemEstoqueItem;
import br.com.harogestao.domain.ItemEstoque;
import br.com.harogestao.domain.TipoContagem;
import br.com.harogestao.dto.estoque.ContagemDetalheResponse;
import br.com.harogestao.dto.estoque.ContagemRequest;
import br.com.harogestao.dto.estoque.ContagemResumoResponse;
import br.com.harogestao.dto.estoque.ItemEstoqueRequest;
import br.com.harogestao.dto.estoque.ItemEstoqueResponse;
import br.com.harogestao.dto.estoque.ListaComprasResponse;
import br.com.harogestao.exception.BusinessRuleException;
import br.com.harogestao.exception.ConflictException;
import br.com.harogestao.exception.ResourceNotFoundException;
import br.com.harogestao.repository.ContagemEstoqueRepository;
import br.com.harogestao.repository.EmpresaRepository;
import br.com.harogestao.repository.ItemEstoqueRepository;
import br.com.harogestao.repository.UsuarioRepository;
import br.com.harogestao.security.UsuarioAutenticado;
import br.com.harogestao.security.UsuarioAutenticadoProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Estoque da loja.
 * <ul>
 *   <li>Contagem semanal: todos os itens. Contagem diária: só os itens marcados como diários.</li>
 *   <li>Cada contagem é um registro próprio, com data/hora e o gestor responsável, e não muda depois.</li>
 *   <li>A quantidade atual do item é sempre a da contagem mais recente, de qualquer tipo
 *       (uma reposição pode fazer o salmão ir de 3 kg para 11 kg de um dia para o outro).</li>
 * </ul>
 */
@Service
@RequiredArgsConstructor
public class EstoqueService {

    private final ItemEstoqueRepository itemRepository;
    private final ContagemEstoqueRepository contagemRepository;
    private final EmpresaRepository empresaRepository;
    private final UsuarioRepository usuarioRepository;
    private final UsuarioAutenticadoProvider autenticado;
    private final Clock clock;

    // ---------- Itens ----------

    /** Lista os itens com a posição atual; {@code apenasDiarios} filtra os da contagem diária. */
    @Transactional(readOnly = true)
    public List<ItemEstoqueResponse> listarItens(boolean apenasDiarios) {
        return itensAtivos(autenticado.atual().empresaIdObrigatoria()).stream()
                .filter(i -> !apenasDiarios || i.isContagemDiaria())
                .map(ItemEstoqueResponse::from).toList();
    }

    @Transactional
    public ItemEstoqueResponse criarItem(ItemEstoqueRequest request) {
        Long empresaId = autenticado.atual().empresaIdObrigatoria();
        String nome = request.nome().trim();
        if (itemRepository.existsByEmpresaIdAndNomeIgnoreCaseAndAtivoTrue(empresaId, nome)) {
            throw new ConflictException("Já existe um item chamado " + nome);
        }
        ItemEstoque item = new ItemEstoque();
        item.setEmpresa(empresaRepository.getReferenceById(empresaId));
        item.setCriadoEm(LocalDateTime.now(clock));
        preencher(item, request, nome);
        return ItemEstoqueResponse.from(itemRepository.save(item));
    }

    @Transactional
    public ItemEstoqueResponse atualizarItem(Long id, ItemEstoqueRequest request) {
        Long empresaId = autenticado.atual().empresaIdObrigatoria();
        ItemEstoque item = buscarItem(id, empresaId);
        String nome = request.nome().trim();
        if (itemRepository.existsByEmpresaIdAndNomeIgnoreCaseAndAtivoTrueAndIdNot(empresaId, nome, id)) {
            throw new ConflictException("Já existe um item chamado " + nome);
        }
        preencher(item, request, nome);
        return ItemEstoqueResponse.from(item);
    }

    /** Exclusão lógica: o item some das telas, mas as contagens antigas continuam com ele. */
    @Transactional
    public void excluirItem(Long id) {
        buscarItem(id, autenticado.atual().empresaIdObrigatoria()).setAtivo(false);
    }

    // ---------- Contagens ----------

    @Transactional
    public ContagemDetalheResponse registrarContagem(ContagemRequest request) {
        UsuarioAutenticado atual = autenticado.atual();
        Long empresaId = atual.empresaIdObrigatoria();
        LocalDateTime agora = LocalDateTime.now(clock);

        ContagemEstoque contagem = new ContagemEstoque();
        contagem.setEmpresa(empresaRepository.getReferenceById(empresaId));
        contagem.setTipo(request.tipo());
        contagem.setRealizadaEm(agora);
        contagem.setResponsavel(usuarioRepository.getReferenceById(atual.id()));
        contagem.setObservacao(request.observacao());

        Map<Long, ItemEstoque> itens = itemRepository.findByIdInAndEmpresaIdAndAtivoTrue(
                        request.itens().stream().map(ContagemRequest.Item::itemId).toList(), empresaId)
                .stream().collect(Collectors.toMap(ItemEstoque::getId, i -> i));
        for (ContagemRequest.Item entrada : request.itens()) {
            ItemEstoque item = itens.get(entrada.itemId());
            if (item == null) {
                throw new ResourceNotFoundException("Item de estoque", entrada.itemId());
            }
            if (request.tipo() == TipoContagem.DIARIA && !item.isContagemDiaria()) {
                throw new BusinessRuleException(item.getNome() + " não faz parte da contagem diária");
            }
            contagem.adicionar(ContagemEstoqueItem.de(item, entrada.quantidade()));
            item.setQuantidadeAtual(entrada.quantidade());
            item.setQuantidadeAtualizadaEm(agora);
        }
        return detalhar(contagemRepository.save(contagem));
    }

    @Transactional(readOnly = true)
    public List<ContagemResumoResponse> listarContagens(TipoContagem tipo, LocalDate inicio, LocalDate fim) {
        JornadaService.validarPeriodo(inicio, fim);
        return contagemRepository.buscar(autenticado.atual().empresaIdObrigatoria(), tipo,
                        inicio.atStartOfDay(), fim.plusDays(1).atStartOfDay()).stream()
                .map(ContagemResumoResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public ContagemDetalheResponse buscarContagem(Long id) {
        return detalhar(contagemRepository.findByIdAndEmpresaId(id, autenticado.atual().empresaIdObrigatoria())
                .orElseThrow(() -> new ResourceNotFoundException("Contagem de estoque", id)));
    }

    @Transactional(readOnly = true)
    public ContagemDetalheResponse ultimaContagem(TipoContagem tipo) {
        Long empresaId = autenticado.atual().empresaIdObrigatoria();
        return detalhar(contagemRepository.findFirstByEmpresaIdAndTipoOrderByRealizadaEmDesc(empresaId, tipo)
                .orElseThrow(() -> new ResourceNotFoundException("Contagem " + tipo.name().toLowerCase(), "nenhuma")));
    }

    // ---------- Posição e compras ----------

    @Transactional(readOnly = true)
    public ListaComprasResponse listaDeCompras() {
        List<ListaComprasResponse.Item> itens = itensAtivos(autenticado.atual().empresaIdObrigatoria()).stream()
                .filter(ItemEstoque::abaixoDoMinimo)
                .map(i -> {
                    BigDecimal falta = i.getEstoqueMinimo().subtract(i.getQuantidadeAtual());
                    BigDecimal custo = i.getCustoUnitario() == null ? null
                            : falta.multiply(i.getCustoUnitario()).setScale(2, RoundingMode.HALF_UP);
                    return new ListaComprasResponse.Item(i.getId(), i.getNome(), i.getUnidade(),
                            i.getQuantidadeAtual(), i.getEstoqueMinimo(), falta, custo);
                })
                .toList();
        BigDecimal total = itens.stream().map(ListaComprasResponse.Item::custoEstimado).filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new ListaComprasResponse(itens, total);
    }

    @Transactional(readOnly = true)
    public long contarItensAbaixoDoMinimo() {
        return itensAtivos(autenticado.atual().empresaIdObrigatoria()).stream()
                .filter(ItemEstoque::abaixoDoMinimo).count();
    }

    // ---------- Internos ----------

    private ContagemDetalheResponse detalhar(ContagemEstoque contagem) {
        ContagemEstoque anterior = contagemRepository.buscarAnteriores(contagem.getEmpresa().getId(),
                contagem.getTipo(), contagem.getRealizadaEm(), Limit.of(1)).stream().findFirst().orElse(null);
        Map<Long, BigDecimal> anteriores = anterior == null ? Map.of()
                : anterior.getItens().stream().collect(Collectors.toMap(l -> l.getItem().getId(),
                ContagemEstoqueItem::getQuantidade));

        List<ContagemDetalheResponse.Linha> linhas = contagem.getItens().stream()
                .map(l -> {
                    BigDecimal antes = anteriores.get(l.getItem().getId());
                    return new ContagemDetalheResponse.Linha(l.getItem().getId(), l.getItemNome(), l.getUnidade(),
                            l.getEstoqueMinimo(), l.getQuantidade(), antes,
                            antes == null ? null : l.getQuantidade().subtract(antes),
                            l.abaixoDoMinimo(), l.getCustoUnitario(), l.valor());
                })
                .toList();

        return new ContagemDetalheResponse(contagem.getId(), contagem.getTipo(), contagem.getRealizadaEm(),
                contagem.getResponsavel().getNome(), contagem.getObservacao(),
                anterior == null ? null : anterior.getRealizadaEm(), linhas,
                linhas.stream().filter(ContagemDetalheResponse.Linha::abaixoDoMinimo).count(),
                linhas.stream().map(ContagemDetalheResponse.Linha::valor).filter(Objects::nonNull)
                        .reduce(BigDecimal.ZERO, BigDecimal::add));
    }

    private void preencher(ItemEstoque item, ItemEstoqueRequest request, String nome) {
        item.setNome(nome);
        item.setUnidade(request.unidade().trim());
        item.setEstoqueMinimo(request.estoqueMinimo());
        item.setCustoUnitario(request.custoUnitario());
        item.setContagemDiaria(request.contagemDiaria());
    }

    private List<ItemEstoque> itensAtivos(Long empresaId) {
        return itemRepository.findByEmpresaIdAndAtivoTrueOrderByNomeAsc(empresaId);
    }

    private ItemEstoque buscarItem(Long id, Long empresaId) {
        return itemRepository.findByIdAndEmpresaIdAndAtivoTrue(id, empresaId)
                .orElseThrow(() -> new ResourceNotFoundException("Item de estoque", id));
    }
}
