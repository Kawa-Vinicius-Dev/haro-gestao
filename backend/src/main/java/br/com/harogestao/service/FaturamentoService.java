package br.com.harogestao.service;

import br.com.harogestao.domain.CanalVenda;
import br.com.harogestao.domain.FaturamentoDia;
import br.com.harogestao.domain.Jornada;
import br.com.harogestao.domain.StatusAprovacao;
import br.com.harogestao.domain.Usuario;
import br.com.harogestao.domain.Papel;
import br.com.harogestao.domain.RepassePlataforma;
import br.com.harogestao.domain.VendaCanal;
import br.com.harogestao.dto.faturamento.ConferenciaEntregas;
import br.com.harogestao.dto.faturamento.EntregasCupomDto;
import br.com.harogestao.dto.faturamento.FaturamentoPeriodoResponse;
import br.com.harogestao.dto.faturamento.FaturamentoRequest;
import br.com.harogestao.dto.faturamento.FaturamentoResponse;
import br.com.harogestao.dto.faturamento.RepasseRequest;
import br.com.harogestao.dto.faturamento.RepasseResponse;
import br.com.harogestao.exception.BusinessRuleException;
import br.com.harogestao.exception.ConflictException;
import br.com.harogestao.exception.ResourceNotFoundException;
import br.com.harogestao.repository.EmpresaRepository;
import br.com.harogestao.repository.FaturamentoDiaRepository;
import br.com.harogestao.repository.JornadaRepository;
import br.com.harogestao.repository.RepassePlataformaRepository;
import br.com.harogestao.repository.UsuarioRepository;
import br.com.harogestao.security.UsuarioAutenticado;
import br.com.harogestao.security.UsuarioAutenticadoProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Faturamento bruto diário (lançado pelo gerente no fechamento de caixa) e repasses das plataformas
 * (iFood, 99 Food).
 * <p>
 * Regras: o gerente lança e corrige o dia até o fim do dia seguinte; depois disso só o dono altera,
 * e toda alteração guarda quem mudou e quando. O dia também guarda a diferença de caixa (sobra ou falta)
 * e as entregas por motoboy do cupom, conferidas com as entregas lançadas nos turnos. A taxa de cada plataforma é calculada: bruto do canal no
 * período do repasse menos o valor que caiu na conta.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FaturamentoService {

    private static final DateTimeFormatter BR = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final FaturamentoDiaRepository faturamentoRepository;
    private final RepassePlataformaRepository repasseRepository;
    private final JornadaRepository jornadaRepository;
    private final EmpresaRepository empresaRepository;
    private final UsuarioRepository usuarioRepository;
    private final UsuarioAutenticadoProvider autenticado;
    private final Clock clock;

    // ---------- faturamento do dia ----------

    @Transactional(readOnly = true)
    public FaturamentoPeriodoResponse listar(LocalDate inicio, LocalDate fim) {
        JornadaService.validarPeriodo(inicio, fim);
        UsuarioAutenticado atual = autenticado.atual();
        Long empresaId = atual.empresaIdObrigatoria();
        List<FaturamentoDia> dias = faturamentoRepository.buscarPorPeriodo(empresaId, inicio, fim);

        Map<CanalVenda, BigDecimal> porCanal = new EnumMap<>(CanalVenda.class);
        for (CanalVenda canal : CanalVenda.values()) {
            porCanal.put(canal, dias.stream().map(d -> d.valor(canal)).reduce(BigDecimal.ZERO, BigDecimal::add));
        }
        Integer pedidos = dias.stream().map(FaturamentoDia::pedidos).filter(java.util.Objects::nonNull)
                .reduce(Integer::sum).orElse(null);
        BigDecimal diferencaCaixa = dias.stream().map(FaturamentoDia::getDiferencaCaixa).filter(java.util.Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        Conferidor conferidor = conferidor(empresaId, inicio, fim, dias);
        List<FaturamentoResponse> respostas = dias.stream()
                .map(d -> FaturamentoResponse.from(d, podeAlterarDia(d.getData(), atual), conferidor.conferir(d))).toList();
        return new FaturamentoPeriodoResponse(inicio, fim, respostas,
                porCanal,
                porCanal.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add),
                pedidos,
                diferencaCaixa,
                respostas.stream().filter(d -> d.divergencias() > 0).count(),
                diasSemLancamento(empresaId, inicio, fim, dias));
    }

    @Transactional
    public FaturamentoResponse lancar(FaturamentoRequest request) {
        UsuarioAutenticado atual = autenticado.atual();
        Long empresaId = atual.empresaIdObrigatoria();
        LocalDate data = request.data() == null ? hoje() : request.data();
        exigirPodeAlterarDia(data, atual);
        if (faturamentoRepository.existsByEmpresaIdAndData(empresaId, data)) {
            throw new ConflictException("O faturamento de " + BR.format(data) + " já foi lançado. Edite o lançamento existente.");
        }
        FaturamentoDia f = new FaturamentoDia();
        f.setEmpresa(empresaRepository.getReferenceById(empresaId));
        f.setData(data);
        f.setLancadoPor(usuarioRepository.getReferenceById(atual.id()));
        f.setLancadoEm(LocalDateTime.now(clock));
        preencher(f, request, empresaId);
        FaturamentoDia salvo = faturamentoRepository.save(f);
        return responder(empresaId, faturamentoRepository.buscar(salvo.getId(), empresaId).orElse(salvo));
    }

    @Transactional
    public FaturamentoResponse atualizar(Long id, FaturamentoRequest request) {
        UsuarioAutenticado atual = autenticado.atual();
        FaturamentoDia f = buscarDia(id, atual);
        exigirPodeAlterarDia(f.getData(), atual);
        if (request.data() != null && !request.data().equals(f.getData())) {
            throw new BusinessRuleException("A data do faturamento não muda. Exclua e lance no dia certo.");
        }
        preencher(f, request, atual.empresaIdObrigatoria());
        f.setAtualizadoPor(usuarioRepository.getReferenceById(atual.id()));
        f.setAtualizadoEm(LocalDateTime.now(clock));
        log.info("Faturamento de {} (empresa {}) alterado pelo usuário {}", f.getData(), f.getEmpresa().getId(), atual.id());
        return responder(atual.empresaIdObrigatoria(), f);
    }

    @Transactional
    public void excluir(Long id) {
        UsuarioAutenticado atual = autenticado.atual();
        FaturamentoDia f = buscarDia(id, atual);
        exigirPodeAlterarDia(f.getData(), atual);
        faturamentoRepository.delete(f);
        log.info("Faturamento de {} (empresa {}) excluído pelo usuário {}", f.getData(), f.getEmpresa().getId(), atual.id());
    }

    // ---------- repasses das plataformas ----------

    @Transactional(readOnly = true)
    public List<RepasseResponse> listarRepasses(LocalDate inicio, LocalDate fim) {
        JornadaService.validarPeriodo(inicio, fim);
        UsuarioAutenticado atual = autenticado.atual();
        return comTaxa(atual.empresaIdObrigatoria(), repasseRepository.buscarSobrepostos(atual.empresaIdObrigatoria(), inicio, fim), atual);
    }

    @Transactional
    public RepasseResponse lancarRepasse(RepasseRequest request) {
        UsuarioAutenticado atual = autenticado.atual();
        Long empresaId = atual.empresaIdObrigatoria();
        validarPeriodoRepasse(empresaId, request, null);
        RepassePlataforma r = new RepassePlataforma();
        r.setEmpresa(empresaRepository.getReferenceById(empresaId));
        r.setLancadoPor(usuarioRepository.getReferenceById(atual.id()));
        r.setLancadoEm(LocalDateTime.now(clock));
        preencher(r, request);
        RepassePlataforma salvo = repasseRepository.save(r);
        return comTaxa(empresaId, List.of(repasseRepository.buscar(salvo.getId(), empresaId).orElse(salvo)), atual).getFirst();
    }

    @Transactional
    public RepasseResponse atualizarRepasse(Long id, RepasseRequest request) {
        UsuarioAutenticado atual = autenticado.atual();
        Long empresaId = atual.empresaIdObrigatoria();
        RepassePlataforma r = buscarRepasse(id, atual);
        exigirPodeAlterarRepasse(r, atual);
        validarPeriodoRepasse(empresaId, request, r.getId());
        preencher(r, request);
        r.setAtualizadoPor(usuarioRepository.getReferenceById(atual.id()));
        r.setAtualizadoEm(LocalDateTime.now(clock));
        log.info("Repasse {} (empresa {}) alterado pelo usuário {}", r.getId(), empresaId, atual.id());
        return comTaxa(empresaId, List.of(r), atual).getFirst();
    }

    @Transactional
    public void excluirRepasse(Long id) {
        UsuarioAutenticado atual = autenticado.atual();
        RepassePlataforma r = buscarRepasse(id, atual);
        exigirPodeAlterarRepasse(r, atual);
        repasseRepository.delete(r);
        log.info("Repasse {} (empresa {}) excluído pelo usuário {}", r.getId(), r.getEmpresa().getId(), atual.id());
    }

    // ---------- números para o dashboard do dono e a tela do gestor ----------

    /**
     * Faturamento do período para o financeiro. As taxas das plataformas entram na data em que termina o
     * período do repasse; {@code aReceber} é o bruto de plataforma em dias que ainda não têm repasse.
     */
    public record Resumo(BigDecimal total, Map<CanalVenda, BigDecimal> porCanal, Map<LocalDate, BigDecimal> porDia,
                         Map<CanalVenda, BigDecimal> taxasPorPlataforma, Map<LocalDate, BigDecimal> taxasPorDia,
                         Map<CanalVenda, BigDecimal> aReceberPorPlataforma, List<LocalDate> diasSemLancamento) {

        public BigDecimal taxas() {
            return taxasPorPlataforma.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        }

        public BigDecimal aReceber() {
            return aReceberPorPlataforma.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        }
    }

    @Transactional(readOnly = true)
    public Resumo resumo(Long empresaId, LocalDate inicio, LocalDate fim) {
        List<FaturamentoDia> dias = faturamentoRepository.buscarPorPeriodo(empresaId, inicio, fim);
        Map<CanalVenda, BigDecimal> porCanal = new EnumMap<>(CanalVenda.class);
        Map<LocalDate, BigDecimal> porDia = new TreeMap<>();
        for (FaturamentoDia d : dias) {
            d.getCanais().forEach((canal, venda) -> porCanal.merge(canal, venda.getValor(), BigDecimal::add));
            porDia.merge(d.getData(), d.total(), BigDecimal::add);
        }

        List<RepassePlataforma> repasses = repasseRepository.buscarSobrepostos(empresaId, inicio, fim);
        Map<CanalVenda, Map<LocalDate, BigDecimal>> bruto = brutoPorPlataformaEDia(empresaId, repasses, dias);
        Map<CanalVenda, BigDecimal> taxasPorPlataforma = new EnumMap<>(CanalVenda.class);
        Map<LocalDate, BigDecimal> taxasPorDia = new TreeMap<>();
        for (RepassePlataforma r : repasses) {
            if (!r.getFim().isBefore(inicio) && !r.getFim().isAfter(fim)) {
                BigDecimal taxa = bruto(bruto, r).subtract(r.getValorRecebido());
                taxasPorPlataforma.merge(r.getPlataforma(), taxa, BigDecimal::add);
                taxasPorDia.merge(r.getFim(), taxa, BigDecimal::add);
            }
        }
        Map<CanalVenda, BigDecimal> aReceber = new EnumMap<>(CanalVenda.class);
        for (FaturamentoDia d : dias) {
            for (CanalVenda canal : CanalVenda.values()) {
                if (canal.plataforma() && d.valor(canal).signum() > 0
                        && repasses.stream().noneMatch(r -> r.getPlataforma() == canal && cobre(r, d.getData()))) {
                    aReceber.merge(canal, d.valor(canal), BigDecimal::add);
                }
            }
        }

        return new Resumo(porDia.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add), porCanal, porDia,
                taxasPorPlataforma, taxasPorDia, aReceber, diasSemLancamento(empresaId, inicio, fim, dias));
    }

    // ---------- regras ----------

    /** Gerente: hoje e ontem (corrige até o fim do dia seguinte). Dono: qualquer dia até hoje. */
    private boolean podeAlterarDia(LocalDate data, UsuarioAutenticado atual) {
        if (data.isAfter(hoje())) {
            return false;
        }
        return atual.is(Papel.DONO) || !data.isBefore(hoje().minusDays(1));
    }

    private void exigirPodeAlterarDia(LocalDate data, UsuarioAutenticado atual) {
        if (data.isAfter(hoje())) {
            throw new BusinessRuleException("Não dá para lançar faturamento de um dia que ainda não aconteceu");
        }
        if (!podeAlterarDia(data, atual)) {
            throw new BusinessRuleException("O prazo para o gerente lançar ou corrigir o faturamento de " + BR.format(data)
                    + " terminou no fim do dia seguinte. Peça ao dono para ajustar.");
        }
    }

    /** O gerente corrige um repasse até o fim do dia seguinte ao lançamento; o dono, sempre. */
    private boolean podeAlterarRepasse(RepassePlataforma r, UsuarioAutenticado atual) {
        return atual.is(Papel.DONO) || !r.getLancadoEm().toLocalDate().isBefore(hoje().minusDays(1));
    }

    private void exigirPodeAlterarRepasse(RepassePlataforma r, UsuarioAutenticado atual) {
        if (!podeAlterarRepasse(r, atual)) {
            throw new BusinessRuleException("O prazo para o gerente corrigir este repasse terminou. Peça ao dono para ajustar.");
        }
    }

    private void validarPeriodoRepasse(Long empresaId, RepasseRequest request, Long ignorarId) {
        if (!request.plataforma().plataforma()) {
            throw new BusinessRuleException(request.plataforma().rotulo() + " não tem repasse: só iFood e 99 Food");
        }
        if (request.fim().isBefore(request.inicio())) {
            throw new BusinessRuleException("O fim do período não pode ser antes do início");
        }
        if (request.fim().isAfter(hoje())) {
            throw new BusinessRuleException("O período do repasse não pode terminar no futuro");
        }
        if (request.inicio().plusDays(62).isBefore(request.fim())) {
            throw new BusinessRuleException("O período do repasse pode ter no máximo 2 meses");
        }
        List<RepassePlataforma> sobrepostos = repasseRepository.buscarSobrepostos(empresaId, request.inicio(), request.fim())
                .stream().filter(r -> r.getPlataforma() == request.plataforma() && !r.getId().equals(ignorarId)).toList();
        if (!sobrepostos.isEmpty()) {
            RepassePlataforma r = sobrepostos.getFirst();
            throw new ConflictException("Já existe repasse do " + r.getPlataforma().rotulo() + " de " + BR.format(r.getInicio()) + " a "
                    + BR.format(r.getFim()) + ", que cobre parte deste período");
        }
    }

    private List<LocalDate> diasSemLancamento(Long empresaId, LocalDate inicio, LocalDate fim, List<FaturamentoDia> dias) {
        LocalDate ultimo = fim.isBefore(hoje()) ? fim : hoje().minusDays(1);
        LocalDate primeiro = faturamentoRepository.primeiroDia(empresaId).orElse(null);
        if (primeiro == null) {
            return List.of();
        }
        LocalDate de = inicio.isAfter(primeiro) ? inicio : primeiro;
        Set<LocalDate> lancados = dias.stream().map(FaturamentoDia::getData).collect(Collectors.toSet());
        List<LocalDate> faltando = new ArrayList<>();
        for (LocalDate d = de; !d.isAfter(ultimo); d = d.plusDays(1)) {
            if (!lancados.contains(d)) {
                faltando.add(d);
            }
        }
        return faltando;
    }

    private List<RepasseResponse> comTaxa(Long empresaId, List<RepassePlataforma> repasses, UsuarioAutenticado atual) {
        if (repasses.isEmpty()) {
            return List.of();
        }
        Map<CanalVenda, Map<LocalDate, BigDecimal>> bruto = brutoPorPlataformaEDia(empresaId, repasses, List.of());
        Set<LocalDate> diasLancados = bruto.getOrDefault(null, Map.of()).keySet();
        return repasses.stream().sorted(Comparator.comparing(RepassePlataforma::getInicio).reversed()).map(r -> {
            BigDecimal b = bruto(bruto, r);
            BigDecimal taxa = b.subtract(r.getValorRecebido());
            BigDecimal pct = b.signum() == 0 ? null : taxa.multiply(BigDecimal.valueOf(100)).divide(b, 1, RoundingMode.HALF_UP);
            int semFaturamento = 0;
            for (LocalDate d = r.getInicio(); !d.isAfter(r.getFim()); d = d.plusDays(1)) {
                if (!diasLancados.contains(d)) {
                    semFaturamento++;
                }
            }
            return new RepasseResponse(r.getId(), r.getPlataforma(), r.getInicio(), r.getFim(), b, r.getValorRecebido(),
                    taxa, pct, r.getDataRecebimento(), r.getObservacao(), semFaturamento,
                    r.getLancadoPor().getNome(), r.getLancadoEm(),
                    r.getAtualizadoPor() == null ? null : r.getAtualizadoPor().getNome(), r.getAtualizadoEm(),
                    podeAlterarRepasse(r, atual));
        }).toList();
    }

    /**
     * Bruto por plataforma e dia cobrindo todos os repasses (que podem passar do período consultado).
     * A chave {@code null} guarda os dias com faturamento lançado, para o aviso de dias faltando.
     */
    private Map<CanalVenda, Map<LocalDate, BigDecimal>> brutoPorPlataformaEDia(Long empresaId, List<RepassePlataforma> repasses,
                                                                          List<FaturamentoDia> jaCarregados) {
        Map<CanalVenda, Map<LocalDate, BigDecimal>> bruto = new HashMap<>();
        if (repasses.isEmpty()) {
            return bruto;
        }
        LocalDate de = repasses.stream().map(RepassePlataforma::getInicio).min(Comparator.naturalOrder()).orElseThrow();
        LocalDate ate = repasses.stream().map(RepassePlataforma::getFim).max(Comparator.naturalOrder()).orElseThrow();
        Map<LocalDate, FaturamentoDia> dias = new HashMap<>(jaCarregados.stream()
                .collect(Collectors.toMap(FaturamentoDia::getData, Function.identity())));
        boolean faltaCarregar = jaCarregados.isEmpty()
                || jaCarregados.stream().map(FaturamentoDia::getData).min(Comparator.naturalOrder()).orElseThrow().isAfter(de)
                || jaCarregados.stream().map(FaturamentoDia::getData).max(Comparator.naturalOrder()).orElseThrow().isBefore(ate);
        if (faltaCarregar) {
            faturamentoRepository.buscarPorPeriodo(empresaId, de, ate).forEach(d -> dias.put(d.getData(), d));
        }
        for (FaturamentoDia d : dias.values()) {
            bruto.computeIfAbsent(null, k -> new HashMap<>()).put(d.getData(), d.total());
            for (CanalVenda canal : CanalVenda.values()) {
                if (canal.plataforma()) {
                    bruto.computeIfAbsent(canal, k -> new HashMap<>()).put(d.getData(), d.valor(canal));
                }
            }
        }
        return bruto;
    }

    private static BigDecimal bruto(Map<CanalVenda, Map<LocalDate, BigDecimal>> bruto, RepassePlataforma r) {
        Map<LocalDate, BigDecimal> doCanal = bruto.getOrDefault(r.getPlataforma(), Map.of());
        BigDecimal total = BigDecimal.ZERO;
        for (LocalDate d = r.getInicio(); !d.isAfter(r.getFim()); d = d.plusDays(1)) {
            total = total.add(doCanal.getOrDefault(d, BigDecimal.ZERO));
        }
        return total;
    }

    private static boolean cobre(RepassePlataforma r, LocalDate data) {
        return !data.isBefore(r.getInicio()) && !data.isAfter(r.getFim());
    }

    private void preencher(FaturamentoDia f, FaturamentoRequest request, Long empresaId) {
        Map<CanalVenda, VendaCanal> canais = new EnumMap<>(CanalVenda.class);
        request.canais().forEach((canal, venda) ->
                canais.put(canal, new VendaCanal(venda.valor().setScale(2, RoundingMode.HALF_UP), venda.pedidos())));
        f.getCanais().clear();
        f.getCanais().putAll(canais);
        f.setObservacao(limpar(request.observacao()));
        f.setDiferencaCaixa(request.diferencaCaixa() == null ? null : request.diferencaCaixa().setScale(2, RoundingMode.HALF_UP));

        Map<Long, Integer> entregas = new HashMap<>();
        for (EntregasCupomDto e : request.entregadores() == null ? List.<EntregasCupomDto>of() : request.entregadores()) {
            if (entregas.put(e.motoboyId(), e.entregas()) != null) {
                throw new BusinessRuleException("Motoboy repetido nas entregas do cupom");
            }
            Usuario motoboy = usuarioRepository.findByIdAndEmpresaId(e.motoboyId(), empresaId)
                    .orElseThrow(() -> new ResourceNotFoundException("Motoboy", e.motoboyId()));
            if (motoboy.getPapel() != Papel.MOTOBOY) {
                throw new BusinessRuleException(motoboy.getNome() + " não é motoboy");
            }
        }
        f.getEntregasCupom().clear();
        f.getEntregasCupom().putAll(entregas);
    }

    // ---------- conferência de entregas (cupom x turnos) ----------

    /** Entregas lançadas nos turnos (sem os rejeitados), por dia e motoboy, e os nomes para a resposta. */
    private record Conferidor(Map<LocalDate, Map<Long, Integer>> lancadas, Map<Long, String> nomes) {

        List<ConferenciaEntregas> conferir(FaturamentoDia f) {
            Map<Long, Integer> doDia = lancadas.getOrDefault(f.getData(), Map.of());
            return f.getEntregasCupom().entrySet().stream()
                    .map(e -> {
                        Integer lancadasMotoboy = doDia.get(e.getKey());
                        int diferenca = e.getValue() - (lancadasMotoboy == null ? 0 : lancadasMotoboy);
                        return new ConferenciaEntregas(e.getKey(), nomes.getOrDefault(e.getKey(), "Motoboy " + e.getKey()),
                                e.getValue(), lancadasMotoboy, diferenca);
                    })
                    .sorted(Comparator.comparing(ConferenciaEntregas::nome))
                    .toList();
        }
    }

    private Conferidor conferidor(Long empresaId, LocalDate inicio, LocalDate fim, List<FaturamentoDia> dias) {
        Map<LocalDate, Map<Long, Integer>> lancadas = new HashMap<>();
        Map<Long, String> nomes = new HashMap<>();
        if (dias.stream().allMatch(d -> d.getEntregasCupom().isEmpty())) {
            return new Conferidor(lancadas, nomes);
        }
        for (Jornada j : jornadaRepository.buscarPorPeriodo(empresaId, inicio, fim)) {
            if (j.getStatus() != StatusAprovacao.REJEITADO) {
                lancadas.computeIfAbsent(j.getData(), k -> new HashMap<>())
                        .merge(j.getMotoboy().getId(), j.getQuantidadeEntregas(), Integer::sum);
            }
            nomes.put(j.getMotoboy().getId(), j.getMotoboy().getNome());
        }
        Set<Long> semNome = dias.stream().flatMap(d -> d.getEntregasCupom().keySet().stream())
                .filter(id -> !nomes.containsKey(id)).collect(Collectors.toSet());
        if (!semNome.isEmpty()) {
            usuarioRepository.findAllById(semNome).forEach(u -> nomes.put(u.getId(), u.getNome()));
        }
        return new Conferidor(lancadas, nomes);
    }

    private FaturamentoResponse responder(Long empresaId, FaturamentoDia f) {
        return FaturamentoResponse.from(f, true, conferidor(empresaId, f.getData(), f.getData(), List.of(f)).conferir(f));
    }

    private void preencher(RepassePlataforma r, RepasseRequest request) {
        r.setPlataforma(request.plataforma());
        r.setInicio(request.inicio());
        r.setFim(request.fim());
        r.setValorRecebido(request.valorRecebido().setScale(2, RoundingMode.HALF_UP));
        r.setDataRecebimento(request.dataRecebimento() == null ? hoje() : request.dataRecebimento());
        r.setObservacao(limpar(request.observacao()));
    }

    private static String limpar(String texto) {
        return texto == null || texto.isBlank() ? null : texto.trim();
    }

    private FaturamentoDia buscarDia(Long id, UsuarioAutenticado atual) {
        return faturamentoRepository.buscar(id, atual.empresaIdObrigatoria())
                .orElseThrow(() -> new ResourceNotFoundException("Faturamento", id));
    }

    private RepassePlataforma buscarRepasse(Long id, UsuarioAutenticado atual) {
        return repasseRepository.buscar(id, atual.empresaIdObrigatoria())
                .orElseThrow(() -> new ResourceNotFoundException("Repasse", id));
    }

    private LocalDate hoje() {
        return LocalDate.now(clock);
    }
}
