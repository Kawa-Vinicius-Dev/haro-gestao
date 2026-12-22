package br.com.harogestao.service;

import br.com.harogestao.domain.FechamentoSemana;
import br.com.harogestao.domain.SemanaPagamento;
import br.com.harogestao.domain.StatusAprovacao;
import br.com.harogestao.exception.BusinessRuleException;
import br.com.harogestao.exception.ConflictException;
import br.com.harogestao.repository.EmpresaRepository;
import br.com.harogestao.repository.FechamentoSemanaRepository;
import br.com.harogestao.repository.JornadaRepository;
import br.com.harogestao.repository.UsuarioRepository;
import br.com.harogestao.repository.ValeRepository;
import br.com.harogestao.security.UsuarioAutenticado;
import br.com.harogestao.security.UsuarioAutenticadoProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Optional;

/**
 * Fechamento da semana de pagamento. O gestor fecha depois que a semana termina e sem nada
 * pendente; a partir daí turnos e vales da semana ficam só leitura. Só o dono reabre.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FechamentoSemanaService {

    private final FechamentoSemanaRepository fechamentoRepository;
    private final JornadaRepository jornadaRepository;
    private final ValeRepository valeRepository;
    private final EmpresaRepository empresaRepository;
    private final UsuarioRepository usuarioRepository;
    private final UsuarioAutenticadoProvider autenticado;
    private final Clock clock;

    private static final DateTimeFormatter BR = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    @Transactional
    public void fechar(LocalDate dataNaSemana) {
        UsuarioAutenticado atual = autenticado.atual();
        Long empresaId = atual.empresaIdObrigatoria();
        SemanaPagamento semana = SemanaPagamento.contendo(dataNaSemana);

        if (!LocalDate.now(clock).isAfter(semana.fim())) {
            throw new BusinessRuleException("A semana só pode ser fechada depois de terminar (quarta-feira, "
                    + BR.format(semana.fim()) + ")");
        }
        if (fechamentoRepository.existsByEmpresaIdAndInicio(empresaId, semana.inicio())) {
            throw new ConflictException("Esta semana já está fechada");
        }
        long pendentes = jornadaRepository.contarPorStatusNoPeriodo(empresaId, StatusAprovacao.PENDENTE, semana.inicio(), semana.fim())
                + valeRepository.contarPorStatusNoPeriodo(empresaId, StatusAprovacao.PENDENTE, semana.inicio(), semana.fim());
        if (pendentes > 0) {
            throw new BusinessRuleException("Aprove ou rejeite os " + pendentes
                    + " registros pendentes da semana antes de fechar");
        }

        FechamentoSemana fechamento = new FechamentoSemana();
        fechamento.setEmpresa(empresaRepository.getReferenceById(empresaId));
        fechamento.setInicio(semana.inicio());
        fechamento.setFechadaEm(LocalDateTime.now(clock));
        fechamento.setFechadaPor(usuarioRepository.getReferenceById(atual.id()));
        fechamentoRepository.save(fechamento);
    }

    @Transactional
    public void reabrir(LocalDate dataNaSemana) {
        UsuarioAutenticado atual = autenticado.atual();
        SemanaPagamento semana = SemanaPagamento.contendo(dataNaSemana);
        FechamentoSemana fechamento = fechamentoRepository.buscar(atual.empresaIdObrigatoria(), semana.inicio())
                .orElseThrow(() -> new BusinessRuleException("Esta semana não está fechada"));
        fechamentoRepository.delete(fechamento);
        log.info("Semana {} da empresa {} reaberta pelo usuário {}", semana.inicio(), atual.empresaIdObrigatoria(), atual.id());
    }

    @Transactional(readOnly = true)
    public Optional<FechamentoSemana> buscar(Long empresaId, LocalDate dataNaSemana) {
        return fechamentoRepository.buscar(empresaId, SemanaPagamento.contendo(dataNaSemana).inicio());
    }

    /** Impede alterar turno ou vale de semana fechada. */
    public void exigirAberta(Long empresaId, LocalDate data) {
        if (fechamentoRepository.existsByEmpresaIdAndInicio(empresaId, SemanaPagamento.contendo(data).inicio())) {
            SemanaPagamento semana = SemanaPagamento.contendo(data);
            throw new BusinessRuleException("A semana de " + BR.format(semana.inicio()) + " a " + BR.format(semana.fim())
                    + " já foi fechada. Peça ao dono para reabrir se precisar corrigir.");
        }
    }
}
