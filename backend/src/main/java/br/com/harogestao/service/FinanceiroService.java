package br.com.harogestao.service;

import br.com.harogestao.domain.Jornada;
import br.com.harogestao.domain.Lancamento;
import br.com.harogestao.domain.SemanaPagamento;
import br.com.harogestao.domain.StatusAprovacao;
import br.com.harogestao.domain.TipoLancamento;
import br.com.harogestao.domain.Vale;
import br.com.harogestao.dto.financeiro.DashboardFinanceiroResponse;
import br.com.harogestao.dto.financeiro.DashboardFinanceiroResponse.CategoriaValor;
import br.com.harogestao.dto.financeiro.DashboardFinanceiroResponse.Dia;
import br.com.harogestao.dto.financeiro.LancamentoRequest;
import br.com.harogestao.dto.financeiro.LancamentoResponse;
import br.com.harogestao.dto.financeiro.ResumoGestorResponse;
import br.com.harogestao.exception.ResourceNotFoundException;
import br.com.harogestao.repository.EmpresaRepository;
import br.com.harogestao.repository.JornadaRepository;
import br.com.harogestao.repository.LancamentoRepository;
import br.com.harogestao.repository.UsuarioRepository;
import br.com.harogestao.repository.ValeRepository;
import br.com.harogestao.security.UsuarioAutenticado;
import br.com.harogestao.security.UsuarioAutenticadoProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * Receitas e despesas da empresa. O custo com motoboys não é lançado à mão:
 * vem das jornadas aprovadas no período.
 */
@Service
@RequiredArgsConstructor
public class FinanceiroService {

    public static final String CATEGORIA_MOTOBOYS = "Motoboys";
    public static final String CATEGORIA_TAXAS_IFOOD = "Taxas iFood";

    private final LancamentoRepository lancamentoRepository;
    private final JornadaRepository jornadaRepository;
    private final ValeRepository valeRepository;
    private final EmpresaRepository empresaRepository;
    private final UsuarioRepository usuarioRepository;
    private final EstoqueService estoqueService;
    private final FaturamentoService faturamentoService;
    private final UsuarioAutenticadoProvider autenticado;
    private final Clock clock;

    @Transactional(readOnly = true)
    public Page<LancamentoResponse> listar(LocalDate inicio, LocalDate fim, Pageable pageable) {
        JornadaService.validarPeriodo(inicio, fim);
        return lancamentoRepository
                .findByEmpresaIdAndDataBetween(autenticado.atual().empresaIdObrigatoria(), inicio, fim, pageable)
                .map(LancamentoResponse::from);
    }

    @Transactional
    public LancamentoResponse criar(LancamentoRequest request) {
        UsuarioAutenticado atual = autenticado.atual();
        Lancamento lancamento = new Lancamento();
        lancamento.setEmpresa(empresaRepository.getReferenceById(atual.empresaIdObrigatoria()));
        lancamento.setRegistradoPor(usuarioRepository.getReferenceById(atual.id()));
        lancamento.setCriadoEm(LocalDateTime.now(clock));
        preencher(lancamento, request);
        return LancamentoResponse.from(lancamentoRepository.save(lancamento));
    }

    @Transactional
    public LancamentoResponse atualizar(Long id, LancamentoRequest request) {
        Lancamento lancamento = buscar(id);
        preencher(lancamento, request);
        return LancamentoResponse.from(lancamento);
    }

    @Transactional
    public void excluir(Long id) {
        lancamentoRepository.delete(buscar(id));
    }

    @Transactional(readOnly = true)
    public DashboardFinanceiroResponse dashboard(LocalDate inicio, LocalDate fim) {
        JornadaService.validarPeriodo(inicio, fim);
        Long empresaId = autenticado.atual().empresaIdObrigatoria();

        List<Lancamento> lancamentos = lancamentoRepository.findByEmpresaIdAndDataBetweenOrderByDataAsc(empresaId, inicio, fim);
        List<Jornada> jornadas = jornadaRepository.buscarPorPeriodo(empresaId, inicio, fim).stream()
                .filter(j -> j.getStatus() == StatusAprovacao.APROVADO)
                .toList();

        FaturamentoService.Resumo fat = faturamentoService.resumo(empresaId, inicio, fim);

        BigDecimal receitas = somar(lancamentos, TipoLancamento.RECEITA).add(fat.total());
        BigDecimal despesasLancadas = somar(lancamentos, TipoLancamento.DESPESA);
        BigDecimal custoMotoboys = jornadas.stream().map(Jornada::valorTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal despesasTotais = despesasLancadas.add(custoMotoboys).add(fat.taxasIfood());

        List<CategoriaValor> despesasPorCategoria = new ArrayList<>(porCategoria(lancamentos, TipoLancamento.DESPESA));
        if (custoMotoboys.signum() > 0) {
            despesasPorCategoria.add(new CategoriaValor(CATEGORIA_MOTOBOYS, custoMotoboys));
        }
        if (fat.taxasIfood().signum() != 0) {
            despesasPorCategoria.add(new CategoriaValor(CATEGORIA_TAXAS_IFOOD, fat.taxasIfood()));
        }
        despesasPorCategoria.sort(Comparator.comparing(CategoriaValor::valor).reversed());

        List<CategoriaValor> receitasPorCategoria = new ArrayList<>(porCategoria(lancamentos, TipoLancamento.RECEITA));
        fat.porCanal().forEach((canal, valor) -> {
            if (valor.signum() > 0) {
                receitasPorCategoria.add(new CategoriaValor("Vendas " + canal.rotulo(), valor));
            }
        });
        receitasPorCategoria.sort(Comparator.comparing(CategoriaValor::valor).reversed());

        List<Dia> dias = porDia(inicio, fim, lancamentos, jornadas).stream()
                .map(d -> new Dia(d.data(),
                        d.receitas().add(fat.porDia().getOrDefault(d.data(), BigDecimal.ZERO)),
                        d.despesas().add(fat.taxasPorDia().getOrDefault(d.data(), BigDecimal.ZERO))))
                .toList();

        return new DashboardFinanceiroResponse(inicio, fim, receitas, despesasLancadas, custoMotoboys,
                despesasTotais, receitas.subtract(despesasTotais), despesasPorCategoria,
                receitasPorCategoria, dias, comparativo(empresaId, inicio, fim),
                fat.total(), fat.taxasIfood(), fat.ifoodAReceber(), fat.diasSemLancamento());
    }

    private DashboardFinanceiroResponse.Comparativo comparativo(Long empresaId, LocalDate inicio, LocalDate fim) {
        long dias = ChronoUnit.DAYS.between(inicio, fim) + 1;
        LocalDate fimAnterior = inicio.minusDays(1);
        LocalDate inicioAnterior = fimAnterior.minusDays(dias - 1);
        List<Lancamento> lancamentos = lancamentoRepository
                .findByEmpresaIdAndDataBetweenOrderByDataAsc(empresaId, inicioAnterior, fimAnterior);
        BigDecimal motoboys = jornadaRepository.buscarPorPeriodo(empresaId, inicioAnterior, fimAnterior).stream()
                .filter(j -> j.getStatus() == StatusAprovacao.APROVADO)
                .map(Jornada::valorTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        FaturamentoService.Resumo fat = faturamentoService.resumo(empresaId, inicioAnterior, fimAnterior);
        BigDecimal receitas = somar(lancamentos, TipoLancamento.RECEITA).add(fat.total());
        BigDecimal despesas = somar(lancamentos, TipoLancamento.DESPESA).add(motoboys).add(fat.taxasIfood());
        return new DashboardFinanceiroResponse.Comparativo(inicioAnterior, fimAnterior, receitas, despesas,
                receitas.subtract(despesas));
    }

    /** Cálculos simples para a tela inicial do gestor (inclui jornadas ainda pendentes). */
    @Transactional(readOnly = true)
    public ResumoGestorResponse resumoGestor() {
        Long empresaId = autenticado.atual().empresaIdObrigatoria();
        LocalDate hoje = LocalDate.now(clock);
        SemanaPagamento semana = SemanaPagamento.contendo(hoje);

        List<Jornada> jornadasSemana = jornadaRepository.buscarPorPeriodo(empresaId, semana.inicio(), semana.fim())
                .stream().filter(j -> j.getStatus() != StatusAprovacao.REJEITADO).toList();
        BigDecimal custoHoje = jornadasSemana.stream().filter(j -> j.getData().equals(hoje))
                .map(Jornada::valorTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal custoSemana = jornadasSemana.stream().map(Jornada::valorTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal valesSemana = valeRepository.buscarPorPeriodo(empresaId, semana.inicio(), semana.fim()).stream()
                .filter(v -> v.getStatus() == StatusAprovacao.APROVADO)
                .map(Vale::getValor).reduce(BigDecimal.ZERO, BigDecimal::add);

        // Do início do mês (ou de ontem, no dia 1º) até hoje: total do mês e aviso de ontem sem lançamento.
        LocalDate desde = hoje.withDayOfMonth(1).isBefore(hoje.minusDays(1)) ? hoje.withDayOfMonth(1) : hoje.minusDays(1);
        FaturamentoService.Resumo fatHoje = faturamentoService.resumo(empresaId, desde, hoje);

        return new ResumoGestorResponse(hoje, semana.inicio(), semana.fim(), custoHoje, custoSemana, valesSemana,
                jornadaRepository.countByEmpresaIdAndStatus(empresaId, StatusAprovacao.PENDENTE),
                valeRepository.countByEmpresaIdAndStatus(empresaId, StatusAprovacao.PENDENTE),
                estoqueService.contarItensAbaixoDoMinimo(),
                fatHoje.porDia().get(hoje),
                fatHoje.porDia().containsKey(hoje.minusDays(1)),
                fatHoje.porDia().entrySet().stream().filter(e -> !e.getKey().isBefore(hoje.withDayOfMonth(1)))
                        .map(Map.Entry::getValue).reduce(BigDecimal.ZERO, BigDecimal::add));
    }

    private static BigDecimal somar(List<Lancamento> lancamentos, TipoLancamento tipo) {
        return lancamentos.stream().filter(l -> l.getTipo() == tipo)
                .map(Lancamento::getValor).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static List<CategoriaValor> porCategoria(List<Lancamento> lancamentos, TipoLancamento tipo) {
        return lancamentos.stream().filter(l -> l.getTipo() == tipo)
                .collect(Collectors.groupingBy(Lancamento::getCategoria,
                        Collectors.reducing(BigDecimal.ZERO, Lancamento::getValor, BigDecimal::add)))
                .entrySet().stream()
                .map(e -> new CategoriaValor(e.getKey(), e.getValue()))
                .sorted(Comparator.comparing(CategoriaValor::valor).reversed())
                .toList();
    }

    private static List<Dia> porDia(LocalDate inicio, LocalDate fim, List<Lancamento> lancamentos, List<Jornada> jornadas) {
        Map<LocalDate, BigDecimal[]> dias = new TreeMap<>();
        for (LocalDate d = inicio; !d.isAfter(fim); d = d.plusDays(1)) {
            dias.put(d, new BigDecimal[]{BigDecimal.ZERO, BigDecimal.ZERO});
        }
        for (Lancamento l : lancamentos) {
            int idx = l.getTipo() == TipoLancamento.RECEITA ? 0 : 1;
            BigDecimal[] valores = dias.get(l.getData());
            valores[idx] = valores[idx].add(l.getValor());
        }
        for (Jornada j : jornadas) {
            BigDecimal[] valores = dias.get(j.getData());
            valores[1] = valores[1].add(j.valorTotal());
        }
        return dias.entrySet().stream().map(e -> new Dia(e.getKey(), e.getValue()[0], e.getValue()[1])).toList();
    }

    private void preencher(Lancamento lancamento, LancamentoRequest request) {
        lancamento.setTipo(request.tipo());
        lancamento.setCategoria(normalizarCategoria(request));
        lancamento.setDescricao(request.descricao());
        lancamento.setValor(request.valor());
        lancamento.setData(request.data());
    }

    /** Categorias já usadas, para autocompletar no formulário. */
    @Transactional(readOnly = true)
    public List<String> categorias(TipoLancamento tipo) {
        return lancamentoRepository.buscarCategorias(autenticado.atual().empresaIdObrigatoria(), tipo);
    }

    /**
     * Evita que "pescado" e "Pescado " virem duas categorias no dashboard: reaproveita a grafia
     * de uma categoria existente (ignorando maiúsculas) ou capitaliza a primeira letra.
     */
    private String normalizarCategoria(LancamentoRequest request) {
        String limpa = request.categoria().trim().replaceAll("\\s+", " ");
        Long empresaId = autenticado.atual().empresaIdObrigatoria();
        return lancamentoRepository.buscarCategorias(empresaId, request.tipo()).stream()
                .filter(c -> c.equalsIgnoreCase(limpa))
                .findFirst()
                .orElseGet(() -> Character.toUpperCase(limpa.charAt(0)) + limpa.substring(1));
    }

    private Lancamento buscar(Long id) {
        return lancamentoRepository.findByIdAndEmpresaId(id, autenticado.atual().empresaIdObrigatoria())
                .orElseThrow(() -> new ResourceNotFoundException("Lançamento", id));
    }
}
