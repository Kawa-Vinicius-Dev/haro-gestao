package br.com.harogestao.service;

import br.com.harogestao.domain.Papel;
import br.com.harogestao.domain.StatusAprovacao;
import br.com.harogestao.domain.Usuario;
import br.com.harogestao.domain.Vale;
import br.com.harogestao.dto.vale.ValeRequest;
import br.com.harogestao.dto.vale.ValeResponse;
import br.com.harogestao.exception.BusinessRuleException;
import br.com.harogestao.exception.ResourceNotFoundException;
import br.com.harogestao.repository.EmpresaRepository;
import br.com.harogestao.repository.UsuarioRepository;
import br.com.harogestao.repository.ValeRepository;
import br.com.harogestao.security.UsuarioAutenticado;
import br.com.harogestao.security.UsuarioAutenticadoProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Vales (adiantamentos). O motoboy solicita e o gestor aprova; quando o gestor lança,
 * o vale já entra aprovado. Só o gestor lança, aprova, edita e exclui (o dono só consulta). Vales não são descontados
 * automaticamente da folha: aparecem nela apenas como informação.
 */
@Service
@RequiredArgsConstructor
public class ValeService {

    private final ValeRepository valeRepository;
    private final UsuarioRepository usuarioRepository;
    private final EmpresaRepository empresaRepository;
    private final UsuarioService usuarioService;
    private final FechamentoSemanaService fechamentoService;
    private final UsuarioAutenticadoProvider autenticado;
    private final Clock clock;

    @Transactional
    public ValeResponse criar(ValeRequest request) {
        UsuarioAutenticado atual = autenticado.atual();
        Long empresaId = atual.empresaIdObrigatoria();
        LocalDate hoje = LocalDate.now(clock);
        if (atual.is(Papel.DONO)) {
            throw new AccessDeniedException("Vales são lançados pelo gestor");
        }
        boolean lancadoPeloGestor = atual.is(Papel.GESTOR);

        Usuario motoboy;
        LocalDate data;
        if (lancadoPeloGestor) {
            if (request.motoboyId() == null) {
                throw new BusinessRuleException("Informe o motoboy");
            }
            motoboy = usuarioService.buscarMotoboy(empresaId, request.motoboyId());
            data = request.data() == null ? hoje : validarData(request.data(), hoje);
        } else {
            motoboy = usuarioService.buscarMotoboy(empresaId, atual.id());
            data = hoje;
        }

        fechamentoService.exigirAberta(empresaId, data);
        Vale vale = new Vale();
        vale.setEmpresa(empresaRepository.getReferenceById(empresaId));
        vale.setMotoboy(motoboy);
        vale.setData(data);
        vale.setValor(request.valor());
        vale.setObservacao(request.observacao());
        vale.setSolicitadoPor(usuarioRepository.getReferenceById(atual.id()));
        vale.setCriadoEm(LocalDateTime.now(clock));
        if (lancadoPeloGestor) {
            marcarDecisao(vale, StatusAprovacao.APROVADO, atual);
        }
        return ValeResponse.from(valeRepository.save(vale));
    }

    @Transactional
    public ValeResponse atualizar(Long id, ValeRequest request) {
        Vale vale = buscarParaAlterar(id);
        if (request.data() != null) {
            LocalDate novaData = validarData(request.data(), LocalDate.now(clock));
            fechamentoService.exigirAberta(vale.getEmpresa().getId(), novaData);
            vale.setData(novaData);
        }
        vale.setValor(request.valor());
        vale.setObservacao(request.observacao());
        return ValeResponse.from(vale);
    }

    @Transactional
    public ValeResponse aprovar(Long id) {
        return decidir(id, StatusAprovacao.APROVADO);
    }

    @Transactional
    public ValeResponse rejeitar(Long id) {
        return decidir(id, StatusAprovacao.REJEITADO);
    }

    @Transactional
    public void excluir(Long id) {
        valeRepository.delete(buscarParaAlterar(id));
    }

    @Transactional(readOnly = true)
    public List<ValeResponse> listarPorPeriodo(LocalDate inicio, LocalDate fim) {
        JornadaService.validarPeriodo(inicio, fim);
        return valeRepository.buscarPorPeriodo(autenticado.atual().empresaIdObrigatoria(), inicio, fim).stream()
                .map(ValeResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<ValeResponse> listarPendentes() {
        return valeRepository.buscarPorStatus(autenticado.atual().empresaIdObrigatoria(), StatusAprovacao.PENDENTE)
                .stream().map(ValeResponse::from).toList();
    }

    /** Vales do motoboy logado no período. */
    @Transactional(readOnly = true)
    public List<ValeResponse> meusVales(LocalDate inicio, LocalDate fim) {
        JornadaService.validarPeriodo(inicio, fim);
        return valeRepository.findByMotoboyIdAndDataBetweenOrderByDataDesc(autenticado.atual().id(), inicio, fim)
                .stream().map(ValeResponse::from).toList();
    }

    private ValeResponse decidir(Long id, StatusAprovacao decisao) {
        Vale vale = buscarParaAlterar(id);
        marcarDecisao(vale, decisao, autenticado.atual());
        return ValeResponse.from(vale);
    }

    private void marcarDecisao(Vale vale, StatusAprovacao decisao, UsuarioAutenticado gestor) {
        vale.setStatus(decisao);
        vale.setAprovadoPor(usuarioRepository.getReferenceById(gestor.id()));
        vale.setAprovadoEm(LocalDateTime.now(clock));
    }

    private static LocalDate validarData(LocalDate data, LocalDate hoje) {
        if (data.isAfter(hoje)) {
            throw new BusinessRuleException("A data do vale não pode ser no futuro");
        }
        return data;
    }

    /** Só o gestor altera vales, e só de semana aberta. */
    private Vale buscarParaAlterar(Long id) {
        if (!autenticado.atual().is(Papel.GESTOR)) {
            throw new AccessDeniedException("Somente o gestor altera vales");
        }
        Vale vale = buscar(id);
        fechamentoService.exigirAberta(vale.getEmpresa().getId(), vale.getData());
        return vale;
    }

    private Vale buscar(Long id) {
        return valeRepository.findByIdAndEmpresaId(id, autenticado.atual().empresaIdObrigatoria())
                .orElseThrow(() -> new ResourceNotFoundException("Vale", id));
    }
}
