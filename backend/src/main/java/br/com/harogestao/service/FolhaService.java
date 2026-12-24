package br.com.harogestao.service;

import br.com.harogestao.domain.Jornada;
import br.com.harogestao.domain.SemanaPagamento;
import br.com.harogestao.domain.StatusAprovacao;
import br.com.harogestao.domain.TipoTurno;
import br.com.harogestao.domain.Usuario;
import br.com.harogestao.domain.Vale;
import br.com.harogestao.dto.folha.FolhaSemanalResponse;
import br.com.harogestao.dto.folha.FolhaSemanalResponse.FolhaDia;
import br.com.harogestao.dto.folha.FolhaSemanalResponse.FolhaMotoboy;
import br.com.harogestao.repository.JornadaRepository;
import br.com.harogestao.repository.ValeRepository;
import br.com.harogestao.security.UsuarioAutenticadoProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * Monta a folha semanal dos motoboys a partir das jornadas da semana.
 * A folha é sempre calculada na hora: editar uma jornada já reflete aqui.
 * Registros rejeitados ficam de fora; pendentes entram e são sinalizados.
 */
@Service
@RequiredArgsConstructor
public class FolhaService {

    private final JornadaRepository jornadaRepository;
    private final ValeRepository valeRepository;
    private final FechamentoSemanaService fechamentoService;
    private final UsuarioAutenticadoProvider autenticado;
    private final Clock clock;

    @Transactional(readOnly = true)
    public FolhaSemanalResponse gerar(LocalDate dataNaSemana) {
        Long empresaId = autenticado.atual().empresaIdObrigatoria();
        SemanaPagamento semana = SemanaPagamento.contendo(dataNaSemana == null ? LocalDate.now(clock) : dataNaSemana);

        List<Jornada> jornadas = jornadaRepository.buscarPorPeriodo(empresaId, semana.inicio(), semana.fim()).stream()
                .filter(j -> j.getStatus() != StatusAprovacao.REJEITADO)
                .toList();
        List<Vale> valesAprovados = valeRepository.buscarPorPeriodo(empresaId, semana.inicio(), semana.fim()).stream()
                .filter(v -> v.getStatus() == StatusAprovacao.APROVADO)
                .toList();

        // Entra na folha quem trabalhou ou pegou vale na semana.
        Map<Long, Usuario> motoboys = new TreeMap<>();
        jornadas.forEach(j -> motoboys.putIfAbsent(j.getMotoboy().getId(), j.getMotoboy()));
        valesAprovados.forEach(v -> motoboys.putIfAbsent(v.getMotoboy().getId(), v.getMotoboy()));

        Map<Long, List<Jornada>> jornadasPorMotoboy = jornadas.stream()
                .collect(Collectors.groupingBy(j -> j.getMotoboy().getId()));
        Map<Long, BigDecimal> valesPorMotoboy = valesAprovados.stream()
                .collect(Collectors.groupingBy(v -> v.getMotoboy().getId(),
                        Collectors.reducing(BigDecimal.ZERO, Vale::getValor, BigDecimal::add)));

        List<FolhaMotoboy> linhas = motoboys.values().stream()
                .sorted(Comparator.comparing(Usuario::getNome, String.CASE_INSENSITIVE_ORDER))
                .map(m -> montarLinha(m, jornadasPorMotoboy.getOrDefault(m.getId(), List.of()),
                        valesPorMotoboy.getOrDefault(m.getId(), BigDecimal.ZERO)))
                .toList();

        return new FolhaSemanalResponse(semana.inicio(), semana.fim(), semana.dataPagamento(), linhas,
                linhas.stream().mapToInt(FolhaMotoboy::totalEntregas).sum(),
                linhas.stream().map(FolhaMotoboy::totalVales).reduce(BigDecimal.ZERO, BigDecimal::add),
                linhas.stream().map(FolhaMotoboy::total).reduce(BigDecimal.ZERO, BigDecimal::add),
                fechamentoService.buscar(empresaId, semana.inicio())
                        .map(f -> new FolhaSemanalResponse.Fechamento(f.getFechadaEm(), f.getFechadaPor().getNome()))
                        .orElse(null));
    }

    private FolhaMotoboy montarLinha(Usuario motoboy, List<Jornada> jornadas, BigDecimal vales) {
        List<FolhaDia> dias = jornadas.stream()
                .map(j -> new FolhaDia(j.getId(), j.getData(), new EnumMap<TipoTurno, BigDecimal>(j.getTurnos()),
                        j.getQuantidadeEntregas(), j.valorEntregas(), j.valorTotal(), j.getStatus()))
                .toList();
        BigDecimal turnos = jornadas.stream().map(Jornada::valorTurnos).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal entregas = jornadas.stream().map(Jornada::valorEntregas).reduce(BigDecimal.ZERO, BigDecimal::add);
        long pendentes = jornadas.stream().filter(j -> j.getStatus() == StatusAprovacao.PENDENTE).count();
        return new FolhaMotoboy(motoboy.getId(), motoboy.getNome(), dias,
                jornadas.stream().mapToInt(Jornada::getQuantidadeEntregas).sum(),
                turnos, entregas, turnos.add(entregas), vales, pendentes);
    }
}
