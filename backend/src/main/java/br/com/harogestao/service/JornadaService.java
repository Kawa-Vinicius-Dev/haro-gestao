package br.com.harogestao.service;

import br.com.harogestao.domain.ConfiguracaoPagamento;
import br.com.harogestao.domain.Jornada;
import br.com.harogestao.domain.Papel;
import br.com.harogestao.domain.SemanaPagamento;
import br.com.harogestao.domain.StatusAprovacao;
import br.com.harogestao.domain.TipoTurno;
import br.com.harogestao.domain.Usuario;
import br.com.harogestao.dto.jornada.AtualizarJornadaRequest;
import br.com.harogestao.dto.jornada.GanhoMensalResponse;
import br.com.harogestao.dto.jornada.JornadaResponse;
import br.com.harogestao.dto.jornada.PainelMotoboyResponse;
import br.com.harogestao.dto.jornada.RegistrarJornadaRequest;
import br.com.harogestao.exception.BusinessRuleException;
import br.com.harogestao.exception.ConflictException;
import br.com.harogestao.exception.ResourceNotFoundException;
import br.com.harogestao.repository.EmpresaRepository;
import br.com.harogestao.repository.JornadaRepository;
import br.com.harogestao.repository.UsuarioRepository;
import br.com.harogestao.security.UsuarioAutenticado;
import br.com.harogestao.security.UsuarioAutenticadoProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Registro dos dias trabalhados pelos motoboys.
 * <ul>
 *   <li>O motoboy só registra e edita o dia de hoje, e só enquanto estiver pendente.</li>
 *   <li>O gestor (ou o dono) lança por ele em qualquer dia passado; esse lançamento já entra aprovado.</li>
 *   <li>Somente gestor ou dono aprova, rejeita ou exclui.</li>
 * </ul>
 */
@Service
@RequiredArgsConstructor
public class JornadaService {

    private final JornadaRepository jornadaRepository;
    private final UsuarioRepository usuarioRepository;
    private final EmpresaRepository empresaRepository;
    private final UsuarioService usuarioService;
    private final ConfiguracaoPagamentoService configuracaoService;
    private final FechamentoSemanaService fechamentoService;
    private final UsuarioAutenticadoProvider autenticado;
    private final Clock clock;

    @Transactional
    public JornadaResponse registrar(RegistrarJornadaRequest request) {
        UsuarioAutenticado atual = autenticado.atual();
        Long empresaId = atual.empresaIdObrigatoria();
        LocalDate hoje = LocalDate.now(clock);

        boolean lancadoPeloGestor = atual.gerencia();
        Usuario motoboy;
        LocalDate data;
        if (lancadoPeloGestor) {
            if (request.motoboyId() == null) {
                throw new BusinessRuleException("Informe o motoboy");
            }
            motoboy = usuarioService.buscarMotoboy(empresaId, request.motoboyId());
            data = request.data() == null ? hoje : request.data();
            if (data.isAfter(hoje)) {
                throw new BusinessRuleException("Não é possível lançar dias futuros");
            }
        } else {
            motoboy = usuarioService.buscarMotoboy(empresaId, atual.id());
            data = hoje;
        }

        fechamentoService.exigirAberta(empresaId, data);
        if (jornadaRepository.existsByMotoboyIdAndData(motoboy.getId(), data)) {
            throw new ConflictException("Já existe registro para " + motoboy.getNome() + " em " + data
                    + ". Edite o registro existente.");
        }

        ConfiguracaoPagamento config = configuracaoService.buscar(empresaId);
        Jornada jornada = new Jornada();
        jornada.setEmpresa(empresaRepository.getReferenceById(empresaId));
        jornada.setMotoboy(motoboy);
        jornada.setData(data);
        jornada.setTurnos(precificar(request.turnos(), Map.of(), config));
        jornada.setQuantidadeEntregas(request.quantidadeEntregas());
        jornada.setValorPorEntrega(config.getValorPorEntrega());
        jornada.setObservacao(request.observacao());
        jornada.setRegistradoPor(usuarioRepository.getReferenceById(atual.id()));
        jornada.setCriadoEm(LocalDateTime.now(clock));
        if (lancadoPeloGestor) {
            marcarDecisao(jornada, StatusAprovacao.APROVADO, atual);
        }
        return JornadaResponse.from(jornadaRepository.save(jornada));
    }

    @Transactional
    public JornadaResponse atualizar(Long id, AtualizarJornadaRequest request) {
        UsuarioAutenticado atual = autenticado.atual();
        Jornada jornada = buscar(id, atual);
        fechamentoService.exigirAberta(atual.empresaIdObrigatoria(), jornada.getData());
        if (atual.is(Papel.MOTOBOY)) {
            boolean podeEditar = jornada.getData().equals(LocalDate.now(clock))
                    && jornada.getStatus() == StatusAprovacao.PENDENTE;
            if (!podeEditar) {
                throw new BusinessRuleException("Só é possível editar o registro de hoje enquanto não for aprovado");
            }
        }
        ConfiguracaoPagamento config = configuracaoService.buscar(jornada.getEmpresa().getId());
        jornada.setTurnos(precificar(request.turnos(), jornada.getTurnos(), config));
        jornada.setQuantidadeEntregas(request.quantidadeEntregas());
        jornada.setObservacao(request.observacao());
        return JornadaResponse.from(jornada);
    }

    @Transactional
    public JornadaResponse aprovar(Long id) {
        return decidir(id, StatusAprovacao.APROVADO);
    }

    @Transactional
    public JornadaResponse rejeitar(Long id) {
        return decidir(id, StatusAprovacao.REJEITADO);
    }

    @Transactional
    public void excluir(Long id) {
        UsuarioAutenticado atual = autenticado.atual();
        Jornada jornada = buscar(id, atual);
        fechamentoService.exigirAberta(atual.empresaIdObrigatoria(), jornada.getData());
        jornadaRepository.delete(jornada);
    }

    @Transactional(readOnly = true)
    public List<JornadaResponse> listarPendentes() {
        Long empresaId = autenticado.atual().empresaIdObrigatoria();
        return jornadaRepository.buscarPorStatus(empresaId, StatusAprovacao.PENDENTE).stream()
                .map(JornadaResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<JornadaResponse> listarPorPeriodo(LocalDate inicio, LocalDate fim) {
        validarPeriodo(inicio, fim);
        Long empresaId = autenticado.atual().empresaIdObrigatoria();
        return jornadaRepository.buscarPorPeriodo(empresaId, inicio, fim).stream()
                .map(JornadaResponse::from).toList();
    }

    /** Tela do motoboy: só o dia de hoje e o resumo da semana. */
    @Transactional(readOnly = true)
    public PainelMotoboyResponse painelDoMotoboy() {
        UsuarioAutenticado atual = autenticado.atual();
        LocalDate hoje = LocalDate.now(clock);
        SemanaPagamento semana = SemanaPagamento.contendo(hoje);

        List<Jornada> daSemana = jornadaRepository
                .findByMotoboyIdAndDataBetweenOrderByDataAsc(atual.id(), semana.inicio(), semana.fim()).stream()
                .filter(j -> j.getStatus() != StatusAprovacao.REJEITADO)
                .toList();
        JornadaResponse jornadaHoje = daSemana.stream()
                .filter(j -> j.getData().equals(hoje))
                .findFirst().map(JornadaResponse::from).orElse(null);

        return new PainelMotoboyResponse(hoje, jornadaHoje, semana.inicio(), semana.fim(), semana.dataPagamento(),
                somar(daSemana), daSemana.stream().mapToInt(Jornada::getQuantidadeEntregas).sum(),
                jornadaRepository.somarEntregasAte(atual.id(), hoje));
    }

    /** Ganho do motoboy logado em um mês (registros rejeitados não contam). */
    @Transactional(readOnly = true)
    public GanhoMensalResponse ganhoMensal(YearMonth mes) {
        UsuarioAutenticado atual = autenticado.atual();
        List<Jornada> jornadas = jornadaRepository
                .findByMotoboyIdAndDataBetweenOrderByDataAsc(atual.id(), mes.atDay(1), mes.atEndOfMonth()).stream()
                .filter(j -> j.getStatus() != StatusAprovacao.REJEITADO)
                .toList();
        BigDecimal turnos = jornadas.stream().map(Jornada::valorTurnos).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal entregas = jornadas.stream().map(Jornada::valorEntregas).reduce(BigDecimal.ZERO, BigDecimal::add);
        return new GanhoMensalResponse(mes.getYear(), mes.getMonthValue(), jornadas.size(),
                jornadas.stream().mapToInt(Jornada::getQuantidadeEntregas).sum(),
                turnos, entregas, turnos.add(entregas),
                jornadas.stream().map(JornadaResponse::from).toList());
    }

    private JornadaResponse decidir(Long id, StatusAprovacao decisao) {
        UsuarioAutenticado atual = autenticado.atual();
        Jornada jornada = buscar(id, atual);
        fechamentoService.exigirAberta(atual.empresaIdObrigatoria(), jornada.getData());
        marcarDecisao(jornada, decisao, atual);
        return JornadaResponse.from(jornada);
    }

    private void marcarDecisao(Jornada jornada, StatusAprovacao decisao, UsuarioAutenticado gestor) {
        jornada.setStatus(decisao);
        jornada.setAprovadoPor(usuarioRepository.getReferenceById(gestor.id()));
        jornada.setAprovadoEm(LocalDateTime.now(clock));
    }

    /** Busca a jornada garantindo que é da mesma empresa e, para motoboy, que é dele. */
    private Jornada buscar(Long id, UsuarioAutenticado atual) {
        Jornada jornada = jornadaRepository.findByIdAndEmpresaId(id, atual.empresaIdObrigatoria())
                .orElseThrow(() -> new ResourceNotFoundException("Registro de jornada", id));
        if (atual.is(Papel.MOTOBOY) && !jornada.getMotoboy().getId().equals(atual.id())) {
            throw new AccessDeniedException("Registro de outro motoboy");
        }
        return jornada;
    }

    /** Turnos que já existiam mantêm o valor da época; turnos novos usam o valor atual. */
    private Map<TipoTurno, BigDecimal> precificar(Set<TipoTurno> turnos, Map<TipoTurno, BigDecimal> anteriores,
                                                  ConfiguracaoPagamento config) {
        Map<TipoTurno, BigDecimal> precificados = new EnumMap<>(TipoTurno.class);
        for (TipoTurno turno : turnos) {
            precificados.put(turno, anteriores.getOrDefault(turno, config.valorDoTurno(turno)));
        }
        return precificados;
    }

    private static BigDecimal somar(List<Jornada> jornadas) {
        return jornadas.stream().map(Jornada::valorTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    static void validarPeriodo(LocalDate inicio, LocalDate fim) {
        if (fim.isBefore(inicio)) {
            throw new BusinessRuleException("A data final não pode ser anterior à inicial");
        }
        if (inicio.plusDays(366).isBefore(fim)) {
            throw new BusinessRuleException("O período máximo é de um ano");
        }
    }
}
