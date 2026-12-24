package br.com.harogestao.service;

import br.com.harogestao.domain.CanalVenda;
import br.com.harogestao.domain.FaturamentoDia;
import br.com.harogestao.domain.Papel;
import br.com.harogestao.domain.RepasseIfood;
import br.com.harogestao.dto.faturamento.FaturamentoPeriodoResponse;
import br.com.harogestao.dto.faturamento.FaturamentoRequest;
import br.com.harogestao.dto.faturamento.FaturamentoResponse;
import br.com.harogestao.dto.faturamento.RepasseIfoodRequest;
import br.com.harogestao.dto.faturamento.RepasseIfoodResponse;
import br.com.harogestao.exception.BusinessRuleException;
import br.com.harogestao.exception.ConflictException;
import br.com.harogestao.exception.ResourceNotFoundException;
import br.com.harogestao.repository.EmpresaRepository;
import br.com.harogestao.repository.FaturamentoDiaRepository;
import br.com.harogestao.repository.RepasseIfoodRepository;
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
 * Faturamento bruto diário (lançado pelo gerente no fechamento de caixa) e repasses do iFood.
 * <p>
 * Regras: o gerente lança e corrige o dia até o fim do dia seguinte; depois disso só o dono altera,
 * e toda alteração guarda quem mudou e quando. A taxa do iFood é calculada: bruto iFood do período
 * do repasse menos o valor que caiu na conta.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FaturamentoService {

    private static final DateTimeFormatter BR = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final FaturamentoDiaRepository faturamentoRepository;
    private final RepasseIfoodRepository repasseRepository;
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
        return new FaturamentoPeriodoResponse(inicio, fim,
                dias.stream().map(d -> FaturamentoResponse.from(d, podeAlterarDia(d.getData(), atual))).toList(),
                porCanal,
                porCanal.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add),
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
        preencher(f, request);
        FaturamentoDia salvo = faturamentoRepository.save(f);
        return FaturamentoResponse.from(faturamentoRepository.buscar(salvo.getId(), empresaId).orElse(salvo), true);
    }

    @Transactional
    public FaturamentoResponse atualizar(Long id, FaturamentoRequest request) {
        UsuarioAutenticado atual = autenticado.atual();
        FaturamentoDia f = buscarDia(id, atual);
        exigirPodeAlterarDia(f.getData(), atual);
        if (request.data() != null && !request.data().equals(f.getData())) {
            throw new BusinessRuleException("A data do faturamento não muda. Exclua e lance no dia certo.");
        }
        preencher(f, request);
        f.setAtualizadoPor(usuarioRepository.getReferenceById(atual.id()));
        f.setAtualizadoEm(LocalDateTime.now(clock));
        log.info("Faturamento de {} (empresa {}) alterado pelo usuário {}", f.getData(), f.getEmpresa().getId(), atual.id());
        return FaturamentoResponse.from(f, true);
    }

    @Transactional
    public void excluir(Long id) {
        UsuarioAutenticado atual = autenticado.atual();
        FaturamentoDia f = buscarDia(id, atual);
        exigirPodeAlterarDia(f.getData(), atual);
        faturamentoRepository.delete(f);
        log.info("Faturamento de {} (empresa {}) excluído pelo usuário {}", f.getData(), f.getEmpresa().getId(), atual.id());
    }

    // ---------- repasses do iFood ----------

    @Transactional(readOnly = true)
    public List<RepasseIfoodResponse> listarRepasses(LocalDate inicio, LocalDate fim) {
        JornadaService.validarPeriodo(inicio, fim);
        UsuarioAutenticado atual = autenticado.atual();
        return comTaxa(atual.empresaIdObrigatoria(), repasseRepository.buscarSobrepostos(atual.empresaIdObrigatoria(), inicio, fim), atual);
    }

    @Transactional
    public RepasseIfoodResponse lancarRepasse(RepasseIfoodRequest request) {
        UsuarioAutenticado atual = autenticado.atual();
        Long empresaId = atual.empresaIdObrigatoria();
        validarPeriodoRepasse(empresaId, request, null);
        RepasseIfood r = new RepasseIfood();
        r.setEmpresa(empresaRepository.getReferenceById(empresaId));
        r.setLancadoPor(usuarioRepository.getReferenceById(atual.id()));
        r.setLancadoEm(LocalDateTime.now(clock));
        preencher(r, request);
        RepasseIfood salvo = repasseRepository.save(r);
        return comTaxa(empresaId, List.of(repasseRepository.buscar(salvo.getId(), empresaId).orElse(salvo)), atual).getFirst();
    }

    @Transactional
    public RepasseIfoodResponse atualizarRepasse(Long id, RepasseIfoodRequest request) {
        UsuarioAutenticado atual = autenticado.atual();
        Long empresaId = atual.empresaIdObrigatoria();
        RepasseIfood r = buscarRepasse(id, atual);
        exigirPodeAlterarRepasse(r, atual);
        validarPeriodoRepasse(empresaId, request, r.getId());
        preencher(r, request);
        r.setAtualizadoPor(usuarioRepository.getReferenceById(atual.id()));
        r.setAtualizadoEm(LocalDateTime.now(clock));
        log.info("Repasse iFood {} (empresa {}) alterado pelo usuário {}", r.getId(), empresaId, atual.id());
        return comTaxa(empresaId, List.of(r), atual).getFirst();
    }

    @Transactional
    public void excluirRepasse(Long id) {
        UsuarioAutenticado atual = autenticado.atual();
        RepasseIfood r = buscarRepasse(id, atual);
        exigirPodeAlterarRepasse(r, atual);
        repasseRepository.delete(r);
        log.info("Repasse iFood {} (empresa {}) excluído pelo usuário {}", r.getId(), r.getEmpresa().getId(), atual.id());
    }

    // ---------- números para o dashboard do dono e a tela do gestor ----------

    /**
     * Faturamento do período para o financeiro. As taxas do iFood entram na data em que termina o
     * período do repasse; {@code ifoodAReceber} é o bruto iFood de dias que ainda não têm repasse.
     */
    public record Resumo(BigDecimal total, Map<CanalVenda, BigDecimal> porCanal, Map<LocalDate, BigDecimal> porDia,
                         BigDecimal taxasIfood, Map<LocalDate, BigDecimal> taxasPorDia, BigDecimal ifoodAReceber,
                         List<LocalDate> diasSemLancamento) {
    }

    @Transactional(readOnly = true)
    public Resumo resumo(Long empresaId, LocalDate inicio, LocalDate fim) {
        List<FaturamentoDia> dias = faturamentoRepository.buscarPorPeriodo(empresaId, inicio, fim);
        Map<CanalVenda, BigDecimal> porCanal = new EnumMap<>(CanalVenda.class);
        Map<LocalDate, BigDecimal> porDia = new TreeMap<>();
        for (FaturamentoDia d : dias) {
            d.getCanais().forEach((canal, valor) -> porCanal.merge(canal, valor, BigDecimal::add));
            porDia.merge(d.getData(), d.total(), BigDecimal::add);
        }

        List<RepasseIfood> repasses = repasseRepository.buscarSobrepostos(empresaId, inicio, fim);
        Map<LocalDate, BigDecimal> brutoIfood = brutoIfoodPorDia(empresaId, repasses, dias);
        Map<LocalDate, BigDecimal> taxasPorDia = new TreeMap<>();
        for (RepasseIfood r : repasses) {
            if (!r.getFim().isBefore(inicio) && !r.getFim().isAfter(fim)) {
                taxasPorDia.merge(r.getFim(), bruto(brutoIfood, r).subtract(r.getValorRecebido()), BigDecimal::add);
            }
        }
        BigDecimal aReceber = dias.stream()
                .filter(d -> repasses.stream().noneMatch(r -> cobre(r, d.getData())))
                .map(d -> d.valor(CanalVenda.IFOOD))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new Resumo(porDia.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add), porCanal, porDia,
                taxasPorDia.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add), taxasPorDia, aReceber,
                diasSemLancamento(empresaId, inicio, fim, dias));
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
    private boolean podeAlterarRepasse(RepasseIfood r, UsuarioAutenticado atual) {
        return atual.is(Papel.DONO) || !r.getLancadoEm().toLocalDate().isBefore(hoje().minusDays(1));
    }

    private void exigirPodeAlterarRepasse(RepasseIfood r, UsuarioAutenticado atual) {
        if (!podeAlterarRepasse(r, atual)) {
            throw new BusinessRuleException("O prazo para o gerente corrigir este repasse terminou. Peça ao dono para ajustar.");
        }
    }

    private void validarPeriodoRepasse(Long empresaId, RepasseIfoodRequest request, Long ignorarId) {
        if (request.fim().isBefore(request.inicio())) {
            throw new BusinessRuleException("O fim do período não pode ser antes do início");
        }
        if (request.fim().isAfter(hoje())) {
            throw new BusinessRuleException("O período do repasse não pode terminar no futuro");
        }
        if (request.inicio().plusDays(62).isBefore(request.fim())) {
            throw new BusinessRuleException("O período do repasse pode ter no máximo 2 meses");
        }
        List<RepasseIfood> sobrepostos = repasseRepository.buscarSobrepostos(empresaId, request.inicio(), request.fim())
                .stream().filter(r -> !r.getId().equals(ignorarId)).toList();
        if (!sobrepostos.isEmpty()) {
            RepasseIfood r = sobrepostos.getFirst();
            throw new ConflictException("Já existe repasse do iFood de " + BR.format(r.getInicio()) + " a "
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

    private List<RepasseIfoodResponse> comTaxa(Long empresaId, List<RepasseIfood> repasses, UsuarioAutenticado atual) {
        if (repasses.isEmpty()) {
            return List.of();
        }
        Map<LocalDate, BigDecimal> bruto = brutoIfoodPorDia(empresaId, repasses, List.of());
        return repasses.stream().sorted(Comparator.comparing(RepasseIfood::getInicio).reversed()).map(r -> {
            BigDecimal b = bruto(bruto, r);
            BigDecimal taxa = b.subtract(r.getValorRecebido());
            BigDecimal pct = b.signum() == 0 ? null : taxa.multiply(BigDecimal.valueOf(100)).divide(b, 1, RoundingMode.HALF_UP);
            int semFaturamento = 0;
            for (LocalDate d = r.getInicio(); !d.isAfter(r.getFim()); d = d.plusDays(1)) {
                if (!bruto.containsKey(d)) {
                    semFaturamento++;
                }
            }
            return new RepasseIfoodResponse(r.getId(), r.getInicio(), r.getFim(), b, r.getValorRecebido(), taxa, pct,
                    r.getDataRecebimento(), r.getObservacao(), semFaturamento,
                    r.getLancadoPor().getNome(), r.getLancadoEm(),
                    r.getAtualizadoPor() == null ? null : r.getAtualizadoPor().getNome(), r.getAtualizadoEm(),
                    podeAlterarRepasse(r, atual));
        }).toList();
    }

    /** Bruto iFood por dia cobrindo todos os repasses (que podem passar do período consultado). */
    private Map<LocalDate, BigDecimal> brutoIfoodPorDia(Long empresaId, List<RepasseIfood> repasses, List<FaturamentoDia> jaCarregados) {
        Map<LocalDate, BigDecimal> bruto = new HashMap<>();
        if (repasses.isEmpty()) {
            return bruto;
        }
        LocalDate de = repasses.stream().map(RepasseIfood::getInicio).min(Comparator.naturalOrder()).orElseThrow();
        LocalDate ate = repasses.stream().map(RepasseIfood::getFim).max(Comparator.naturalOrder()).orElseThrow();
        Map<LocalDate, FaturamentoDia> dias = new HashMap<>(jaCarregados.stream()
                .collect(Collectors.toMap(FaturamentoDia::getData, Function.identity())));
        boolean faltaCarregar = jaCarregados.isEmpty()
                || jaCarregados.stream().map(FaturamentoDia::getData).min(Comparator.naturalOrder()).orElseThrow().isAfter(de)
                || jaCarregados.stream().map(FaturamentoDia::getData).max(Comparator.naturalOrder()).orElseThrow().isBefore(ate);
        if (faltaCarregar) {
            faturamentoRepository.buscarPorPeriodo(empresaId, de, ate).forEach(d -> dias.put(d.getData(), d));
        }
        dias.values().forEach(d -> bruto.put(d.getData(), d.valor(CanalVenda.IFOOD)));
        return bruto;
    }

    private static BigDecimal bruto(Map<LocalDate, BigDecimal> brutoIfood, RepasseIfood r) {
        BigDecimal total = BigDecimal.ZERO;
        for (LocalDate d = r.getInicio(); !d.isAfter(r.getFim()); d = d.plusDays(1)) {
            total = total.add(brutoIfood.getOrDefault(d, BigDecimal.ZERO));
        }
        return total;
    }

    private static boolean cobre(RepasseIfood r, LocalDate data) {
        return !data.isBefore(r.getInicio()) && !data.isAfter(r.getFim());
    }

    private static void preencher(FaturamentoDia f, FaturamentoRequest request) {
        Map<CanalVenda, BigDecimal> canais = new EnumMap<>(CanalVenda.class);
        request.canais().forEach((canal, valor) -> canais.put(canal, valor.setScale(2, RoundingMode.HALF_UP)));
        f.getCanais().clear();
        f.getCanais().putAll(canais);
        f.setObservacao(limpar(request.observacao()));
    }

    private void preencher(RepasseIfood r, RepasseIfoodRequest request) {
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

    private RepasseIfood buscarRepasse(Long id, UsuarioAutenticado atual) {
        return repasseRepository.buscar(id, atual.empresaIdObrigatoria())
                .orElseThrow(() -> new ResourceNotFoundException("Repasse do iFood", id));
    }

    private LocalDate hoje() {
        return LocalDate.now(clock);
    }
}
